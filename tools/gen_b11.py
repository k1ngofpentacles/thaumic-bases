"""Generates B11 part A data: the Node Focus Manipulator and its ten foci (models from the original's OBJs, blockstate, item models, loot, tags, the
infusion recipes, the research entries). Run from the module root via gen_all.py, after gen_b10b.py and before gen_lang.py.

Original sources (1.3.1710.4): TBThaumonomicon.java:679-860 (recipes), :2240-2330 (research), :3010 (warp); BlockNodeManipulator, TileNodeManipulator,
ItemNodeFoci, client/render/tile/RenderNodeManipulator, client/render/item/NodeFociRenderer. Design: docs/design/tb-b11-design.md section 2.

Models: the original drew the base (groups base_Cube.001, handle_0..3_Cube.002) and, when a focus is in, the group foci_Cube.003 with the focus's texture, through
`glTranslated(0.5, 1.0, 0.5) glRotated(180, 1, 0, 0) glScaled(0.5)`. The OBJ is altered the same way in this generator (vertex (x, y, z) to
(0.5 + 0.5x, 1 - 0.5y, 0.5 - 0.5z), normals (x, -y, -z)), the materials renamed (main, foci) and the mtl rewritten as map_Kd #name. The focus part is a state
model: the blockstate `focus` property (0 to 10, the original's metadata) selects it, so no block entity renderer is needed for the model.
The item model of a focus is foci.obj as NodeFociRenderer drew it (scale 0.25, centred).

TC4 -> Thaumaturge (PROVISIONAL(recipes) throughout): stoneDevice 10 node_stabilizer_advanced, 11 node_transducer, 14 flux_scrubber; mirror 0 mirror, mirror 6
mirror_essentia; dustBlock 0 salis_mundus_block; metalDevice 7 lamp_growth; customPlant 1 sapling_silverwood, 2 shimmerleaf, 3 cinderpearl, 4 ethereal_bloom;
magicalLog/Leaves 1 log_silverwood/leaves_silverwood; itemResource 6 amber, 10 mirrored_glass, 11 tainted_goo, 12 taint_tendril, 14 salis_mundus, 15 primal_charm;
shard 6 a balanced shard; crystalBlock 5 entropy, 6 mixed, 7 tainted; blockTube 7 essentia_crystalizer; Excavation and Pech foci the host's focus_1 and pech_wand
(stand-ins); Wisp Essence (any) an essentia crystal of any aspect; knoseFragment 7 tainted_fragment; Brightness takes the original's default config
(brightFociRequiresPrimordialPearl true: the host's primordial_pearl as the central item and the higher aspects).
Aspects: AURA auram, LIGHT lux, MECHANISM machina, MAGIC praecantatio, ENERGY potentia, VOID vacuos, DEATH mortuus, UNDEAD mortuus, HUNGER and GREED desiderium,
ENTROPY perditio, LIFE victus, ORDER ordo, DARKNESS tenebrae, MOTION motus, EXCHANGE permutatio, TAINT vitium.
Instability: instab(TC4). Research complexity: the original's 0 becomes 1 (B8's rule), NodeMan 3.
"""
import json
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
FOCI = ['brightness', 'destruction', 'efficiency', 'hunger', 'instability', 'purity', 'sinister', 'speed', 'stability', 'taint']   # the original's metadata order
SRC_DIR = os.path.join(GAD, 'models/nodeManipulator')
ASPECT_B11 = {'aura': 'auram', 'light': 'lux', 'mechanism': 'machina', 'magic': 'praecantatio', 'energy': 'potentia', 'void': 'vacuos', 'death': 'mortuus',
              'undead': 'mortuus', 'hunger': 'desiderium', 'greed': 'desiderium', 'entropy': 'perditio', 'life': 'victus', 'order': 'ordo', 'darkness': 'tenebrae',
              'motion': 'motus', 'exchange': 'permutatio', 'taint': 'vitium'}


def al(*pairs):
    """Aspect pairs from (tc4 name, amount); the same host aspect twice adds up."""
    out = {}
    for a, n in pairs:
        a = ASPECT_B11.get(a, a)
        out[a] = out.get(a, 0) + n
    return list(out.items())


def tag_add(path, values):
    p = os.path.join(ROOT, path)
    cur = json.load(open(p))['values'] if os.path.exists(p) else []
    for v in values:
        if v not in cur:
            cur.append(v)
    w(path, {'replace': False, 'values': cur})


# ---- art (CC BY-SA 4.0, Modbder; CREDITS.md)
art = {'textures/blocks/nodeManipulator/baseUVMap.png': 'block/node_manipulator_base.png'}
for f in FOCI:
    art[f'textures/blocks/nodeManipulator/foci_{f}.png'] = f'block/node_focus_{f}.png'
copy_from_tb(art)


def convert(src, dst, mtl_name, mapping, fn):
    """Writes the altered OBJ (vertices through fn, normals through the rotation part, usemtl renamed by mapping) and its mtl."""
    if not os.path.exists(src):
        print('Thaumic Bases art not found, OBJ not refreshed:', src)
        return
    out = []
    for line in open(src, encoding='utf-8'):
        line = line.rstrip('\r\n')
        if line.startswith('v '):
            x, y, z = (float(p) for p in line.split()[1:4])
            nx, ny, nz = fn(x, y, z)
            line = f'v {nx:.6f} {ny:.6f} {nz:.6f}'
        elif line.startswith('vn '):
            x, y, z = (float(p) for p in line.split()[1:4])
            nx, ny, nz = fn(x, y, z, normal=True)
            line = f'vn {nx:.6f} {ny:.6f} {nz:.6f}'
        elif line.startswith('mtllib'):
            line = f'mtllib {mtl_name}.mtl'
        elif line.startswith('usemtl'):
            line = 'usemtl ' + mapping[line.split()[1]]
        out.append(line)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    open(dst, 'w', newline='\n').write('\n'.join(out) + '\n')
    open(os.path.splitext(dst)[0] + '.mtl', 'w', newline='\n').write(''.join(f'newmtl {n}\nmap_Kd #{n}\n' for n in sorted(set(mapping.values()))))


def manipulator_xf(x, y, z, normal=False):
    return (x, -y, -z) if normal else (0.5 + 0.5 * x, 1.0 - 0.5 * y, 0.5 - 0.5 * z)


def focus_item_xf(x, y, z, normal=False):
    return (x, y, z) if normal else (0.5 + 0.25 * x, 0.25 * y + 0.25, 0.5 + 0.25 * z)


convert(os.path.join(SRC_DIR, 'nodeManipulator.obj'), os.path.join(A, 'models/block/node_manipulator.obj'), 'node_manipulator',
        {'MainMaterial': 'main', 'fociMaterial': 'foci'}, manipulator_xf)
convert(os.path.join(SRC_DIR, 'foci.obj'), os.path.join(A, 'models/item/node_focus.obj'), 'node_focus', {'Material.001': 'foci'}, focus_item_xf)

BASE_GROUPS = ['base_Cube.001', 'handle_0_Cube.002', 'handle_1_Cube.002', 'handle_2_Cube.002', 'handle_3_Cube.002']
FOCUS_GROUP = 'foci_Cube.003'


def obj_model(path, obj, shown, groups, textures, display=None):
    m = {'loader': 'neoforge:obj', 'model': R(obj), 'flip_v': True, 'automatic_culling': False,
         'visibility': {g: (g in shown) for g in groups}, 'textures': textures}
    if display:
        m['display'] = display
    w(f'assets/{NS}/models/{path}.json', m)


def block_display(ty):
    """vanilla's block item transforms (an OBJ model without a parent has none), lowered by ty pixels for a model that sits low or high in its cell."""
    return {'gui': {'rotation': [30, 225, 0], 'translation': [0, ty, 0], 'scale': [0.625] * 3},
            'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25] * 3},
            'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5] * 3},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375] * 3},
            'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375] * 3},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4] * 3},
            'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4] * 3}}


ALL_GROUPS = BASE_GROUPS + [FOCUS_GROUP]
BASE_TEX = {'main': R('block/node_manipulator_base'), 'foci': R('block/node_focus_brightness'), 'particle': R('block/node_manipulator_base')}
obj_model('block/node_manipulator_base', 'models/block/node_manipulator.obj', BASE_GROUPS, ALL_GROUPS, BASE_TEX)
parts = [{'apply': {'model': R('block/node_manipulator_base')}}]
for i, f in enumerate(FOCI):
    obj_model(f'block/node_manipulator_focus_{f}', 'models/block/node_manipulator.obj', [FOCUS_GROUP], ALL_GROUPS, dict(BASE_TEX, foci=R(f'block/node_focus_{f}')))
    parts.append({'when': {'focus': str(i + 1)}, 'apply': {'model': R(f'block/node_manipulator_focus_{f}')}})
w(f'assets/{NS}/blockstates/node_manipulator.json', {'multipart': parts})
obj_model('item/node_manipulator', 'models/block/node_manipulator.obj', BASE_GROUPS, ALL_GROUPS, BASE_TEX, block_display(-4))
for f in FOCI:
    obj_model(f'item/node_focus_{f}', 'models/item/node_focus.obj', [], [], {'foci': R(f'block/node_focus_{f}'),
              'particle': R(f'block/node_focus_{f}')}, block_display(0))
drop_self_loot('node_manipulator')
tag_add('data/minecraft/tags/block/mineable/pickaxe.json', [R('node_manipulator')])

# ---- recipes (TBThaumonomicon.java:679-860)
DUST, SALIS, CHARM = it(R('salis_mundus_block')), it('salis_mundus'), it('primal_charm')
GLASS_SHARD = {'tag': 'c:balanced_shards'}
TAINTED_BLOCK, MIXED_BLOCK, ENTROPY_BLOCK = it(R('tainted_crystal_block')), it(R('mixed_crystal_block')), it(R('entropy_crystal_block'))
WISP = it('essentia_crystal')
infusion('node_manipulator', 'node_manipulator', al(('mechanism', 32), ('aura', 32), ('magic', 16), ('energy', 64), ('void', 16)), it('node_transducer'),
         [it('node_stabilizer_advanced'), it('mirror'), it('mirror_essentia'), it('flux_scrubber'), DUST] * 2, 6, 'node_manipulator')
# focus: (research cell, research notes, TC4 instability, aspects, central, components, entry meta)
FOCUS_DATA = {
    'brightness': ((2, -28), al(('aura', 8), ('light', 8)), 3, al(('aura', 256), ('light', 64), ('energy', 256)), it('primordial_pearl'),
                   [it('lamp_growth'), SALIS, it('cinderpearl'), SALIS] * 2, ['hidden', 'round']),
    'destruction': ((1, -28), al(('aura', 8), ('death', 8), ('void', 8)), 5, al(('aura', 64), ('void', 16), ('death', 32)), CHARM,
                    [it('amber'), TAINTED_BLOCK, it('essentia_crystalizer'), it('focus_1')] * 2, ['hidden', 'round']),
    'efficiency': ((-1, -28), al(('aura', 8), ('magic', 8), ('energy', 8)), 1, al(('aura', 64), ('void', 16), ('death', 32)), CHARM,
                   [GLASS_SHARD, DUST] * 4, ['hidden', 'round']),
    'hunger': ((0, -29), al(('aura', 8), ('hunger', 16), ('energy', 16)), 7, al(('aura', 64), ('void', 64), ('hunger', 256), ('greed', 64), ('energy', 128)), CHARM,
               [SALIS, it('thaumometer'), SALIS, it('node_transducer')] * 2, ['hidden', 'spiky']),
    'instability': ((-2, -28), al(('aura', 8), ('entropy', 8), ('void', 8)), 3, al(('aura', 64), ('death', 32), ('entropy', 64)), CHARM,
                    [it('minecraft:ender_pearl'), ENTROPY_BLOCK] * 4, ['hidden', 'round']),
    'purity': ((3, -27), al(('aura', 8), ('life', 8), ('order', 8)), 0, al(('aura', 64), ('life', 64), ('order', 64)), CHARM,
               [it('sapling_silverwood'), it('ethereal_bloom'), it('log_silverwood'), it('shimmerleaf'), it('leaves_silverwood'), it('ethereal_bloom'),
                it('log_silverwood'), it('shimmerleaf')], ['hidden', 'round']),
    'sinister': ((-3, -27), al(('aura', 8), ('undead', 8), ('entropy', 8)), 4, al(('aura', 64), ('darkness', 32), ('undead', 64)), CHARM,
                 [WISP, TAINTED_BLOCK, it('pech_wand'), MIXED_BLOCK] * 2, ['hidden', 'round']),
    'speed': ((-4, -26), al(('aura', 8), ('motion', 8), ('energy', 8)), 1, al(('aura', 64), ('motion', 32), ('magic', 16)), CHARM,
              [MIXED_BLOCK, DUST] * 4, ['hidden', 'round']),
    'stability': ((4, -26), al(('aura', 8), ('order', 8), ('exchange', 8)), 1, al(('aura', 64), ('order', 32), ('exchange', 16)), CHARM,
                  [DUST, it('mirrored_glass'), DUST, MIXED_BLOCK] * 2, ['hidden', 'round']),
    'taint': ((0, -31), al(('aura', 8), ('taint', 16), ('energy', 8)), 5, al(('aura', 64), ('taint', 64), ('entropy', 16)), CHARM,
              [it('tainted_goo'), TAINTED_BLOCK, it('taint_tendril'), it(R('tainted_fragment'))] * 2, ['hidden', 'round']),
}
for f, (cell, notes, tc4, aspects, central, comps, meta) in FOCUS_DATA.items():
    infusion(f'node_focus_{f}', f'node_focus_{f}', aspects, central, comps, tc4, f'node_focus_{f}')

# ---- research (the original's cells; concealed -> hidden; secondary -> round, special -> spiky; complexity 0 -> 1; parents TB.INFUSION, TB.NODESTABILIZERADV and
# TB.VISPOWER are the host entries, hidden)
entry('node_manipulator', 0, -25, R('node_manipulator'), [f'~{T}:infusion', f'~{T}:node_stabilizer_advanced', f'~{T}:vis_relay'],
      al(('mechanism', 8), ('aura', 8), ('energy', 16), ('magic', 8)), [R('infusion/node_manipulator')], warp=1, complexity=3, meta=['hidden'])
for f, (cell, notes, tc4, aspects, central, comps, meta) in FOCUS_DATA.items():
    parents = [R('node_manipulator')] + ([f'~{T}:primordial_pearl'] if f == 'brightness' else [])
    entry(f'node_focus_{f}', cell[0], cell[1], R(f'node_focus_{f}'), parents, notes, (both(R(f'infusion/node_focus_{f}')) if SHARD_TAG in comps or CLUSTER_TAG in comps else [R(f'infusion/node_focus_{f}')]), complexity=1, meta=meta)

print('B11 part A data written')
