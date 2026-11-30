"""Generates B12b part 1 data: the Alumentum Alchemical Furnace. Run from the module root via gen_all.py, after gen_b11b.py and before gen_lang.py.

Original sources (1.3.1710.4): TBThaumonomicon.java:602-617 (the arcane recipe), :2154-2165 (research TB.AdvAlc); BlockAdvAlchemicalFurnace, TileAdvAlchemicalFurnace.
Decisions: docs/design/tb-b12-decisions.md (Q2 A: own tier beside the host's smelters, twice the basic rate while fed alumentum, basic efficiency; Q3 A: the name).
Facts: docs/design/tb-b12b-facts-host.md section 1, tb-b12b-facts-original.md section 5.

  - data map thaumaturge:smelter_stats: our block = the basic smelter's (15, 0.8); the alumentum doubling is the mixin SmelterHandOverMixin.
  - art: the host smelter_basic model shape (off / on front, 90 degree steps) with the host's textures recoloured to an alumentum orange-gold (altered
    Thaumaturge assets, by its author's permission; CREDITS.md). The bottom is vanilla's furnace_top, as the host's.
  - arcane recipe `# #/#@#/$$$`: # thaumium ingot (itemResource 2), @ the host's basic smelter (TC4 blockStoneDevice 0, the alchemical furnace), $ the host's
    bellows (TC4 blockWoodenDevice 0). Costs aqua 20, ignis 20, aer 10 as the original, converted as the B10 recipes are (genlib.arcane_costs).
  - research `advanced_alchemical_furnace` at the original's cell (7, 3); original aspects MOTION 16, AIR 16, FIRE 8, CRAFT 4 -> motus, aer, ignis, fabrico (the
    module's map; genlib.note divides by 2.5); the original's parents THAUMIUM, DISTILESSENTIA, BELLOWS are the host's metallurgy, essentia_smelter, bellows.
"""
import colorsys
import json
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
TT_TEX = os.environ.get('TT_TEXTURES', '../../reference/unpacked/thaumaturge/assets/thaumaturge') + '/textures'

# Alumentum look: every pixel with colour keeps its lightness, its hue is pulled toward orange-gold and its saturation raised; greys are untouched.
HUE_CENTRE = 28 / 360      # orange-gold
HUE_SQUEEZE = 0.4          # how much of the host's hue spread (bronze to yellow) is kept
SAT_GAIN = 1.25


def alumentum(src, dst):
    path = os.path.join(TT_TEX, src)
    if not os.path.exists(path):
        print('Thaumaturge assets not found, furnace art not refreshed:', path)
        return
    wid, hei, px = read_png(open(path, 'rb').read())
    out = []
    for r_, g, b, a in px:
        h, l, s = colorsys.rgb_to_hls(r_ / 255, g / 255, b / 255)
        if a and s > 0.2:
            h = (HUE_CENTRE + (h - 40 / 360) * HUE_SQUEEZE) % 1.0
            r2, g2, b2 = colorsys.hls_to_rgb(h, l, min(1.0, s * SAT_GAIN))
            r_, g, b = round(r2 * 255), round(g2 * 255), round(b2 * 255)
        out.append((r_, g, b, a))
    write_png(os.path.join(A, 'textures', dst), wid, hei, out)


for _src, _dst in [('block/smelter_basic_front_off.png', 'block/alumentum_furnace_front_off.png'),
                   ('block/smelter_basic_front_on.png', 'block/alumentum_furnace_front_on.png'),
                   ('block/smelter_basic_side.png', 'block/alumentum_furnace_side.png')]:
    alumentum(_src, _dst)

# ---- block states and models: the host's smelter_basic shape (a cube, the front north, off / on)
w(f'assets/{NS}/models/block/alumentum_furnace_off.json', {
    'parent': 'minecraft:block/cube',
    'textures': {'down': 'minecraft:block/furnace_top', 'east': R('block/alumentum_furnace_side'), 'north': R('block/alumentum_furnace_front_off'),
                 'particle': R('block/alumentum_furnace_side'), 'south': R('block/alumentum_furnace_side'), 'up': f'{T}:block/smelter_top',   # the host's top by reference (shared by its three smelters; a recolour fails the lint's flat-edge rule the host top has)

                 'west': R('block/alumentum_furnace_side')}})
w(f'assets/{NS}/models/block/alumentum_furnace_on.json', {
    'parent': R('block/alumentum_furnace_off'), 'textures': {'north': R('block/alumentum_furnace_front_on')}})
YROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
variants = {}
for facing, y in YROT.items():
    for lit in ('false', 'true'):
        v = {'model': R('block/alumentum_furnace_' + ('on' if lit == 'true' else 'off'))}
        if y:
            v['y'] = y
        variants[f'facing={facing},lit={lit}'] = v
w(f'assets/{NS}/blockstates/alumentum_alchemical_furnace.json', {'variants': variants})
w(f'assets/{NS}/models/item/alumentum_alchemical_furnace.json', {'parent': R('block/alumentum_furnace_off')})
drop_self_loot('alumentum_alchemical_furnace')


def tag_add(path, values):
    p = os.path.join(ROOT, path)
    cur = json.load(open(p))['values'] if os.path.exists(p) else []
    for v in values:
        if v not in cur:
            cur.append(v)
    w(path, {'replace': False, 'values': cur})


tag_add('data/minecraft/tags/block/mineable/pickaxe.json', [R('alumentum_alchemical_furnace')])

# ---- the rate: the host's data map, basic stats (HD/data_maps/block/smelter_stats.json: smelt_interval 15, efficiency 0.8)
w(f'data/{T}/data_maps/block/smelter_stats.json', {
    'replace': False, 'values': {R('alumentum_alchemical_furnace'): {'smelt_interval': 15, 'efficiency': 0.8}}})

# ---- recipe (TBThaumonomicon.java:602-617)
arcane_shaped('alumentum_alchemical_furnace', 'advanced_alchemical_furnace', ['# #', '#@#', '$$$'],
              {'#': it('ingot_thaumium'), '@': it('smelter_basic'), '$': it('bellows')},
              [('aqua', 20), ('ignis', 20), ('aer', 10)], 'alumentum_alchemical_furnace')

# ---- research (TBThaumonomicon.java:2154-2165; no concealed, secondary or lost flag in the original)
entry('advanced_alchemical_furnace', 7, 3, R('alumentum_alchemical_furnace'),
      [f'~{T}:metallurgy', f'~{T}:essentia_smelter', f'~{T}:bellows'],
      [('motus', 16), ('aer', 16), ('ignis', 8), ('fabrico', 4)], [R('arcane_workbench/alumentum_alchemical_furnace')], complexity=2)

print('B12b part 1 data written')

# ======================================================================================================================================
# Part 2: the Void Block (Q5 A) and Poisoned (Q6 A; its data is in gen_b9.py's UPGRADES, its code in revolver/RevolverUpgrade and BulletTrace).
# Original: BlockVoid.java (hardness 5, Float.MAX_VALUE resistance, pickaxe 3, stabiliser, sparkle; TBBlocks registers it as "voidBlock").
#   - art: the original's voidblock.png, unaltered (CC BY-SA 4.0; CREDITS.md).
#   - tags: mineable/pickaxe + needs_diamond_tool (harvest level 3), infusion_stabilisers (the item-less host check also has the AltarStabiliser interface
#     on the block class). NOT in c:storage_blocks/void_metal: the host's 3x3 ingot recipe stays the only one.
#   - recipes (Q5 A): shapeless host metal_void <-> void_block, 1:1; both are listed on the void_tools research page (gen_b7.py).
copy_from_tb({'textures/blocks/voidblock.png': 'block/void_block.png'})
w(f'assets/{NS}/models/block/void_block.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': R('block/void_block')}})
w(f'assets/{NS}/models/item/void_block.json', {'parent': R('block/void_block')})
block_state_simple('void_block')
drop_self_loot('void_block')
tag_add('data/minecraft/tags/block/mineable/pickaxe.json', [R('void_block')])
tag_add('data/minecraft/tags/block/needs_diamond_tool.json', [R('void_block')])
tag_add(f'data/{T}/tags/block/infusion_stabilisers.json', [R('void_block')])
w(f'data/{NS}/recipe/void_block.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': [it(f'{T}:metal_void')],
                                        'result': {'id': R('void_block'), 'count': 1}})
w(f'data/{NS}/recipe/metal_void_from_void_block.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': [it(R('void_block'))],
                                                       'result': {'id': f'{T}:metal_void', 'count': 1}})
print('B12b part 2 data written')

# ======================================================================================================================================
# Part 3: Concentrated Taint (item/ConcentratedTaintItem), research taint_minor, the taint_progress attachment (code only).
# Original: ItemConcentratedTaint.java; TBThaumonomicon.java:2071-2082 (TB.TaintMinor: TAINT 32, MIND 16, ELDRITCH 16 original cell 14,3 is the void tools' here; free cell 14,4; warp 4 at :3003).
# Decisions: tb-b12-decisions.md Q4 A (crucible recipe with provisional numbers, researchable under host bottle_taint, page text ours).
#   - art: the original's concentratedTaint.png, unaltered (CC BY-SA 4.0; CREDITS.md).
copy_from_tb({'textures/items/concentratedTaint.png': 'item/concentrated_taint.png'})
gen('concentrated_taint')

# B12b Q4 A + recipe answer (user, 2026-11-30): the original has no recipe; crucible, glass bottle + 32 vitium + 16 alienis (the research's own weights).
CONCENTRATED_TAINT_CRUCIBLE = [('vitium', 32), ('alienis', 16)]
CONCENTRATED_TAINT_CATALYST = it('minecraft:glass_bottle')
crucible('concentrated_taint', 'taint_minor', CONCENTRATED_TAINT_CRUCIBLE, CONCENTRATED_TAINT_CATALYST, 'concentrated_taint')

# TAINT 32 -> vitium, MIND 16 -> cognitio, ELDRITCH 16 -> alienis; warp 4 on the first stage like the other warp-carrying entries (entry(warp=))
entry('taint_minor', 14, 4, R('concentrated_taint'), [f'~{T}:bottle_taint'],
      [('vitium', 32), ('cognitio', 16), ('alienis', 16)], [R('crucible/concentrated_taint')], warp=4, complexity=2)
print('B12b part 3 data written')
