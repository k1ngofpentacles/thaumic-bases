"""Cast accent and channel tremolo sounds for the Magical Ukulele (step U-2).

For each of the nine ukulele tracks (sounds/guitar/<tune>.ogg, Thaumic Bases 1.8.9, Modbder, treated as CC BY-SA 4.0) this
cuts the clearest pluck out of the track itself and builds:

  sounds/guitar/cast/<tune>.ogg     one strummed chord (the pluck plus pitch-shifted copies of it, staggered like a strum)
  sounds/guitar/channel/<tune>.ogg  a seamlessly looping bed of rapid strokes of the same chord (built circularly)

The outputs are ALTERED material from those tracks (cut, pitch-shifted, layered, enveloped): CC BY-SA 4.0, see CREDITS.md.

Run with plain python (soundfile and numpy are user-site packages, so not `python -I`):
    python mods/thaumic-bases/tools/gen_ukulele_cast_sounds.py            generate, then check
    python mods/thaumic-bases/tools/gen_ukulele_cast_sounds.py --check    only measure the files on disk
It writes no sounds.json and registers nothing: the lane does that.
"""
import os
import sys

import numpy as np
import soundfile as sf

HERE = os.path.dirname(os.path.abspath(__file__))
SOUNDS = os.path.normpath(os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'thaumicbases', 'sounds'))
SRC_DIR = os.path.join(SOUNDS, 'guitar')
CAST_DIR = os.path.join(SRC_DIR, 'cast')
CHANNEL_DIR = os.path.join(SRC_DIR, 'channel')

# ------------------------------------------------------------------ constants
PCS = ['C', 'C#', 'D', 'D#', 'E', 'F', 'F#', 'G', 'G#', 'A', 'A#', 'B']

# How the chord is made, per tune. No key is assumed anywhere: the root is the chosen pluck's own strongest pitch class and
# the chord tones are read from the track's own pitch content (see intervals()).
#   'chord': the pluck plus pitch-shifted copies of it (third only when the track says clearly which third, fifth, octave).
#   'track': no synthesised chord tones. The pluck, a second pluck cut from the same track a fifth above it, and the first
#            pluck's octave. Used where the U-1 analysis found no settled key (electric, confusion).
TUNES = {
    'simple':     'chord',
    'knowledge':  'chord',
    'calming':    'chord',
    'electric':   'track',
    'resistance': 'chord',
    'buffing':    'chord',
    'confusion':  'track',
    'growth':     'chord',
    'love':       'chord',
}
THIRD_MIN_SHARE = 0.03   # the third's share of the track's pitch energy needed to use it
THIRD_MIN_RATIO = 2.0    # ... and how much stronger than the other third it must be

ACCENT_LEN = 0.65        # seconds, the whole cast file
ACCENT_FADE_OUT = 0.28   # seconds of raised-cosine fade at the end
ACCENT_PRE = 0.008       # seconds kept before the onset
FADE_IN = 0.004          # seconds of raised-cosine fade at the start (no click)
STRUM_STAGGER = 0.016    # seconds between strings in the accent strum
ACCENT_PEAK_DB = -2.0    # common peak before encoding, dBFS (Vorbis moves peaks by a few tenths)
ACCENT_RMS_DB = -13.0    # common whole-file RMS, dBFS (reached with a soft knee, drive capped)
MAX_DRIVE = 2.5          # cap on the tanh drive used to reach the RMS

CHANNEL_RATE = 12.0      # strokes a second
CHANNEL_STROKES = 16     # strokes in the loop (down, up, down, up ...)
CHANNEL_STAGGER = 0.006  # seconds between strings inside one tremolo stroke
CHANNEL_STROKE_LEN = 0.32
CHANNEL_DECAY = 0.10     # seconds, the stroke's exponential decay
CHANNEL_RMS_DB = -19.0   # 6 dB under the accent
CHANNEL_PEAK_CEIL_DB = -3.0
SEED = 20261130

HIGHPASS_LO, HIGHPASS_HI = 20.0, 45.0   # ramp that removes DC and rumble


# ------------------------------------------------------------------ helpers
def db(v):
    return 20.0 * np.log10(max(float(v), 1e-12))


def rms(x):
    return float(np.sqrt(np.mean(np.square(x)))) if len(x) else 0.0


def load(tune):
    x, sr = sf.read(os.path.join(SRC_DIR, tune + '.ogg'), dtype='float64', always_2d=True)
    return x.mean(axis=1), sr, x.shape[1]


def stft_mag(x, n, hop):
    w = np.hanning(n)
    count = max(1, 1 + (len(x) - n) // hop)
    idx = np.arange(n)[None, :] + hop * np.arange(count)[:, None]
    pad = np.concatenate([x, np.zeros(max(0, n + hop * (count - 1) - len(x)))])
    return np.abs(np.fft.rfft(pad[idx] * w, axis=1))


def chroma(seg, sr, lo=55.0, hi=2000.0):
    n = 1 << int(np.ceil(np.log2(max(len(seg), 2048)))) + 1
    spec = np.abs(np.fft.rfft(seg * np.hanning(len(seg)), n)) ** 2
    f = np.fft.rfftfreq(n, 1.0 / sr)
    keep = (f >= lo) & (f <= hi)
    pc = np.round(12 * np.log2(f[keep] / 261.6256)).astype(int) % 12
    out = np.zeros(12)
    np.add.at(out, pc, spec[keep])
    s = out.sum()
    return out / s if s > 0 else out


def centroid(x, sr):
    spec = np.abs(np.fft.rfft(x * np.hanning(len(x))))
    f = np.fft.rfftfreq(len(x), 1.0 / sr)
    return float((spec * f).sum() / max(spec.sum(), 1e-12))


def highpass(x, sr, circular=False):
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1.0 / sr)
    g = np.clip((f - HIGHPASS_LO) / (HIGHPASS_HI - HIGHPASS_LO), 0.0, 1.0)
    return np.fft.irfft(spec * (0.5 - 0.5 * np.cos(np.pi * g)), len(x))


def shift(x, semitones, sr):
    """Pitch shift by resampling (the copy gets shorter as it goes up, like a shorter string)."""
    if semitones == 0:
        return x.copy()
    r = 2.0 ** (semitones / 12.0)
    if r > 1.0:   # band-limit first, so nothing aliases
        spec = np.fft.rfft(x)
        f = np.fft.rfftfreq(len(x), 1.0 / sr)
        spec[f > 0.47 * sr / r] = 0.0
        x = np.fft.irfft(spec, len(x))
    pos = np.arange(int(len(x) / r)) * r
    return np.interp(pos, np.arange(len(x)), x)


def fade_in(x, sr, seconds=FADE_IN):
    n = min(len(x), int(seconds * sr))
    x[:n] *= 0.5 - 0.5 * np.cos(np.pi * np.arange(n) / n)
    return x


def fade_out(x, sr, seconds):
    n = min(len(x), int(seconds * sr))
    x[len(x) - n:] *= 0.5 + 0.5 * np.cos(np.pi * (np.arange(n) + 1) / n)
    return x


# ------------------------------------------------------------------ choosing the pluck
def onsets(x, sr):
    n, hop = 1024, 220
    mag = np.log1p(100.0 * stft_mag(x, n, hop))
    flux = np.concatenate([[0.0], np.maximum(mag[1:] - mag[:-1], 0.0).sum(axis=1)])
    thr = np.median(flux) + 1.5 * flux.std()
    out, last = [], -10 ** 9
    for k in range(1, len(flux) - 1):
        lo, hi = max(0, k - 8), min(len(flux), k + 9)
        if flux[k] >= thr and flux[k] == flux[lo:hi].max() and (k - last) * hop >= 0.09 * sr:
            out.append(k * hop + n // 2 - int(0.012 * sr))
            last = k
    return out


def target_pcs(tune, track_chroma):
    """The pitch classes the accent should land on: the track's own strongest three."""
    return sorted(int(i) for i in np.argsort(track_chroma)[::-1][:3])


def candidates(tune, x, sr):
    track_chroma = chroma(x, sr)
    target = target_pcs(tune, track_chroma)
    tonic = int(np.argmax(track_chroma))
    ons = [o for o in onsets(x, sr) if o > int(0.02 * sr) and o + int(0.75 * sr) < len(x)]
    peaks = [np.abs(x[o:o + int(0.08 * sr)]).max() for o in ons]
    ref = np.percentile(peaks, 90) if peaks else 1.0
    out = []
    for i, o in enumerate(ons):
        gap = min((ons[i + 1] - o) / sr if i + 1 < len(ons) else 0.9, 0.9)
        a = rms(x[o:o + int(0.1 * sr)])
        sustain = rms(x[o + int(0.1 * sr):o + int(0.3 * sr)]) / max(a, 1e-9)
        ch = chroma(x[o + int(0.015 * sr):o + int(0.015 * sr) + int(min(max(gap, 0.2), 0.45) * sr)], sr)
        dom = int(np.argmax(ch))
        fit = float(sum(ch[p] for p in target))
        score = min(peaks[i] / ref, 1.0) * (min(gap, 0.7) / 0.7) * fit * min(2.0 * sustain, 1.0)
        if dom == tonic:
            score *= 1.25
        out.append(dict(at=o, time=o / sr, gap=gap, peak=peaks[i], sustain=sustain, chroma=ch, dom=dom,
                        purity=float(ch[dom]), fit=fit, score=score))
    out.sort(key=lambda c: -c['score'])
    return out, track_chroma, target


def intervals(tune, cand, track_chroma):
    """Semitone offsets of the strum's strings above the pluck ('chord' tunes)."""
    p = cand['dom']
    minor, major = track_chroma[(p + 3) % 12], track_chroma[(p + 4) % 12]
    # the pluck's own content counts too: a third already sounding in it must not be contradicted
    minor += cand['chroma'][(p + 3) % 12] * 0.5
    major += cand['chroma'][(p + 4) % 12] * 0.5
    out = [0]
    if max(minor, major) >= THIRD_MIN_SHARE and max(minor, major) >= THIRD_MIN_RATIO * min(minor, major):
        out.append(3 if minor > major else 4)
    if track_chroma[(p + 7) % 12] >= track_chroma[(p + 6) % 12]:
        out.append(7)
    out.append(12)
    return out


def plan(tune, cands, track_chroma):
    """The strum's strings, low to high: (candidate, semitones, gain)."""
    first = cands[0]
    if TUNES[tune] == 'track':
        fifth = [c for c in cands[1:] if c['dom'] == (first['dom'] + 7) % 12 and c['purity'] >= 0.5]
        strings = [(first, 0, 1.0)]
        if fifth:
            strings.append((fifth[0], 0, 0.8 * first['peak'] / max(fifth[0]['peak'], 1e-9)))
        strings.append((first, 12, 0.6))
        return strings
    ivals = intervals(tune, first, track_chroma)
    gains = {0: 1.0, 3: 0.8, 4: 0.8, 7: 0.8, 12: 0.6}
    return [(first, s, gains[s]) for s in ivals]


def describe(strings):
    names = []
    for c, s, _ in strings:
        names.append(PCS[(c['dom'] + s) % 12] + ('' if s == 0 else ' (+%d)' % s) + (' @%.3fs' % c['time'] if s == 0 else ''))
    return ', '.join(names)


# ------------------------------------------------------------------ building
def string_layer(x, sr, cand, semitones, out_len):
    """One string: the pluck, shifted, with the track's next onset faded away."""
    start = max(0, cand['at'] - int(ACCENT_PRE * sr))
    r = 2.0 ** (semitones / 12.0)
    need = int(out_len * r) + 8
    src = x[start:start + need].copy()
    src = np.concatenate([src, np.zeros(need - len(src))])
    # the note lasts until the track's next onset: let it die just before that
    hold = int((ACCENT_PRE + max(cand['gap'] - 0.03, 0.08)) * sr)
    if hold < len(src):
        t = np.arange(len(src) - hold) / sr
        src[hold:] *= np.exp(-t / 0.07)
    fade_in(src, sr)
    return shift(src, semitones, sr)[:out_len]


def soft_level(y, peak_db, rms_db):
    """Peak-normalise; if the RMS is under the target, raise it with a tanh knee (drive capped)."""
    def shaped(d):
        z = y / np.abs(y).max()
        if d > 1e-6:
            z = np.tanh(d * z) / np.tanh(d)
        return z * 10 ** (peak_db / 20.0)
    lo, hi = 0.0, MAX_DRIVE
    if db(rms(shaped(0.0))) >= rms_db:
        return shaped(0.0), 0.0
    if db(rms(shaped(hi))) < rms_db:
        return shaped(hi), hi
    for _ in range(40):
        mid = 0.5 * (lo + hi)
        if db(rms(shaped(mid))) < rms_db:
            lo = mid
        else:
            hi = mid
    return shaped(hi), hi


def build_accent(x, sr, strings):
    n = int(ACCENT_LEN * sr)
    y = np.zeros(n)
    for i, (cand, semitones, gain) in enumerate(strings):
        d = int(i * STRUM_STAGGER * sr)
        y[d:] += gain * string_layer(x, sr, cand, semitones, n)[:n - d]
    y = highpass(y, sr)
    fade_in(y, sr)
    fade_out(y, sr, ACCENT_FADE_OUT)
    y, drive = soft_level(y, ACCENT_PEAK_DB, ACCENT_RMS_DB)
    return y - 2.0 * y.mean() * np.hanning(n), drive   # the last of the DC, without lifting the ends off zero


def build_channel(x, sr, strings, rng):
    period = int(round(sr / CHANNEL_RATE))
    total = period * CHANNEL_STROKES
    n = int(CHANNEL_STROKE_LEN * sr)
    env = np.exp(-np.arange(n) / (CHANNEL_DECAY * sr))
    fade_out(env, sr, 0.06)
    y = np.zeros(total)
    for k in range(CHANNEL_STROKES):
        down = k % 2 == 0
        cents = rng.uniform(-7.0, 7.0)   # each stroke a few cents off, so sixteen copies of one attack do not sound stamped
        layers = [(gain, string_layer(x, sr, cand, semitones + cents / 100.0, n)) for cand, semitones, gain in strings]
        if not down:
            layers.reverse()
        stroke = np.zeros(n)
        for j, (gain, layer) in enumerate(layers):
            d = int(j * CHANNEL_STAGGER * sr)
            stroke[d:] += gain * layer[:n - d]
        stroke *= env * (1.0 if down else 0.78) * rng.uniform(0.88, 1.0)
        # strokes sit half a period off the loop point, so the seam falls between two strokes, never on an attack
        at = k * period + period // 2 + int(rng.uniform(-0.003, 0.003) * sr)
        np.add.at(y, (at + np.arange(n)) % total, stroke)   # circular: the tails of the last strokes land on the start
    y = highpass(y, sr)   # an FFT filter over the whole loop is circular too, so the seam stays continuous
    y *= 10 ** (CHANNEL_RMS_DB / 20.0) / rms(y)
    ceil = 10 ** (CHANNEL_PEAK_CEIL_DB / 20.0)
    if np.abs(y).max() > ceil:
        y *= ceil / np.abs(y).max()
    return y


# ------------------------------------------------------------------ checking
def top_pcs(ch, count=3):
    return ', '.join('%s %d%%' % (PCS[i], round(100 * ch[i])) for i in np.argsort(ch)[::-1][:count])


def loop_loud_db(x, sr):
    """The loop's loud level: the 90th percentile of its 400 ms RMS windows."""
    w, h = int(0.4 * sr), int(0.1 * sr)
    vals = [rms(x[i:i + w]) for i in range(0, max(1, len(x) - w), h)]
    return db(np.percentile(vals, 90))


def seam(y, sr):
    """Loop seam, measured on the file joined to itself.

    The wrap-around sample step against the file's own sample steps (99th percentile), and the spectral flux at the join
    against the flux at the fifteen other between-stroke points inside the loop (the join is one of sixteen such points:
    if it is seamless it must look like the others).
    """
    steps = np.abs(np.diff(y))
    jump = abs(y[0] - y[-1])
    n, hop = 1024, 256
    yy = np.concatenate([y, y])
    mag = np.log1p(100.0 * stft_mag(yy, n, hop))
    flux = np.maximum(mag[1:] - mag[:-1], 0.0).sum(axis=1)

    def around(sample):
        k = (sample - n // 2) // hop
        return float(flux[max(0, k - 3):k + 4].max())
    period = len(y) // CHANNEL_STROKES
    others = [around(len(y) + k * period) for k in range(1, CHANNEL_STROKES)]
    return jump, float(np.percentile(steps, 99)), around(len(y)), float(np.median(others)), float(max(others))


def check(tune):
    x, sr, _ = load(tune)
    track_chroma = chroma(x, sr)
    target = target_pcs(tune, track_chroma)
    row = {'tune': tune, 'loop_rms': db(rms(x)), 'loop_loud': loop_loud_db(x, sr), 'loop_centroid': centroid(x, sr),
           'target': '/'.join(PCS[p] for p in target)}
    for kind, folder in (('cast', CAST_DIR), ('channel', CHANNEL_DIR)):
        y, ysr = sf.read(os.path.join(folder, tune + '.ogg'), dtype='float64', always_2d=True)
        ch = chroma(y[:, 0], ysr)
        m = {'sr': ysr, 'channels': y.shape[1], 'len': len(y) / ysr, 'samples': len(y), 'peak': db(np.abs(y).max()),
             'rms': db(rms(y[:, 0])), 'dc': float(y.mean()), 'first': float(abs(y[0, 0])), 'last': float(abs(y[-1, 0])),
             'centroid': centroid(y[:, 0], ysr), 'top': top_pcs(ch), 'fit': float(sum(ch[p] for p in target))}
        if kind == 'channel':
            m['seam'] = seam(y[:, 0], ysr)
        row[kind] = m
    return row


def print_check(rows):
    print('\n| Tune | Cast len s | Cast peak dBFS | Cast RMS dBFS | Cast first/last sample | Cast DC | Cast centroid Hz (loop) | '
          'Cast pitch classes (target, share on target) | Loop RMS / loud dBFS | Accent over loop loud dB |')
    print('|---|---|---|---|---|---|---|---|---|---|')
    for r in rows:
        c = r['cast']
        print('| %s | %.3f | %.1f | %.1f | %.4f / %.4f | %.5f | %.0f (%.0f) | %s (%s, %d%%) | %.1f / %.1f | %+.1f |' % (
            r['tune'], c['len'], c['peak'], c['rms'], c['first'], c['last'], c['dc'], c['centroid'], r['loop_centroid'],
            c['top'], r['target'], round(100 * c['fit']), r['loop_rms'], r['loop_loud'], c['rms'] - r['loop_loud']))
    print('\n| Tune | Channel len s (samples) | Peak dBFS | RMS dBFS | DC | Centroid Hz | Pitch classes (share on target) | '
          'Seam step | p99 step | Flux at seam | Flux between other strokes (median, max) | Seam |')
    print('|---|---|---|---|---|---|---|---|---|---|---|---|')
    for r in rows:
        c = r['channel']
        jump, p99, at, med, mx = c['seam']
        ok = 'ok' if jump <= p99 and at <= 1.1 * mx else 'CHECK'
        print('| %s | %.3f (%d) | %.1f | %.1f | %.5f | %.0f | %s (%d%%) | %.4f | %.4f | %.1f | %.1f, %.1f | %s |' % (
            r['tune'], c['len'], c['samples'], c['peak'], c['rms'], c['dc'], c['centroid'], c['top'], round(100 * c['fit']),
            jump, p99, at, med, mx, ok))
    bad = [r['tune'] + '/' + k for r in rows for k in ('cast', 'channel')
           if r[k]['channels'] != 1 or r[k]['peak'] > -0.3]
    print('\nmono and below -0.3 dBFS: %s' % ('all' if not bad else 'FAIL ' + ', '.join(bad)))


# ------------------------------------------------------------------ main
def generate():
    os.makedirs(CAST_DIR, exist_ok=True)
    os.makedirs(CHANNEL_DIR, exist_ok=True)
    print('| Tune | Source | Track pitch classes | Pluck at s | Gap to next onset s | Pluck pitch classes | Pluck centroid Hz | Strings, low to high | Drive |')
    print('|---|---|---|---|---|---|---|---|---|')
    for n, tune in enumerate(TUNES):
        x, sr, chans = load(tune)
        cands, track_chroma, target = candidates(tune, x, sr)
        if not cands:
            raise SystemExit('no usable onset in ' + tune)
        strings = plan(tune, cands, track_chroma)
        accent, drive = build_accent(x, sr, strings)
        bed = build_channel(x, sr, strings, np.random.default_rng(SEED + n))
        sf.write(os.path.join(CAST_DIR, tune + '.ogg'), accent, sr, format='OGG', subtype='VORBIS')
        sf.write(os.path.join(CHANNEL_DIR, tune + '.ogg'), bed, sr, format='OGG', subtype='VORBIS')
        cand = cands[0]
        print('| %s | %d Hz, %d ch | %s | %.3f | %.2f | %s | %.0f | %s | %.2f |' % (
            tune, sr, chans, top_pcs(track_chroma, 4), cand['time'], cand['gap'], top_pcs(cand['chroma']),
            centroid(x[cand['at']:cand['at'] + int(ACCENT_LEN * sr)], sr), describe(strings), drive))
        if '--candidates' in sys.argv:
            for c in cands[:5]:
                print('    cand %.3f s gap %.2f peak %.3f sustain %.2f fit %.2f dom %s purity %.2f score %.3f' % (
                    c['time'], c['gap'], c['peak'], c['sustain'], c['fit'], PCS[c['dom']], c['purity'], c['score']))


if __name__ == '__main__':
    if '--check' not in sys.argv:
        generate()
    print_check([check(t) for t in TUNES])
