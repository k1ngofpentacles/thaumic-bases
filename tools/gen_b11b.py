"""Generates B11 part B data: the Node Linking Device (1.3) and the Aura Linking Device (1.8.9): the shared OBJ model, the node device's original texture,
the aura device's recoloured texture (K3), blockstates, item models, loot, tags, the two arcane recipes and the two research entries. Run from the module root via
gen_all.py, after gen_b11.py and before gen_lang.py.

Original sources: 1.3.1710.4 RenderNodeLinker (translate (0.5, 0, 0.5), scale 0.5), TBThaumonomicon.java:1225-1242 (recipe), :2723 (research); 1.8.9
TBThaumonomicon.java:1053 (recipe), :2421 (research). Design: docs/design/tb-b11-design.md sections 3 and 4.

Model: nodeLinker.obj, vertices (x, y, z) to (0.5 + 0.5x, 0.5y, 0.5 + 0.5z) as the renderer drew it (the model overhangs the cell a little, as in the original).
Aura texture (K3, user): the same model; the texture's greys and its violet accent recoloured to AURA_HUE below (a pale teal: the host's auram is pink/violet,
which the node device already is, so the aura device gets the opposite side of the wheel).

TC4 -> Thaumaturge (PROVISIONAL(recipes)): metalDevice 14 vis_relay, resource 15 primal_charm, cosmeticSolid 6/7 stone_arcane / stone_arcane_brick, resource 0
alumentum; 1.8.9: arcaneWorkbenchCharger arcane_workbench_charger, auraTotem 0 and 1 both obsidian_totem (the charged totem has no item). Costs: the five primals 5 each as the
original (the host has six primals: all six at 5).
Research: 1.3 aspects MECHANISM 8, AURA 8, TRAVEL 16 (motus), MAGIC 8; 1.8.9 MECHANISM 8, AURA 8, MOTION 16, ENERGY 8; complexity 3; concealed -> hidden.
"""
import colorsys
import json
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
SRC_OBJ = os.path.join(GAD, 'models/nodeLinker/nodeLinker.obj')
SRC_TEX = os.path.join(GAD, 'textures/blocks/nodeLinker/nodeLinkerUV.png')
AURA_HUE = 0.48          # 173 degrees: pale teal
AURA_GREY_TINT = 0.22    # saturation given to the grey stone


def tag_add(path, values):
    p = os.path.join(ROOT, path)
    cur = json.load(open(p))['values'] if os.path.exists(p) else []
    for v in values:
        if v not in cur:
            cur.append(v)
    w(path, {'replace': False, 'values': cur})


# ---- art (CC BY-SA 4.0, Modbder; CREDITS.md)
if os.path.exists(SRC_TEX):
    copy_from_tb({'textures/blocks/nodeLinker/nodeLinkerUV.png': 'block/node_linker.png'})
    wid, hei, px = read_png(open(SRC_TEX, 'rb').read())
    out = []
    for r, g, b, a in px:
        if a == 0:
            out.append((r, g, b, a))
            continue
        h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        s = max(s, AURA_GREY_TINT) if s < 0.15 else min(1.0, s * 0.85)
        nr, ng, nb = colorsys.hsv_to_rgb(AURA_HUE, s, min(1.0, v * 1.05))
        out.append((round(nr * 255), round(ng * 255), round(nb * 255), a))
    write_png(os.path.join(A, 'textures/block/aura_linker.png'), wid, hei, out)
else:
    print('Thaumic Bases art not found, textures not refreshed:', SRC_TEX)


def convert(src, dst):
    if not os.path.exists(src):
        print('Thaumic Bases art not found, OBJ not refreshed:', src)
        return
    out = []
    for line in open(src, encoding='utf-8'):
        line = line.rstrip('\r\n')
        if line.startswith('v '):
            x, y, z = (float(p) for p in line.split()[1:4])
            line = f'v {0.5 + 0.5 * x:.6f} {0.5 * y:.6f} {0.5 + 0.5 * z:.6f}'
        elif line.startswith('mtllib'):
            line = 'mtllib node_linker.mtl'
        elif line.startswith('usemtl'):
            line = 'usemtl main'
        out.append(line)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    open(dst, 'w', newline='\n').write('\n'.join(out) + '\n')
    open(os.path.splitext(dst)[0] + '.mtl', 'w', newline='\n').write('newmtl main\nmap_Kd #main\n')


convert(SRC_OBJ, os.path.join(A, 'models/block/node_linker.obj'))


def display(ty):
    """vanilla's block item transforms (an OBJ model without a parent has none)."""
    return {'gui': {'rotation': [30, 225, 0], 'translation': [0, ty, 0], 'scale': [0.625] * 3},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25] * 3},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5] * 3},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375] * 3},
            'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375] * 3},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4] * 3},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4] * 3}}


for name in ('node_linker', 'aura_linker'):
    tex = R(f'block/{name}')
    for path, disp in ((f'block/{name}', None), (f'item/{name}', display(2))):
        m = {'loader': 'neoforge:obj', 'model': R('models/block/node_linker.obj'), 'flip_v': True, 'automatic_culling': False,
             'textures': {'main': tex, 'particle': tex}}
        if disp:
            m['display'] = disp
        w(f'assets/{NS}/models/{path}.json', m)
    w(f'assets/{NS}/blockstates/{name}.json', {'variants': {'': {'model': R(f'block/{name}')}}})
    drop_self_loot(name)
tag_add('data/minecraft/tags/block/mineable/pickaxe.json', [R('node_linker'), R('aura_linker')])

# ---- recipes
COSTS = [(p, 5) for p in PRIMALS]
arcane_shaped('node_linker', 'node_linker', ['TPT', 'ANA', 'BOB'],
              {'T': it('vis_relay'), 'P': it('primal_charm'), 'A': it('stone_arcane'), 'B': it('stone_arcane_brick'), 'O': it('minecraft:obsidian'),
               'N': it('alumentum')}, COSTS, 'node_linker')
arcane_shaped('aura_linker', 'aura_linker', ['TPT', 'ANA', 'BOB'],
              {'T': it('arcane_workbench_charger'), 'P': it('primal_charm'), 'A': it('obsidian_totem'), 'B': it('obsidian_totem'),
               'O': it('minecraft:obsidian'), 'N': it('alumentum')}, COSTS, 'aura_linker')

# ---- research ((4, -23) of the original; the 1.8.9 entry beside it)
entry('node_linker', 4, -23, R('node_linker'), [f'~{T}:vis_relay'], [('machina', 8), ('auram', 8), ('motus', 16), ('praecantatio', 8)],
      [R('arcane_workbench/node_linker')], complexity=3, meta=['hidden'])
entry('aura_linker', 5, -23, R('aura_linker'), [R('node_linker')], [('machina', 8), ('auram', 8), ('motus', 16), ('potentia', 8)],
      [R('arcane_workbench/aura_linker')], complexity=3, meta=['hidden'])

print('B11 part B data written')
