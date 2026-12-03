"""Generates B2 data: the 13 casting bracelets' recipes, research entries, Curios tag and slot, item models, item icons, item warp and
the two copied block sprites (Thaumic Bases 1.7.10, CC BY-SA 4.0, Modbder). Run from the module root via gen_all.py, after gen_b1.py.
Design: docs/design/tb-b2-design.md (workspace). The kinds' numbers (capacity, caps, rods, bands) are in bracelet/TBBracelets.java.

Original sources: TBThaumonomicon.java:1270-1432 (recipes), :2768-2992 (research copies and entries), :3014 (void warp),
:1433-1436 (primal bracelet warp), ItemCastingBracelet.java:30-77.
TC4 -> Thaumaturge: shards -> essentia crystals of the aspect (the host's own rod recipes do the same), balanced shard / mixed cluster
-> the c:balanced_* tags (as Gadomancy), itemResource 2 -> ingot_thaumium, 14 -> salis_mundus, 15 -> primal_charm, thaumium cap -> wand_cap_thaumium
(the thaumium bracelet takes the thauminite cap, B3), TB void rod / void dust block / crystal block -> as Concilium's translation of the same void bracelet recipe.
"""
import os
import sys
import math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

KINDS = ['iron', 'gold', 'greatwood', 'brass', 'thaumium', 'silverwood', 'reed', 'bone', 'obsidian', 'blaze', 'ice', 'quartz', 'void', 'primal']
R = lambda x: f'{NS}:{x}'
def B(k): return f'{NS}:{k}_bracelet'
def primals(n): return [(p, n) for p in PRIMALS]

# ---------------------------------------------------------------- art (CC BY-SA 4.0, Modbder; see CREDITS.md)
copy_from_tb({'textures/blocks/sugarcaneblock.png': 'block/sugarcaneblock.png',
              'textures/blocks/blazeblock.png': 'block/blazeblock.png'})

# ---------------------------------------------------------------- recipes (TBThaumonomicon.java:1270-1432)
def shard(a): return crystal(a)     # TC4 itemShard of a primal -> essentia crystal of that aspect
BAL_SHARD = {'tag': 'c:balanced_shards'}
BAL_CLUSTER = {'tag': 'c:balanced_crystal_clusters'}
CAP_TH = it('wand_cap_thaumium')

arcane_shaped('iron_bracelet', 'iron_bracelet', ['CIC', 'N N'],
              {'C': it('wand_cap_iron'), 'I': it('minecraft:iron_ingot'), 'N': it('minecraft:iron_nugget')}, primals(1), 'iron_bracelet')
arcane_shaped('gold_bracelet', 'gold_bracelet', ['CIC', 'N N'],
              {'C': it('wand_cap_gold'), 'I': it('minecraft:gold_ingot'), 'N': it('minecraft:gold_nugget')}, primals(5), 'gold_bracelet')
arcane_shaped('greatwood_bracelet', 'greatwood_bracelet', ['CIC', 'I I'],
              {'C': it('wand_cap_gold'), 'I': it('log_greatwood')}, primals(25), 'greatwood_bracelet')
# the thauminite cap (B3, spec lane call 3); itemResource 2 thaumium ingot, 14 salis mundus
arcane_shaped('thaumium_bracelet', 'thaumium_bracelet', ['CIC', 'INI', 'N N'],
              {'C': it(f'{NS}:wand_cap_thauminite'), 'I': it('ingot_thaumium'), 'N': it('salis_mundus')}, primals(25), 'thaumium_bracelet')
infusion('silverwood_bracelet', 'silverwood_bracelet', primals(17) + [('praecantatio', 17)], it('wand_rod_silverwood'),
         [CAP_TH, BAL_SHARD, it('log_silverwood'), BAL_CLUSTER] * 2, 5, 'silverwood_bracelet')
# Concilium's translation of the same recipe (TB void rod -> void ingot, void dust block -> salis mundus, itemResource 16 -> void nugget,
# TB mixed crystal block -> vacuos crystal); the caps are the original's thaumium caps.
infusion('void_bracelet', 'void_bracelet', [('alienis', 64), ('vacuos', 64), ('praecantatio', 64), ('auram', 24), ('potentia', 24)],
         it('ingot_void'), [CAP_TH, it('salis_mundus'), it('nugget_void'), crystal('vacuos')] * 2, 8, 'void_bracelet')
# The five elemental ones: TC4 rod -> host wand rod item, shard of the element -> its essentia crystal.
ELEMENTAL = [('reed', 'aer', 'motus'), ('bone', 'perditio', 'mortuus'), ('obsidian', 'terra', 'tenebrae'),
             ('blaze', 'ignis', 'bestia'), ('ice', 'aqua', 'gelum'), ('quartz', 'ordo', 'potentia')]
for k, prim, second in ELEMENTAL:
    infusion(f'{k}_bracelet', f'{k}_bracelet', [(prim, 24), (second, 12), ('praecantatio', 8)], it(f'wand_rod_{k}'),
             [CAP_TH, shard(prim)] * 2, 2, f'{k}_bracelet')
# Primal: the primal charm, two void caps and the six other bracelets (cap meta 7 = void cap)
infusion('primal_bracelet', 'primal_bracelet', primals(48) + [('praecantatio', 96)], it('primal_charm'),
         [it('wand_cap_void'), it(B('reed')), it(B('bone')), it(B('obsidian')), it('wand_cap_void'), it(B('blaze')), it(B('ice')),
          it(B('quartz'))], 7, 'primal_bracelet')

# ---------------------------------------------------------------- research (TBThaumonomicon.java:2768-2992, grid unchanged)
# col = the original's x, row = its y. Complexity 0 -> 1 (the host's minimum); concealed -> hidden; setRound -> round; setSpecial -> spiky.
# The original's own copies of host entries (TB.CAP_gold, TB.ROD_greatwood, ...) become hidden parents of the host entries.
def R2(name, col, row, parents, notes, recipe, complexity, warp=0, meta=('hidden',), twin=False):
    entry(f'{name}_bracelet', col, row, B(name), parents, notes, (both(R(recipe)) if twin else [R(recipe)]), warp=warp, meta=list(meta), complexity=max(1, complexity))

entry('iron_bracelet', -5, 0, B('iron'), [f'{T}:base_alchemy'], [('metallum', 3), ('praecantatio', 3)], [R('arcane_workbench/iron_bracelet')],
      meta=['round'], complexity=1)
entry('gold_bracelet', -8, -1, B('gold'), [R('iron_bracelet'), f'~{T}:cap_gold'], [('metallum', 3), ('praecantatio', 3), ('desiderium', 3)],
      [R('arcane_workbench/gold_bracelet')], complexity=1)
R2('greatwood', -11, -1, [R('gold_bracelet'), f'~{T}:rod_greatwood'], [('herba', 3), ('praecantatio', 3), ('potentia', 3)],
   'arcane_workbench/greatwood_bracelet', 0)
R2('thaumium', -11, 2, [R('greatwood_bracelet')], [('metallum', 3), ('praecantatio', 3), ('potentia', 3), ('auram', 3)],
   'arcane_workbench/thaumium_bracelet', 0)
R2('silverwood', -13, -3, [R('greatwood_bracelet'), f'~{T}:rod_silverwood'],
   [('ordo', 3), ('praecantatio', 3), ('herba', 3), ('auram', 3), ('permutatio', 3)], 'infusion/silverwood_bracelet', 1, twin=True)
R2('void', -13, 0, [R('silverwood_bracelet')], [('vacuos', 3), ('praecantatio', 3), ('alienis', 3), ('auram', 3), ('permutatio', 3)],
   'infusion/void_bracelet', 3, warp=2)
CELLS = {'reed': (-17, -6), 'blaze': (-15, -5), 'obsidian': (-17, -4), 'ice': (-16, -2), 'quartz': (-18, -1), 'bone': (-16, 0)}
for k, prim, second in ELEMENTAL:
    c, r_ = CELLS[k]
    R2(k, c, r_, [f'~{T}:rod_{k}'], [(prim, 3), ('praecantatio', 3), ('fabrico', 3), ('auram', 3), ('permutatio', 3)],
       f'infusion/{k}_bracelet', 2)
entry('primal_bracelet', -19, -4, B('primal'),
      [f'~{T}:staff_primal'] + [R(f'{k}_bracelet') for k in ('bone', 'quartz', 'ice', 'obsidian', 'blaze', 'reed', 'silverwood')],
      [(p, 6) for p in PRIMALS] + [('praecantatio', 12), ('alienis', 12)], [R('infusion/primal_bracelet')],
      meta=['hidden', 'spiky'], complexity=3)   # the original's 4, clamped to the host's maximum 3

# ---------------------------------------------------------------- item warp (TBThaumonomicon.java:1436, primal bracelet 3)
m = r(f'data/{T}/data_maps/item/warp.json')
m['values'][B('primal')] = {'amount': 3}
w(f'data/{T}/data_maps/item/warp.json', m)

# ---------------------------------------------------------------- curios, item models
w('data/curios/tags/item/bracelet.json', {'replace': False, 'values': [B(k) for k in KINDS]})
# Gadomancy's aura-core attunement ignores every bracelet (the old AuraCores excluded CastingBracelet by class).
w('data/gadomancy/tags/item/no_core_attunement.json', {'replace': False, 'values': [{'id': B(k), 'required': False} for k in KINDS]})
w(f'data/{NS}/curios/entities/bracelet.json', {'entities': ['player'], 'slots': ['bracelet']})
# In the hands a bracelet is drawn on the wrist (BraceletArmLayer, BraceletFirstPerson), so the item model vanishes there.
GONE = {'scale': [0, 0, 0]}
HANDS = {c: GONE for c in ('thirdperson_righthand', 'thirdperson_lefthand', 'firstperson_righthand', 'firstperson_lefthand')}
for k in KINDS:
    w(f'assets/{NS}/models/item/{k}_bracelet.json',
      {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{k}_bracelet'}, 'display': HANDS})

# ---------------------------------------------------------------- icons (original art, Concilium's shape)
def hexc(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
def shade(c, f): return tuple(max(0, min(255, round(v * f))) for v in c[:3]) + (255,)
# band colour (from the band sprite), rim colour (the cap metal)
PALETTE = {
    'iron': ('b8b8b8', 'e2e2e2'),
    'gold': ('f0d040', 'f8e890'),
    'greatwood': ('8a6a3a', 'f0d040'),
    'brass': ('c9a53a', 'e6cf7a'),   # B4: the brass bracelet (Create's brass block band), icon drawn by this same generator
    'thaumium': ('5c4a8c', 'e8c860'),
    'silverwood': ('c8c4a8', '5c4a8c'),
    'reed': ('7aa850', '5c4a8c'),
    'bone': ('e4e0cc', '5c4a8c'),
    'obsidian': ('1e1430', '5c4a8c'),
    'blaze': ('e88018', '5c4a8c'),
    'ice': ('a8cdf0', '5c4a8c'),
    'quartz': ('ece8e0', '5c4a8c'),
    'void': ('2a1c3a', '5c4a8c'),
    'primal': ('7a7898', '2a1c3a'),
}
CX, CY = 7.5, 8.0
for k, (band, rim) in PALETTE.items():
    band, rim = hexc(band), hexc(rim)
    px = {}
    for y in range(16):
        for x in range(16):
            dx, dy = (x - CX) / 7.0, (y - CY) / 4.6
            rr = math.hypot(dx, dy)
            if rr > 1.0:
                continue
            inner = math.hypot((x - CX) / 4.4, (y - CY + 0.9) / 2.3)
            if inner < 1.0:
                continue
            lit = 1.15 - 0.35 * ((y - 3) / 10.0) - 0.1 * ((x - 1) / 14.0)
            lit += 0.07 * (((x * 5 + y * 3) % 4) - 1.5)   # deterministic grain: the band is a worked material, not a flat fill
            px[(x, y)] = shade(rim, lit) if (rr > 0.86 or inner < 1.12) else shade(band, lit)
    out = dict(px)
    for (x, y) in px:
        if any((nx, ny) not in px for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1))):
            out[(x, y)] = shade(px[(x, y)], 0.55)
    write_png(os.path.join(A, f'textures/item/{k}_bracelet.png'), 16, 16, [out.get((x, y), (0, 0, 0, 0)) for y in range(16) for x in range(16)])

print('B2 data written')
