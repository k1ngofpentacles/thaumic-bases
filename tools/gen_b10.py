"""Generates B10 data: the Thaumic Relocator (part A; the Overchanting Table and the Entity Deconstructor follow in part B, below). Run from the module root via
gen_all.py, after gen_b9.py and before gen_lang.py.

Original sources (1.3.1710.4): TBThaumonomicon.java:882-921 (the two arcane recipes), :2420-2436 (research), BlockRelocator, TileRelocator.
Design: docs/design/tb-b10-design.md section 3, decisions D3 and D10.

Part A:
  - blocks relocator_push (Nitor) and relocator_pull (Alumentum): block states per facing, models from the host Levitator's geometry with the host's
    levitator textures by reference (Thaumaturge assets, by its author's permission) and TB's relocator/rotatedside.png for the sides the original
    drew with it (CC BY-SA 4.0, Modbder; copied unaltered, CREDITS.md). Both variants look alike, as in the original (its two variants shared icons).
  - arcane recipes: GAG / ENE / GWG, G greatwood planks, A, E, W the air, earth, water crystals (TC4 shards), N Nitor (push) or Alumentum (pull);
    vis aer 5, terra 15, aqua 5 as the original; the host's arcane workbench takes one crystal per 10 of an aspect (genlib.arcane_costs).
  - research `relocator` at the original's (0, 8). The original's parent TB.LEVITATOR is a TB-tab copy of the host-equivalent Levitator entry that this
    module does not have; the parent here is the host's own `levitator` entry (hidden parent, no line drawn).
"""
import json
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'

# ---------------------------------------------------------------- art (CC BY-SA 4.0, Modbder; CREDITS.md)
copy_from_tb({'textures/blocks/relocator/rotatedside.png': 'block/relocator_rotatedside.png'})

# ---------------------------------------------------------------- models
# The host Levitator's geometry (a 16 px cube with the back 2 px cut away and a 4 px nub there), re-aimed. Textures by reference: the host's
# levitator top, bottom and side (the "on" set); #rot is the original's rotatedside.png, used where the original used it (BlockRelocator.func_149691_a).
TEX = {'particle': f'{T}:block/levitator_top_off', 'top': f'{T}:block/levitator_top_on', 'bottom': f'{T}:block/levitator_bottom',
       'side': f'{T}:block/levitator_side_on', 'rot': R('block/relocator_rotatedside')}


def face(tex, cull=None):
    f = {'texture': tex}
    if cull:
        f['cullface'] = cull
    return f


def model(name, elements):
    w(f'assets/{NS}/models/block/{name}.json', {'parent': 'minecraft:block/block', 'textures': TEX, 'elements': elements})


# facing up (the host's): front = up (#top), back = down (#bottom), all four sides #side
model('relocator_up', [
    {'from': [0, 2, 0], 'to': [16, 16, 16], 'faces': {'up': face('#top', 'up'), 'down': face('#bottom'), 'north': face('#side', 'north'),
                                                      'south': face('#side', 'south'), 'west': face('#side', 'west'), 'east': face('#side', 'east')}},
    {'from': [6, 1, 6], 'to': [10, 2, 10], 'faces': {'down': face('#bottom'), 'north': face('#side'), 'south': face('#side'), 'west': face('#side'),
                                                    'east': face('#side')}}])
# facing north: front = north (#top), back = south (#bottom); up and down #side, east and west the rotated side (icon 4 for sides 4 and 5 in meta 2, 3)
model('relocator_north', [
    {'from': [0, 0, 0], 'to': [16, 16, 14], 'faces': {'north': face('#top', 'north'), 'south': face('#bottom'), 'up': face('#side', 'up'),
                                                      'down': face('#side', 'down'), 'west': face('#rot', 'west'), 'east': face('#rot', 'east')}},
    {'from': [6, 6, 14], 'to': [10, 10, 15], 'faces': {'south': face('#bottom'), 'up': face('#side'), 'down': face('#side'), 'west': face('#rot'),
                                                      'east': face('#rot')}}])
# facing east: front = east (#top), back = west (#bottom); the other four sides the rotated side (meta 4 and 5 use icon 4 on all of them)
model('relocator_east', [
    {'from': [2, 0, 0], 'to': [16, 16, 16], 'faces': {'east': face('#top', 'east'), 'west': face('#bottom'), 'up': face('#rot', 'up'),
                                                      'down': face('#rot', 'down'), 'north': face('#rot', 'north'), 'south': face('#rot', 'south')}},
    {'from': [1, 6, 6], 'to': [2, 10, 10], 'faces': {'west': face('#bottom'), 'up': face('#rot'), 'down': face('#rot'), 'north': face('#rot'),
                                                    'south': face('#rot')}}])

STATES = {'up': {'model': R('block/relocator_up')}, 'down': {'model': R('block/relocator_up'), 'x': 180},
          'north': {'model': R('block/relocator_north')}, 'south': {'model': R('block/relocator_north'), 'y': 180},
          'east': {'model': R('block/relocator_east')}, 'west': {'model': R('block/relocator_east'), 'y': 180}}
# J4 (user): the pull variant keeps the push look but its glow (the host's levitator top_on, the face the beam leaves by), its side (levitator side_on) and
# the original's rotatedside are recoloured violet: every pixel with colour keeps its lightness and saturation and takes a violet hue (the host's blue-green
# glow becomes violet); grey pixels and the host's bottom texture are untouched. Altered Thaumaturge and Thaumic Bases art (CREDITS.md).
import colorsys
TT_TEX = os.environ.get('TT_TEXTURES', '../../reference/unpacked/thaumaturge/assets/thaumaturge') + '/textures'
VIOLET_HUE = 0.76   # 274 degrees


def violet(src, dst):
    if not os.path.exists(src):
        print('texture not found, pull variant not refreshed:', src)
        return
    wid, hei, px = read_png(open(src, 'rb').read())
    out = []
    for r_, g, b, a in px:
        h, l, s = colorsys.rgb_to_hls(r_ / 255, g / 255, b / 255)
        if s > 0.12:
            r2, g2, b2 = colorsys.hls_to_rgb(VIOLET_HUE, l, s)
            r_, g, b = round(r2 * 255), round(g2 * 255), round(b2 * 255)
        out.append((r_, g, b, a))
    write_png(os.path.join(A, 'textures', dst), wid, hei, out)


violet(os.path.join(TT_TEX, 'block/levitator_top_on.png'), 'block/relocator_pull_top.png')
violet(os.path.join(TT_TEX, 'block/levitator_side_on.png'), 'block/relocator_pull_side.png')
violet(os.path.join(GAD, 'textures/blocks/relocator/rotatedside.png'), 'block/relocator_pull_rotatedside.png')
PULL_TEX = dict(TEX, top=R('block/relocator_pull_top'), side=R('block/relocator_pull_side'), rot=R('block/relocator_pull_rotatedside'))
for shape in ('up', 'north', 'east'):
    m = r(f'assets/{NS}/models/block/relocator_{shape}.json')
    m['textures'] = PULL_TEX
    w(f'assets/{NS}/models/block/relocator_pull_{shape}.json', m)
for name in ('relocator_push', 'relocator_pull'):
    pre = 'relocator_pull_' if name == 'relocator_pull' else 'relocator_'
    states = {d: dict(m, model=m['model'].replace('block/relocator_', 'block/' + pre)) for d, m in STATES.items()}
    w(f'assets/{NS}/blockstates/{name}.json', {'variants': {f'facing={d}': m for d, m in states.items()}})
    w(f'assets/{NS}/models/item/{name}.json', {'parent': R(f'block/{pre}up')})
    drop_self_loot(name)


# ---------------------------------------------------------------- tags
def tag_add(path, values):
    p = os.path.join(ROOT, path)
    cur = json.load(open(p))['values'] if os.path.exists(p) else []
    for v in values:
        if v not in cur:
            cur.append(v)
    w(path, {'replace': False, 'values': cur})


tag_add('data/minecraft/tags/block/mineable/axe.json', [R('relocator_push'), R('relocator_pull')])

# ---------------------------------------------------------------- recipes (the original's two arcane recipes, :882-921)
COSTS = [('aer', 5), ('terra', 15), ('aqua', 5)]
for name, catalyst in (('relocator_push', it('nitor_yellow')), ('relocator_pull', it('alumentum'))):
    arcane_shaped(name, 'relocator', ['GAG', 'ENE', 'GWG'],
                  {'G': it('plank_greatwood'), 'A': crystal('aer'), 'E': crystal('terra'), 'W': crystal('aqua'), 'N': catalyst}, COSTS, name)

# ---------------------------------------------------------------- research (TBThaumonomicon.java:2420-2436: motion 4, air 4, void 4; (0, 8); complexity 1; concealed)
entry('relocator', 0, 8, R('relocator_push'), [f'~{T}:levitator'], [('motus', 4), ('aer', 4), ('vacuos', 4)],
      [R('arcane_workbench/relocator_push'), R('arcane_workbench/relocator_pull')], complexity=1, meta=['hidden'])


