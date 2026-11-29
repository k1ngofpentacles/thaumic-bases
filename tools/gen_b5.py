"""Generates B5a data: the alchemy research and crucible recipes (Advanced, Master and Strong Entropy, Alchemy Restoration, Backprocessing, Simple
Duplication, Amber, Quicksilver, Salis Mundus duplication, Ore Destruction), the decor blocks (quicksilver block and brick, salis mundus block,
gold etched obsidian, iron framed greatwood, the eight ancient blocks, the eight crystal blocks, sixteen slabs) with models, blockstates, loot,
tags and recipes, the research entries Decorative Blocks and Crystal Cluster Blocks, and copies the art (Thaumic Bases 1.3.1710.4, CC BY-SA 4.0,
Modbder; CREDITS.md). Run from the module root via gen_all.py, after gen_b4.py and before gen_lang.py.

Original sources (1.3.1710.4): TBThaumonomicon.java:92-199 (crucible recipes), :348 (salis mundus block), :414-463 (shards, crystal blocks),
:571-600 (ancient blocks), :1503-1747 (the research entries); TBRecipes.java:24-118 (crafting recipes, slabs); TBBlocks.java:56-180 (numbers);
BlockCrystalBlock, BlockCrystalSlab, BlockHalfSlab, TBBlock, TBSidedBlock.

TC4 -> Thaumaturge (aspects as forbidden-magic-thaumaturge's TtAspects.CONCEPTS): entropy perditio, craft fabrico, magic praecantatio, weapon
aversio, cold gelum, mechanism machina, energy potentia, trap vinculum, tree herba, poison mortuus, exchange permutatio, senses sensus, death
mortuus, life victus, greed desiderium, taint vitium, primals aer terra ignis aqua ordo perditio. Amounts are TC4's, as in B1-B4.
Items: quicksilver, amber, salis_mundus, plank_greatwood and the crystal clusters (crystal_<primal>) are the host's; shards are essentia crystals.

Gaps (PROVISIONAL(recipes), PORT_STATUS): the mixed crystal cluster (the host has none; our B4 mixed_crystal_cluster stands in), and the ore
destruction catalyst (TC4's infused stone has no host twin; the host's crystal cluster of that primal stands in).
"""
import json
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
CRUCIBLE_ENTRY = f'{T}:base_alchemy'
CRYSTAL_KINDS = ['air', 'fire', 'water', 'earth', 'order', 'entropy', 'mixed', 'tainted']
KIND_PRIMAL = {'air': 'aer', 'fire': 'ignis', 'water': 'aqua', 'earth': 'terra', 'order': 'ordo', 'entropy': 'perditio'}
SLAB_PARENTS = ['gold_etched_obsidian', 'ancient_bricks', 'ancient_cobblestone', 'ancient_mossy_cobblestone', 'ancient_diamond_block',
                'ancient_gold_block', 'ancient_iron_block', 'ancient_lapis_block']
SIDED = ['ancient_iron_block', 'ancient_gold_block', 'ancient_diamond_block']   # TBSidedBlock: their own side texture


def slab_id(parent):
    return ('ancient_brick' if parent == 'ancient_bricks' else parent.replace('_block', '')) + '_slab'


# ---------------------------------------------------------------- art (CC BY-SA 4.0, Modbder; see CREDITS.md)
art = {
    'textures/blocks/quicksilverBlock.png': 'block/quicksilver_block.png',
    'textures/blocks/quicksilverBrick.png': 'block/quicksilver_brick.png',
    'textures/blocks/dust_block.png': 'block/salis_mundus_block.png',
    'textures/blocks/eldritchArk.png': 'block/gold_etched_obsidian.png',
    'textures/blocks/ironGreatwood.png': 'block/iron_framed_greatwood.png',
    'textures/blocks/cobblestone.png': 'block/ancient_cobblestone.png',
    'textures/blocks/cobblestone_mossy.png': 'block/ancient_mossy_cobblestone.png',
    'textures/blocks/gravel.png': 'block/ancient_gravel.png',
    'textures/blocks/brick.png': 'block/ancient_bricks.png',
    'textures/blocks/lapis_block.png': 'block/ancient_lapis_block.png',
}
for metal in ('iron', 'gold', 'diamond'):
    art[f'textures/blocks/{metal}_block.png'] = f'block/ancient_{metal}_block.png'
    art[f'textures/blocks/{metal}_block_side.png'] = f'block/ancient_{metal}_block_side.png'
for kind in CRYSTAL_KINDS:
    art[f'textures/blocks/crystal/{kind}.png'] = f'block/{kind}_crystal_block.png'
copy_from_tb(art)

# ---------------------------------------------------------------- blocks: models, blockstates, loot, item models
CUBES = ['quicksilver_block', 'quicksilver_brick', 'salis_mundus_block', 'gold_etched_obsidian', 'iron_framed_greatwood', 'ancient_cobblestone',
         'ancient_mossy_cobblestone', 'ancient_gravel', 'ancient_bricks', 'ancient_lapis_block'] + [f'{k}_crystal_block' for k in CRYSTAL_KINDS]
for name in CUBES:
    model = {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/{name}'}}
    if name == 'quicksilver_brick':   # the original's isGlass block, drawn in render pass 1 (its texture has translucent pixels)
        model['render_type'] = 'minecraft:translucent'
    w(f'assets/{NS}/models/block/{name}.json', model)
    block_state_simple(name)
    drop_self_loot(name)
for name in SIDED:
    w(f'assets/{NS}/models/block/{name}.json', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
        'bottom': f'{NS}:block/{name}', 'top': f'{NS}:block/{name}', 'side': f'{NS}:block/{name}_side'}})
    block_state_simple(name)
    drop_self_loot(name)


def slab(name, parent):
    """A slab: bottom and top halves from the vanilla slab models, the double slab is the parent block's cube."""
    if parent in SIDED:
        tex = {'bottom': f'{NS}:block/{parent}', 'top': f'{NS}:block/{parent}', 'side': f'{NS}:block/{parent}_side'}
    else:
        t = f'{NS}:block/{parent}'
        tex = {'bottom': t, 'top': t, 'side': t}
    w(f'assets/{NS}/models/block/{name}.json', {'parent': 'minecraft:block/slab', 'textures': tex})
    w(f'assets/{NS}/models/block/{name}_top.json', {'parent': 'minecraft:block/slab_top', 'textures': tex})
    w(f'assets/{NS}/blockstates/{name}.json', {'variants': {
        'type=bottom': {'model': f'{NS}:block/{name}'}, 'type=top': {'model': f'{NS}:block/{name}_top'},
        'type=double': {'model': f'{NS}:block/{parent}'}}})
    w(f'assets/{NS}/models/item/{name}.json', {'parent': f'{NS}:block/{name}'})
    w(f'data/{NS}/loot_table/blocks/{name}.json', {
        'type': 'minecraft:block', 'random_sequence': f'{NS}:blocks/{name}',
        'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{
            'type': 'minecraft:item', 'name': f'{NS}:{name}',
            'functions': [{'function': 'minecraft:set_count', 'count': 2.0, 'add': False, 'conditions': [{
                'condition': 'minecraft:block_state_property', 'block': f'{NS}:{name}', 'properties': {'type': 'double'}}]},
                {'function': 'minecraft:explosion_decay'}]}]}]})


for name in CUBES + SIDED:
    w(f'assets/{NS}/models/item/{name}.json', {'parent': f'{NS}:block/{name}'})
for k in CRYSTAL_KINDS:
    slab(f'{k}_crystal_slab', f'{k}_crystal_block')
for parent in SLAB_PARENTS:
    slab(slab_id(parent), parent)

# ---------------------------------------------------------------- tags (merged with what B3 wrote: the thauminite block)
def tag_add(path, values):
    p = os.path.join(ROOT, path)
    cur = json.load(open(p))['values'] if os.path.exists(p) else []
    for v in values:
        if v not in cur:
            cur.append(v)
    w(path, {'replace': False, 'values': cur})


ALL_SLABS = [f'{k}_crystal_slab' for k in CRYSTAL_KINDS] + [slab_id(p) for p in SLAB_PARENTS]
PICKAXE = ['quicksilver_block', 'quicksilver_brick', 'gold_etched_obsidian', 'ancient_cobblestone', 'ancient_mossy_cobblestone', 'ancient_bricks',
           'ancient_lapis_block'] + SIDED + [f'{k}_crystal_block' for k in CRYSTAL_KINDS] + ALL_SLABS
tag_add('data/minecraft/tags/block/mineable/pickaxe.json', [R(n) for n in PICKAXE])
tag_add('data/minecraft/tags/block/mineable/shovel.json', [R('ancient_gravel'), R('salis_mundus_block')])
tag_add('data/minecraft/tags/block/mineable/axe.json', [R('iron_framed_greatwood')])
tag_add('data/minecraft/tags/block/slabs.json', [R(n) for n in ALL_SLABS])
tag_add('data/minecraft/tags/item/slabs.json', [R(n) for n in ALL_SLABS])
# the blocks the original lets stabilise an infusion altar (TBBlock.stabilise(), BlockCrystalBlock and BlockCrystalSlab: true; BlockHalfSlab:
# its parent's flag, false for every parent); the thauminite block (B3) is one of them and was missing from B3's tags
STABILISERS = ['thauminite_block', 'quicksilver_block', 'quicksilver_brick', 'salis_mundus_block'] + [f'{k}_crystal_block' for k in CRYSTAL_KINDS] \
    + [f'{k}_crystal_slab' for k in CRYSTAL_KINDS]
tag_add(f'data/{T}/tags/block/infusion_stabilisers.json', [R(n) for n in STABILISERS])
tag_add('data/c/tags/block/storage_blocks/quicksilver.json', [R('quicksilver_block')])
tag_add('data/c/tags/item/storage_blocks/quicksilver.json', [R('quicksilver_block')])
tag_add('data/c/tags/block/storage_blocks.json', ['#c:storage_blocks/quicksilver'])
tag_add('data/c/tags/item/storage_blocks.json', ['#c:storage_blocks/quicksilver'])

# ---------------------------------------------------------------- crafting recipes (ungated, as the original's TBRecipes)
def craft(name, rec):
    w(f'data/{NS}/recipe/{name}.json', rec)


def out(item, count=1):
    return {'id': item, 'count': count}


QUICKSILVER, SALIS = f'{T}:quicksilver', f'{T}:salis_mundus'
craft('quicksilver_block', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': [it(QUICKSILVER)] * 9,
                            'result': out(R('quicksilver_block'))})
craft('quicksilver_from_block', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [it(R('quicksilver_block'))],
                                 'result': out(QUICKSILVER, 9)})
craft('quicksilver_brick', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': [it(R('quicksilver_block'))] * 4,
                            'result': out(R('quicksilver_brick'), 4)})
craft('salis_mundus_from_block', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [it(R('salis_mundus_block'))],
                                  'result': out(SALIS, 9)})
PATTERN5 = ['@#@', '###', '@#@']
craft('gold_etched_obsidian', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': PATTERN5,
                               'key': {'@': {'tag': 'c:nuggets/gold'}, '#': {'tag': 'c:obsidians/normal'}}, 'result': out(R('gold_etched_obsidian'), 5)})
craft('iron_framed_greatwood', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': PATTERN5,
                                'key': {'@': {'tag': 'c:nuggets/iron'}, '#': it('plank_greatwood')}, 'result': out(R('iron_framed_greatwood'), 5)})
for parent in SLAB_PARENTS:
    craft(slab_id(parent), {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['###'], 'key': {'#': it(R(parent))},
                            'result': out(R(slab_id(parent)), 6)})
for k in CRYSTAL_KINDS:
    craft(f'{k}_crystal_slab', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['###'], 'key': {'#': it(R(f'{k}_crystal_block'))},
                                'result': out(R(f'{k}_crystal_slab'), 6)})

# the eight ancient blocks, arcane shaped "# #" x3, entropy 1, six each, from the first research (TBThaumonomicon.java:571-600); the original takes the
# vanilla block (cobblestone, gravel, mossy cobblestone, iron, diamond, lapis, gold, brick)
ANCIENT = [('ancient_cobblestone', 'minecraft:cobblestone'), ('ancient_gravel', 'minecraft:gravel'),
           ('ancient_mossy_cobblestone', 'minecraft:mossy_cobblestone'), ('ancient_iron_block', 'minecraft:iron_block'),
           ('ancient_diamond_block', 'minecraft:diamond_block'), ('ancient_lapis_block', 'minecraft:lapis_block'),
           ('ancient_gold_block', 'minecraft:gold_block'), ('ancient_bricks', 'minecraft:bricks')]
for name, base in ANCIENT:
    # vis 1, no crystals: the original asked for one entropy vis only (the B4 cluster recipes do the same; arcane_costs would add a crystal)
    w(f'data/{NS}/recipe/arcane_workbench/{name}.json', {
        'type': f'{T}:arcane_workbench_shaped', 'pattern': ['# #', '# #', '# #'], 'key': {'#': it(base)}, 'vis': 1, 'crystals': [],
        'research': gate('deco_blocks', None), 'result': out(R(name), 6)})

# ---------------------------------------------------------------- crucible recipes
ASPECT = {'entropy': 'perditio', 'craft': 'fabrico', 'magic': 'praecantatio', 'weapon': 'aversio', 'cold': 'gelum', 'mechanism': 'machina',
          'energy': 'potentia', 'trap': 'vinculum', 'poison': 'mortuus', 'exchange': 'permutatio', 'senses': 'sensus', 'death': 'mortuus',
          'life': 'victus', 'earth': 'terra', 'fire': 'ignis', 'water': 'aqua', 'air': 'aer', 'order': 'ordo', 'taint': 'vitium'}


def al(*pairs):
    """An aspect list from (tc4 name or aspect id, amount) pairs; the same aspect twice adds up (the original's AspectList.add)."""
    d = {}
    for a, n in pairs:
        a = ASPECT.get(a, a)
        d[a] = d.get(a, 0) + n
    return list(d.items())


def primals(n):
    return [(p, n) for p in PRIMALS]


def cruc(name, research, aspect_pairs, catalyst, result, count=1, stage=1):
    w(f'data/{NS}/recipe/crucible/{name}.json', {
        'type': f'{T}:crucible', 'aspects': aspects(aspect_pairs), 'catalyst': catalyst, 'research': gate(research, stage),
        'result': out(result, count)})


WOOL, SANDSTONE = {'tag': 'minecraft:wool'}, [{'item': f'minecraft:{n}'} for n in ('sandstone', 'chiseled_sandstone', 'cut_sandstone', 'smooth_sandstone')]
ROD, POWDER = it('minecraft:blaze_rod'), it('minecraft:blaze_powder')
for key, n, extra in (('advanced_entropy', 3, []), ('master_entropy', 4, [('craft', 1)])):
    cruc(f'{key}_wool', key, al(('entropy', 1), *extra), WOOL, 'minecraft:string', n)
    cruc(f'{key}_sandstone', key, al(('entropy', 1), *extra), SANDSTONE, 'minecraft:sand', n)
    cruc(f'{key}_blaze_rod', key, al(('entropy', 1), *extra), ROD, 'minecraft:blaze_powder', n)
cruc('strong_entropy_glass', 'strong_entropy', al(('entropy', 1)), {'tag': 'c:glass_blocks/cheap'}, 'minecraft:sand')
cruc('strong_entropy_gravel', 'strong_entropy', al(('entropy', 1)), it('minecraft:gravel'), 'minecraft:sand')
cruc('strong_entropy_iron_bars', 'strong_entropy', al(('entropy', 1)), it('minecraft:iron_bars'), 'minecraft:iron_nugget', 3)
cruc('simple_duplication_arrow', 'simple_duplication', al(('weapon', 1)), it('minecraft:arrow'), 'minecraft:arrow', 2)
cruc('simple_duplication_snowball', 'simple_duplication', al(('cold', 1)), it('minecraft:snowball'), 'minecraft:snowball', 2)
cruc('simple_duplication_redstone', 'simple_duplication', al(('mechanism', 1), ('energy', 1)), it('minecraft:redstone'), 'minecraft:redstone', 2)
cruc('amber', 'amber', al(('trap', 2)), it('minecraft:spruce_sapling'), f'{T}:amber')
cruc('quicksilver', 'quicksilver', al(('order', 1), ('poison', 1)), {'tag': f'{T}:silverwood_logs'}, QUICKSILVER, 3)
cruc('salis_mundus_duplication', 'salis_duplication', al(*primals(2), ('magic', 3)), it(SALIS), SALIS, 2)
cruc('chiseled_stone_bricks', 'alchemy_restoration', al(('order', 1)),
     [{'item': f'minecraft:{n}'} for n in ('stone_bricks', 'mossy_stone_bricks', 'cracked_stone_bricks', 'chiseled_stone_bricks')],
     'minecraft:chiseled_stone_bricks')
cruc('gravel_to_cobblestone', 'alchemy_restoration', al(('order', 1)), it('minecraft:gravel'), 'minecraft:cobblestone')
cruc('ice_to_packed_ice', 'alchemy_restoration', al(('earth', 1)), it('minecraft:ice'), 'minecraft:packed_ice')
cruc('blaze_rod_restoration', 'backprocessing',
     al(('order', 6), ('fire', 3), ('magic', 2), ('craft', 8), ('exchange', 6), ('energy', 3)), POWDER, 'minecraft:blaze_rod')
cruc('bone_restoration', 'backprocessing', al(('order', 2), ('senses', 6), ('craft', 2), ('exchange', 1), ('death', 4)),
     it('minecraft:bone_meal'), 'minecraft:bone')
cruc('sugar_cane_restoration', 'backprocessing', al(('order', 1), ('life', 2)), it('minecraft:sugar'), 'minecraft:sugar_cane')
cruc('cactus_restoration', 'backprocessing', al(('order', 1), ('life', 2), ('earth', 1)), it('minecraft:green_dye'), 'minecraft:cactus')

# Ore Destruction (original: infused stone of a primal -> shardsFromOre shards of it; config default 8). The host has no infused stone: its crystal
# cluster of the primal stands in as the catalyst, and the shards are the host's essentia crystals. PROVISIONAL(recipes): see PORT_STATUS.
SHARDS_FROM_ORE = 8
CLUSTER_ITEM = {'air': 'aer', 'fire': 'ignis', 'water': 'aqua', 'earth': 'terra', 'order': 'ordo', 'entropy': 'perditio'}
for kind, primal in CLUSTER_ITEM.items():
    w(f'data/{NS}/recipe/crucible/ore_destruction_{kind}.json', {
        'type': f'{T}:crucible', 'aspects': aspects(al(('entropy', 2), ('magic', 1), (primal, 3))), 'catalyst': it(f'crystal_{primal}'),
        'research': gate('ore_destruction', 1),
        'result': {'id': f'{T}:essentia_crystal', 'count': SHARDS_FROM_ORE, 'components': {f'{T}:crystal_aspect': {'aspect': asp(primal)}}}})

# Crystal blocks: a crystal cluster, every primal once, fabrico 2 and its own primal 2 more (mixed: every primal once more); the tainted block
# from any of the seven clusters with the same aspects and 2 vitium (TBThaumonomicon.java:425-463). PROVISIONAL(recipes): the mixed cluster is our
# B4 mixed_crystal_cluster (the host has no mixed cluster block).
CLUSTER = {k: it(f'crystal_{p}') for k, p in KIND_PRIMAL.items()}
CLUSTER['mixed'] = it(R('mixed_crystal_cluster'))
for kind in CRYSTAL_KINDS[:7]:
    extra = primals(1) if kind == 'mixed' else [(KIND_PRIMAL[kind], 2)]
    cruc(f'{kind}_crystal_block', 'crystal_blocks', al(*primals(1), ('craft', 2), *extra), CLUSTER[kind], R(f'{kind}_crystal_block'))
    cruc(f'tainted_crystal_block_from_{kind}', 'crystal_blocks', al(*primals(1), ('craft', 2), *extra, ('taint', 2)), CLUSTER[kind], R('tainted_crystal_block'))

# Salis Mundus block: arcane shapeless, nine salis, vis 1 of each primal (TBThaumonomicon.java:348)
w(f'data/{NS}/recipe/arcane_workbench/salis_mundus_block.json', {
    'type': f'{T}:arcane_workbench_shapeless', 'ingredients': [it(SALIS)] * 9, 'vis': 6, 'crystals': [],
    'research': gate('salis_block'), 'result': out(R('salis_mundus_block'))})

# ---------------------------------------------------------------- research (the original's cells; Concealed -> hidden)
ALCH = lambda n: R(f'crucible/{n}')
DECO_RECIPES = ([R('quicksilver_block'), R('quicksilver_from_block'), R('quicksilver_brick'), R('gold_etched_obsidian'), R('iron_framed_greatwood')]
                + [R(f'arcane_workbench/{n}') for n, _ in ANCIENT] + [R(slab_id(p)) for p in SLAB_PARENTS]
                + [R(f'{k}_crystal_slab') for k in CRYSTAL_KINDS])
entry('deco_blocks', -1, 0, R('quicksilver_block'), [CRUCIBLE_ENTRY], [], DECO_RECIPES, complexity=1, stages=1, autounlock=True, meta=['round'])
entry('advanced_entropy', -1, -2, 'minecraft:blaze_powder', [CRUCIBLE_ENTRY], [('perditio', 3), ('praecantatio', 3), ('fabrico', 3)],
      [ALCH(f'advanced_entropy_{n}') for n in ('wool', 'sandstone', 'blaze_rod')], complexity=1)
entry('alchemy_restoration', 1, -2, 'minecraft:packed_ice', [CRUCIBLE_ENTRY], [('ordo', 3), ('praecantatio', 3), ('fabrico', 3)],
      [ALCH(n) for n in ('chiseled_stone_bricks', 'gravel_to_cobblestone', 'ice_to_packed_ice')], complexity=1)
entry('crystal_blocks', 3, -6, R('air_crystal_block'), [R('crystal_clusters'), R('alchemy_restoration')], [(p, 8) for p in PRIMALS],
      [ALCH(f'{k}_crystal_block') for k in CRYSTAL_KINDS[:7]] + [ALCH(f'tainted_crystal_block_from_{k}') for k in CRYSTAL_KINDS[:7]], complexity=1)
entry('backprocessing', 0, -3, 'minecraft:sugar_cane', [R('alchemy_restoration'), R('advanced_entropy')], [('ordo', 8), ('permutatio', 8), ('fabrico', 8)],
      [ALCH(n) for n in ('blaze_rod_restoration', 'bone_restoration', 'sugar_cane_restoration', 'cactus_restoration')], complexity=1, meta=['hidden'])
entry('master_entropy', -2, -3, 'minecraft:string', [R('advanced_entropy')], [('perditio', 8), ('praecantatio', 4), ('desiderium', 2)],
      [ALCH(f'master_entropy_{n}') for n in ('wool', 'sandstone', 'blaze_rod')], complexity=3)
entry('strong_entropy', -1, -4, 'minecraft:sand', [R('advanced_entropy')], [('perditio', 2), ('aversio', 2)],
      [ALCH(f'strong_entropy_{n}') for n in ('glass', 'gravel', 'iron_bars')], complexity=3)
entry('simple_duplication', 2, 0, 'minecraft:arrow', [CRUCIBLE_ENTRY], [('permutatio', 6), ('ordo', 6)],
      [ALCH(f'simple_duplication_{n}') for n in ('arrow', 'snowball', 'redstone')], complexity=1)
entry('amber', 1, 1, f'{T}:amber', [CRUCIBLE_ENTRY], [('vinculum', 6), ('ordo', 6)], [ALCH('amber')], complexity=1)
entry('quicksilver', -1, 1, QUICKSILVER, [CRUCIBLE_ENTRY], [('herba', 6), ('ordo', 6)], [ALCH('quicksilver')], complexity=1)
entry('salis_duplication', 0, 2, SALIS, [CRUCIBLE_ENTRY, R('quicksilver'), R('amber')], [(p, 4) for p in PRIMALS],
      [ALCH('salis_mundus_duplication')], complexity=1, meta=['hidden'])
entry('salis_block', 0, 3, R('salis_mundus_block'), [R('salis_duplication')], [(p, 6) for p in PRIMALS] + [('fabrico', 2)],
      [R('arcane_workbench/salis_mundus_block'), R('salis_mundus_from_block')], complexity=1, meta=['hidden'])
entry('ore_destruction', -4, -4, f'{T}:essentia_crystal', [R('master_entropy')],
      [('perditio', 8), ('praecantatio', 4), ('ordo', 1), ('ignis', 1), ('aer', 1), ('terra', 1), ('aqua', 1)],
      [ALCH(f'ore_destruction_{k}') for k in CLUSTER_ITEM], complexity=3)

print('B5a data written')
