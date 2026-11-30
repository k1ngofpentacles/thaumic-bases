"""Generates B5b data: the fourteen plants (blockstates, models, loot tables, seeds), the knowledge fragments, rosehip syrup, pyrofluid and its
bucket, the research entries (Thaumic Nature, Plax, Briar, Aurelia, Rosa Mysteria, Primal Shrooms, Glieonia, Fluxium, Metalleat, Lazullia, Rainbow
Cacti, Lucrite, Redlon, Void Seeds, Pyrofluid), their recipes, tags, and copies the art (Thaumic Bases 1.3.1710.4, CC BY-SA 4.0, Modbder; CREDITS.md).
Run from the module root via gen_all.py, after gen_b5.py and before gen_lang.py.

Original sources (1.3.1710.4): BlockTBPlant, BlockSweed, BlockLucritePlant, BlockAshroom, BlockKnose, BlockAureliaPlant, BlockFlaxium, BlockBriar,
BlockRainbowCactus, BlockRedlonStem, BlockPyrofluid, ItemKnoseFragment, ItemRosehipSyrup, ItemPyrofluidBucket; TBThaumonomicon.java:92-199 (the
seed recipes), :1503-2000 (research); TBRecipes.java:138-148 (golem crops). Where the original's code and its text disagree the text wins (D3):
redlon is slower than a melon (RedlonStemBlock.GROWTH_DELAY), lucrite's recipe and drop use a plain carrot (the text says carrot, the code a golden
carrot), fluxium absorbs flux (FlaxiumBlock). TC4 -> Thaumaturge aspects as gen_b5.py (crop and plant -> herba, heal and life -> victus, mind ->
cognitio, light -> lux, greed and hunger -> desiderium, crystal -> vitreus, darkness -> tenebrae, eldritch -> alienis, aura -> auram, metal -> metallum).
"""
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
CRUCIBLE_ENTRY = f'{T}:base_alchemy'
ASPECT = {'entropy': 'perditio', 'craft': 'fabrico', 'magic': 'praecantatio', 'cloth': 'fabrico', 'crop': 'herba', 'plant': 'herba', 'heal': 'victus',
          'life': 'victus', 'mind': 'cognitio', 'light': 'lux', 'greed': 'desiderium', 'hunger': 'desiderium', 'crystal': 'vitreus', 'darkness': 'tenebrae',
          'eldritch': 'alienis', 'aura': 'auram', 'metal': 'metallum', 'motion': 'motus', 'mechanism': 'machina', 'energy': 'potentia',
          'exchange': 'permutatio', 'senses': 'sensus', 'earth': 'terra', 'fire': 'ignis', 'water': 'aqua', 'air': 'aer', 'order': 'ordo'}


def al(*pairs):
    d = {}
    for a, n in pairs:
        a = ASPECT.get(a, a)
        d[a] = d.get(a, 0) + n
    return list(d.items())


def out(item, count=1, components=None):
    o = {'id': item, 'count': count}
    if components:
        o['components'] = components
    return o


# ---------------------------------------------------------------- art (CC BY-SA 4.0, Modbder; see CREDITS.md)
EIGHT = {'plax': 'plax', 'metalleat': 'metalleat', 'lazullia': 'lazullia', 'lucrite': 'lucrite'}
FOUR = {'glieonia': 'glieonia', 'void_crop': 'voidPlant', 'sweed': 'sweed', 'primal_shroom': 'aspectshroom', 'knose': 'knoze'}
art = {}
for name, src in EIGHT.items():
    for i in range(8):
        art[f'textures/blocks/{src}/stage_{i}.png'] = f'block/{name}_stage_{i}.png'
for name, src in FOUR.items():
    for i in range(4):
        if name == 'primal_shroom' and i == 3:
            continue   # ours: the original's matched TC4's manashroom (D12); drawn once with the art kit, see CREDITS.md, not copied
        art[f'textures/blocks/{src}/stage_{i}.png'] = f'block/{name}_stage_{i}.png'
for i in range(8):
    art[f'textures/blocks/briar/stage_{i}_bot.png'] = f'block/briar_stage_{i}_bot.png'
    art[f'textures/blocks/briar/stage_{i}_top.png'] = f'block/briar_stage_{i}_top.png'
art.update({
    'textures/blocks/aurelia/closed.png': 'block/aurelia_closed.png', 'textures/blocks/aurelia/open.png': 'block/aurelia_open.png',
    'textures/blocks/aurelia/petal.png': 'block/aurelia_petal.png', 'textures/blocks/flaxium.png': 'block/flaxium.png',
    'textures/blocks/rainbowCacti/top.png': 'block/rainbow_cactus_top.png', 'textures/blocks/rainbowCacti/side.png': 'block/rainbow_cactus_side.png',
    'textures/blocks/rainbowCacti/bottom.png': 'block/rainbow_cactus_bottom.png',
    'textures/blocks/redlon/redlon_disconnected.png': 'block/redlon_stem.png', 'textures/blocks/redlon/redlon_connected.png': 'block/redlon_stem_connected.png',
    'textures/blocks/blazingFluid/block.png': 'block/pyrofluid.png', 'textures/blocks/blazingFluid/block.png.mcmeta': 'block/pyrofluid.png.mcmeta',
    'textures/blocks/blazingFluid/leftovers.png': 'block/pyrofluid_hardened.png',
    'textures/items/plax_seeds.png': 'item/plax_seeds.png', 'textures/items/metalleat_seeds.png': 'item/metalleat_seeds.png',
    'textures/items/lucrite_seeds.png': 'item/lucrite_seeds.png', 'textures/items/knose_seed.png': 'item/knose_sprout.png',
    'textures/items/seeds_sweed.png': 'item/sweed_seeds.png', 'textures/items/lazullia_seeds.png': 'item/lazullia_seeds.png',
    'textures/items/redlon_seed.png': 'item/redlon_seeds.png', 'textures/items/glieonia_seed.png': 'item/glieonia_seeds.png',
    'textures/items/void_seed.png': 'item/void_seeds.png', 'textures/items/briar_seedbag.png': 'item/briar_seedbag.png',
    'textures/items/aurelia_petal.png': 'item/aurelia_petal.png', 'textures/items/rosehip_syrup.png': 'item/rosehip_syrup.png',
    'textures/items/bucket_blazing_fluid.png': 'item/pyrofluid_bucket.png'})
FRAGMENT_SRC = {'air': 'air', 'fire': 'fire', 'water': 'aqua', 'earth': 'terra', 'order': 'order', 'entropy': 'entropy', 'mixed': 'mixed', 'tainted': 'tainted'}
KINDS = list(FRAGMENT_SRC)
for kind, src in FRAGMENT_SRC.items():
    art[f'textures/items/knose/{src}Fragment.png'] = f'item/{kind}_fragment.png'
copy_from_tb(art)

# ---------------------------------------------------------------- models and blockstates
def cutout(parent, **tex):
    return {'parent': parent, 'render_type': 'minecraft:cutout', 'textures': tex}


for name in EIGHT:
    for i in range(8):
        w(f'assets/{NS}/models/block/{name}_stage_{i}.json', cutout('minecraft:block/crop', crop=f'{NS}:block/{name}_stage_{i}'))
    w(f'assets/{NS}/blockstates/{name}.json', {'variants': {f'age={i}': {'model': f'{NS}:block/{name}_stage_{i}'} for i in range(8)}})
for name in FOUR:
    parent = 'minecraft:block/crop' if name == 'void_crop' else 'minecraft:block/cross'
    key = 'crop' if name == 'void_crop' else 'cross'
    for i in range(4):
        w(f'assets/{NS}/models/block/{name}_stage_{i}.json', cutout(parent, **{key: f'{NS}:block/{name}_stage_{i}'}))
    w(f'assets/{NS}/blockstates/{name}.json', {'variants': {f'age={i}': {'model': f'{NS}:block/{name}_stage_{i}'} for i in range(4)}})


def glow_cross(tex, glow, light):
    """minecraft:block/cross with its two planes drawn twice: the texture, then a glow texture at a fixed block light (NeoForge's
    element `neoforge_data`; the renderer takes the brighter of this and the world's light, so it only shows in the dark)."""
    def plane(frm, to, faces, texture, lit):
        el = {'from': frm, 'to': to, 'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45, 'rescale': True}, 'shade': False,
              'faces': {face: {'uv': [0, 0, 16, 16], 'texture': texture} for face in faces}}
        if lit:
            el['neoforge_data'] = {'block_light': light}
        return el
    model = cutout('minecraft:block/cross', cross=tex, glow=glow)
    model['elements'] = [plane(*geo, texture, lit) for texture, lit in (('#cross', False), ('#glow', True))
                         for geo in (([0.8, 0, 8], [15.2, 16, 8], ('north', 'south')), ([8, 0, 0.8], [8, 16, 15.2], ('west', 'east')))]
    return model


# the mature primal shroom's flecks glow (tools/draw_primal_shroom.py draws both textures; 15 is its GLOW_LIGHT)
w(f'assets/{NS}/models/block/primal_shroom_stage_3.json', glow_cross(R('block/primal_shroom_stage_3'), R('block/primal_shroom_stage_3_glow'), 15))
for state in ('closed', 'open'):
    w(f'assets/{NS}/models/block/aurelia_{state}.json', cutout('minecraft:block/cross', cross=f'{NS}:block/aurelia_{state}'))
w(f'assets/{NS}/blockstates/aurelia.json', {'variants': {'open=false': {'model': R('block/aurelia_closed')}, 'open=true': {'model': R('block/aurelia_open')}}})
w(f'assets/{NS}/models/block/aurelia_petal.json', cutout('minecraft:block/carpet', wool=f'{NS}:block/aurelia_petal', particle=f'{NS}:block/aurelia_petal'))
block_state_simple('aurelia_petal')
w(f'assets/{NS}/models/block/flaxium.json', cutout('minecraft:block/cross', cross=f'{NS}:block/flaxium'))
block_state_simple('flaxium')
for i in range(8):
    for half in ('bot', 'top'):
        w(f'assets/{NS}/models/block/briar_stage_{i}_{half}.json', cutout('minecraft:block/cross', cross=f'{NS}:block/briar_stage_{i}_{half}'))
w(f'assets/{NS}/blockstates/briar.json', {'variants': {f'age={i},half={h}': {'model': R(f'block/briar_stage_{i}_{"bot" if h == "lower" else "top"}')}
                                                      for i in range(8) for h in ('lower', 'upper')}})
w(f'assets/{NS}/models/block/rainbow_cactus.json', cutout('minecraft:block/cactus', top=f'{NS}:block/rainbow_cactus_top',
                                                          side=f'{NS}:block/rainbow_cactus_side', bottom=f'{NS}:block/rainbow_cactus_bottom'))
block_state_simple('rainbow_cactus')
for i in range(8):
    w(f'assets/{NS}/models/block/redlon_stem_{i}.json', cutout(f'minecraft:block/stem_growth{i}', stem=f'{NS}:block/redlon_stem'))
w(f'assets/{NS}/blockstates/redlon_stem.json', {'variants': {f'age={i}': {'model': R(f'block/redlon_stem_{i}')} for i in range(8)}})
# the connected stem (vanilla attached_pumpkin_stem's shape: model stem_fruit, one variant per facing)
w(f'assets/{NS}/models/block/redlon_stem_attached.json', cutout('minecraft:block/stem_fruit', stem=f'{NS}:block/redlon_stem',
                                                                 upperstem=f'{NS}:block/redlon_stem_connected'))
w(f'assets/{NS}/blockstates/redlon_stem_attached.json', {'variants': {
    'facing=east': {'model': R('block/redlon_stem_attached'), 'y': 180}, 'facing=north': {'model': R('block/redlon_stem_attached'), 'y': 90},
    'facing=south': {'model': R('block/redlon_stem_attached'), 'y': 270}, 'facing=west': {'model': R('block/redlon_stem_attached')}}})
w(f'assets/{NS}/models/block/pyrofluid.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/pyrofluid'}})
w(f'assets/{NS}/models/block/pyrofluid_hardened.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/pyrofluid_hardened'}})
w(f'assets/{NS}/blockstates/pyrofluid.json', {'variants': {f'stage={i}': {'model': R('block/pyrofluid' if i < 8 else 'block/pyrofluid_hardened')} for i in range(9)}})

# item models
for seed in ('plax_seeds', 'metalleat_seeds', 'lucrite_seeds', 'knose_sprout', 'sweed_seeds', 'lazullia_seeds', 'redlon_seeds', 'glieonia_seeds', 'void_seeds',
             'briar_seedbag', 'aurelia_petal', 'rosehip_syrup', 'pyrofluid_bucket'):
    gen(seed)
for kind in KINDS:
    gen(f'{kind}_fragment')
for item, tex in (('aurelia', 'aurelia_closed'), ('flaxium', 'flaxium'), ('briar', 'briar_stage_7_top'), ('primal_shroom', 'primal_shroom_stage_3')):
    w(f'assets/{NS}/models/item/{item}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:block/{tex}'}})
w(f'assets/{NS}/models/item/rainbow_cactus.json', {'parent': R('block/rainbow_cactus')})

# ---------------------------------------------------------------- loot tables
SURVIVES = {'condition': 'minecraft:survives_explosion'}


def mature(block, age):
    return {'condition': 'minecraft:block_state_property', 'block': R(block), 'properties': {'age': str(age)}}


def pool(entries, conditions=()):
    return {'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [SURVIVES] + list(conditions), 'entries': entries}


def item_entry(item, count=1, functions=()):
    return {'type': 'minecraft:item', 'name': item, 'functions': [{'function': 'minecraft:set_count', 'count': float(count)}] + list(functions)}


FORTUNE_UNIFORM = {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:uniform_bonus_count',
                   'parameters': {'bonusMultiplier': 1}}


def binomial(extra, p):
    return {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:binomial_with_bonus_count',
            'parameters': {'extra': extra, 'probability': p}}


def loot(name, pools):
    w(f'data/{NS}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'random_sequence': R(f'blocks/{name}'), 'pools': pools})


def crop_loot(name, seed, top, mature_items):
    """A crop (BlockTBPlant.getDrops): the seed back at any age; at the last age more seeds (fortune) and the items."""
    m = mature(name, top)
    pools = [pool([item_entry(seed)]), pool([item_entry(seed, 0, [binomial(3, 0.5714286)])], [m])]
    for entry in mature_items:
        conds = [m] + ([{'condition': 'minecraft:random_chance', 'chance': entry['chance']}] if 'chance' in entry else [])
        pools.append(pool([item_entry(entry['item'], entry.get('count', 1), entry.get('functions', [FORTUNE_UNIFORM]))], conds))
    loot(name, pools)


crop_loot('plax', R('plax_seeds'), 7, [{'item': 'minecraft:string', 'count': 3}])
crop_loot('metalleat', R('metalleat_seeds'), 7, [{'item': 'minecraft:iron_nugget', 'count': 2}])
crop_loot('lazullia', R('lazullia_seeds'), 7, [{'item': 'minecraft:lapis_lazuli', 'count': 1}])
# lucrite: 3 gold nuggets; the extra carrot (1 in 16): the text says a carrot, the original's code a golden carrot (D3, text wins)
crop_loot('lucrite', R('lucrite_seeds'), 7, [{'item': 'minecraft:gold_nugget', 'count': 3}, {'item': 'minecraft:carrot', 'chance': 0.0625, 'functions': []}])
crop_loot('glieonia', R('glieonia_seeds'), 3, [{'item': 'minecraft:glowstone_dust', 'count': 2}])
crop_loot('void_crop', R('void_seeds'), 3, [{'item': f'{T}:void_seed', 'count': 1}])
# sweed (BlockSweed.java:443-467): sugar 3 tries at 50% (+ fortune), reeds 50%
crop_loot('sweed', R('sweed_seeds'), 3, [{'item': 'minecraft:sugar', 'count': 0, 'functions': [binomial(3, 0.5)]},
                                         {'item': 'minecraft:sugar_cane', 'chance': 0.5, 'functions': []}])
loot('primal_shroom', [pool([item_entry(R('primal_shroom'))])])
loot('knose', [pool([item_entry(R('knose_sprout'))])])
drop_self_loot('aurelia')
drop_self_loot('flaxium')
drop_self_loot('rainbow_cactus')
loot('aurelia_petal', [pool([item_entry(R('aurelia_petal'))])])
loot('briar', [
    pool([item_entry(R('briar'))], [{'condition': 'minecraft:block_state_property', 'block': R('briar'), 'properties': {'half': 'lower'}}]),
    pool([{'type': 'minecraft:item', 'name': R('briar_seedbag'), 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1.0, 'max': 4.0}}]}],
         [{'condition': 'minecraft:block_state_property', 'block': R('briar'), 'properties': {'half': 'upper', 'age': '7'}}])])
# redlon (BlockRedlonStem.java:323-334): three tries, each succeeding when nextInt(15) <= age
loot('redlon_stem', [pool([item_entry(R('redlon_seeds'))], [mature('redlon_stem', a), {'condition': 'minecraft:random_chance', 'chance': min(1.0, (a + 1) / 15)}])
                     for _ in range(3) for a in range(8)])
# the attached stem is the stem at age 7: three tries at 8/15
loot('redlon_stem_attached', [pool([item_entry(R('redlon_seeds'))], [{'condition': 'minecraft:random_chance', 'chance': 8 / 15}]) for _ in range(3)])
loot('pyrofluid', [pool([{'type': 'minecraft:item', 'name': 'minecraft:blaze_powder', 'functions': [{
    'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 5.0, 'max': 36.0}}]}],
    [{'condition': 'minecraft:block_state_property', 'block': R('pyrofluid'), 'properties': {'stage': '8'}}])])

# ---------------------------------------------------------------- tags
def tag_add(path, values):
    import json
    p = os.path.join(ROOT, path)
    cur = json.load(open(p))['values'] if os.path.exists(p) else []
    for v in values:
        if v not in cur:
            cur.append(v)
    w(path, {'replace': False, 'values': cur})


SEEDS = ['plax_seeds', 'metalleat_seeds', 'lucrite_seeds', 'knose_sprout', 'sweed_seeds', 'lazullia_seeds', 'redlon_seeds', 'glieonia_seeds', 'void_seeds']
tag_add('data/c/tags/item/seeds.json', [R(s) for s in SEEDS])
tag_add('data/minecraft/tags/block/crops.json', [R(n) for n in list(EIGHT) + list(FOUR)] + [R('redlon_stem')])
tag_add('data/minecraft/tags/block/mineable/axe.json', [R('rainbow_cactus')])

# ---------------------------------------------------------------- recipes
SEED_CRUCIBLES = [   # name, research, catalyst, result, aspects (TC4 amounts)
    ('sweed_seeds', 'basic_plants', [it('minecraft:short_grass'), it('minecraft:fern')], 'sweed_seeds', al(('motion', 2), ('life', 1))),
    ('plax_seeds', 'plax', it('minecraft:wheat_seeds'), 'plax_seeds', al(('cloth', 4))),
    ('briar', 'briar', it('minecraft:rose_bush'), 'briar', al(('heal', 4), ('life', 4), ('plant', 4))),
    ('aurelia', 'aurelia', it('minecraft:pink_tulip'), 'aurelia', al(('plant', 8), ('eldritch', 2), ('aura', 2))),
    ('knose_sprout', 'knose', it('minecraft:rose_bush'), 'knose_sprout', al(('mind', 16), ('life', 8), ('energy', 2))),
    ('primal_shroom', 'primal_shroom', it('vishroom'), 'primal_shroom', al(('entropy', 4), ('crop', 2))),
    ('glieonia_seeds', 'glieonia', it('minecraft:azure_bluet'), 'glieonia_seeds', al(('light', 8), ('magic', 6), ('life', 4))),
    ('flaxium', 'flaxium', it('minecraft:allium'), 'flaxium', al(('entropy', 1), ('magic', 2))),
    ('metalleat_seeds', 'metalleat', it('minecraft:wheat_seeds'), 'metalleat_seeds', al(('order', 4), ('metal', 12), ('life', 4))),
    ('lazullia_seeds', 'lazullia', it('minecraft:wheat_seeds'), 'lazullia_seeds', al(('senses', 12), ('greed', 3))),
    ('rainbow_cactus', 'rainbow_cacti', it('minecraft:cactus'), 'rainbow_cactus', al(('exchange', 24), ('senses', 6))),
    # lucrite: the code's catalyst is a golden carrot, the text says a carrot (D3, text wins)
    ('lucrite_seeds', 'lucrite', it('minecraft:carrot'), 'lucrite_seeds', al(('hunger', 4), ('greed', 12), ('life', 4))),
    ('redlon_seeds', 'redlon', it('minecraft:melon_seeds'), 'redlon_seeds', al(('mechanism', 16), ('energy', 16))),
]
for name, research, catalyst, result, asp_ in SEED_CRUCIBLES:
    w(f'data/{NS}/recipe/crucible/{name}.json', {'type': f'{T}:crucible', 'aspects': aspects(asp_), 'catalyst': catalyst, 'research': gate(research, 1),
                                                 'result': out(R(result))})
# the wash: any fragment -> the host's Illuminating Curiosity (the knowledge item B4 already uses for TC4's knowledge fragment)
w(f'data/{NS}/recipe/crucible/knowledge_fragment_wash.json', {
    'type': f'{T}:crucible', 'aspects': aspects(al(('order', 1), ('exchange', 1))), 'catalyst': [it(R(f'{k}_fragment')) for k in KINDS],
    'research': gate('knose', 1), 'result': out(f'{T}:curio_knowledge')})
w(f'data/{NS}/recipe/crucible/pyrofluid_bucket.json', {
    'type': f'{T}:crucible', 'aspects': aspects(al(('fire', 24), ('magic', 8))), 'catalyst': it('minecraft:lava_bucket'), 'research': gate('pyrofluid', 1),
    'result': out(R('pyrofluid_bucket'))})
# rosehip syrup: arcane shapeless, a phial, a seed bag and sugar; fire 3 water 5 (1-vis style: vis only, no crystals, as B4/B5a)
w(f'data/{NS}/recipe/arcane_workbench/rosehip_syrup.json', {
    'type': f'{T}:arcane_workbench_shapeless', 'ingredients': [it('phial'), it(R('briar_seedbag')), it('minecraft:sugar')], 'vis': 8, 'crystals': [],
    'research': gate('briar'), 'result': out(R('rosehip_syrup'))})
# void seeds (TBThaumonomicon.java, voidSeedRec): infusion, instability 3, eldritch 16 darkness 16 crop 16
infusion('void_seeds', 'void_seed', al(('eldritch', 16), ('darkness', 16), ('crop', 16)), it('void_seed'),
         [it('minecraft:wheat_seeds'), it('minecraft:pumpkin_seeds'), it('minecraft:melon_seeds'), it('minecraft:poisonous_potato'),
          it('minecraft:carrot'), it('minecraft:nether_wart')], 3, 'void_seeds')

# ---------------------------------------------------------------- research (the original's cells; Concealed -> hidden)
C = lambda n: R(f'crucible/{n}')
entry('basic_plants', 0, -8, R('sweed_seeds'), [CRUCIBLE_ENTRY], [], [C('sweed_seeds')], complexity=1, meta=['round'])
entry('plax', 0, -10, R('plax_seeds'), [R('basic_plants')], al(('crop', 1), ('cloth', 1)), [C('plax_seeds')], complexity=1)
entry('briar', -1, -13, R('briar'), [R('plax')], al(('crop', 4), ('plant', 4), ('heal', 4)),
      [C('briar'), R('arcane_workbench/rosehip_syrup')], complexity=1, meta=['hidden'])
entry('aurelia', 3, -9, R('aurelia'), [R('basic_plants')], al(('life', 6), ('magic', 6), ('aura', 6)), [C('aurelia')], complexity=1)
entry('knose', 2, -11, R('knose_sprout'), [R('aurelia'), R('crystal_blocks')], al(('life', 6), ('mind', 6), ('earth', 6)),
      [C('knose_sprout'), C('knowledge_fragment_wash')], complexity=1, meta=['hidden'])
entry('primal_shroom', 4, -11, R('primal_shroom'), [R('aurelia')], al(('life', 6), ('entropy', 6), ('aura', 6), ('air', 6), ('crop', 4)),
      [C('primal_shroom')], complexity=2, meta=['hidden'])
entry('glieonia', 5, -10, R('glieonia_seeds'), [R('aurelia')], al(('life', 6), ('light', 6), ('senses', 6), ('fire', 6), ('plant', 4)),
      [C('glieonia_seeds')], complexity=2, meta=['hidden'])
entry('flaxium', 3, -12, R('flaxium'), [R('aurelia')], al(('life', 6), ('entropy', 6), ('aura', 6), ('magic', 6)), [C('flaxium')], complexity=2, meta=['hidden'])
entry('metalleat', -3, -9, R('metalleat_seeds'), [R('basic_plants')], al(('life', 6), ('magic', 6), ('metal', 6), ('exchange', 6)),
      [C('metalleat_seeds')], complexity=1)
entry('lazullia', -5, -10, R('lazullia_seeds'), [R('metalleat')], al(('life', 6), ('magic', 6), ('greed', 6), ('crystal', 6), ('plant', 6), ('senses', 8)),
      [C('lazullia_seeds')], complexity=2, meta=['hidden'])
entry('rainbow_cacti', -4, -11, R('rainbow_cactus'), [R('metalleat')],
      al(('life', 6), ('magic', 6), ('exchange', 6), ('crop', 6), ('entropy', 6), ('senses', 8)), [C('rainbow_cactus')], complexity=2, meta=['hidden'])
entry('lucrite', -2, -11, R('lucrite_seeds'), [R('metalleat'), R('salis_block')], al(('greed', 6), ('magic', 6), ('plant', 6), ('hunger', 6)),
      [C('lucrite_seeds')], complexity=1, meta=['hidden'])
entry('redlon', -3, -12, R('redlon_seeds'), [R('metalleat')],
      al(('life', 6), ('mechanism', 6), ('energy', 6), ('crop', 6), ('order', 6), ('greed', 8)), [C('redlon_seeds')], complexity=3, meta=['hidden'])
entry('void_seed', 13, -3, R('void_seeds'), [f'~{T}:base_eldritch'], al(('life', 6), ('eldritch', 6), ('darkness', 6)), [R('infusion/void_seeds')],
      complexity=1, meta=['hidden'])
entry('pyrofluid', 3, -2, R('pyrofluid_bucket'), [CRUCIBLE_ENTRY], al(('fire', 16), ('magic', 6), ('eldritch', 8), ('greed', 6)), [C('pyrofluid_bucket')],
      complexity=3)

print('B5b data written')
