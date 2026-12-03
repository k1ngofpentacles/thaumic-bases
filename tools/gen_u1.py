"""U-1 part 1: the eight ukulele songs as spell parts (`thaumicbases:song_<variant>`, behaviours in `spell/SongEffect`, cores in
`ukulele/UkuleleEffects`). Writes the part JSONs, placeholder icons (only where none exists: the look worker's art is never overwritten), and,
after gen_lang.py has written en_us.json, adds the part names, descriptions, setting labels and one paragraph on each `ukulele_<variant>` research
entry (read-modify-write, so this generator runs AFTER gen_lang.py). Design: docs/design/ukulele-bracelet-design.md "the song parts".
Run from the module root via gen_all.py.
"""
import json
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'

# PROVISIONAL(song-numbers): aspect, complexity and vis per part (the brief's table); vis is the original's undiscounted per-use cost
# (UkuleleVariant maxCentivis x multiplier / 100; the x0.75 discount comes in U-2 when the ukulele pays).
# Colours: the chief's L3 look work, approved by the user 2026-12-01 (from each song's flavour text and audio; icons by tools/gen_song_icons.py).
SONG_PARTS = {
    #  variant:    (aspect,      complexity, vis,  colour)
    'knowledge': ('cognitio', 3, 2.0, 0xB08D62),
    'calming': ('auram', 3, 2.0, 0x3E9E97),
    'electric': ('potentia', 4, 0.5, 0x35B8FF),
    'resistance': ('praemunio', 3, 1.0, 0xFFC629),
    'buffing': ('humanus', 6, 20.0, 0xC084F5),
    'confusion': ('perditio', 4, 2.0, 0x7E8420),
    'growth': ('herba', 3, 1.0, 0xA8E04F),
    'love': ('bestia', 3, 1.0, 0xEE6F96),
}
# PROVISIONAL(song-numbers): resistance's duration setting, steps of UkuleleEffects.RESISTANCE_STEP_TICKS (40 t)
DURATION = {'min': 1, 'max': 5, 'default': 1, 'complexity': 1.0, 'vis': 1.0}
STEP_SECONDS = 2


def icon_path(v):
    return os.path.join(A, 'textures', 'foci', f'song_{v}.png')


def placeholder(path):
    """A plain white 32x32 note (stem, head, flag), only if the file does not exist yet."""
    if os.path.exists(path):
        return False
    px = [(0, 0, 0, 0)] * 1024
    def put(x, y):
        px[y * 32 + x] = (255, 255, 255, 255)
    for y in range(7, 22):            # stem
        for x in (19, 20):
            put(x, y)
    for y in range(18, 25):           # head: a small disc
        for x in range(10, 20):
            if (x - 14.5) ** 2 / 25 + (y - 21) ** 2 / 12 <= 1:
                put(x, y)
    for i in range(7):                # flag
        put(21 + i // 2, 7 + i)
        put(22 + i // 2, 7 + i)
    write_png(path, 32, 32, px)
    return True


made = []
for v, (aspect, cx, vis, colour) in SONG_PARTS.items():
    spec = {'aspect': asp(aspect), 'behavior': {'type': R(f'song_{v}')}, 'color': colour, 'complexity': cx, 'vis': vis,
            'icon': f'{NS}:textures/foci/song_{v}.png', 'research': {'entry': R(f'ukulele_{v}')}}
    if v == 'resistance':
        spec['settings'] = [{'key': 'duration', 'min': DURATION['min'], 'max': DURATION['max'], 'default': DURATION['default'],
                             'complexity': DURATION['complexity'], 'vis': DURATION['vis'], 'name': f'spell.{NS}.setting.duration',
                             'labels': [f'spell.{NS}.value.song_resistance.duration.{n}' for n in range(DURATION['min'], DURATION['max'] + 1)]}]
    w(f'data/{NS}/thaumaturge/spell_part/song_{v}.json', spec)
    if placeholder(icon_path(v)):
        made.append(v)

# ---------------------------------------------------------------- lang (our text, MIT): part names, descriptions, setting labels, research paragraph
TEXT = {   # variant: (name, one-line description of what it does to the target)
    'knowledge': ('Song of Knowledge', 'A player it strikes gains one to three points of experience.'),
    'calming': ('Song of Calming', 'A player it strikes is warded against warp for ten seconds, six more if already warded.'),
    'electric': ('Song of Lightning', 'A living target takes a bolt of six damage. Each level of potency in the spell sends the bolt on to one more hostile creature nearby, also for six; when there is none left to reach, it strikes a hostile target again for half.'),
    'resistance': ('Song of Resistance', 'The target\'s health is held where it is: it neither falls nor rises, for the chosen time.'),
    'buffing': ('Song of Buffs', 'A player it strikes gains strength, speed, haste, night vision, water breathing and regeneration for thirty seconds.'),
    'confusion': ('Song of Confusion', 'An animal it strikes is hurt for nothing, a monster turns on a creature near it, a player is blinded and made nauseous.'),
    'growth': ('Song of Growth', 'Plants within six blocks of the place it strikes grow as if time had passed.'),
    'love': ('Song of Love', 'An animal it strikes falls in love; if it strikes nothing alive, the nearest animal within four blocks does.'),
}
EXTRA = ('You have learned to put this song into a focus. Set in the focus of the bracelet in your main hand, it is played around you while you play '
         'the ukulele from your off hand. Cast with V from the headstock, it works on whatever the spell strikes. It sounds only while the ukulele '
         'is played, and it costs vis.')

lp = f'src/main/resources/assets/{NS}/lang/en_us.json'
L = json.load(open(lp, encoding='utf-8'))
for v, (name, desc) in TEXT.items():
    L[f'spell.{NS}.song_{v}.name'] = name
    L[f'spell.{NS}.song_{v}.desc'] = desc
    key = f'research.{NS}.ukulele_{v}.stage_0'
    cut = L[key].find('<BR><BR>' + EXTRA)   # rebuild the tail every run so a changed description reaches the research text
    if cut >= 0:
        L[key] = L[key][:cut]
    L[key] = L[key] + '<BR><BR>' + EXTRA + ' ' + desc
L[f'spell.{NS}.setting.duration'] = 'Duration'
for n in range(DURATION['min'], DURATION['max'] + 1):
    L[f'spell.{NS}.value.song_resistance.duration.{n}'] = f'{n * STEP_SECONDS} seconds'
json.dump(dict(sorted(L.items())), open(lp, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
print('U1 part 1 written; placeholder icons made for:', ', '.join(made) or 'none')
