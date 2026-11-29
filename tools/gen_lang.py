"""Builds assets/thaumicbases/lang/en_us.json. Original text (CC BY-SA 4.0, Modbder) comes from tools/original/en_US.lang through o():
verbatim except the one spelling slip "Eldrich" (design note 3.6); port-only strings are literals. Run from the module root
(via gen_all.py, last)."""
import json, os
NS = 'thaumicbases'
old = {}
for line in open('tools/original/en_US.lang', encoding='utf-8'):
    line = line.rstrip('\r\n')
    if '=' in line and not line.startswith('#'):
        k, v = line.split('=', 1); old[k.strip()] = v
def o(k): return old[k]
def fix(t): return t.replace('Eldrich', 'Eldritch')
def join(*parts): return '<BR><BR>'.join(x for x in parts if x)
L = {}
L[f'research_category.{NS}.{NS}'] = o('tc.research_category.THAUMICBASES')
L[f'itemGroup.{NS}'] = o('tc.research_category.THAUMICBASES')

# ---------------------------------------------------------------- names
L[f'block.{NS}.tobacco'] = o('tile.tobacco.name')
L[f'item.{NS}.tobacco_seeds'] = o('item.tobaccoSeeds.name')
L[f'item.{NS}.tobacco_leaves'] = o('item.resourcetobacco_leaves.name')
L[f'item.{NS}.mortar'] = o('item.mortar.name')
L[f'item.{NS}.greatwood_pipe'] = o('item.greatwoodPipe.name')
L[f'item.{NS}.silverwood_pipe'] = o('item.silverwoodPipe.name')
for f in ['pile', 'eldritch', 'fighting', 'hunger', 'knowledge', 'mining', 'sanity', 'tainted', 'wispy']:
    L[f'item.{NS}.tobacco_{f}'] = fix(o(f'item.tobacco.tobacco_{f}.name'))

# ---------------------------------------------------------------- research: the root (pages 0, 1, 2)
def title(name, key): L[f'research.{NS}.{name}.title'] = o(f'tc.research_name.{key}')
def sub(key): return o(f'tc.research_text.{key}')

title('tobacco', 'TB.Tobacco')
L[f'research.{NS}.tobacco.stage_0'] = join(sub('TB.Tobacco'), o('tb.rec.tobacco.page.0'))
L[f'research.{NS}.tobacco.stage_1'] = join(o('tb.rec.tobacco.page.1'), o('tb.rec.tobacco.page.2'),
    'The recipes: tobacco seeds from a crucible with wheat seeds, the Pestle and Mortar, the Greatwood Smoking Pipe, and the Tobacco Pile '
    '(a mortar and the leaves, in the arcane workbench).')

# ---------------------------------------------------------------- one text page, then the recipe
ENTRIES = [
    ('tobacco_eldritch', 'TB.Tobacco.Eldritch', 'etobacco',
     'An infusion: a Tobacco Pile in the centre, an Eye of Ender and an arrow around it.'),
    ('tobacco_wispy', 'TB.Tobacco.Wispy', 'wtobacco',
     'An infusion: a Tobacco Pile in the centre, a Salis Mundus and an essentia crystal of any aspect around it.'),
    ('tobacco_angry', 'TB.Tobacco.Angry', 'atobacco', 'A crucible holding 4 aversio and 4 desiderium, with a Tobacco Pile thrown in.'),
    ('tobacco_mining', 'TB.Tobacco.Mining', 'mtobacco', 'A crucible holding 4 instrumentum and 4 motus, with a Tobacco Pile thrown in.'),
    ('tobacco_wisdom', 'TB.Tobacco.Wisdom', 'witobacco', 'A crucible holding 4 cognitio and 4 aer, with a Tobacco Pile thrown in.'),
    ('tobacco_tainted', 'TB.Tobacco.Tainted', 'ttobacco', 'A crucible holding 4 vitium and 4 cognitio, with a Tobacco Pile thrown in.'),
    ('tobacco_saturating', 'TB.Tobacco.Saturating', 'stobacco',
     'In the arcane workbench: a Tobacco Pile with pumpkin seeds, or with melon seeds.'),
    ('tobacco_sanity', 'TB.Tobacco.Sanity', 'satobacco', 'In the arcane workbench: a Tobacco Pile alone.'),
    ('silverwood_pipe', 'TB.SilverwoodPipe', 'silverPipe',
     'An infusion: a Greatwood Smoking Pipe in the centre, three Salis Mundus, four Silverwood planks and a shimmerleaf around it.'),
]
for name, key, page, recipe in ENTRIES:
    title(name, key)
    L[f'research.{NS}.{name}.stage_0'] = join(sub(key), o(f'tb.rec.{page}.page.0'))
    L[f'research.{NS}.{name}.stage_1'] = recipe

# ---------------------------------------------------------------- B2: the casting bracelets (names, research, the port's own keys)
BRACELETS = [('iron', 'Iron'), ('gold', 'Gold'), ('greatwood', 'Greatwood'), ('thaumium', 'Thaumium'), ('silverwood', 'Silverwood'),
             ('reed', 'Reed'), ('bone', 'Bone'), ('obsidian', 'Obsidian'), ('blaze', 'Blaze'), ('ice', 'Ice'), ('quartz', 'Quartz'),
             ('void', 'Void'), ('primal', 'Primal')]
RECIPE_TEXT = {
    'iron': 'In the arcane workbench: an iron cap on each upper corner, an iron ingot between them, and iron nuggets below.',
    'gold': 'In the arcane workbench: a gold cap on each upper corner, a gold ingot between them, and gold nuggets below.',
    'greatwood': 'In the arcane workbench: a gold cap on each upper corner, a greatwood log between them and one on each side below.',
    'thaumium': 'In the arcane workbench: two thaumium caps, thaumium ingots and Salis Mundus, in the shape of the band.',
    'silverwood': 'An infusion: a silverwood wand rod in the centre; around it two thaumium caps, two balanced shards, two silverwood logs '
                  'and two balanced crystal clusters.',
    'void': 'An infusion: a void ingot in the centre; around it two thaumium caps, two Salis Mundus, two void nuggets and two vacuos crystals.',
    'primal': 'An infusion: a primal charm in the centre; around it two void caps and the reed, bone, obsidian, blaze, ice and quartz bracelets.',
}
ELEMENT_OF = {'reed': 'aer', 'bone': 'perditio', 'obsidian': 'terra', 'blaze': 'ignis', 'ice': 'aqua', 'quartz': 'ordo'}
for kind, cap in BRACELETS:
    L[f'item.{NS}.{kind}_bracelet'] = o(f'item.tb.bracelet.{kind}')
    name = f'{kind}_bracelet'
    key = f'TB.Bracelet.{cap}'
    title(name, key)
    pages = [o(f'tb.rec.bracelet.{kind}.page.0')]
    if kind == 'primal':   # D1 (tb-b2-decisions.md, answer A, user 2026-11-28): the free Potency level is not built, so the sentence is cut (altered)
        pages = [pages[0].replace(" Lastly, similar to the primal staff core it will automatically add 1 level of Potency to any foci used with it.", "")]
    L[f'research.{NS}.{name}.stage_0'] = join(sub(key), pages[0])
    recipe = RECIPE_TEXT.get(kind) or (f'An infusion: the {kind} wand rod in the centre; around it two thaumium caps and two essentia crystals of '
                                       f'{ELEMENT_OF[kind]}.')
    if kind == 'iron':
        L[f'research.{NS}.{name}.stage_1'] = join(o('tb.rec.bracelet.iron.page.1'), o('tb.rec.bracelet.iron.page.2'), recipe)
    else:
        L[f'research.{NS}.{name}.stage_1'] = recipe
# ---------------------------------------------------------------- B3: thauminite and the compass
old18 = {}
for line in open('tools/original/en_US_tb18.lang', encoding='utf-8'):   # Thaumic Bases 1.8.9 (the compass), CC BY-SA 4.0
    line = line.rstrip('\r\n')
    if '=' in line and not line.startswith('#'):
        k, v = line.split('=', 1); old18[k.strip()] = v
L[f'block.{NS}.thauminite_block'] = o('tile.thauminiteBlock.name')
L[f'item.{NS}.thauminite_nugget'] = o('item.resourcenuggetthauminite.name')
L[f'item.{NS}.thauminite_ingot'] = o('item.resourcethauminite.thauminite_ingot.name')
for n, k in (('axe', 'Axe'), ('hoe', 'Hoe'), ('shovel', 'Shovel'), ('sword', 'Sword'), ('shears', 'Shears'), ('pickaxe', 'Pickaxe'),
             ('helmet', 'Helmet'), ('chestplate', 'Chest'), ('leggings', 'Legs'), ('boots', 'Boots')):
    L[f'item.{NS}.thauminite_{n}'] = o(f'item.thauminite{k}.name')
L[f'item.{NS}.wand_cap_thauminite'] = o('item.resourcethauminite.wand_cap_thauminite.name')
L['wand.thaumaturge.cap.thauminite'] = o('item.Wand.thauminite.cap')    # the host names a wand by the cap id's path
L[f'item.{NS}.thauminite_compass'] = old18['item.tb.spawnerCompass.name']
title('thauminite', 'TB.Thauminite')
L[f'research.{NS}.thauminite.stage_0'] = join(sub('TB.Thauminite'), o('tb.rec.thauminite.page.0'))
L[f'research.{NS}.thauminite.stage_1'] = ('The recipes: a crucible holding one of each primal, 8 vitreus and 2 fabrico, with a thaumium ingot thrown in, '
    'makes 8 nuggets (some of the thaumium is lost). Nine nuggets make an ingot, nine ingots a block. In the arcane workbench, ingots '
    'and sticks make the axe, hoe, shovel, sword and pickaxe, ingots alone the shears, helmet, chestplate, leggings and boots.')
title('cap_thauminite', 'CAP_thauminite')
L[f'research.{NS}.cap_thauminite.stage_0'] = join(sub('CAP_thauminite'), o('tb.rec.capthauminite.page.0'))
L[f'research.{NS}.cap_thauminite.stage_1'] = ('In the arcane workbench: thauminite nuggets across the top and on both sides of the middle row, and Salis Mundus '
    'in the centre and across the bottom.')
L[f'research.{NS}.thauminite_compass.title'] = old18['tc.research_name.TB.SpawnerCompass']
L[f'research.{NS}.thauminite_compass.stage_0'] = join(old18['tc.research_text.TB.SpawnerCompass'], old18['tb.rec.sc.page.0'])
L[f'research.{NS}.thauminite_compass.stage_1'] = ('An infusion: a Lodestone in the centre; around it four thauminite ingots, two compasses and two '
    'Salis Mundus, alternating.')
# ---------------------------------------------------------------- B4: brass bracelet and cap, crystal clusters, ukuleles (1.8.9 text)
def title18(name, key): L[f'research.{NS}.{name}.title'] = old18[f'tc.research_name.{key}']
def sub18(key): return old18[f'tc.research_text.{key}']
L[f'item.{NS}.brass_bracelet'] = old18['item.tb.bracelet.brass']
L[f'item.{NS}.wand_cap_brass'] = 'Brass Cap'                  # port-only: the original's cap was Thaumcraft 5's
L['wand.thaumaturge.cap.brass'] = 'Brass Banded'             # port-only, in the host's style
title18('brass_bracelet', 'TB.Bracelet.Brass')
L[f'research.{NS}.brass_bracelet.stage_0'] = join(sub18('TB.Bracelet.Brass'), old18['tb.rec.bracelet.brass.page.0'])
L[f'research.{NS}.brass_bracelet.stage_1'] = ('The brass cap is made in the arcane workbench from brass nuggets, in the shape of the gold cap. Then, in the arcane '
    'workbench: a brass cap on each upper corner, a greatwood log between them and one on each side below. A worn or held brass bracelet '
    'draws a little vis from the aura of the chunk, into its lowest primal, while it has room.')
for kind in ('fire', 'water', 'earth', 'air', 'order', 'entropy', 'mixed', 'tainted'):
    L[f'item.{NS}.{kind}_crystal_cluster'] = old18[f'item.tb.shardCluster.{kind}.name']
title18('crystal_clusters', 'TB.Clusters')
L[f'research.{NS}.crystal_clusters.stage_0'] = join(sub18('TB.Clusters'), old18['tb.rec.clusters.page.0'])
L[f'research.{NS}.crystal_clusters.stage_1'] = ('In the arcane workbench: a stick and six vis crystals of one aspect make a cluster of that aspect (fire, water, earth, air, '
    'order, entropy); one of each makes a mixed cluster, and six flux crystals a tainted one.')
UK = ['simple', 'knowledge', 'calming', 'electric', 'resistance', 'buffing', 'confusion', 'growth', 'love']
for i, v in enumerate(UK):
    L[f'item.{NS}.{v}_ukulele'] = old18[f'item.tb.ukulele.{i}.name']
    L[f'item.{NS}.{v}_ukulele.desc'] = old18[f'tb.ukulele.type.{v}']
L[f'item.{NS}.ukulele.cost_use'] = 'Costs %s vis per use'
L[f'item.{NS}.ukulele.cost_tick'] = 'Costs %s vis per tick'
L[f'subtitles.{NS}.ukulele.play'] = 'Ukulele plays'           # port-only: subtitle for all nine guitar.* tracks (the original had none)
title18('ukulele', 'TB.Ukulele')
L[f'research.{NS}.ukulele.stage_0'] = join(sub18('TB.Ukulele'), old18['tb.rec.ukulele.base.page.0'], old18['tb.rec.ukulele.base.page.1'])
L[f'research.{NS}.ukulele.stage_1'] = ('An infusion: a greatwood log in the centre; around it four note blocks, a jukebox, a redstone lamp, a string, two arcane ears '
    'and a warded jar. Right-click and hold to play: the notes cost nothing, the variants spend vis from the ukulele, which fills at a '
    'recharge pedestal, from a vis amulet, or slowly from the aura while it rides in your hotbar.')
UK_RES = {'knowledge': ('Knowledge', 'knowledge', 'An infusion on the Magical Ukulele: two sets of an illuminating curiosity, scribing tools and a Thaumonomicon, alternating.'),
          'calming': ('Sanity', 'sanity', 'An infusion on the Magical Ukulele: four Salis Mundus, two bath salts and two buckets of purifying fluid, alternating.'),
          'electric': ('Electric', 'electric', 'An infusion on the Magical Ukulele: two blank foci, two fire crystal blocks, two air crystal blocks, an essentia '
                       'mirror and a fire crystal cluster.'),
          'resistance': ('Resistance', 'resistance', 'An infusion on the Magical Ukulele: two primal charms and a primordial pearl.'),
          'buffing': ('Buffs', 'buffing', 'An infusion on the Magical Ukulele: two each of potions of water breathing, swiftness II, strength II and regeneration II.'),
          'confusion': ('Confusion', 'confusion', 'An infusion on the Magical Ukulele: a ghast tear, a nether wart, a fermented spider eye and an ender pearl, '
                        'with two buckets of liquid death and two arcane ears between them.'),
          'growth': ('Growth', 'growth', 'An infusion on the Magical Ukulele: two Salis Mundus, two earth vis crystals and four lamps of growth, alternating.'),
          'love': ('Love', 'live', 'An infusion on the Magical Ukulele: a golden apple, a carrot, wheat seeds and wheat, between four lamps of fertility.')}
for v, (key, page, recipe) in UK_RES.items():
    name = f'ukulele_{v}'
    title18(name, f'TB.Ukulele.{key}')
    L[f'research.{NS}.{name}.stage_0'] = join(sub18(f'TB.Ukulele.{key}'), old18[f'tb.rec.ukulele.{page}.page.0'])
    L[f'research.{NS}.{name}.stage_1'] = recipe
L[f'item.{NS}.casting_bracelet.desc'] = 'Worn or in the shield slot: cast key (V) casts. In hand: a wand'
L[f'item.{NS}.casting_bracelet.volley'] = 'Casts instant spells ten at once, at triple cooldown'
L[f'key.categories.{NS}'] = 'Thaumic Bases'
L[f'key.{NS}.bracelet_cast'] = 'Cast from bracelet'
L[f'message.{NS}.bracelet_no_focus'] = 'Your bracelet holds no focus'

# ---------------------------------------------------------------- B5a: decor blocks, slabs, alchemy research (1.3 text; the recipe lines are the port's)
DECOR_NAMES = {'quicksilver_block': 'quicksilverBlock', 'quicksilver_brick': 'quicksilverBrick', 'salis_mundus_block': 'salisMundusBlock',
               'gold_etched_obsidian': 'eldritchArk', 'iron_framed_greatwood': 'ironGreatwood', 'ancient_cobblestone': 'TBoldCobblestone',
               'ancient_mossy_cobblestone': 'TBoldCobblestoneMossy', 'ancient_gravel': 'TBoldGravel', 'ancient_bricks': 'TBoldBricks',
               'ancient_lapis_block': 'TBoldLapis', 'ancient_iron_block': 'TBoldIron', 'ancient_gold_block': 'TBoldGold',
               'ancient_diamond_block': 'TBoldDiamond'}
for block, key in DECOR_NAMES.items():
    L[f'block.{NS}.{block}'] = o(f'tile.{key}.name')
SLAB_KEYS = {'gold_etched_obsidian_slab': 'eldritchArk', 'ancient_brick_slab': 'TBoldBricks', 'ancient_cobblestone_slab': 'TBoldCobblestone',
             'ancient_mossy_cobblestone_slab': 'TBoldCobblestoneMossy', 'ancient_diamond_slab': 'TBoldDiamond', 'ancient_gold_slab': 'TBoldGold',
             'ancient_iron_slab': 'TBoldIron', 'ancient_lapis_slab': 'TBoldLapis'}
for block, key in SLAB_KEYS.items():
    L[f'block.{NS}.{block}'] = o(f'tile.tb.slab.tile.{key}.name')
for kind in ('air', 'fire', 'water', 'earth', 'order', 'entropy', 'mixed', 'tainted'):
    L[f'block.{NS}.{kind}_crystal_block'] = o(f'tile.crystalBlock{kind}.name')
    L[f'block.{NS}.{kind}_crystal_slab'] = o(f'tile.tb.crystalslab.{kind}.name')
ALCH_RES = [
    ('deco_blocks', 'DecoBlocks', 'decoBlocks',
     'Everything here is made in the ordinary crafting grid, except the ancient blocks. Nine quicksilver make a block of it, four blocks make four '
     'bricks. Gold nuggets around obsidian make Gold Etched Obsidian; iron nuggets around greatwood planks make Iron Framed Greatwood (five each). '
     'In the arcane workbench, for one vis of entropy, six vanilla blocks in two columns make six ancient ones: cobblestone, gravel, mossy cobblestone, '
     'iron, diamond, lapis or gold blocks, or bricks. Three of any of these, of the etched obsidian or of a crystal block in a row make six slabs.'),
    ('advanced_entropy', 'AdvancedEntropy', 'advEntr',
     'A crucible holding 1 perditio breaks wool into 3 string, sandstone into 3 sand and a blaze rod into 3 blaze powder.'),
    ('alchemy_restoration', 'AlchemyRestoration', 'alcRest',
     'A crucible holding 1 ordo turns any stone bricks into chiseled stone bricks and gravel into cobblestone; ice becomes packed ice with 1 terra.'),
    ('backprocessing', 'Backprocessing', 'backProc',
     'In a crucible: blaze powder becomes a blaze rod (6 ordo, 3 ignis, 2 praecantatio, 8 fabrico, 6 permutatio, 3 potentia), bone meal a bone '
     '(2 ordo, 6 sensus, 2 fabrico, 1 permutatio, 4 mortuus), sugar sugar cane (1 ordo, 2 victus) and green dye a cactus (1 ordo, 2 victus, 1 terra).'),
    ('master_entropy', 'MasterEntropy', 'mastEntr',
     'A crucible holding 1 perditio and 1 fabrico now gives 4 string from wool, 4 sand from sandstone and 4 blaze powder from a blaze rod.'),
    ('strong_entropy', 'StrongEntropy', 'strEntr',
     'A crucible holding 1 perditio breaks glass or gravel into sand, and iron bars into 3 iron nuggets.'),
    ('simple_duplication', 'SimpleDublication', 'simDup',
     'A crucible holding 1 aversio doubles an arrow, 1 gelum a snowball, and 1 machina with 1 potentia a piece of redstone dust.'),
    ('amber', 'Amber', 'amber', 'A crucible holding 2 vinculum turns a spruce sapling into amber.'),
    ('quicksilver', 'Quicksilver', 'cinnabar',
     'A crucible holding 1 ordo and 1 mortuus turns a silverwood log into 3 quicksilver.'),
    ('salis_duplication', 'SM', 'sm',
     'A crucible holding 2 of each primal and 3 praecantatio turns one Salis Mundus into two.'),
    ('salis_block', 'SMB', 'smb',
     'In the arcane workbench: nine Salis Mundus and 1 vis of each primal make a Salis Mundus Block (a stabiliser for the infusion altar). '
     'A block alone makes nine Salis Mundus again, in the ordinary crafting grid.'),
    ('ore_destruction', 'OreDestruction', 'oreDestr',
     'A crucible holding 2 perditio, 1 praecantatio and 3 of the primal of a vis crystal cluster turns the cluster (kept whole, with Silk Touch) into '
     '8 essentia crystals of that primal.'),
    ('crystal_blocks', 'CrystalBlocks', 'cBlocks',
     'A crucible holding 1 of each primal, 2 fabrico and 2 more of the cluster\'s own primal (a mixed cluster: 1 more of each primal) turns a crystal '
     'cluster into a crystal block of its kind, light level 7. With 2 vitium added, any of the clusters becomes a Tainted Crystal Block. '
     'Every crystal block, and every crystal slab (three blocks make six), stabilises the infusion altar.'),
]
for name, key, page, recipe in ALCH_RES:
    title(name, f'TB.{key}')
    L[f'research.{NS}.{name}.stage_0'] = join(sub(f'TB.{key}'), o(f'tb.rec.{page}.page.0'))
    L[f'research.{NS}.{name}.stage_1'] = recipe
# Deco Blocks has one stage: its recipe text follows the original's page on the same page
L[f'research.{NS}.deco_blocks.stage_0'] = join(sub('TB.DecoBlocks'), o('tb.rec.decoBlocks.page.0'), ALCH_RES[0][3])
del L[f'research.{NS}.deco_blocks.stage_1']

# ---------------------------------------------------------------- B5b: plants, fragments, syrup, pyrofluid
for block, key in {'plax': 'plax', 'metalleat': 'metalleat', 'lazullia': 'lazullia', 'lucrite': 'lucrite', 'void_crop': 'voidPlant', 'sweed': 'sweed',
                   'glieonia': 'glieonia', 'primal_shroom': 'ashroom', 'knose': 'knose', 'aurelia': 'aurelia', 'aurelia_petal': 'aureliaPetal',
                   'flaxium': 'flaxium', 'briar': 'briar', 'rainbow_cactus': 'rainbowCactus', 'redlon_stem': 'redlonStem', 'redlon_stem_attached': 'redlonStem', 'pyrofluid': 'pyrofluid'}.items():
    L[f'block.{NS}.{block}'] = o(f'tile.{key}.name')
for item, key in {'plax_seeds': 'plaxSeeds', 'metalleat_seeds': 'metalleatSeeds', 'lucrite_seeds': 'lucriteSeeds', 'knose_sprout': 'knoseSeed',
                  'sweed_seeds': 'sweedSeeds', 'lazullia_seeds': 'lazulliaSeeds', 'redlon_seeds': 'redlonSeeds', 'glieonia_seeds': 'glieoniaSeed',
                  'void_seeds': 'voidSeed', 'briar_seedbag': 'resourcebriar_seedbag', 'aurelia_petal': 'resourceaurelia_petal',
                  'rosehip_syrup': 'rosehipSyrup', 'pyrofluid_bucket': 'pyrofluidBucket'}.items():
    L[f'item.{NS}.{item}'] = o(f'item.{key}.name')
for kind, key in {'air': 'air', 'fire': 'fire', 'water': 'aqua', 'earth': 'terra', 'order': 'order', 'entropy': 'entropy', 'mixed': 'mixed',
                  'tainted': 'tainted'}.items():
    L[f'item.{NS}.{kind}_fragment'] = o(f'item.knoseFragment.{key}.name')
L[f'item.{NS}.fragment.tooltip'] = o('tb.txt.knoseFragment')
PLANT_RES = [   # entry, key, page keys, the port's recipe line
    ('basic_plants', 'BasicPlants', ['basicPlants.page.0'], 'A crucible holding 2 motus and 1 victus turns grass or a fern into Sweed Seeds. Sweed grows on grass or dirt, and spreads.'),
    ('plax', 'Plax', ['plax.page.0'], 'A crucible holding 4 fabrico turns wheat seeds into Plax Seeds. Plax grows on farmland and gives 3 string.'),
    ('briar', 'Briar', ['briar.page.0'],
     'A crucible holding 8 victus and 4 herba turns a rose bush into a Briar. In the arcane workbench: a phial, '
     'a Briar Seed Bag and sugar make Rosehip Syrup; it removes harmful effects and lowers six of the Thaumaturge ones by a level.'),
    ('aurelia', 'Aurelia', ['aurelia.page.0', 'aurelia.page.1'],
     'A crucible holding 8 herba, 2 alienis and 2 auram turns a pink tulip into an Aurelia. It opens under a full moon with a clear sky and drops petals nearby.'),
    ('knose', 'Knose', ['knose.page.0', 'knose.page.1'],
     'A crucible holding 16 cognitio, 8 victus and 2 potentia turns a rose bush into a Rosa Mysteria sprout; it grows only on a crystal block, and the kind of '
     'block gives the kind of fragment. A crucible holding 1 ordo and 1 permutatio washes a fragment into an Illuminating Curiosity.'),
    ('primal_shroom', 'Ashroom', ['ashroom.page.0'], 'A crucible holding 4 perditio and 2 herba turns a vishroom into a Primal Shroom.'),
    ('glieonia', 'Glieonia', ['glieonia.page.0'], 'A crucible holding 8 lux, 6 praecantatio and 4 victus turns an azure bluet into Glieonia Seeds.'),
    ('flaxium', 'Flaxium', ['flaxium.page.0'], 'A crucible holding 1 perditio and 2 praecantatio turns an allium into a Fluxium.'),
    ('metalleat', 'Metalleat', ['metalleat.page.0'], 'A crucible holding 4 ordo, 12 metallum and 4 victus turns wheat seeds into Metalleat Seeds.'),
    ('lazullia', 'Lazullia', ['lazullia.page.0'], 'A crucible holding 12 sensus and 3 desiderium turns wheat seeds into Lazullia Seeds.'),
    ('rainbow_cacti', 'RainbowCacti', ['rainCacti.page.0'], 'A crucible holding 24 permutatio and 6 sensus turns a cactus into a Rainbow Cactus.'),
    ('lucrite', 'Lucrite', ['lucrite.page.0'],
     'A crucible holding 16 desiderium and 4 victus turns a carrot into Lucrite Seeds. It grows on farmland over a Salis Mundus Block.'),
    ('redlon', 'Redlon', ['redlon.page.0'], 'A crucible holding 16 machina and 16 potentia turns melon seeds into Redlon Seeds.'),
    ('void_seed', 'VoidSeed', ['voidSeed.page.0'],
     'An infusion: a void seed in the centre; around it wheat, pumpkin and melon seeds, a poisonous potato, a carrot and a nether wart.'),
    ('pyrofluid', 'Pyrofluid', ['pyrofluid.page.0'], 'A crucible holding 24 ignis and 8 praecantatio turns a bucket of lava into a Bucket of Pyrofluid.'),
]
for name, key, pages, recipe in PLANT_RES:
    title(name, f'TB.{key}')
    L[f'research.{NS}.{name}.stage_0'] = join(sub(f'TB.{key}'), *[o(f'tb.rec.{p}') for p in pages])
    L[f'research.{NS}.{name}.stage_1'] = recipe

# ---------------------------------------------------------------- B6: the four trees and their wood (1.3 names, 1.8.9 wood names; the port's recipe lines)
TREE_KEYS = {   # tree: (sapling key, log key, leaves key, planks key (1.8.9), research key, page key)
    'golden_oak': ('goldenOakSapling', None, 'goldenOakLeaves', 'goldenOakPlanks', 'GoldenOak', 'goldenOak'),
    'peaceful': ('peacefullTreeSapling', 'peacefullTreeLog', 'peacefullTreeLeaves', 'peacefullTreePlanks', 'PeacefulSapling', 'peacefulTree'),
    'nether': ('netherTreeSapling', 'netherTreeLog', 'netherTreeLeaves', 'netherTreePlanks', 'NetherSapling', 'netherTree'),
    'ender': ('enderTreeSapling', 'enderTreeLog', 'enderTreeLeaves', 'enderTreePlanks', 'EnderSapling', 'enderTree'),
}
TREE_RES = {'golden_oak': 'golden_oak', 'peaceful': 'peaceful_tree', 'nether': 'nether_tree', 'ender': 'ender_tree'}
TREE_RECIPE = {
    'golden_oak': 'An infusion: an oak sapling in the centre; around it two apples and two golden apples.',
    'peaceful': 'An infusion: a birch sapling in the centre; around it two slime balls, three Salis Mundus, two shimmerleaf and a Lamp of Fertility.',
    'nether': 'An infusion: a greatwood sapling in the centre; around it four cinderpearls, three fire crystals, two ethereal blooms and a bucket of lava. '
              'The essentia is infernum with Thaumic Additions or Forbidden Magic, else 32 ignis.',
    'ender': 'An infusion: a silverwood sapling in the centre; around it four balanced shards, four ender pearls, two nitor and an ethereal bloom.',
}
for tree, (sap, lg, lv, pl, res, page) in TREE_KEYS.items():
    L[f'block.{NS}.{tree}_sapling'] = o(f'tile.{sap}.name')
    L[f'block.{NS}.{tree}_leaves'] = o(f'tile.{lv}.name')
    L[f'block.{NS}.{tree}_log'] = old18['tile.goldenTreeLog.name'] if lg is None else o(f'tile.{lg}.name')
    L[f'block.{NS}.{tree}_planks'] = old18[f'tile.{pl}.name'].replace('Peacefull', 'Peaceful')   # the 1.8.9 text spells it "Peacefull"
    L[f'block.{NS}.{tree}_slab'] = old18[f'tile.tb.woodSlab.{pl}.name'].replace('Peacefull', 'Peaceful')
    title(TREE_RES[tree], f'TB.{res}')
    L[f'research.{NS}.{TREE_RES[tree]}.stage_0'] = join(sub(f'TB.{res}'), o(f'tb.rec.{page}.page.0'))
    L[f'research.{NS}.{TREE_RES[tree]}.stage_1'] = TREE_RECIPE[tree]
    # the blocks Dynamic Trees generates for the species (the host does the same for greatwood: its keys are the host's own text)
    name = old18['tile.goldenTreeLog.name'].replace(' Wood', '') if lg is None else o(f'tile.{lg}.name').replace(' Wood', '')
    L[f'block.dynamictrees.tb_{tree}_branch'] = f'{name} Tree'
    L[f'block.dynamictrees.tb_{tree}_leaves'] = o(f'tile.{lv}.name')
    L[f'block.dynamictrees.tb_{tree}_sapling'] = o(f'tile.{sap}.name')
    L[f'item.dynamictrees.tb_{tree}_branch'] = f'{name} Tree'
    L[f'item.dynamictrees.tb_{tree}_seed'] = f'{name} Seed'

out = f'src/main/resources/assets/{NS}/lang/en_us.json'
os.makedirs(os.path.dirname(out), exist_ok=True)
json.dump(dict(sorted(L.items())), open(out, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
print(len(L), 'keys')
