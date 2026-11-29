"""Generates B3 data: thauminite (nugget, ingot, block, five tools, shears, four armour pieces, the wand cap), the Thauminite Compass
(model, recipe), every recipe, the three research entries, tags, models, loot table, and copies the art (Thaumic Bases 1.7.10 and
1.8.9, CC BY-SA 4.0, Modbder; CREDITS.md). Run from the module root via gen_all.py, after gen_b2.py.
Design: docs/design/tb-b3-design.md (workspace). Decisions: tb-b3-decisions.md (D1 A lodestone catalyst, D2 A mob + trial spawners;
both answered by the user, 2026-11-28).

Original sources: 1.3 TBThaumonomicon.java:200-204, 371-389 (recipes), :1658-1717 (research), TBRecipes.java:35-64 (round trips);
1.8.9 TBThaumonomicon.java:1278-1295 (compass recipe), :2671-2681 (compass research).
TC4 -> Thaumaturge: itemResource 2 -> ingot_thaumium, 14 -> salis_mundus, Aspect.CRYSTAL -> vitreus, CRAFT -> fabrico, stickWood -> c:rods/wooden,
Items.compass -> minecraft:compass, Sinister Lodestone -> minecraft:lodestone (D1 A).
"""
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
TB18 = os.environ.get('TB18_REFERENCE', '../../reference/src/ThaumicBases-2.1.189.32') + '/assets/thaumicbases'
D1_CATALYST = 'minecraft:lodestone'                              # D1 A (user, 2026-11-28): switch the compass catalyst here
D2_TARGETS = ['minecraft:spawner', 'minecraft:trial_spawner']    # D2 A (user, 2026-11-28): the compass_targets block tag

# ---------------------------------------------------------------- art (CC BY-SA 4.0, Modbder; see CREDITS.md)
copy_from_tb({
    'textures/blocks/thauminiteblock.png': 'block/thauminite_block.png',
    'textures/items/thauminite/thauminiteshears.png': 'item/thauminite_shears.png',
})

# ---- thauminite item and armour art: Thaumaturge's thaumium set recoloured blue (launch audit D1 a; Thaumaturge assets, by the author's
# permission, altered: CREDITS.md). Only the purple metal pixels move; wood, outlines and transparent pixels are untouched.
# The same three constants are used for every file. Measured on ingot_thaumium.png: metal hue 252-255 deg, mean RGB 76/64/112.
METAL_HUE = (240.0, 300.0)   # degrees: the host's purple metal band (hue histogram of the ingot, nugget, armour and cap: all in 240-300)
METAL_SAT_MIN = 0.12         # HSL saturation floor: greys and near-greys are outline, not metal
HUE_SHIFT = 233.0 - 254.03   # rotate the ingot's mean metal hue (254.03) onto 233 deg (a clear blue); same turn for every pixel
GAIN = 1.65                  # L' = min(1, L * GAIN): ingot peaks reach white, as the old thauminite ingot did
SAT = 1.4                    # S' = min(1, S * SAT): steel-blue (user, 2026-11-28: soften from 2.4; ingot mean near 111/118/172)
TT_TEX = os.environ.get('TT_TEXTURES', '../../reference/unpacked/thaumaturge/assets/thaumaturge') + '/textures'


def recolour_thaumium(src, dst):
    """Copy the host texture src (under textures/) to our textures/dst, recolouring the metal pixels from purple to blue."""
    import colorsys
    path = os.path.join(TT_TEX, src)
    if not os.path.exists(path):
        print('Thaumaturge assets not found, not refreshed:', path); return
    wid, hei, px = read_png(open(path, 'rb').read())
    out = []
    for r_, g, b, a in px:
        if a:
            hh, l, s = colorsys.rgb_to_hls(r_ / 255, g / 255, b / 255)
            if METAL_HUE[0] <= hh * 360 <= METAL_HUE[1] and s >= METAL_SAT_MIN:
                hh = (hh + HUE_SHIFT / 360) % 1.0
                r_, g, b = (round(c * 255) for c in colorsys.hls_to_rgb(hh, min(1.0, l * GAIN), min(1.0, s * SAT)))
        out.append((r_, g, b, a))
    write_png(os.path.join(A, 'textures', dst), wid, hei, out)


for _s, _d in [('item/ingot_thaumium.png', 'item/thauminite_ingot.png'), ('item/nugget_thaumium.png', 'item/thauminite_nugget.png'),
               ('item/thaumium_axe.png', 'item/thauminite_axe.png'), ('item/thaumium_hoe.png', 'item/thauminite_hoe.png'),
               ('item/thaumium_pickaxe.png', 'item/thauminite_pickaxe.png'), ('item/thaumium_shovel.png', 'item/thauminite_shovel.png'),
               ('item/thaumium_sword.png', 'item/thauminite_sword.png'), ('item/thaumium_helm.png', 'item/thauminite_helmet.png'),
               ('item/thaumium_chest.png', 'item/thauminite_chestplate.png'), ('item/thaumium_legs.png', 'item/thauminite_leggings.png'),
               ('item/thaumium_boots.png', 'item/thauminite_boots.png'),
               ('models/armor/thaumium_layer_1.png', 'models/armor/thauminite_layer_1.png'),
               ('models/armor/thaumium_layer_2.png', 'models/armor/thauminite_layer_2.png'),
               ('item/wand_cap_thaumium.png', 'item/wand_cap_thauminite.png'),
               ('models/wand_cap_thaumium.png', 'models/wand_cap_thauminite.png')]:
    recolour_thaumium(_s, _d)
# the cap icon is a 4-frame strip: ship the host's animation file beside it so ours animates the same way
if os.path.exists(os.path.join(TT_TEX, 'item/wand_cap_thaumium.png.mcmeta')):
    import shutil
    shutil.copyfile(os.path.join(TT_TEX, 'item/wand_cap_thaumium.png.mcmeta'), os.path.join(A, 'textures/item/wand_cap_thauminite.png.mcmeta'))
if os.path.isdir(TB18):
    out = os.path.join(A, 'textures/item/thauminite_compass_uv.png')
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(os.path.join(TB18, 'textures/blocks/spawnerCompassUV.png'), 'rb') as f, open(out, 'wb') as g:
        g.write(f.read())
    # The OBJ (1.8.9, CC BY-SA 4.0). Altered: one material named tex (texture key #tex, as the other modules' OBJ models), and every vertex
    # moved by +0.5 so the model's centre sits at the item model's pivot (the original's origin was its centre).
    objs = []
    for line in open(os.path.join(TB18, 'models/spawnerCompass/compass.obj'), encoding='utf-8'):
        line = line.rstrip('\r\n')
        if line.startswith('v '):
            x, y, z = (float(p) + 0.5 for p in line.split()[1:4])
            line = f'v {x:.6f} {y:.6f} {z:.6f}'
        elif line.startswith('mtllib'):
            line = 'mtllib thauminite_compass.mtl'
        elif line.startswith('usemtl'):
            line = 'usemtl tex'
        objs.append(line)
    p = os.path.join(ROOT, f'assets/{NS}/models/item/thauminite_compass.obj')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, 'w', newline='\n').write('\n'.join(objs) + '\n')
    open(os.path.join(ROOT, f'assets/{NS}/models/item/thauminite_compass.mtl'), 'w', newline='\n').write('newmtl tex\nmap_Kd #tex\n')
else:
    print('Thaumic Bases 1.8.9 art not found, not refreshed:', TB18)

# ---------------------------------------------------------------- models
for n in ('sword', 'pickaxe', 'axe', 'shovel', 'hoe'):
    w(f'assets/{NS}/models/item/thauminite_{n}.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'{NS}:item/thauminite_{n}'}})
for n in ('nugget', 'ingot', 'shears', 'helmet', 'chestplate', 'leggings', 'boots'):
    gen(f'thauminite_{n}')
gen('wand_cap_thauminite')
w(f'assets/{NS}/models/block/thauminite_block.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/thauminite_block'}})
w(f'assets/{NS}/models/item/thauminite_block.json', {'parent': f'{NS}:block/thauminite_block'})
block_state_simple('thauminite_block')
drop_self_loot('thauminite_block')

# The compass: full 3D (neoforge:obj). Transforms from 1.8.9's SpawnerCompassRenderer: rotate x 90, then z -45, scale 0.25 (the same
# order as the display rotation); the renderer's matrices halve it in third person (0.125). First person (the original drew an arm and 0.4) and
# GUI are ours, judged in the harness (0.1 and a tilted 0.17).
def tr(t, r, s): return {'translation': t, 'rotation': r, 'scale': [s] * 3}
w(f'assets/{NS}/models/item/thauminite_compass.json', {
    'loader': 'neoforge:obj', 'model': f'{NS}:models/item/thauminite_compass.obj', 'flip_v': True, 'automatic_culling': False,
    'textures': {'tex': f'{NS}:item/thauminite_compass_uv', 'particle': f'{NS}:item/thauminite_compass_uv'},
    'display': {
        'gui': tr([0, 0, 0], [55, 0, -45], 0.17),
        'ground': tr([0, 3, 0], [90, 0, -45], 0.18),
        'fixed': tr([0, 0, 0], [0, 0, 0], 0.2),
        'thirdperson_righthand': tr([0, 3, 1], [90, 0, -45], 0.125),
        'thirdperson_lefthand': tr([0, 3, 1], [90, 0, -45], 0.125),
        'firstperson_righthand': tr([-2, -1, 0], [30, 45, 0], 0.08),
        'firstperson_lefthand': tr([2, -1, 0], [30, -45, 0], 0.08),
    }})

# ---------------------------------------------------------------- tags
ALL_TOOLS = ['sword', 'pickaxe', 'axe', 'shovel', 'hoe']
TH = lambda n: R(f'thauminite_{n}')
def tag(path, values): w(path, {'replace': False, 'values': values})
tag('data/c/tags/item/ingots/thauminite.json', [TH('ingot')])
tag('data/c/tags/item/nuggets/thauminite.json', [TH('nugget')])
tag('data/c/tags/item/storage_blocks/thauminite.json', [TH('block')])
tag('data/c/tags/block/storage_blocks/thauminite.json', [TH('block')])
tag('data/c/tags/item/ingots.json', ['#c:ingots/thauminite'])
tag('data/c/tags/item/nuggets.json', ['#c:nuggets/thauminite'])
tag('data/c/tags/item/storage_blocks.json', ['#c:storage_blocks/thauminite'])
tag('data/c/tags/block/storage_blocks.json', ['#c:storage_blocks/thauminite'])
tag('data/minecraft/tags/block/mineable/pickaxe.json', [TH('block')])
tag('data/minecraft/tags/block/needs_iron_tool.json', [TH('block')])
tag('data/minecraft/tags/block/beacon_base_blocks.json', [TH('block')])
tag(f'data/{T}/tags/item/wand_caps.json', [R('wand_cap_thauminite')])
tag('data/c/tags/item/tools/shear.json', [TH('shears')])
for plural, n in (('swords', 'sword'), ('pickaxes', 'pickaxe'), ('axes', 'axe'), ('shovels', 'shovel'), ('hoes', 'hoe')):
    tag(f'data/minecraft/tags/item/{plural}.json', [TH(n)])
ARMOUR = {'head_armor': 'helmet', 'chest_armor': 'chestplate', 'leg_armor': 'leggings', 'foot_armor': 'boots'}
for t, n in ARMOUR.items():
    tag(f'data/minecraft/tags/item/{t}.json', [TH(n)])
    tag(f'data/minecraft/tags/item/enchantable/{t}.json', [TH(n)])
tag('data/minecraft/tags/item/trimmable_armor.json', [TH(n) for n in ARMOUR.values()])
tag('data/minecraft/tags/item/enchantable/armor.json', [TH(n) for n in ARMOUR.values()])
tag('data/minecraft/tags/item/enchantable/sword.json', [TH('sword')])
tag('data/minecraft/tags/item/enchantable/weapon.json', [TH('sword'), TH('axe')])
tag('data/minecraft/tags/item/enchantable/sharp_weapon.json', [TH('sword'), TH('axe')])
tag('data/minecraft/tags/item/enchantable/fire_aspect.json', [TH('sword')])
tag('data/minecraft/tags/item/enchantable/mining.json', [TH(n) for n in ('pickaxe', 'axe', 'shovel', 'hoe', 'shears')])
tag('data/minecraft/tags/item/enchantable/mining_loot.json', [TH(n) for n in ('pickaxe', 'axe', 'shovel', 'hoe')])
DURABLE = [TH(n) for n in ALL_TOOLS + ['shears']] + [TH(n) for n in ARMOUR.values()]
tag('data/minecraft/tags/item/enchantable/durability.json', DURABLE)
tag('data/minecraft/tags/item/enchantable/vanishing.json', DURABLE)
tag(f'data/{NS}/tags/block/compass_targets.json', D2_TARGETS)

# ---------------------------------------------------------------- recipes
ING, NUG = it(TH('ingot')), it(TH('nugget'))
def vanilla(name, rec): w(f'data/{NS}/recipe/{name}.json', rec)
vanilla('thauminite_nugget_from_ingot', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [ING],
        'result': {'id': TH('nugget'), 'count': 9}})
vanilla('thauminite_ingot_from_nuggets', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [NUG] * 9,
        'result': {'id': TH('ingot'), 'count': 1}})
vanilla('thauminite_block', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': [{'tag': 'c:ingots/thauminite'}] * 9,
        'result': {'id': TH('block'), 'count': 1}})
vanilla('thauminite_ingot_from_block', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [it(TH('block'))],
        'result': {'id': TH('ingot'), 'count': 9}})

# The lossy step (1.3 TBThaumonomicon.java:200-204): a thaumium ingot makes 8 nuggets; 1 of each primal, vitreus 8, fabrico 2.
w(f'data/{NS}/recipe/crucible/thauminite.json', {
    'type': f'{T}:crucible', 'aspects': aspects([(p, 1) for p in PRIMALS] + [('vitreus', 8), ('fabrico', 2)]), 'catalyst': it('ingot_thaumium'),
    'research': gate('thauminite'), 'result': {'count': 8, 'id': TH('nugget')}})
STICK = {'tag': 'c:rods/wooden'}
def tool(n, pattern, keys, amount=15): arcane_shaped(f'thauminite_{n}', 'thauminite', pattern, keys, [(p, amount) for p in PRIMALS], f'thauminite_{n}')
I = {'#': ING, '|': STICK}
tool('axe', ['##', '#|', ' |'], I)
tool('hoe', ['##', ' |', ' |'], I)
tool('shovel', ['#', '|', '|'], I)
tool('sword', ['#', '#', '|'], I)
tool('shears', [' #', '# '], {'#': ING})
tool('pickaxe', ['###', ' | ', ' | '], I)
tool('helmet', ['###', '# #'], {'#': ING}, 25)
tool('chestplate', ['# #', '###', '###'], {'#': ING}, 25)
tool('leggings', ['###', '# #', '# #'], {'#': ING}, 25)
tool('boots', ['# #', '# #'], {'#': ING}, 25)
arcane_shaped('wand_cap_thauminite', 'cap_thauminite', ['###', '#@#', '@@@'], {'#': NUG, '@': it('salis_mundus')},
              [(p, 25) for p in PRIMALS], 'wand_cap_thauminite')
infusion('thauminite_compass', 'thauminite_compass', [('exanimis', 18), ('mortuus', 18), ('motus', 18), ('sensus', 36)], it(D1_CATALYST),
         [ING, it('minecraft:compass'), ING, it('salis_mundus'), ING, it('minecraft:compass'), ING, it('salis_mundus')], 3, 'thauminite_compass')

# The thaumium bracelet's recipe (gen_b2.py) uses wand_cap_thauminite; nothing else here.

# ---------------------------------------------------------------- research (1.3 :1658-1717, 1.8.9 :2671-2681)
# Complexity 2; concealed -> hidden; the host's metallurgy entry replaces TB.THAUMIUM (hidden parent). The compass has no cell in 1.8.9's
# tab (it sat in Thaumcraft 5's), so it takes (11, 0) beside thauminite; its parents are D1 A's: thauminite and the host infusion entry.
RECIPES_TH = ['crucible/thauminite', 'thauminite_ingot_from_nuggets', 'thauminite_nugget_from_ingot', 'thauminite_block',
              'thauminite_ingot_from_block'] + [f'arcane_workbench/thauminite_{n}' for n in
              ('axe', 'hoe', 'shovel', 'sword', 'pickaxe', 'shears', 'helmet', 'chestplate', 'leggings', 'boots')]
entry('thauminite', 9, 0, TH('ingot'), [f'~{T}:metallurgy'],
      [('metallum', 4), ('praecantatio', 3), ('vitreus', 8), ('fabrico', 2)], [R(x) for x in RECIPES_TH], meta=['hidden'], complexity=2)
entry('cap_thauminite', 10, -2, R('wand_cap_thauminite'), [R('thauminite')],
      [('metallum', 4), ('praecantatio', 3), ('auram', 4)], [R('arcane_workbench/wand_cap_thauminite')], meta=['hidden'], complexity=2)
entry('thauminite_compass', 11, 0, R('thauminite_compass'), [R('thauminite'), f'~{T}:infusion'],
      [('exanimis', 3), ('mortuus', 3), ('motus', 3), ('sensus', 3)], [R('infusion/thauminite_compass')], complexity=2)
print('B3 data written')
