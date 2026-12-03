"""Generates B6 data: the four trees (golden oak, peaceful, nether, ender) and their wood. Blockstates, models, loot, tags, crafting and smelting
recipes, the vanilla fallback trees (configured features), the Dynamic Trees data (families, species, leaves properties, tags, loot tables, the
built-in client resource pack), the four infusion recipes, four research entries, item aspects, and the art copied from Thaumic Bases
(1.3.1710.4 and, for the golden oak log and the three new planks, 1.8.9 2.1.189.32; CC BY-SA 4.0, Modbder; CREDITS.md). Run from the module root
via gen_all.py, after gen_b5b.py and before gen_lang.py.

Original sources (1.3.1710.4): BlockTBLeaves, BlockTBLog, BlockTBSapling, TBBlocks.java:286-288 (fire values), TBThaumonomicon.java:666-1003 (the
infusions), :2226-2495 (the research), :69-88 (item aspects), TBRecipes.java:66-78. 1.8.9: BlockTBPlanks, BlockWoodSlab, TBRecipes.java:111-123, :168.
Design: docs/design/tb-b6-design.md; decisions E1 to E4 (tb-b6-decisions.md).

TC4 -> Thaumaturge: tree/plant/crop herba, heal/life victus, greed/hunger desiderium, eldritch alienis, void vacuos, darkness tenebrae, fire ignis;
`nether` = infernus = thaumadditions:infernum when Thaumic Additions or Forbidden Magic is loaded, else fire, no multiplier (lane ruling 2026-11-28); a second recipe file without it, as Horizons does. Balanced shard: c:balanced_shards; fire shard:
(the add-on aspect fallback rule, 2026-11-27); a second recipe file without the add-on, as Horizons does. Balanced shard: c:balanced_shards; fire shard:
an ignis essentia crystal; itemResource 1: nitor_yellow; itemResource 14: salis mundus; blockMetalDevice 13: the Lamp of Fertility.
"""
import json
import math
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
TB18 = os.environ.get('TB18_REFERENCE', '../../reference/src/ThaumicBases-2.1.189.32') + '/assets/thaumicbases'
INFUSION_ENTRY = f'{T}:infusion'
ADDITIONS = 'thaumadditions'
INFERNUM = f'{ADDITIONS}:infernum'
DT = 'dynamictrees'

# the four trees, in the original's sapling order; dir = the original's texture folder, shape = the generator the original used
TREES = ['golden_oak', 'peaceful', 'nether', 'ender']
DIR = {'golden_oak': 'goldenOak', 'peaceful': 'peacefullTree', 'nether': 'netherTree', 'ender': 'enderTree'}
SEED_NAME = {'golden_oak': 'Golden Oak Seed', 'peaceful': 'Peaceful Seed', 'nether': 'Nether Seed', 'ender': 'Ender Seed'}
SAPLING_BASE = {'golden_oak': 50, 'peaceful': 30, 'nether': 30, 'ender': 30}   # BlockTBLeaves.func_150123_b (vanilla 20)
NETHER, ENDER = 'nether', 'ender'


def dt(tree):
    return f'tb_{tree}'


def log(t): return f'{t}_log'
def bark(t): return log(t) + ('_plain' if t == 'peaceful' else '')   # E10: plain bark; the heart is peaceful_log.png on one block
def leaves(t): return f'{t}_leaves'
def sapling(t): return f'{t}_sapling'
def planks(t): return f'{t}_planks'
def slab(t): return f'{t}_slab'


# ---------------------------------------------------------------- art (CC BY-SA 4.0, Modbder; see CREDITS.md)
art13 = {}
for t in TREES:
    if t != 'golden_oak':   # E5: the golden oak's leaves are the host's silverwood leaves recoloured gold (below)
        art13[f'textures/blocks/{DIR[t]}/leaves.png'] = f'block/{leaves(t)}.png'
    art13[f'textures/blocks/{DIR[t]}/sapling.png'] = f'block/{sapling(t)}.png'
    if t != 'golden_oak':   # 1.3's golden oak used the vanilla oak log; its own log is 1.8.9's
        art13[f'textures/blocks/{DIR[t]}/log.png'] = f'block/{log(t)}.png'
        art13[f'textures/blocks/{DIR[t]}/log_top.png'] = f'block/{log(t)}_top.png'
art13['textures/blocks/enderTree/planks.png'] = f'block/{planks("ender")}.png'
copy_from_tb(art13)

# E5 (user, 2026-11-28): the golden oak leaves are Thaumaturge's leaves_silverwood.png recoloured gold (Thaumaturge assets, by the author's permission,
# altered: CREDITS.md), done as gen_b3's recolour_thaumium does: the hue turns to gold, lightness and alpha stay, grey pixels gain gold saturation.
GOLD_HUE, GOLD_SAT_MIN = 46.0 / 360.0, 0.65
TT_TEX = os.environ.get('TT_TEXTURES', '../../reference/unpacked/thaumaturge/assets/thaumaturge') + '/textures'


def recolour_gold(src, dst):
    import colorsys
    path = os.path.join(TT_TEX, src)
    if not os.path.exists(path):
        print('Thaumaturge assets not found, not refreshed:', path); return
    wid, hei, px = read_png(open(path, 'rb').read())
    out = []
    for r_, g, b, a in px:
        if a:
            _, l, s = colorsys.rgb_to_hls(r_ / 255, g / 255, b / 255)
            r_, g, b = (round(c * 255) for c in colorsys.hls_to_rgb(GOLD_HUE, l, max(s, GOLD_SAT_MIN)))
        out.append((r_, g, b, a))
    write_png(os.path.join(A, 'textures', dst), wid, hei, out)


recolour_gold('block/leaves_silverwood.png', f'block/{leaves("golden_oak")}.png')


# E10 (user): the peaceful log's heart shows only at face level, so a plain-bark twin of the 1.3 sprite is made by inpainting the heart. The mask is every pixel
# between the first and last dark outline pixel of each heart row (rows 3 to 11), outline included; each masked pixel takes the nearest unmasked pixel of the
# same bark pattern at a tile offset (the bark tiles), so the grain continues.
def inpaint_plain(src, dst):
    path = os.path.join(A, 'textures', src)
    wid, hei, px = read_png(open(path, 'rb').read())
    mask = set()
    for y in range(3, 12):
        dark = [x for x in range(wid) if px[y * wid + x][:3] == (0x3e, 0x3e, 0x3e)]
        if dark:
            mask |= {(x, y) for x in range(min(dark), max(dark) + 1)}
    out = list(px)
    for (x, y) in mask:
        for dx, dy in ((8, 0), (0, 8), (8, 8), (4, 0), (0, 4), (12, 0), (0, 12), (4, 8), (8, 4)):
            sx, sy = (x + dx) % wid, (y + dy) % hei
            if (sx, sy) not in mask:
                out[y * wid + x] = px[sy * wid + sx]
                break
        else:
            raise SystemExit(f'cannot inpaint {x},{y}')
    write_png(os.path.join(A, 'textures', dst), wid, hei, out)


inpaint_plain(f'block/{log("peaceful")}.png', f'block/{log("peaceful")}_plain.png')
if os.path.isdir(TB18):
    for src, dst in {'goldenOak/log.png': f'block/{log("golden_oak")}.png', 'goldenOak/log_top.png': f'block/{log("golden_oak")}_top.png',
                     'goldenOak/planks.png': f'block/{planks("golden_oak")}.png', 'peacefullTree/planks.png': f'block/{planks("peaceful")}.png',
                     'netherTree/planks.png': f'block/{planks("nether")}.png'}.items():
        out_path = os.path.join(A, 'textures', dst)
        os.makedirs(os.path.dirname(out_path), exist_ok=True)
        with open(os.path.join(TB18, 'textures/blocks', src), 'rb') as f, open(out_path, 'wb') as g:
            g.write(f.read())
else:
    print('Thaumic Bases 1.8.9 art not found, not refreshed:', TB18)

# ---------------------------------------------------------------- blocks: models, blockstates, item models, loot
for t in TREES:
    # E10: the peaceful log's side is plain bark everywhere (placed, item, DT branches); the heart (the original's art) only on the `heart=true` state
    side = f'{NS}:block/{log(t)}' + ('_plain' if t == 'peaceful' else '')
    top = f'{NS}:block/{log(t)}_top'
    w(f'assets/{NS}/models/block/{log(t)}.json', {'parent': 'minecraft:block/cube_column', 'textures': {'end': top, 'side': side}})
    w(f'assets/{NS}/models/block/{log(t)}_horizontal.json', {'parent': 'minecraft:block/cube_column_horizontal', 'textures': {'end': top, 'side': side}})
    if t == 'peaceful':
        hside = f'{NS}:block/{log(t)}'
        w(f'assets/{NS}/models/block/{log(t)}_heart.json', {'parent': 'minecraft:block/cube_column', 'textures': {'end': top, 'side': hside}})
        w(f'assets/{NS}/models/block/{log(t)}_heart_horizontal.json', {'parent': 'minecraft:block/cube_column_horizontal', 'textures': {'end': top, 'side': hside}})
        w(f'assets/{NS}/blockstates/{log(t)}.json', {'variants': {
            f'axis={a},heart={hv}': ({'model': R(f'block/{log(t)}{"_heart" if hv == "true" else ""}' + ('' if a == 'y' else '_horizontal'))}
                                     | ({} if a == 'y' else {'x': 90}) | ({'y': 90} if a == 'x' else {}))
            for a in ('y', 'z', 'x') for hv in ('false', 'true')}})
    else:
        w(f'assets/{NS}/blockstates/{log(t)}.json', {'variants': {
            'axis=y': {'model': R(f'block/{log(t)}')},
            'axis=z': {'model': R(f'block/{log(t)}_horizontal'), 'x': 90},
            'axis=x': {'model': R(f'block/{log(t)}_horizontal'), 'x': 90, 'y': 90}}})
    w(f'assets/{NS}/models/item/{log(t)}.json', {'parent': R(f'block/{log(t)}')})
    drop_self_loot(log(t))

    w(f'assets/{NS}/models/block/{leaves(t)}.json', {'parent': 'minecraft:block/leaves', 'render_type': 'minecraft:cutout_mipped',
                                                      'textures': {'all': f'{NS}:block/{leaves(t)}'}})
    block_state_simple(leaves(t))
    w(f'assets/{NS}/models/item/{leaves(t)}.json', {'parent': R(f'block/{leaves(t)}')})

    w(f'assets/{NS}/models/block/{sapling(t)}.json', {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout',
                                                        'textures': {'cross': f'{NS}:block/{sapling(t)}'}})
    block_state_simple(sapling(t))
    w(f'assets/{NS}/models/item/{sapling(t)}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:block/{sapling(t)}'}})
    drop_self_loot(sapling(t))

    w(f'assets/{NS}/models/block/{planks(t)}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/{planks(t)}'}})
    block_state_simple(planks(t))
    w(f'assets/{NS}/models/item/{planks(t)}.json', {'parent': R(f'block/{planks(t)}')})
    drop_self_loot(planks(t))

    # the wood slab: bottom and top halves of the vanilla slab models, the double slab is the planks' cube (as B5a's slabs)
    tex = {'bottom': f'{NS}:block/{planks(t)}', 'top': f'{NS}:block/{planks(t)}', 'side': f'{NS}:block/{planks(t)}'}
    w(f'assets/{NS}/models/block/{slab(t)}.json', {'parent': 'minecraft:block/slab', 'textures': tex})
    w(f'assets/{NS}/models/block/{slab(t)}_top.json', {'parent': 'minecraft:block/slab_top', 'textures': tex})
    w(f'assets/{NS}/blockstates/{slab(t)}.json', {'variants': {
        'type=bottom': {'model': R(f'block/{slab(t)}')}, 'type=top': {'model': R(f'block/{slab(t)}_top')},
        'type=double': {'model': R(f'block/{planks(t)}')}}})
    w(f'assets/{NS}/models/item/{slab(t)}.json', {'parent': R(f'block/{slab(t)}')})
    w(f'data/{NS}/loot_table/blocks/{slab(t)}.json', {
        'type': 'minecraft:block', 'random_sequence': f'{NS}:blocks/{slab(t)}',
        'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{
            'type': 'minecraft:item', 'name': R(slab(t)),
            'functions': [{'function': 'minecraft:set_count', 'count': 2.0, 'add': False, 'conditions': [{
                'condition': 'minecraft:block_state_property', 'block': R(slab(t)), 'properties': {'type': 'double'}}]},
                {'function': 'minecraft:explosion_decay'}]}]}]})

# ---------------------------------------------------------------- leaves loot (primitive and Dynamic Trees)
SHEARS = {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}}
SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
    {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
SHEARED = {'condition': 'minecraft:any_of', 'terms': [SHEARS, SILK]}
NOT_SHEARED = {'condition': 'minecraft:inverted', 'term': SHEARED}
SURVIVES = {'condition': 'minecraft:survives_explosion'}
STICKS = {'type': 'minecraft:item', 'name': 'minecraft:stick',
          'conditions': [{'condition': 'minecraft:table_bonus', 'enchantment': 'minecraft:fortune',
                          'chances': [0.02, 0.022222223, 0.025, 0.033333335, 0.1]}],
          'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1.0, 'max': 2.0}, 'add': False},
                        {'function': 'minecraft:explosion_decay'}]}
# the golden apple replaces the apple (E1): 1 in 200, fortune 1/max(40, 200 - (10 << f)): the same numbers as vanilla's apple
APPLE_CHANCES = [1.0 / max(40, 200 - (10 << f)) for f in range(5)]


def sapling_chances(base):
    """1.7.10's sapling drop: 1 in base, with fortune f (> 0) base - (2 << f), never below 10 (vanilla 20: 1/20, 1/16, 1/12, 1/10)."""
    return [1.0 / (base if f == 0 else max(10, base - (2 << f))) for f in range(4)]


def bonus(chances):
    return {'condition': 'minecraft:table_bonus', 'enchantment': 'minecraft:fortune', 'chances': chances}


for t in TREES:
    golden = t == 'golden_oak'
    pools = [
        {'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': R(leaves(t)), 'conditions': [SHEARED]},
            {'type': 'minecraft:item', 'name': R(sapling(t)), 'conditions': [SURVIVES, bonus(sapling_chances(SAPLING_BASE[t]))]}]}]},
        {'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [NOT_SHEARED], 'entries': [STICKS]}]
    if golden:
        pools.append({'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [NOT_SHEARED], 'entries': [
            {'type': 'minecraft:item', 'name': 'minecraft:golden_apple', 'conditions': [SURVIVES, bonus(APPLE_CHANCES)]}]})
    w(f'data/{NS}/loot_table/blocks/{leaves(t)}.json', {'type': 'minecraft:block', 'pools': pools, 'random_sequence': f'{NS}:blocks/{leaves(t)}'})

# ---------------------------------------------------------------- tags (merged with what earlier generators wrote)
def tag_add(path, values):
    p = os.path.join(ROOT, path)
    cur = json.load(open(p))['values'] if os.path.exists(p) else []
    for v in values:
        if v not in cur:
            cur.append(v)
    w(path, {'replace': False, 'values': cur})


def each(fn):
    return [R(fn(t)) for t in TREES]


for kind in ('block', 'item'):
    tag_add(f'data/minecraft/tags/{kind}/logs.json', each(log))
    tag_add(f'data/minecraft/tags/{kind}/logs_that_burn.json', [R(log('golden_oak')), R(log('peaceful'))])   # nether and ender wood never burn
    tag_add(f'data/minecraft/tags/{kind}/planks.json', each(planks))
    tag_add(f'data/minecraft/tags/{kind}/wooden_slabs.json', each(slab))
    tag_add(f'data/minecraft/tags/{kind}/slabs.json', each(slab))
    tag_add(f'data/minecraft/tags/{kind}/saplings.json', each(sapling))
    tag_add(f'data/minecraft/tags/{kind}/leaves.json', each(leaves))
tag_add('data/minecraft/tags/block/mineable/axe.json', each(log) + each(planks) + each(slab))
tag_add('data/minecraft/tags/block/mineable/hoe.json', each(leaves))
tag_add('data/minecraft/tags/block/dragon_immune.json', [R(log(ENDER)), R(leaves(ENDER)), R(planks(ENDER))])   # the original's ender wood, leaves and planks
tag_add('data/minecraft/tags/block/enderman_holdable.json', each(log))                                          # EntityEnderman.setCarriable(genLogs, true)
# ground the trees convert (the original's block classes and oredict "dirt/grass/sand/gravel/stone"); optional tags are not required
tag_add(f'data/{NS}/tags/block/tree_aura_convertible.json', [
    '#minecraft:dirt', '#minecraft:sand', {'id': '#c:gravels', 'required': False}, {'id': '#c:stones', 'required': False},
    {'id': '#c:cobblestones', 'required': False}, '#minecraft:base_stone_overworld'])

# ---------------------------------------------------------------- crafting and smelting (TBRecipes.java:66-78 of 1.3, 1.8.9 :111-123, :168)
def craft(name, rec):
    w(f'data/{NS}/recipe/{name}.json', rec)


for t in TREES:
    craft(planks(t), {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'group': 'planks', 'ingredients': [it(R(log(t)))],
                      'result': {'id': R(planks(t)), 'count': 4}})
    craft(slab(t), {'type': 'minecraft:crafting_shaped', 'category': 'building', 'group': 'wooden_slab', 'pattern': ['###'],
                    'key': {'#': it(R(planks(t)))}, 'result': {'id': R(slab(t)), 'count': 6}})
    # E8 (user deviation): the golden oak log smelts to one gold nugget; the other three to charcoal, as the original
    gold = t == 'golden_oak'
    craft(f'{log(t)}_{"gold_nugget" if gold else "charcoal"}', {'type': 'minecraft:smelting', 'category': 'misc', 'ingredient': it(R(log(t))),
                                  'result': {'id': 'minecraft:gold_nugget' if gold else 'minecraft:charcoal'}, 'experience': 0.15, 'cookingtime': 200})

# ---------------------------------------------------------------- the vanilla fallback trees (Dynamic Trees absent, or its species not loaded)
def leaf_state(t):
    return {'Name': R(leaves(t)), 'Properties': {'distance': '7', 'persistent': 'false', 'waterlogged': 'false'}}


def provider(state):
    return {'type': 'minecraft:simple_state_provider', 'state': state}


for t in TREES:
    big = t in (NETHER, ENDER)   # WorldGenBigOak for the nether and ender trees, WorldGenOak for the golden oak and the peaceful tree
    if big:
        trunk = {'type': 'minecraft:fancy_trunk_placer', 'base_height': 5, 'height_rand_a': 11, 'height_rand_b': 0}   # 5 + nextInt(12)
        foliage = {'type': 'minecraft:fancy_foliage_placer', 'height': 4, 'offset': 4, 'radius': 2}
        size = {'type': 'minecraft:two_layers_feature_size', 'limit': 0, 'lower_size': 0, 'min_clipped_height': 4, 'upper_size': 0}
    else:
        trunk = {'type': 'minecraft:straight_trunk_placer', 'base_height': 5 if t == 'golden_oak' else 6, 'height_rand_a': 2, 'height_rand_b': 0}
        foliage = {'type': 'minecraft:blob_foliage_placer', 'height': 3, 'offset': 0, 'radius': 2}
        size = {'type': 'minecraft:two_layers_feature_size', 'limit': 1, 'lower_size': 0, 'upper_size': 1}
    w(f'data/{NS}/worldgen/configured_feature/{t}_tree.json', {
        'type': R('optional_tree'),
        'config': {'decorators': ([{'type': R('heart_log')}] if t == 'peaceful' else []), 'dirt_provider': provider({'Name': 'minecraft:dirt'}), 'foliage_placer': foliage,
                   'foliage_provider': provider(leaf_state(t)), 'force_dirt': False, 'ignore_vines': True, 'minimum_size': size,
                   'trunk_placer': trunk, 'trunk_provider': provider({'Name': R(log(t)), 'Properties': {'axis': 'y'}})}})

# ---------------------------------------------------------------- Dynamic Trees data (laid out as Thaumaturge's greatwood; loaded only with the mod)
# Species values: small oak (golden oak, peaceful) and big oak (nether, ender), after Dynamic Trees' own oak and dark oak.
SPECIES = {
    'golden_oak': dict(tapering=0.3, signal_energy=12.0, lowest_branch_height=3, growth_rate=1.0, radius=8, cell_kit='dynamictrees:deciduous', smother=4),
    'peaceful': dict(tapering=0.3, signal_energy=12.0, lowest_branch_height=4, growth_rate=1.0, radius=8, cell_kit='dynamictrees:deciduous', smother=4),
    'nether': dict(tapering=0.3, signal_energy=17.0, lowest_branch_height=5, growth_rate=0.9, radius=16, cell_kit='dynamictrees:dark_oak', smother=3),
    'ender': dict(tapering=0.3, signal_energy=17.0, lowest_branch_height=5, growth_rate=0.9, radius=16, cell_kit='dynamictrees:dark_oak', smother=3),
}
for t in TREES:
    s = SPECIES[t]
    fam = {'common_leaves': R(dt(t)), 'common_species': R(dt(t)), 'primitive_log': R(log(t)), 'max_branch_radius': s['radius'],
           'generate_stripped_branch': False,   # the originals have no stripped log
           'texture_overrides': {'branch': R(f'block/{bark(t)}'), 'branch_top': R(f'block/{log(t)}_top')}}
    if t == NETHER:
        fam['fire_proof'] = True   # the nether wood never burns
    w(f'trees/{NS}/families/{dt(t)}.json', fam)
    species = {'family': R(dt(t)), 'tapering': s['tapering'], 'signal_energy': s['signal_energy'], 'max_branch_radius': s['radius'],
               'lowest_branch_height': s['lowest_branch_height'], 'growth_rate': s['growth_rate'], 'leaves_properties': R(dt(t)),
               'preferred_climate': 'temperate', 'climate_tolerance': 0.9, 'primitive_sapling': R(sapling(t)),
               'lang_overrides': {'seed': SEED_NAME[t]}}
    if t != 'golden_oak':
        species['features'] = [{'name': R('tree_aura'), 'properties': {'kind': t}}]
    w(f'trees/{NS}/species/{dt(t)}.json', species)
    lp = {'primitive_leaves': R(leaves(t)), 'cell_kit': s['cell_kit'], 'smother': s['smother'], 'has_tick_particles': True}
    if t == NETHER:
        lp['fire_spread'] = 0
        lp['flammability'] = 0
    if t == ENDER:
        lp['light'] = 11   # E7: the dynamic leaves' block property (JsonPropertyApplierLists), as the original's ender leaves
    w(f'trees/{NS}/leaves_properties/{dt(t)}.json', lp)

DTBLOCK = lambda suffix: [{'id': f'{DT}:{dt(t)}_{suffix}', 'required': False} for t in TREES]
w('data/dynamictrees/tags/block/saplings.json', {'values': DTBLOCK('sapling')})
w('data/dynamictrees/tags/block/leaves.json', {'values': DTBLOCK('leaves')})
w('data/dynamictrees/tags/block/branches_that_burn.json', {'values': [{'id': f'{DT}:{dt(t)}_branch', 'required': False} for t in ('golden_oak', 'peaceful')]})
w('data/dynamictrees/tags/item/seeds.json', {'values': DTBLOCK('seed')})
w('data/dynamictrees/tags/item/branches_that_burn.json', {'values': [{'id': f'{DT}:{dt(t)}_branch', 'required': False} for t in ('golden_oak', 'peaceful')]})
# The nether and ender branches are not "that burn" (design section 2), but they must still be branches: `dynamictrees:branches` holds `#branches_that_burn`
# and the fire-proof ones, and `minecraft:logs` holds `#dynamictrees:branches`; Sable Trees' felling, tool tiers and every "is this a log" check read that chain.
w('data/dynamictrees/tags/block/branches.json', {'values': [{'id': f'{DT}:{dt(t)}_branch', 'required': False} for t in ('nether', 'ender')]})
w('data/dynamictrees/tags/item/branches.json', {'values': [{'id': f'{DT}:{dt(t)}_branch', 'required': False} for t in ('nether', 'ender')]})

DT_COND = [{'type': 'neoforge:mod_loaded', 'modid': 'dynamictrees'}]
for t in TREES:
    # branches: logs and sticks by volume
    w(f'data/{NS}/loot_table/trees/branches/{dt(t)}.json', {
        'neoforge:conditions': DT_COND, 'type': 'minecraft:block', 'random_sequence': f'{NS}:trees/branches/{dt(t)}',
        'pools': [
            {'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:item', 'name': R(log(t)),
                'functions': [{'function': 'dynamictrees:multiply_logs_count'}, {'function': 'minecraft:explosion_decay'}]}]},
            {'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:stick',
                'functions': [{'function': 'dynamictrees:multiply_sticks_count'}, {'function': 'minecraft:explosion_decay'}]}]}]})
    # leaves: the seed at the sapling chance (golden oak 1/50, the others 1/30, fortune as 1.7.10), sticks, and for the golden oak the golden apple (E1)
    leaf_pools = [
        {'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{'type': 'dynamictrees:seed_item', 'conditions': [
            SURVIVES, bonus(sapling_chances(SAPLING_BASE[t])), {'condition': 'dynamictrees:seasonal_seed_drop_chance'}]}]},
        {'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [STICKS]}]
    if t == 'golden_oak':
        leaf_pools.append({'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [
            {'type': 'minecraft:item', 'name': 'minecraft:golden_apple', 'conditions': [SURVIVES, bonus(APPLE_CHANCES)]}]})
    w(f'data/{NS}/loot_table/trees/leaves/{dt(t)}.json', {
        'neoforge:conditions': DT_COND, 'type': 'minecraft:block', 'pools': leaf_pools, 'random_sequence': f'{NS}:trees/leaves/{dt(t)}'})
    w(f'data/{NS}/loot_table/trees/voluntary/{dt(t)}.json', {
        'neoforge:conditions': DT_COND, 'type': 'minecraft:block', 'random_sequence': f'{NS}:trees/voluntary/{dt(t)}',
        'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:item', 'name': f'{DT}:{dt(t)}_seed', 'conditions': [
            {'condition': 'dynamictrees:voluntary_seed_drop_chance', 'rarity': 1.0}]}]}]})

# the built-in client resource pack (added by TBDynamicTreesPack only when Dynamic Trees is loaded): models for the blocks DT generates
PACK = 'resourcepacks/dynamictrees'
w(f'{PACK}/pack.mcmeta', {'pack': {'pack_format': 34, 'description': 'Thaumic Bases Dynamic Trees models'}})
w(f'{PACK}/assets/minecraft/atlases/blocks.json', {'sources': [
    {'type': 'dynamictrees:thick_branch_rings', 'resource': R(f'block/{log(t)}_top')} for t in TREES]})
for t in TREES:
    base = f'{PACK}/assets/{DT}'
    w(f'{base}/blockstates/{dt(t)}_branch.json', {'variants': {'': {'model': f'{DT}:block/{dt(t)}_branch'}}})
    w(f'{base}/blockstates/{dt(t)}_leaves.json', {'variants': {'': {'model': R(f'block/{leaves(t)}')}}})
    w(f'{base}/blockstates/{dt(t)}_sapling.json', {'variants': {'': {'model': f'{DT}:block/saplings/{dt(t)}'}}})
    if t == 'peaceful':   # E10: our loader wraps two DT models (plain bark; heart bark for the block at face level), see compat/dynamictrees/client
        w(f'{base}/models/block/{dt(t)}_branch.json', {'loader': R('heart_branch'), 'family': R(dt(t)),
                                                        'textures': {'bark': R(f'block/{bark(t)}'), 'bark_heart': R(f'block/{log(t)}'),
                                                                     'rings': R(f'block/{log(t)}_top')}})
    else:
        w(f'{base}/models/block/{dt(t)}_branch.json', {'loader': 'dynamictrees:thick_branch', 'family': R(dt(t)),
                                                        'textures': {'bark': R(f'block/{bark(t)}'), 'rings': R(f'block/{log(t)}_top')}})
    w(f'{base}/models/block/saplings/{dt(t)}.json', {'parent': 'dynamictrees:block/smartmodel/sapling', 'render_type': 'minecraft:cutout_mipped',
                                                      'textures': {'leaves': R(f'block/{leaves(t)}'), 'log': R(f'block/{bark(t)}')}})
    w(f'{base}/models/item/{dt(t)}_branch.json', {'parent': 'dynamictrees:item/branch',
                                                   'textures': {'bark': R(f'block/{bark(t)}'), 'rings': R(f'block/{log(t)}_top')}})
    w(f'{base}/models/item/{dt(t)}_seed.json', {'parent': 'dynamictrees:item/standard_seed', 'textures': {'layer0': R(f'block/{sapling(t)}')}})

# ---------------------------------------------------------------- the infusions (TBThaumonomicon.java:666-1003), research cells (:2226-2495)
ASPECT = {'tree': 'herba', 'plant': 'herba', 'crop': 'herba', 'heal': 'victus', 'life': 'victus', 'greed': 'desiderium', 'hunger': 'desiderium',
          'eldritch': 'alienis', 'void': 'vacuos', 'darkness': 'tenebrae', 'fire': 'ignis'}


def al(*pairs):
    d = {}
    for a, n in pairs:
        a = ASPECT.get(a, a)
        d[a] = d.get(a, 0) + n
    return list(d.items())


APPLE, GOLDEN_APPLE, SLIME, SALIS = it('minecraft:apple'), it('minecraft:golden_apple'), it('minecraft:slime_ball'), it('salis_mundus')
SHIMMER, LAMP_FERTILITY = it('shimmerleaf'), it('lamp_fertility')
CINDER, ETHEREAL, FIRE_SHARD, LAVA = it('cinderpearl'), it('ethereal_bloom'), crystal('ignis'), it('minecraft:lava_bucket')
BAL_SHARD, PEARL, NITOR = {'tag': 'c:balanced_shards'}, it('minecraft:ender_pearl'), it('nitor_yellow')

# golden oak: instability 2, plant 16 greed 64; oak sapling, 2 apples and 2 golden apples (:666)
infusion('golden_oak_sapling', 'golden_oak', al(('plant', 16), ('greed', 64)), it('minecraft:oak_sapling'),
         [APPLE, APPLE, GOLDEN_APPLE, GOLDEN_APPLE], 2, sapling('golden_oak'))
# peaceful: instability 2, tree 16 life 12 heal 6; birch sapling; slime, salis, slime, shimmerleaf, salis, lamp of fertility, salis, shimmerleaf (:954)
infusion('peaceful_sapling', 'peaceful_tree', al(('tree', 16), ('life', 12), ('heal', 6)), it('minecraft:birch_sapling'),
         [SLIME, SALIS, SLIME, SHIMMER, SALIS, LAMP_FERTILITY, SALIS, SHIMMER], 2, sapling('peaceful'))
# nether: instability 5, tree 32 nether 32 hunger 16; greatwood sapling; 4 cinderpearls, 3 fire shards, 2 ethereal blooms, a lava bucket (:971).
# `nether` is thaumadditions:infernum with Thaumic Additions or Forbidden Magic, else fire 32 (the original), in a second file.
NETHER_COMPONENTS = [CINDER, FIRE_SHARD, CINDER, ETHEREAL, CINDER, CINDER, FIRE_SHARD, LAVA, FIRE_SHARD, ETHEREAL]
# Lane ruling (2026-11-28): infernum exists whenever Thaumic Additions or Forbidden Magic (whose fallback pack defines it) is loaded; without either the
# original uses fire 32 (TBThaumonomicon.java:65-67), no x1.5.
HAS_INFERNUM = {'type': 'neoforge:or', 'values': [{'type': 'neoforge:mod_loaded', 'modid': ADDITIONS}, {'type': 'neoforge:mod_loaded', 'modid': 'forbiddenmagic'}]}
infusion('nether_sapling', 'nether_tree', al(('tree', 32), ('hunger', 16)) + [(INFERNUM, 32)], it('sapling_greatwood'), NETHER_COMPONENTS, 5,
         sapling('nether'))
p = f'data/{NS}/recipe/infusion/nether_sapling.json'
obj = r(p); obj['neoforge:conditions'] = [HAS_INFERNUM]; w(p, obj)
infusion('nether_sapling_no_infernum', 'nether_tree', al(('tree', 32), ('hunger', 16), ('fire', 32)), it('sapling_greatwood'),
         NETHER_COMPONENTS, 5, sapling('nether'))
p = f'data/{NS}/recipe/infusion/nether_sapling_no_infernum.json'
obj = r(p); obj['neoforge:conditions'] = [{'type': 'neoforge:not', 'value': HAS_INFERNUM}]; w(p, obj)
# ender: instability 7, tree 64 eldritch 24 void 16 darkness 8; silverwood sapling; 4 balanced shards, 4 ender pearls, 2 nitor, an ethereal bloom (:990)
infusion('ender_sapling', 'ender_tree', al(('tree', 64), ('eldritch', 24), ('void', 16), ('darkness', 8)), it('sapling_silverwood'),
         [BAL_SHARD, PEARL, BAL_SHARD, NITOR, PEARL, PEARL, ETHEREAL, BAL_SHARD, PEARL, BAL_SHARD, NITOR], 7, sapling('ender'))

# research: Concealed -> hidden; the original's aspects (nether = infernus = fire when Forbidden Magic is absent: ignis here, a note needs no add-on)
entry('golden_oak', -4, -16, R(sapling('golden_oak')), [R('briar'), INFUSION_ENTRY], al(('greed', 8), ('hunger', 8), ('crop', 8)),
      [R('infusion/golden_oak_sapling')], meta=['hidden'], complexity=1)
entry('peaceful_tree', -7, -16, R(sapling('peaceful')), [R('golden_oak')], al(('life', 8), ('heal', 8), ('tree', 8)),
      [R('infusion/peaceful_sapling')], meta=['hidden'], complexity=1)
entry('nether_tree', -6, -15, R(sapling('nether')), [R('golden_oak')], al(('tree', 8), ('fire', 8), ('fire', 8)),
      [R('infusion/nether_sapling'), R('infusion/nether_sapling_no_infernum')], meta=['hidden'], complexity=1)
entry('ender_tree', -6, -17, R(sapling('ender')), [R('golden_oak')], al(('tree', 8), ('eldritch', 8), ('void', 8)),
      both(R('infusion/ender_sapling')), meta=['hidden'], complexity=1)

# ---------------------------------------------------------------- aspects of the items (TBThaumonomicon.java:69-88; TC4 amounts kept)
add_item_aspects(leaves('golden_oak'), al(('plant', 1)))
add_item_aspects(leaves('peaceful'), al(('plant', 1), ('life', 1)))
add_item_aspects(leaves('nether'), al(('plant', 1), ('fire', 1)))
add_item_aspects(leaves('ender'), al(('plant', 1), ('eldritch', 1)))
add_item_aspects(log('peaceful'), al(('tree', 3), ('heal', 1), ('life', 1)))
add_item_aspects(log('nether'), al(('tree', 3), ('fire', 1), ('fire', 1)))
add_item_aspects(log('ender'), al(('tree', 3), ('eldritch', 1), ('void', 1)))
add_item_aspects(sapling('golden_oak'), al(('plant', 3), ('greed', 1)))
add_item_aspects(sapling('peaceful'), al(('plant', 3), ('life', 1)))
add_item_aspects(sapling('nether'), al(('plant', 3), ('fire', 1)))
add_item_aspects(sapling('ender'), al(('plant', 3), ('eldritch', 1)))

# The infernum variants (research notes and item aspects) live in a data pack that ThaumicBases adds, on top, only when Thaumic Additions or Forbidden Magic
# is loaded (Gadomancy's AddonAspectPacks pattern): same ids as above, which then replace the fire-only fallback. TC4 amounts: nether 1 / 8.
IPACK = 'resourcepacks/addon_infernum'
w(f'{IPACK}/pack.mcmeta', {'pack': {'pack_format': 48, 'description': 'Thaumic Bases: infernum aspects of the nether tree'}})
entry('nether_tree', -6, -15, R(sapling('nether')), [R('golden_oak')], al(('tree', 8), ('fire', 8)) + [(INFERNUM, 8)],
      [R('infusion/nether_sapling'), R('infusion/nether_sapling_no_infernum')], meta=['hidden'], complexity=1)
src = f'data/{NS}/thaumaturge/research_entry/nether_tree.json'
w(f'{IPACK}/{src}', r(src))
entry('nether_tree', -6, -15, R(sapling('nether')), [R('golden_oak')], al(('tree', 8), ('fire', 8), ('fire', 8)),
      [R('infusion/nether_sapling'), R('infusion/nether_sapling_no_infernum')], meta=['hidden'], complexity=1)
w(f'{IPACK}/data/{T}/data_maps/item/base_aspects.json', {'values': {
    R(leaves('nether')): aspects(al(('plant', 1)) + [(INFERNUM, 1)]),
    R(log('nether')): aspects(al(('tree', 3), ('fire', 1)) + [(INFERNUM, 1)]),
    R(sapling('nether')): aspects(al(('plant', 3)) + [(INFERNUM, 1)])}})

print('B6 data written')
