"""Generates B10 part B data: the Overchanting Table and the Entity Deconstructor. Run from the module root via gen_all.py, after gen_b10.py and before gen_lang.py.

Original sources (1.3.1710.4): TBThaumonomicon.java:628-667 (recipes), :2179-2225 (research), :3010 (warp); BlockOverchanter, TileOverchanter,
BlockEntityDeconstructor, TileEntityDeconstructor, client/render/tile/RenderEntityDeconstructor. Design: docs/design/tb-b10-design.md sections 1 and 2.

TC4 -> Thaumaturge: MAGIC praecantatio, MECHANISM machina, MIND cognitio, DEATH mortuus, SOUL spiritus; the Enchanting Table is vanilla's;
crystalBlock 0..6 are our air, fire, water, earth, order, entropy and mixed crystal blocks (B5a); dustBlock 0 is salis_mundus_block; the cosmetic
solid 4 (thaumium block) is the host's metal_thaumium; itemResource 9 (Knowledge Fragment) is the host's curio_knowledge, 15 the primal charm;
the Thaumometer is the host's; Blocks.field_150445_bS / bT (the light and heavy weighted pressure plates: PROVISIONAL(recipes), from memory of the
1.7.10 ids) are vanilla's light and heavy weighted pressure plates.
Instability: TC4 4 -> instab(4). Research complexity: the original's (3, 1, 1).
"""
import json
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
KINDS6 = ['air', 'fire', 'water', 'earth', 'order', 'entropy']   # the original's crystal order, metadata 0 to 5
ASPECT_B = {'magic': 'praecantatio', 'mechanism': 'machina', 'mind': 'cognitio', 'death': 'mortuus', 'soul': 'spiritus'}


def alb(*pairs):
    return [(ASPECT_B.get(a, a), n) for a, n in pairs]


def tag_add(path, values):
    p = os.path.join(ROOT, path)
    cur = json.load(open(p))['values'] if os.path.exists(p) else []
    for v in values:
        if v not in cur:
            cur.append(v)
    w(path, {'replace': False, 'values': cur})


# ---- art (CC BY-SA 4.0, Modbder; CREDITS.md)
copy_from_tb({'textures/blocks/overchanter/top.png': 'block/overchanter_top.png', 'textures/blocks/overchanter/top.png.mcmeta': 'block/overchanter_top.png.mcmeta',
              'textures/blocks/overchanter/side.png': 'block/overchanter_side.png', 'textures/blocks/overchanter/side.png.mcmeta': 'block/overchanter_side.png.mcmeta',
              'textures/blocks/entityDeconstructor/glass.png': 'block/entity_deconstructor_glass.png'})

# ---- the overchanter: a 12 px high box, the original's top, side and bottom textures
w(f'assets/{NS}/models/block/overchanter.json', {
    'parent': 'minecraft:block/block',
    'textures': {'top': R('block/overchanter_top'), 'side': R('block/overchanter_side'), 'bottom': 'thaumaturge:block/metal_thaumium', 'particle': R('block/overchanter_side')},
    'elements': [{'from': [0, 0, 0], 'to': [16, 12, 16], 'faces': {
        'up': {'texture': '#top'}, 'down': {'texture': '#bottom', 'cullface': 'down'}, 'north': {'texture': '#side', 'cullface': 'north'},
        'south': {'texture': '#side', 'cullface': 'south'}, 'west': {'texture': '#side', 'cullface': 'west'}, 'east': {'texture': '#side', 'cullface': 'east'}}}]})
w(f'assets/{NS}/blockstates/overchanter.json', {'variants': {'working=false': {'model': R('block/overchanter')}, 'working=true': {'model': R('block/overchanter')}}})
w(f'assets/{NS}/models/item/overchanter.json', {'parent': R('block/overchanter')})
drop_self_loot('overchanter')

# ---- the deconstructor: the original's OBJ, altered: every vertex scaled by 0.4 (the renderer's glScalef) and moved to the block's centre, the
# materials renamed (frame, glass, one per sphere so each takes its crystal's texture), the mtl rewritten as map_Kd #name (as the ukulele and compass).
SPHERE = {'Sphere': 'air', 'Sphere.001': 'fire', 'Sphere.002': 'water', 'Sphere.003': 'earth', 'Sphere.004': 'order', 'Sphere.005': 'entropy'}
SRC_OBJ = os.path.join(GAD, 'models/entityDeconstructor/deconstructor.obj')
GROUPS = ['Cube_Cube.001', 'Plane'] + list(SPHERE)
if os.path.exists(SRC_OBJ):
    out, group = [], None
    for line in open(SRC_OBJ, encoding='utf-8'):
        line = line.rstrip('\r\n')
        if line.startswith('o '):
            group = line.split(None, 1)[1]
        elif line.startswith('v '):
            x, y, z = (float(p) for p in line.split()[1:4])
            line = f'v {x * 0.4 + 0.5:.6f} {y * 0.4:.6f} {z * 0.4 + 0.5:.6f}'
        elif line.startswith('mtllib'):
            line = 'mtllib entity_deconstructor.mtl'
        elif line.startswith('usemtl'):
            line = 'usemtl ' + ('frame' if group == 'Cube_Cube.001' else 'glass' if group == 'Plane' else 's_' + SPHERE[group])
        out.append(line)
    os.makedirs(os.path.join(A, 'models/block'), exist_ok=True)
    open(os.path.join(A, 'models/block/entity_deconstructor.obj'), 'w', newline='\n').write('\n'.join(out) + '\n')
    open(os.path.join(A, 'models/block/entity_deconstructor.mtl'), 'w', newline='\n').write(
        ''.join(f'newmtl {n}\nmap_Kd #{n}\n' for n in ['frame', 'glass'] + ['s_' + k for k in KINDS6]))
else:
    print('Thaumic Bases art not found, deconstructor OBJ not refreshed:', SRC_OBJ)


def deco_model(name, shown, render_type=None, extra=None):
    tex = {'frame': 'minecraft:block/gold_block', 'glass': R('block/entity_deconstructor_glass'), 'particle': 'minecraft:block/gold_block'}
    for k in KINDS6:
        tex['s_' + k] = R(f'block/{k}_crystal_block')
    m = {'loader': 'neoforge:obj', 'model': R('models/block/entity_deconstructor.obj'), 'flip_v': True, 'automatic_culling': False,
         'visibility': {g: (g in shown) for g in GROUPS}, 'textures': tex}
    if render_type:
        m['render_type'] = render_type
    w(f'assets/{NS}/models/{name}.json', {**m, **(extra or {})})


deco_model('block/entity_deconstructor_frame', ['Cube_Cube.001'])
deco_model('block/entity_deconstructor_glass', ['Plane'], 'minecraft:translucent')
for sphere, kind in SPHERE.items():
    deco_model(f'block/entity_deconstructor_{kind}', [sphere])
w(f'assets/{NS}/blockstates/entity_deconstructor.json', {'multipart': [
    {'apply': {'model': R('block/entity_deconstructor_frame')}}, {'apply': {'model': R('block/entity_deconstructor_glass')}}] +
    [{'when': {kind: 'true'}, 'apply': {'model': R(f'block/entity_deconstructor_{kind}')}} for kind in KINDS6]})
deco_model('item/entity_deconstructor', ['Cube_Cube.001', 'Plane'], extra={'display': {
    # vanilla's block item transforms (minecraft:block/block), which an OBJ model without a parent does not inherit
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 3, 0], 'scale': [0.6, 0.6, 0.6]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.2, 0.2, 0.2]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]}}})
drop_self_loot('entity_deconstructor')

tag_add('data/minecraft/tags/block/mineable/pickaxe.json', [R('overchanter'), R('entity_deconstructor')])
tag_add('data/minecraft/tags/block/needs_diamond_tool.json', [R('overchanter')])   # BlockOverchanter: harvest level 3

# ---- recipes (TBThaumonomicon.java:628-667)
PRIMAL_BLOCKS = [it(R(f'{k}_crystal_block')) for k in KINDS6]
infusion('overchanter', 'overchanter', [(p, 32) for p in PRIMALS] + alb(('magic', 32), ('mechanism', 32), ('mind', 16)), it('minecraft:enchanting_table'),
         PRIMAL_BLOCKS + [it(R('mixed_crystal_block'))] * 2 + [it(R('salis_mundus_block'))] * 2 + [it('metal_thaumium')] * 2, 4, 'overchanter')
infusion('entity_deconstructor', 'entity_deconstructor', alb(('death', 16), ('soul', 4), ('mind', 16)), it('thaumometer'),
         [it('minecraft:light_weighted_pressure_plate')] * 2 + [it('minecraft:heavy_weighted_pressure_plate')] * 2 + [it('curio_knowledge')] * 2 +
         [it('primal_charm')] * 2, 4, 'entity_deconstructor')

# ---- research: cells and aspects as the original; concealed -> hidden, secondary -> round; the original's parent TB.INFUSION is the host's infusion entry
entry('overchanter', 6, -20, R('overchanter'), [f'~{T}:infusion'], [(p, 8) for p in PRIMALS] + alb(('mind', 8), ('magic', 8)), [R('infusion/overchanter')],
      complexity=3, meta=['hidden'])
entry('entity_deconstructor', 7, -19, R('entity_deconstructor'), [f'~{T}:infusion'], alb(('mind', 8), ('death', 8), ('soul', 8)), [R('infusion/entity_deconstructor')],
      warp=2, complexity=1, meta=['hidden', 'round'])
entry('entity_deconstructor_adv', 9, -19, R('air_crystal_block'), [R('entity_deconstructor')], alb(('mind', 8), ('death', 8)), complexity=1, stages=1,
      meta=['hidden', 'round'])

print('B10 part B data written')
