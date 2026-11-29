"""Generates B1 data: the tobacco crop (blockstate, models, loot table), item models, tags, the ten research entries, every recipe,
item aspects and item warp, and copies the original's art (Thaumic Bases 1.7.10, CC BY-SA 4.0, Modbder).
Run from the module root via gen_all.py; gen_lang.py after it. Design: docs/design/tb-b1-design.md (workspace).

TC4 -> Thaumaturge aspects (the workspace table): messis, meto, arbor -> herba; perfodio -> instrumentum; telum -> aversio;
fames -> desiderium; sano -> victus; corpus (flesh) -> victus (Forbidden Magic's own corpus is not a dependency here).
Original sources: TBThaumonomicon.java:3065-3290 (recipes, research), TBBlocks/BlockTBPlant (crop), TBTobacco (powders).
"""
import os
import sys
from fractions import Fraction
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

FLAVOURS = ['pile', 'eldritch', 'fighting', 'hunger', 'knowledge', 'mining', 'sanity', 'tainted', 'wispy']
POWDERS = [f'tobacco_{f}' for f in FLAVOURS]
CRUCIBLE_ENTRY = f'{T}:base_alchemy'     # the host's crucible guide: the root of the original's TB.CRUCIBLE chain
INFUSION_ENTRY = f'{T}:infusion'         # the original's TB.INFUSION copy

# ---------------------------------------------------------------- art (CC BY-SA 4.0, Modbder; see CREDITS.md)
art = {'textures/items/smokingPipe.png': 'item/greatwood_pipe.png',
       'textures/items/smokingPipe_silverwood.png': 'item/silverwood_pipe.png',
       'textures/items/mortar.png': 'item/mortar.png',
       'textures/items/tobacco_leaves.png': 'item/tobacco_leaves.png',
       'textures/items/tobacco_seeds.png': 'item/tobacco_seeds.png',
       'textures/thaumonomicon/bases.png': 'category.png'}
for p in POWDERS:
    art[f'textures/items/{p}.png'] = f'item/{p}.png'
for i in range(8):
    art[f'textures/blocks/tobacco/stage_{i}.png'] = f'block/tobacco_stage_{i}.png'
copy_from_tb(art)

# the tab background: the original's 512 px scaled 2x (nearest) to the host's 1024 px (altered; CREDITS.md)
src_bg = os.path.join(GAD, 'textures/thaumonomicon/background.png')
if os.path.isfile(src_bg):
    bw, bh, bpx = read_png(open(src_bg, 'rb').read())
    big = []
    for y in range(bh * 2):
        row = bpx[(y // 2) * bw:(y // 2) * bw + bw]
        big.extend(px for p in row for px in (p, p))
    write_png(os.path.join(A, 'textures/researchback.png'), bw * 2, bh * 2, big)
else:
    print('background not found, not refreshed:', src_bg)

# ---------------------------------------------------------------- models and blockstate
for name in ['tobacco_seeds', 'tobacco_leaves'] + POWDERS:
    gen(name)
for name in ['mortar', 'greatwood_pipe', 'silverwood_pipe']:
    w(f'assets/{NS}/models/item/{name}.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'{NS}:item/{name}'}})
for i in range(8):
    w(f'assets/{NS}/models/block/tobacco_stage_{i}.json', {'parent': 'minecraft:block/crop', 'render_type': 'minecraft:cutout', 'textures': {'crop': f'{NS}:block/tobacco_stage_{i}'}})
w(f'assets/{NS}/blockstates/tobacco.json', {'variants': {f'age={i}': {'model': f'{NS}:block/tobacco_stage_{i}'} for i in range(8)}})

# ---------------------------------------------------------------- crop loot table (BlockTBPlant.getDrops)
# Immature: one seed. Mature (age 7): seeds 1, plus one more when rand*fortune > 0.75 (P = 1 - 0.75/f); leaves: the count loop
# `for i < 1 + rand(f+1)` re-rolls each pass, so P(count >= k+1) = prod_{j=1..k} (f+1-j)/(f+1). Both are written exactly for fortune
# 1..5 (a pool per level, matched on the tool); fortune 6 and above use the level-5 tables (an approximation, only by commands).
MATURE = {'condition': 'minecraft:block_state_property', 'block': f'{NS}:tobacco', 'properties': {'age': '7'}}
SURVIVES = {'condition': 'minecraft:survives_explosion'}
MAXLEVEL = 5

def fortune_is(level, top=False):
    if level == 0:
        return {'condition': 'minecraft:inverted', 'term': fortune_is(1, True)}
    rng = {'min': level} if top else {'min': level, 'max': level}
    return {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
        {'enchantments': 'minecraft:fortune', 'levels': rng}]}}}

def leaf_counts(f):
    """{count: probability} of the original's leaves loop at fortune f."""
    reach = [Fraction(1)]          # P(count >= k + 1)
    for k in range(1, f + 1):
        reach.append(reach[-1] * Fraction(f + 1 - k, f + 1))
    return {k + 1: reach[k] - (reach[k + 1] if k + 1 < len(reach) else 0) for k in range(len(reach))}

pools = [{'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [SURVIVES],
          'entries': [{'type': 'minecraft:item', 'name': f'{NS}:tobacco_seeds'}]}]
for lvl in range(1, MAXLEVEL + 1):
    top = lvl == MAXLEVEL
    pools.append({'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [SURVIVES, MATURE, fortune_is(lvl, top),
                  {'condition': 'minecraft:random_chance', 'chance': float(1 - Fraction(3, 4) / lvl)}],
                  'entries': [{'type': 'minecraft:item', 'name': f'{NS}:tobacco_seeds'}]})
for lvl in range(0, MAXLEVEL + 1):
    top = lvl == MAXLEVEL
    dist = leaf_counts(lvl)
    den = 1
    for p in dist.values():
        den = den * p.denominator // __import__('math').gcd(den, p.denominator)
    pools.append({'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [SURVIVES, MATURE, fortune_is(lvl, top)] if lvl else [SURVIVES, MATURE, fortune_is(0)],
                  'entries': [{'type': 'minecraft:item', 'name': f'{NS}:tobacco_leaves', 'weight': int(p * den),
                               'functions': [{'function': 'minecraft:set_count', 'count': float(n)}]} for n, p in dist.items() if p > 0]})
w(f'data/{NS}/loot_table/blocks/tobacco.json', {'type': 'minecraft:block', 'random_sequence': f'{NS}:blocks/tobacco', 'pools': pools})

# ---------------------------------------------------------------- tags
w(f'data/{NS}/tags/item/tobacco.json', {'values': [f'{NS}:{p}' for p in POWDERS]})
w(f'data/{NS}/tags/item/pestle_and_mortar.json', {'values': [f'{NS}:mortar']})

# ---------------------------------------------------------------- recipes (TBThaumonomicon.java:3065-3170)
PILE = it(f'{NS}:tobacco_pile')
MORTAR_TAG = {'tag': f'{NS}:pestle_and_mortar'}
LEAVES = it(f'{NS}:tobacco_leaves')

arcane_shapeless('mortar', 'tobacco', [it('minecraft:bowl'), it('minecraft:stick')] + [{'tag': 'minecraft:wooden_slabs'}] * 3,
                 [(p, 4) for p in PRIMALS], 'mortar')
arcane_shaped('greatwood_pipe', 'tobacco', ['#@ ', ' ##'], {'#': it('plank_greatwood'), '@': it('salis_mundus')},
              [(p, 4) for p in PRIMALS], 'greatwood_pipe')
arcane_shapeless('tobacco_pile', 'tobacco', [MORTAR_TAG, LEAVES], [('ordo', 1), ('perditio', 1)], 'tobacco_pile')
crucible('tobacco_seeds', 'tobacco', [('cognitio', 4), ('aqua', 4), ('humanus', 4), ('herba', 4)], it('minecraft:wheat_seeds'), 'tobacco_seeds')
crucible('tobacco_fighting', 'tobacco_angry', [('aversio', 4), ('desiderium', 4)], PILE, 'tobacco_fighting')
crucible('tobacco_mining', 'tobacco_mining', [('instrumentum', 4), ('motus', 4)], PILE, 'tobacco_mining')
crucible('tobacco_knowledge', 'tobacco_wisdom', [('cognitio', 4), ('aer', 4)], PILE, 'tobacco_knowledge')
crucible('tobacco_tainted', 'tobacco_tainted', [('vitium', 4), ('cognitio', 4)], PILE, 'tobacco_tainted')
arcane_shapeless('tobacco_sanity', 'tobacco_sanity', [PILE], [('ordo', 10), ('aer', 10), ('perditio', 10)], 'tobacco_sanity')
arcane_shapeless('tobacco_hunger_pumpkin', 'tobacco_saturating', [PILE, it('minecraft:pumpkin_seeds')],
                 [('terra', 10), ('ignis', 10), ('aqua', 10)], 'tobacco_hunger')
arcane_shapeless('tobacco_hunger_melon', 'tobacco_saturating', [PILE, it('minecraft:melon_seeds')],
                 [('terra', 10), ('ignis', 10), ('aqua', 10)], 'tobacco_hunger')
infusion('tobacco_eldritch', 'tobacco_eldritch', [('alienis', 4), ('mortuus', 1)], PILE,
         [it('minecraft:ender_eye'), it('minecraft:arrow')], 1, 'tobacco_eldritch')
infusion('tobacco_wispy', 'tobacco_wispy', [('auram', 4), ('praecantatio', 6)], PILE,
         [it('salis_mundus'), it('essentia_crystal')], 1, 'tobacco_wispy')
infusion('silverwood_pipe', 'silverwood_pipe', [('auram', 8), ('ordo', 32), ('victus', 16)], it(f'{NS}:greatwood_pipe'),
         [it('salis_mundus')] * 3 + [it('plank_silverwood')] * 4 + [it('shimmerleaf')], 4, 'silverwood_pipe')

# ---------------------------------------------------------------- research (TBThaumonomicon.java:3171-3290; grid unchanged)
# Complexity 0 -> 1 (the host's minimum); "concealed" -> hidden; "secondary" has no host equivalent. Parents: the original's Plax
# chain is replaced by the host crucible entry, TB.INFUSION by the host infusion entry (design note 3.2). Warp on the first stage.
R = lambda x: f'{NS}:{x}'
entry('tobacco', 1, -13, R('tobacco_leaves'), [CRUCIBLE_ENTRY], [('herba', 8), ('humanus', 4), ('cognitio', 4)],
      [R('crucible/tobacco_seeds'), R('arcane_workbench/greatwood_pipe'), R('arcane_workbench/mortar'), R('arcane_workbench/tobacco_pile')],
      meta=['hidden'], complexity=3)
entry('tobacco_eldritch', 1, -16, R('tobacco_eldritch'), [R('tobacco'), INFUSION_ENTRY], [('mortuus', 4), ('alienis', 4)],
      [R('infusion/tobacco_eldritch')], warp=2, meta=['hidden'], complexity=1)
entry('tobacco_wispy', 2, -16, R('tobacco_wispy'), [R('tobacco'), INFUSION_ENTRY], [('auram', 4), ('praecantatio', 4)],
      [R('infusion/tobacco_wispy')], meta=['hidden'], complexity=1)
entry('tobacco_angry', 3, -16, R('tobacco_fighting'), [R('tobacco')], [('aversio', 4), ('desiderium', 4)],
      [R('crucible/tobacco_fighting')], meta=['hidden'], complexity=1)
entry('tobacco_saturating', 2, -15, R('tobacco_hunger'), [R('tobacco')], [('victus', 4), ('desiderium', 4)],
      [R('arcane_workbench/tobacco_hunger_pumpkin'), R('arcane_workbench/tobacco_hunger_melon')], meta=['hidden'], complexity=1)
entry('tobacco_mining', 4, -15, R('tobacco_mining'), [R('tobacco')], [('instrumentum', 4), ('motus', 4)],
      [R('crucible/tobacco_mining')], meta=['hidden'], complexity=1)
entry('tobacco_sanity', 3, -14, R('tobacco_sanity'), [R('tobacco')], [('ordo', 4), ('cognitio', 4)],
      [R('arcane_workbench/tobacco_sanity')], meta=['hidden'], complexity=1)
entry('tobacco_wisdom', 4, -14, R('tobacco_knowledge'), [R('tobacco')], [('cognitio', 4), ('aer', 4)],
      [R('crucible/tobacco_knowledge')], meta=['hidden'], complexity=1)
entry('tobacco_tainted', 4, -13, R('tobacco_tainted'), [R('tobacco')], [('cognitio', 4), ('vitium', 4)],
      [R('crucible/tobacco_tainted')], warp=3, meta=['hidden'], complexity=1)
entry('silverwood_pipe', 5, -17, R('silverwood_pipe'), [R('tobacco'), INFUSION_ENTRY], [('ordo', 8), ('victus', 8), ('auram', 8)],
      [R('infusion/silverwood_pipe')], meta=['hidden'], complexity=1)

# ---------------------------------------------------------------- aspects and warp
# TBThaumonomicon.java:54-55 (pile herba 1, humanus 1; its perditio 0 dropped), :55 (mortar arbor 6 -> herba, instrumentum 1): TC4 amounts kept.
add_item_aspects('tobacco_pile', [('herba', 1), ('humanus', 1)])
add_item_aspects('mortar', [('herba', 6), ('instrumentum', 1)])
w(f'data/{T}/data_maps/item/warp.json', {'values': {f'{NS}:tobacco_eldritch': {'amount': 1}}})   # TBThaumonomicon.java:1433
print('B1 data written')
