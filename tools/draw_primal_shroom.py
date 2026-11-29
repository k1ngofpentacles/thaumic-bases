"""Primal shroom, mature stage (age 3): drawn with the art kit (not run by gen_all; gen_b5b.py does not copy this stage).
Why: the original's stage_3.png matched Thaumcraft 4's manashroom in the asset audit (tier C), so the user chose a redraw (D12).
The object: the grown form of TB's stages 0-2: a domed cap two pixels wider than stage 2's, with their violet crown, rose-magenta
body and dark underside, on the same tan stem. Four small flecks sit in the cap; each drifts through the six primal colours (air, fire,
entropy, water, order, earth), out of phase with the others, and tints the cap pixels around it a little (a painted halo).

Writes (round 2, 2026-11-28: calmer cap, fewer and softer flecks, animated, glowing):
  primal_shroom_stage_3.png (+ .mcmeta)        the shroom, FRAMES frames stacked, interpolated
  primal_shroom_stage_3_glow.png (+ .mcmeta)   the four fleck pixels only, same frames: the block model (gen_b5b.py,
                                               glow_cross) draws it over the cross at block light GLOW_LIGHT, so only the flecks glow
Run from anywhere: python -I mods/thaumic-bases/tools/draw_primal_shroom.py [--preview <dir>]
(--preview also writes single frames and a darkened mock of the glow, for the review sheet)."""
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
WORKSPACE = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
sys.path.insert(0, os.path.join(WORKSPACE, 'tools', 'art-style'))
from artkit import Sprite, ramp
from pngio import write_png

TEX = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'thaumicbases', 'textures', 'block')
PREVIEW = sys.argv[sys.argv.index('--preview') + 1] if '--preview' in sys.argv else None

ROWS = [
    '................',
    '................',
    '................',
    '.....vvvvvv.....',
    '...vvccccccvv...',
    '..vccccccccccv..',
    '..cccccccccccc..',
    '..cccccccccccc..',
    '..cccccccccccc..',
    '..gccccccccccg..',
    '...gggggggggg...',
    '......ssss......',
    '......ssss......',
    '......ssss......',
    '......ssss......',
    '.....ssssss.....',
]
# v: the violet crown of stages 0-2; c: their rose-magenta body; g: the dark underside; s: the tan stem
MATS = {'v': ramp('7a56a8', spread=0.8), 'c': ramp('d63a78', spread=0.85), 'g': ramp('7a1c70', spread=0.8), 's': ramp('a07e5a', spread=0.7)}
sp = Sprite(ROWS, MATS, seed=11, grain=0.08)

# The six primal aspect colours, as Thaumaturge 1.1.1 defines them (data/thaumaturge/thaumaturge/aspect/<tag>.json "color", the same
# numbers as AspectBootstrap.primal(...)). Order of the cycle: neighbours blend cleanly (fire to water passes through entropy's grey).
PRIMAL = {'aer': 16777086, 'ignis': 16734721, 'perditio': 4210752, 'aqua': 3986684, 'ordo': 14013676, 'terra': 5685248}
CYCLE = [((c >> 16) & 255, (c >> 8) & 255, c & 255) for c in PRIMAL.values()]

FLECKS = [(4, 7, 0.0), (6, 5, 1.5), (10, 5, 3.0), (9, 8, 4.5)]   # x, y, where in the cycle it starts (in colours)
FRAMES = 12          # half a colour per frame, so the flecks never change together
FRAMETIME = 16       # ticks: 12 * 16 = 192 ticks, one round of the six colours in 9.6 seconds
CORE = 0.66          # how much of the aspect colour the fleck pixel takes (the rest is the cap under it)
HALO = 0.20          # the same for its four neighbours
GLOW_LIGHT = 15      # block light of the glow layer (gen_b5b.py reads this constant's value by hand: keep them equal)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def frame(f):
    """(shroom pixels, glow-only pixels) of frame f."""
    px = list(sp.px); glow = [(0, 0, 0, 0)] * 256
    for k, (x, y, start) in enumerate(FLECKS):
        p = (f * 6.0 / FRAMES + start) % 6
        a = CYCLE[int(p) % 6]; b = CYCLE[(int(p) + 1) % 6]
        colour = mix(a, b, p - int(p))
        breath = 1.0 + 0.12 * math.sin(2 * math.pi * (f / FRAMES + k / len(FLECKS)))    # a slow swell, once per round
        for dx, dy, amount in ((0, 0, CORE), (1, 0, HALO), (-1, 0, HALO), (0, 1, HALO), (0, -1, HALO)):
            i = (y + dy) * 16 + x + dx
            if ROWS[y + dy][x + dx] in 'cv':
                px[i] = mix(sp.px[i], colour, min(1.0, amount * breath))
                if not (dx or dy):
                    glow[i] = px[i]       # only the fleck itself is lit: lit neighbours read as bright plus signs in the dark
    return px, glow


def write_strip(name, frames):
    path = os.path.join(TEX, name)
    write_png(path, 16, 16 * len(frames), [p for fr in frames for p in fr])
    with open(path + '.mcmeta', 'w') as fh:
        json.dump({'animation': {'frametime': FRAMETIME, 'interpolate': True}}, fh, indent=2); fh.write('\n')
    print('wrote', os.path.normpath(path), '(+ .mcmeta)')


both = [frame(f) for f in range(FRAMES)]
write_strip('primal_shroom_stage_3.png', [b[0] for b in both])
write_strip('primal_shroom_stage_3_glow.png', [b[1] for b in both])

if PREVIEW:
    os.makedirs(PREVIEW, exist_ok=True)
    for f, (px, glow) in enumerate(both):
        write_png(os.path.join(PREVIEW, 'frame_%02d.png' % f), 16, 16, px)
        # a mock of the block in the dark: the shroom at a quarter brightness, the glow layer at the lightmap's rough level for GLOW_LIGHT
        lit = 0.45 + 0.55 * GLOW_LIGHT / 15
        dark = [tuple(round(c * (lit if g[3] else 0.25)) for c in p[:3]) + (p[3],) for p, g in zip(px, glow)]
        write_png(os.path.join(PREVIEW, 'dark_%02d.png' % f), 16, 16, dark)
    print('wrote preview frames to', os.path.normpath(PREVIEW))
