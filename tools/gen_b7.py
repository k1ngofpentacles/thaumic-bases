"""Generates B7 part A data: the campfire and brazier (models, blockstates, loot, recipes, research, the fire loop), the three spikes and
Bloody Enchanted Fabric (the wash), the three bloody robes (F4: the host robe's textures recoloured red), the void shears and void flint and steel
(F5: their own research entry), the Crying Obelisk (infusion, research), tags, and the art copied from Thaumic Bases 1.3.1710.4 (CC BY-SA 4.0,
Modbder; CREDITS.md). Run from the module root via gen_all.py, after gen_b6.py and before gen_lang.py. Part B (anvils, rods, staffs, the scythe)
gets its own section below this one.

Original sources (1.3.1710.4): TBThaumonomicon.java:290 (wash), :396-415 (spikes), :497-514 (robes), :618 (obelisk), :926-932 (void tools),
:1246-1262 (campfire, brazier), :2008-2070 (spike and robe research), :2166 (obelisk), :2742-2770 (fire research), :3002-3004 (warp);
BlockCampfire, TileCampfire, BlockBraizer, TileBraizer, BlockSpike, BlockCryingObelisk, ItemBloodyArmor, client/render/block/{Campfire,Brazier}Renderer.
Design: docs/design/tb-b7-design.md (user answers F1 to F7).

TC4 -> Thaumaturge: weapon aversio, hunger desiderium, metal metallum, magic praecantatio, mechanism machina, eldritch alienis, armor praemunio,
flesh (corpus) victus (as B1), travel motus, life victus, soul spiritus, fire ignis, mind cognitio, entropy perditio, motion motus, darkness
tenebrae, void vacuos; air aer, water aqua, earth terra, order ordo. Items: itemResource 2 ingot_thaumium, 7 (enchanted fabric) fabric, 16 ingot_void;
arcane stone slab slab_arcane_stone, arcane stone stone_arcane; the old lapis block is our ancient_lapis_block (B5a).

Arcane costs: amounts under 10 (every B7 recipe) take no crystals, as B5a and B4 do for the original's small costs; vis is their sum.
"""
import colorsys
import json
import os
import shutil
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
KINDS = ['iron', 'thaumic', 'void']
TT_TEX = os.environ.get('TT_TEXTURES', '../../reference/unpacked/thaumaturge/assets/thaumaturge') + '/textures'
SRC13 = os.environ.get('TB_REFERENCE', '../../reference/src/ThaumicBases-1.3.1710.4') + '/assets/thaumicbases'
INFUSION_ENTRY = f'{T}:infusion'
CRUCIBLE_ENTRY = f'{T}:base_alchemy'

ASPECT = {'weapon': 'aversio', 'hunger': 'desiderium', 'metal': 'metallum', 'magic': 'praecantatio', 'mechanism': 'machina', 'eldritch': 'alienis',
          'armor': 'praemunio', 'flesh': 'victus', 'travel': 'motus', 'life': 'victus', 'soul': 'spiritus', 'fire': 'ignis', 'mind': 'cognitio',
          'entropy': 'perditio', 'motion': 'motus', 'darkness': 'tenebrae', 'void': 'vacuos', 'air': 'aer', 'water': 'aqua', 'earth': 'terra',
          'order': 'ordo'}


def al(*pairs):
    """Aspect pairs from (tc4 name or host aspect, amount)."""
    return [(ASPECT.get(a, a), n) for a, n in pairs]


def tag_add(path, values):
    """Adds values to a tag file (creating it): the earlier generators write some of these files, this one only adds."""
    p = os.path.join(ROOT, path)
    cur = json.load(open(p))['values'] if os.path.exists(p) else []
    for v in values:
        if v not in cur:
            cur.append(v)
    w(path, {'replace': False, 'values': cur})


def small_arcane(key, research, pattern, keys, costs, result, count=1):
    """Shaped arcane recipe with vis = the sum of the costs and no crystals (every B7 cost is under 10 of each aspect)."""
    w(f'data/{NS}/recipe/arcane_workbench/{key}.json', {
        'type': f'{T}:arcane_workbench_shaped', 'pattern': pattern, 'key': keys, 'vis': sum(n for _, n in costs), 'crystals': [],
        'research': gate(research), 'result': {'count': count, 'id': result if ':' in result else R(result)}})


# ---------------------------------------------------------------- art (CC BY-SA 4.0, Modbder; see CREDITS.md)
art = {'textures/blocks/campfire.png': 'item/campfire.png', 'textures/items/shears.png': 'item/void_shears.png', 'textures/items/flint_and_steel.png': 'item/void_flint_and_steel.png',
       'textures/blocks/cryingObelisk/cryingObsidian.png': 'block/crying_obelisk.png',
       'textures/blocks/cryingObelisk/cryingObelisk_TB.png': 'block/crying_obelisk_caps.png',
       'textures/blocks/cryingObelisk/cryingObelisk_sideT.png': 'block/crying_obelisk_top.png',
       'textures/blocks/cryingObelisk/cryingObelisk_sideB.png': 'block/crying_obelisk_bottom.png'}
for k in KINDS:
    art[f'textures/blocks/spike/{k}.png'] = f'block/{k}_spikes.png'
    art[f'textures/blocks/spike/{k}_bloody.png'] = f'block/{k}_spikes_bloody.png'
copy_from_tb(art)
if os.path.isdir(SRC13):
    os.makedirs(os.path.join(A, 'sounds'), exist_ok=True)
    shutil.copyfile(os.path.join(SRC13, 'sounds/fire_loop.ogg'), os.path.join(A, 'sounds/fire_loop.ogg'))
else:
    print('Thaumic Bases art not found, fire_loop.ogg not refreshed:', SRC13)

# F4: the bloody robes are Thaumaturge's robe (Apprentice's Robes: the grey dyeable layer) in blood red. The host tints that grey layer with the dye;
# here the grey is multiplied by one colour and baked in. Thaumaturge assets by the author's permission, altered (CREDITS.md); the gold trim layer
# (robes_layer_N_over, cloth_*_over) stays the host's, by reference.
BLOODY_TINT = (0xB2, 0x1C, 0x1E)   # reported to the lane: a deep blood red; the host's grey 188 becomes 131/21/22, its 255 becomes 178/28/30


def tint_grey(src, dst):
    path = os.path.join(TT_TEX, src)
    if not os.path.exists(path):
        print('Thaumaturge assets not found, not refreshed:', path)
        return
    wid, hei, px = read_png(open(path, 'rb').read())
    out = []
    for r_, g, b, a in px:
        if a and abs(r_ - g) <= 8 and abs(g - b) <= 8:   # the grey pixels only (all of the host's dyeable layer)
            r_, g, b = (round(c * t / 255) for c, t in zip((r_, g, b), BLOODY_TINT))
        out.append((r_, g, b, a))
    write_png(os.path.join(A, 'textures', dst), wid, hei, out)


def redden(src, dst):
    """The host's fabric icon (blue) in blood red: each pixel keeps its brightness, hue and saturation become BLOODY_TINT's (F4 approach)."""
    path = os.path.join(TT_TEX, src)
    if not os.path.exists(path):
        print('Thaumaturge assets not found, not refreshed:', path)
        return
    wid, hei, px = read_png(open(path, 'rb').read())
    lum = lambda c: 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
    top = max(lum(p_) for p_ in px if p_[3])
    DARK, LIGHT = (0x9A, 0x10, 0x2C), (0xD8, 0x44, 0x1E)   # shadows lean crimson, lights lean orange (the host ramps shift hue by about 12 degrees)
    out = []
    for i, (r_, g, b, a) in enumerate(px):
        if a:
            t = lum((r_, g, b)) / top
            f = 0.55 + 0.6 * t
            edge = any(not (0 <= i % wid + dx < wid and 0 <= i // wid + dy < hei) or not px[(i // wid + dy) * wid + i % wid + dx][3]
                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if edge:
                f *= 0.85 - 0.5 * ((i % wid + i // wid) / (wid + hei - 2))   # a rim darker toward the bottom right (lit from the top left)
            r_, g, b = (min(255, round((d * (1 - t) + l * t) * f)) for d, l in zip(DARK, LIGHT))
        out.append((r_, g, b, a))
    write_png(os.path.join(A, 'textures', dst), wid, hei, out)


redden('item/fabric.png', 'item/bloody_fabric.png')
for _s, _d in [('item/cloth_chest.png', 'item/bloody_robe.png'), ('item/cloth_legs.png', 'item/bloody_leggings.png'),
               ('item/cloth_boots.png', 'item/bloody_boots.png'), ('models/armor/robes_layer_1.png', 'models/armor/bloody_layer_1.png'),
               ('models/armor/robes_layer_2.png', 'models/armor/bloody_layer_2.png')]:
    tint_grey(_s, _d)

# the fire loop's sound event (a read-modify-write of what gen_b4 wrote)
_sounds = r(f'assets/{NS}/sounds.json')
_sounds['fire.loop'] = {'subtitle': f'subtitles.{NS}.fire.loop', 'sounds': [{'name': f'{NS}:fire_loop'}]}
w(f'assets/{NS}/sounds.json', _sounds)

# ---------------------------------------------------------------- campfire and brazier models (the original's renderers, as boxes)
def px(*v):
    return [round(x * 16.0, 3) for x in v]


def tbox(f, t, tex):
    return box(px(*f), px(*t), tex)


def fire_model(tex_key, size, y0, particle):
    """Crossed squares of the vanilla fire texture (the original's renderCrossedSquares at scale `size`), lit."""
    half = size * 8.0
    lo, hi = 8.0 - half, 8.0 + half
    rot = {'origin': [8, y0, 8], 'axis': 'y', 'angle': 45, 'rescale': True}
    faces = lambda d: {x: {'uv': [0, 0, 16, 16], 'texture': tex_key, 'light_emission': 15} for x in d}
    return {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
            'textures': {'fire': 'minecraft:block/fire_0', 'particle': particle},
            'elements': [
                {'from': [lo, y0, 8], 'to': [hi, y0 + size * 16, 8], 'rotation': rot, 'shade': False, 'faces': faces(('north', 'south'))},
                {'from': [8, y0, lo], 'to': [8, y0 + size * 16, hi], 'rotation': rot, 'shade': False, 'faces': faces(('west', 'east'))}]}


# campfire: pebbles (the original scatters 6 to 10 by position; eight fixed ones here), the coal base, the greatwood logs, the gravel ring
PEBBLES = [(0.06, 0.12), (0.72, 0.05), (0.2, 0.8), (0.82, 0.74), (0.45, 0.9), (0.9, 0.4), (0.05, 0.5), (0.58, 0.02)]
base = [tbox((x, 0.0, z), (x + 0.1, 0.1, z + 0.1), '#cobble') for x, z in PEBBLES]
base.append(tbox((0.25, 0.0, 0.25), (0.75, 0.06, 0.75), '#coal'))
base.append(tbox((0.05, 0.0, 0.05), (0.95, 0.03, 0.95), '#gravel'))
logs = []
for i in range(2):
    y = 0.1 * i * 2   # yIndex (0.1 per pass) plus 0.1 * i
    logs.append(tbox((0.2, y, 0.1), (0.3, 0.11 + y, 0.9), '#log'))
    logs.append(tbox((0.7, y, 0.1), (0.8, 0.11 + y, 0.9), '#log'))
    logs.append(tbox((0.1, 0.1 + y, 0.2), (0.9, 0.21 + y, 0.3), '#log'))
    logs.append(tbox((0.1, 0.1 + y, 0.7), (0.9, 0.21 + y, 0.8), '#log'))
CAMP_TEX = {'cobble': 'minecraft:block/cobblestone', 'coal': 'minecraft:block/coal_block', 'gravel': 'minecraft:block/gravel',
            'log': f'{T}:block/log_greatwood', 'particle': 'minecraft:block/coal_block'}
w(f'assets/{NS}/models/block/campfire.json', {'parent': 'minecraft:block/block', 'textures': CAMP_TEX, 'elements': base})
w(f'assets/{NS}/models/block/campfire_logs.json', {'parent': 'minecraft:block/block', 'textures': CAMP_TEX, 'elements': logs})
w(f'assets/{NS}/models/block/campfire_fire.json', fire_model('#fire', 0.75, 0.0, 'minecraft:block/coal_block'))
w(f'assets/{NS}/blockstates/campfire.json', {'multipart': [
    {'apply': {'model': R('block/campfire')}},
    {'when': {'stage': '1|2'}, 'apply': {'model': R('block/campfire_logs')}},
    {'when': {'stage': '2'}, 'apply': {'model': R('block/campfire_fire')}}]})
w(f'assets/{NS}/models/item/campfire.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': R('item/campfire')}})

# brazier: the original's nine arcane stone boxes and the coal block; fire at y + 0.7, scale 0.5, when lit
BR = [((0.05, 0.0, 0.05), (0.95, 0.05, 0.95)), ((0.1, 0.05, 0.1), (0.9, 0.1, 0.9)), ((0.15, 0.1, 0.15), (0.85, 0.15, 0.85)),
      ((0.3, 0.15, 0.3), (0.7, 0.6, 0.7)), ((0.2, 0.55, 0.2), (0.8, 0.61, 0.8)), ((0.2, 0.61, 0.2), (0.3, 0.85, 0.8)),
      ((0.7, 0.61, 0.2), (0.8, 0.85, 0.8)), ((0.3, 0.61, 0.2), (0.7, 0.85, 0.3)), ((0.3, 0.61, 0.7), (0.7, 0.85, 0.8))]
w(f'assets/{NS}/models/block/brazier.json', {
    'parent': 'minecraft:block/block', 'textures': {'stone': f'{T}:block/arcane_stone_1', 'coal': 'minecraft:block/coal_block', 'particle': f'{T}:block/arcane_stone_1'},
    'elements': [tbox(f, t, '#stone') for f, t in BR] + [tbox((0.3, 0.61, 0.3), (0.7, 0.75, 0.7), '#coal')]})
w(f'assets/{NS}/models/block/brazier_fire.json', fire_model('#fire', 0.5, 0.7 * 16, f'{T}:block/arcane_stone_1'))
w(f'assets/{NS}/blockstates/brazier.json', {'multipart': [
    {'apply': {'model': R('block/brazier')}},
    {'when': {'lit': 'true'}, 'apply': {'model': R('block/brazier_fire')}}]})
w(f'assets/{NS}/models/item/brazier.json', {'parent': R('block/brazier')})

# ---------------------------------------------------------------- spikes, the obelisk
for k in KINDS:
    for bloody in ('', '_bloody'):
        w(f'assets/{NS}/models/block/{k}_spikes{bloody}.json', {
            'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': R(f'block/{k}_spikes{bloody}')}})
    w(f'assets/{NS}/blockstates/{k}_spikes.json', {'variants': {
        'bloody=false': {'model': R(f'block/{k}_spikes')}, 'bloody=true': {'model': R(f'block/{k}_spikes_bloody')}}})
    w(f'assets/{NS}/models/item/{k}_spikes.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': R(f'block/{k}_spikes')}})
    drop_self_loot(f'{k}_spikes')

w(f'assets/{NS}/models/block/crying_obelisk.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': R('block/crying_obelisk')}})
for part, side in (('bottom', 'crying_obelisk_bottom'), ('top', 'crying_obelisk_top')):
    w(f'assets/{NS}/models/block/crying_obelisk_{part}.json', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
        'bottom': R('block/crying_obelisk_caps'), 'top': R('block/crying_obelisk_caps'), 'side': R(f'block/{side}')}})
w(f'assets/{NS}/blockstates/crying_obelisk.json', {'variants': {
    'part=single': {'model': R('block/crying_obelisk')}, 'part=bottom': {'model': R('block/crying_obelisk_bottom')},
    'part=top': {'model': R('block/crying_obelisk_top')}}})
w(f'assets/{NS}/models/item/crying_obelisk.json', {'parent': R('block/crying_obelisk')})
for n in ('campfire', 'brazier', 'crying_obelisk'):
    drop_self_loot(n)

# ---------------------------------------------------------------- item models
gen('bloody_fabric')
gen('void_shears')
gen('void_flint_and_steel')
for n, over in (('bloody_robe', 'cloth_chest_over'), ('bloody_leggings', 'cloth_legs_over'), ('bloody_boots', 'cloth_boots_over')):
    w(f'assets/{NS}/models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': R(f'item/{n}'), 'layer1': f'{T}:item/{over}'}})

# ---------------------------------------------------------------- tags
tag_add('data/minecraft/tags/block/mineable/axe.json', [R('campfire')])
tag_add('data/minecraft/tags/block/mineable/pickaxe.json', [R('brazier'), R('crying_obelisk')] + [R(f'{k}_spikes') for k in KINDS])
tag_add('data/minecraft/tags/block/needs_diamond_tool.json', [R('crying_obelisk')])
tag_add('data/c/tags/item/tools/shear.json', [R('void_shears')])
BLOODY = [R('bloody_robe'), R('bloody_leggings'), R('bloody_boots')]
for t, item in (('chest_armor', BLOODY[0]), ('leg_armor', BLOODY[1]), ('foot_armor', BLOODY[2])):
    tag_add(f'data/minecraft/tags/item/{t}.json', [item])
    tag_add(f'data/minecraft/tags/item/enchantable/{t}.json', [item])
tag_add('data/minecraft/tags/item/enchantable/armor.json', BLOODY)
VOID_TOOLS = [R('void_shears'), R('void_flint_and_steel')]
tag_add('data/minecraft/tags/item/enchantable/durability.json', BLOODY + VOID_TOOLS)
tag_add('data/minecraft/tags/item/enchantable/vanishing.json', BLOODY + VOID_TOOLS)

# ---------------------------------------------------------------- crafting recipes (ungated, as the original)
def craft(name, rec):
    w(f'data/{NS}/recipe/{name}.json', rec)


INGOT_VOID = it('ingot_void')
craft('void_shears', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': [' #', '# '], 'key': {'#': INGOT_VOID},
                      'result': {'id': R('void_shears'), 'count': 1}})
craft('void_flint_and_steel', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['# ', ' C'],
                               'key': {'#': INGOT_VOID, 'C': it('minecraft:flint')}, 'result': {'id': R('void_flint_and_steel'), 'count': 1}})

# ---------------------------------------------------------------- arcane recipes
COAL = {'tag': 'minecraft:coals'}
# PROVISIONAL(recipes): the original's cobblestone and stick ore-dictionary entries are the common tags; coal "any meta" is the coals tag.
small_arcane('campfire', 'campfire', ['SSS', 'COC', 'GGG'], {'S': {'tag': 'c:rods/wooden'}, 'C': {'tag': 'c:cobblestones'}, 'O': COAL, 'G': it('minecraft:gravel')},
             al(('fire', 5), ('entropy', 3)), 'campfire')
# PROVISIONAL(recipes): TC4's arcane stone slab and arcane stone block are the host's slab_arcane_stone and stone_arcane.
small_arcane('brazier', 'brazier', ['SCS', ' V ', 'SSS'], {'S': it('slab_arcane_stone'), 'C': COAL, 'V': it('stone_arcane')},
             al(('fire', 5), ('entropy', 3)), 'brazier')
SPIKE_KEYS = {
    'iron': ({'*': {'tag': 'c:nuggets/iron'}, '#': {'tag': 'c:ingots/iron'}, '_': it('minecraft:heavy_weighted_pressure_plate')}, al(('fire', 1), ('entropy', 1))),
    'thaumic': ({'*': it('nugget_thaumium'), '#': it('ingot_thaumium'), '_': it(R('iron_spikes'))}, [(p, 4) for p in PRIMALS]),
    'void': ({'*': it('nugget_void'), '#': INGOT_VOID, '_': it(R('thaumic_spikes'))}, [(p, 4) for p in PRIMALS]),
}
for k, (keys, costs) in SPIKE_KEYS.items():
    small_arcane(f'{k}_spikes', f'{k}_spikes', [' * ', '*#*', '#_#'], keys, costs, f'{k}_spikes')
FAB = it(R('bloody_fabric'))
small_arcane('bloody_robe', 'bloody_robes', ['# #', '###', '###'], {'#': FAB}, al(('air', 5)), 'bloody_robe')
small_arcane('bloody_leggings', 'bloody_robes', ['###', '# #', '# #'], {'#': FAB}, al(('water', 5)), 'bloody_leggings')
small_arcane('bloody_boots', 'bloody_robes', ['# #', '# #'], {'#': FAB}, al(('earth', 3)), 'bloody_boots')

# the wash: bloody fabric back to enchanted fabric, 1 order (TBThaumonomicon.java:290), on the iron spikes' research
w(f'data/{NS}/recipe/crucible/bloody_fabric.json', {
    'type': f'{T}:crucible', 'aspects': aspects(al(('order', 1))), 'catalyst': it(R('bloody_fabric')), 'research': gate('iron_spikes', 1),
    'result': {'count': 1, 'id': f'{T}:fabric'}})

# the obelisk: obsidian in the centre; diamond, a bed (any colour) and two ancient lapis blocks (TC4's old lapis, B5a) around it (:618)
infusion('crying_obelisk', 'crying_obelisk', al(('travel', 16), ('life', 16), ('soul', 16)), it('minecraft:obsidian'),
         [it('minecraft:diamond'), {'tag': 'minecraft:beds'}, it(R('ancient_lapis_block')), it(R('ancient_lapis_block'))], 2, 'crying_obelisk')

# ---------------------------------------------------------------- research (the original's cells; concealed -> hidden; secondary has no host twin)
# Complexity: the original's (0 -> 1). Parents: TC4's ENCHFABRIC is the host entry that unlocks the fabric (unlock_infusion), THAUMIUM is metallurgy,
# VOIDMETAL is base_eldritch (the host's void ingot recipe is gated on it), INFUSION is the host infusion entry.
entry('campfire', 3, 6, R('campfire'), [CRUCIBLE_ENTRY], al(('fire', 3), ('mind', 3), ('entropy', 3)), [R('arcane_workbench/campfire')],
      complexity=1, meta=['round'])
entry('brazier', 3, 8, R('brazier'), [R('campfire')], al(('fire', 3), ('mind', 3), ('entropy', 3), ('magic', 3), ('motion', 3)),
      [R('arcane_workbench/brazier')], complexity=1)
entry('iron_spikes', 7, -6, R('iron_spikes'), [f'~{T}:unlock_infusion'], al(('weapon', 6), ('hunger', 6), ('metal', 6)),
      [R('arcane_workbench/iron_spikes'), R('crucible/bloody_fabric')], complexity=1)
entry('thaumic_spikes', 9, -6, R('thaumic_spikes'), [f'~{T}:metallurgy', R('iron_spikes')], al(('weapon', 6), ('magic', 6), ('mechanism', 6)),
      [R('arcane_workbench/thaumic_spikes')], complexity=1, meta=['hidden'])
entry('void_spikes', 11, -6, R('void_spikes'), [f'~{T}:base_eldritch', R('thaumic_spikes')], al(('weapon', 6), ('eldritch', 6), ('armor', 6)),
      [R('arcane_workbench/void_spikes')], complexity=2, meta=['hidden'])
entry('bloody_robes', 8, -8, R('bloody_robe'), [R('iron_spikes')], al(('hunger', 6), ('flesh', 6), ('armor', 6)),
      [R('arcane_workbench/bloody_robe'), R('arcane_workbench/bloody_leggings'), R('arcane_workbench/bloody_boots')], warp=2, complexity=1, meta=['hidden'])
# F5 (user): the void shears and flint and steel have their own entry (the original glued their pages onto TC4's Void Metal entry). The aspects
# are TC4 VOIDMETAL's own (ConfigResearch.java:2980), the cell is the user's (14, 3).
entry('void_tools', 14, 3, R('void_shears'), [f'~{T}:base_eldritch'], al(('metal', 3), ('eldritch', 3), ('darkness', 3), ('void', 5)),
      [R('void_shears'), R('void_flint_and_steel'), R('void_block'), R('metal_void_from_void_block')], complexity=2, meta=['hidden'])
entry('crying_obelisk', 6, -18, R('crying_obelisk'), [f'~{INFUSION_ENTRY}'], al(('travel', 8), ('life', 8), ('soul', 8)), [R('infusion/crying_obelisk')],
      warp=1, complexity=2, meta=['hidden'])

print('B7 part A data written')

# ======================================================================================================================================
# Part B: the Thaumium and Void Anvils, the thaumium and void wand rods and their staffs (F6), Herobrine's Scythe.
# Original sources (1.3.1710.4): TBThaumonomicon.java:390 (thaumium rod arcane), :465 (void rod infusion), :869 (scythe infusion), :934-941 (anvils),
# :1680-1710 (rod research), :2398-2455 (scythe, anvil research), :2995-3009 (warp); TBItems.java:198-213 (rods); BlockThaumicAnvil, BlockVoidAnvil,
# ContainerThaumicAnvil, ContainerVoidAnvil, ItemHerobrinesScythe; the held transforms: 1.8.9 HerobrinesScytheMH.
# More TC4 -> Thaumaturge: craft fabrico, tool instrumentum, man humanus, aura auram, energy potentia, death mortuus; telum (the scythe and void anvil
# text) is weapon, which B7 part A already maps to aversio (the host has no telum).
# ======================================================================================================================================
ASPECT.update({'craft': 'fabrico', 'tool': 'instrumentum', 'man': 'humanus', 'aura': 'auram', 'energy': 'potentia', 'death': 'mortuus'})
ANVIL_KINDS = {'thaumium': 'thaumiumAnvil', 'void': 'voidAnvil'}
DAMAGE_STATES = ['', 'chipped_', 'damaged_']

# ---- art (CC BY-SA 4.0, Modbder; CREDITS.md)
art_b = {'textures/items/wand_rod_thaumium_uv.png': 'models/wand_rod_thaumium.png', 'textures/items/wand_rod_void_uv.png': 'models/wand_rod_void.png',
         'textures/items/thaumium_wand_core.png': 'item/thaumium_wand_rod.png', 'textures/items/void_wand_core.png': 'item/void_wand_rod.png',
         'textures/items/herobrinesScythe.png': 'item/herobrines_scythe.png'}
for k, folder in ANVIL_KINDS.items():
    art_b[f'textures/blocks/{folder}/base.png'] = f'block/{k}_anvil_base.png'
    for d in range(3):
        art_b[f'textures/blocks/{folder}/top_damaged_{d}.png'] = f'block/{k}_anvil_top_{d}.png'
copy_from_tb(art_b)


def recolour_ramp(src_host, ramp_png, dst):
    """The host staff icon (Thaumaturge asset, altered) redrawn in the colours of one of our rod icons: each pixel's brightness picks a colour of the
    rod icon's own ramp (its distinct colours, darkest to lightest). Used for the two staff core icons, which the original does not have (F6)."""
    sp = os.path.join(TT_TEX, src_host)
    if not os.path.exists(sp) or not os.path.exists(ramp_png):
        print('staff icon source not found, not refreshed:', sp)
        return
    _, _, ramp_px = read_png(open(ramp_png, 'rb').read())
    lum = lambda c: 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
    ramp = sorted({p[:3] for p in ramp_px if p[3]}, key=lum)
    wid, hei, px = read_png(open(sp, 'rb').read())
    lums = [lum(p) for p in px if p[3]]
    lo, hi = min(lums), max(lums)
    out = []
    for p in px:
        if p[3]:
            t = (lum(p) - lo) / (hi - lo) if hi > lo else 0.5
            # a point along the rod icon's ramp (blended between its two nearest colours), so the host's tone count survives
            x = t * (len(ramp) - 1)
            i = min(len(ramp) - 2, int(x))
            f = x - i
            c = tuple(round(ramp[i][k] * (1 - f) + ramp[i + 1][k] * f) for k in range(3))
            out.append((c[0], c[1], c[2], p[3]))
        else:
            out.append(p)
    write_png(os.path.join(A, 'textures', dst), wid, hei, out)


recolour_ramp('item/staff_rod_obsidian.png', os.path.join(A, 'textures/item/thaumium_wand_rod.png'), 'item/thaumium_staff_rod.png')
recolour_ramp('item/staff_rod_obsidian.png', os.path.join(A, 'textures/item/void_wand_rod.png'), 'item/void_staff_rod.png')

# ---- anvils: vanilla's anvil model (template_anvil) with our body and top textures, three blocks per kind, four facings
FACING_Y = {'south': None, 'west': 90, 'north': 180, 'east': 270}
for k in ANVIL_KINDS:
    for d, pre in enumerate(DAMAGE_STATES):
        name = f'{pre}{k}_anvil'
        w(f'assets/{NS}/models/block/{name}.json', {'parent': 'minecraft:block/template_anvil', 'textures': {
            'particle': R(f'block/{k}_anvil_base'), 'body': R(f'block/{k}_anvil_base'), 'top': R(f'block/{k}_anvil_top_{d}')}})
        w(f'assets/{NS}/blockstates/{name}.json', {'variants': {
            f'facing={f}': ({'model': R(f'block/{name}')} if y is None else {'model': R(f'block/{name}'), 'y': y}) for f, y in FACING_Y.items()}})
        w(f'assets/{NS}/models/item/{name}.json', {'parent': R(f'block/{name}')})
        drop_self_loot(name)
ALL_ANVILS = [R(f'{pre}{k}_anvil') for k in ANVIL_KINDS for pre in DAMAGE_STATES]
tag_add('data/minecraft/tags/block/mineable/pickaxe.json', ALL_ANVILS)
tag_add('data/minecraft/tags/block/needs_diamond_tool.json', [R(f'{pre}void_anvil') for pre in DAMAGE_STATES])
tag_add(f'data/{T}/tags/block/infusion_stabilisers.json', ALL_ANVILS)   # both anvils stabilise (canStabaliseInfusion true); not in minecraft:anvil
w(f'data/{NS}/tags/item/thaumium_anvils.json', {'replace': False, 'values': [R(f'{pre}thaumium_anvil') for pre in DAMAGE_STATES]})

# ---- rods and staffs
for n in ('thaumium_wand_rod', 'void_wand_rod', 'thaumium_staff_rod', 'void_staff_rod'):
    w(f'assets/{NS}/models/item/{n}.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': R(f'item/{n}')}})

# ---- the scythe: plain handheld sprite (32x32) for now. The oversize held look (1.8.9 HerobrinesScytheMH: GUI translate (0,0,0.75), first person
# translate (0,0.8,0) rot (0,0.4,0) scale (3,3,1), third person translate (0,4.8,2.2) scale (2,2,1), in 1.8.9 GL units, not JSON units) is a look request
# to the chief: docs/consults/thaumic-bases-b7-look.md.
# Held look (B7 look pass). Vanilla handheld baseline: first person scale 0.68, third person 0.85. The original's oversize factors are applied on top:
# 1.3 renderer first person x3 / equipped x6, 1.8.9 matrix handler first person (3,3,1), third person (2,2,1). The model is 1 block wide whatever the
# sprite resolution (32x32 included), so the factors apply to the same 16-unit model. JSON translation is in 1/16 block (clamp +-80), scale clamp 4.
SCYTHE_DISPLAY = {
    'thirdperson_righthand': {'rotation': [0, 90, 67], 'translation': [0, 3.0, 1.0], 'scale': [1.7, 1.7, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, -90, -67], 'translation': [0, 3.0, 1.0], 'scale': [1.7, 1.7, 0.85]},
    'firstperson_righthand': {'rotation': [0, 90, -25], 'translation': [-1.0, 3.0, 1.13], 'scale': [1.5, 1.5, 0.68]},
    'firstperson_lefthand': {'rotation': [0, -90, 25], 'translation': [-1.0, 3.0, 1.13], 'scale': [1.5, 1.5, 0.68]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [1.0, 1.0, 1.0]},
}
# A player's scythe in third person is drawn by client/ScytheBodyLayer (the carry and the reaping stroke, item/ScytheReap), not in the hand: the property
# thaumicbases:carried (TBClient) switches to herobrines_scythe_carried, the same model with no size in the hand. The third-person entries above are what
# other holders (a zombie, an armour stand) show. firstperson_righthand is the resting view the user accepted: ScytheReap.FIRST_REST must equal it.
SCYTHE_MODEL = {'parent': 'minecraft:item/handheld', 'textures': {'layer0': R('item/herobrines_scythe')}}
w(f'assets/{NS}/models/item/herobrines_scythe_carried.json', dict(SCYTHE_MODEL, display=dict(
    SCYTHE_DISPLAY, thirdperson_righthand={'scale': [0, 0, 0]}, thirdperson_lefthand={'scale': [0, 0, 0]})))
w(f'assets/{NS}/models/item/herobrines_scythe.json', dict(SCYTHE_MODEL, display=SCYTHE_DISPLAY,
                                                         overrides=[{'predicate': {f'{NS}:carried': 1}, 'model': f'{NS}:item/herobrines_scythe_carried'}]))
SWORD_TAGS = ['swords', 'enchantable/sword', 'enchantable/weapon', 'enchantable/sharp_weapon', 'enchantable/fire_aspect', 'enchantable/durability',
              'enchantable/vanishing']
for t in SWORD_TAGS:
    tag_add(f'data/minecraft/tags/item/{t}.json', [R('herobrines_scythe')])

# ---- recipes
METAL_THAUMIUM, METAL_VOID = it('metal_thaumium'), it('metal_void')   # the host's thaumium block and void metal block
# the thaumium rod: arcane, ` @#/@#@/#@ ` (# thaumium ingot, @ salis mundus: TC4's itemResource:14 is Salis Mundus, TBThaumonomicon.java:394; was quicksilver by mistake until 0.16.10), every primal 50
arcane_shaped('thaumium_wand_rod', 'rod_thaumium', [' @#', '@#@', '#@ '], {'#': it('ingot_thaumium'), '@': it('salis_mundus')},
              [(p, 50) for p in PRIMALS], 'thaumium_wand_rod')
# the void rod: infusion on the thaumium rod, 4 void ingots, 2 salis mundus blocks, 2 tainted crystal blocks (the original's crystalBlock:7, B5's)
infusion('void_wand_rod', 'rod_void', al(('eldritch', 64), ('void', 64), ('magic', 64), ('aura', 24), ('energy', 24)), it(R('thaumium_wand_rod')),
         [INGOT_VOID] * 4 + [it(R('salis_mundus_block'))] * 2 + [it(R('tainted_crystal_block'))] * 2, 6, 'void_wand_rod')
# F6: the staffs, the host's staff core recipe ("  S/ G /G  ", S a primal charm, G our rod), vis = craft cost, gated on the host's staves entry
for staff, rod, cost in (('thaumium_staff_rod', 'thaumium_wand_rod', 15), ('void_staff_rod', 'void_wand_rod', 40)):
    w(f'data/{NS}/recipe/arcane_workbench/{staff}.json', {
        'type': f'{T}:arcane_workbench_shaped', 'pattern': ['  S', ' G ', 'G  '], 'key': {'S': it('primal_charm'), 'G': it(R(rod))},
        'vis': cost, 'crystals': [], 'research': {'entry': f'{T}:staves'}, 'result': {'count': 1, 'id': R(staff)}})
# the anvils
arcane_shaped('thaumium_anvil', 'thaumium_anvil', ['###', ' $ ', '$$$'], {'#': METAL_THAUMIUM, '$': it('ingot_thaumium')}, [(p, 25) for p in PRIMALS],
              'thaumium_anvil')
# B12b Q5 A: the original's five Void Blocks are our own void_block again; the catalyst is any thaumium anvil
infusion('void_anvil', 'void_anvil', al(('craft', 32), ('tool', 24), ('weapon', 24), ('order', 48)), {'tag': f'{NS}:thaumium_anvils'}, [it(R('void_block'))] * 5, 3,
         'void_anvil')
# the scythe: a void hoe with a nether star, two buckets of liquid death and the host's primal staff core (TC4's itemWandRod:100)
infusion('herobrines_scythe', 'herobrines_scythe', al(('weapon', 128), ('energy', 64), ('aura', 12), ('eldritch', 32), ('death', 64)), it('void_hoe'),
         [it('minecraft:nether_star'), it('liquid_death_bucket'), it('staff_rod_primal'), it('liquid_death_bucket')], 7, 'herobrines_scythe')

# ---- research (the original's cells; complexity 4 -> the host's 3)
entry('rod_thaumium', 9, 2, R('thaumium_wand_rod'), [f'~{T}:metallurgy'], al(('metal', 4), ('magic', 3), ('aura', 4), ('craft', 2), ('man', 6)),
      [R('arcane_workbench/thaumium_wand_rod'), R('arcane_workbench/thaumium_staff_rod')], complexity=2, meta=['hidden'])
entry('rod_void', 12, 2, R('void_wand_rod'), [R('rod_thaumium'), f'~{T}:base_eldritch'], al(('eldritch', 4), ('magic', 3), ('aura', 4), ('void', 2), ('mind', 6)),
      [R('infusion/void_wand_rod'), R('arcane_workbench/void_staff_rod')], complexity=3, meta=['hidden', 'spiky'])
entry('thaumium_anvil', 9, 4, R('thaumium_anvil'), [f'~{T}:metallurgy'], al(('metal', 4), ('craft', 3)), [R('arcane_workbench/thaumium_anvil')],
      complexity=2, meta=['hidden'])
entry('void_anvil', 12, 4, R('void_anvil'), [f'~{T}:base_eldritch', R('thaumium_anvil')], al(('metal', 4), ('craft', 3), ('tool', 4), ('eldritch', 4)),
      [R('infusion/void_anvil')], warp=2, complexity=2, meta=['hidden'])
entry('herobrines_scythe', 15, 1, R('herobrines_scythe'), [f'~{T}:base_eldritch'],
      al(('eldritch', 16), ('death', 16), ('weapon', 16), ('aura', 8), ('energy', 6)), [R('infusion/herobrines_scythe')], warp=4, complexity=3,
      meta=['hidden', 'spiky'])

print('B7 part B data written')
