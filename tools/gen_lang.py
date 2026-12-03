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
     'An infusion: a Tobacco Pile in the center, an Eye of Ender and an arrow around it.'),
    ('tobacco_wispy', 'TB.Tobacco.Wispy', 'wtobacco',
     'An infusion: a Tobacco Pile in the center, a Salis Mundus and an essentia crystal of any aspect around it.'),
    ('tobacco_angry', 'TB.Tobacco.Angry', 'atobacco', 'A crucible holding four aversio and four desiderium, with a Tobacco Pile thrown in.'),
    ('tobacco_mining', 'TB.Tobacco.Mining', 'mtobacco', 'A crucible holding four instrumentum and four motus, with a Tobacco Pile thrown in.'),
    ('tobacco_wisdom', 'TB.Tobacco.Wisdom', 'witobacco', 'A crucible holding four cognitio and four aer, with a Tobacco Pile thrown in.'),
    ('tobacco_tainted', 'TB.Tobacco.Tainted', 'ttobacco', 'A crucible holding four vitium and four cognitio, with a Tobacco Pile thrown in.'),
    ('tobacco_saturating', 'TB.Tobacco.Saturating', 'stobacco',
     'In the arcane workbench: a Tobacco Pile with pumpkin seeds, or with melon seeds.'),
    ('tobacco_sanity', 'TB.Tobacco.Sanity', 'satobacco', 'In the arcane workbench: a Tobacco Pile alone.'),
    ('silverwood_pipe', 'TB.SilverwoodPipe', 'silverPipe',
     'An infusion: a Greatwood Smoking Pipe in the center, three Salis Mundus, four Silverwood planks and a shimmerleaf around it.'),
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
    'silverwood': 'An infusion: a silverwood wand rod in the center; around it two thaumium caps, two balanced shards, two silverwood logs '
                  'and two balanced crystal clusters.',
    'void': 'An infusion: a void ingot in the center; around it two thaumium caps, two Salis Mundus, two void nuggets and two vacuos crystals.',
    'primal': 'An infusion: a primal charm in the center; around it two void caps and the reed, bone, obsidian, blaze, ice and quartz bracelets.',
}
ELEMENT_OF = {'reed': 'aer', 'bone': 'perditio', 'obsidian': 'terra', 'blaze': 'ignis', 'ice': 'aqua', 'quartz': 'ordo'}
for kind, cap in BRACELETS:
    L[f'item.{NS}.{kind}_bracelet'] = o(f'item.tb.bracelet.{kind}')
    # The host names a wand from its rod id's path; a bracelet rod is virtual (no item), but the rod registry
    # is public, so give it a name instead of printing the raw key.
    L[f'wand.thaumaturge.rod.bracelet_{kind}'] = 'Bracelet'
    name = f'{kind}_bracelet'
    key = f'TB.Bracelet.{cap}'
    title(name, key)
    pages = [o(f'tb.rec.bracelet.{kind}.page.0')]
    if kind == 'primal':   # D1 (tb-b2-decisions.md, answer A, user 2026-11-28): the free Potency level is not built, so the sentence is cut (altered)
        pages = [pages[0].replace(" Lastly, similar to the primal staff core it will automatically add 1 level of Potency to any foci used with it.", "")]
    L[f'research.{NS}.{name}.stage_0'] = join(sub(key), pages[0])
    recipe = RECIPE_TEXT.get(kind) or (f'An infusion: the {kind} wand rod in the center; around it two thaumium caps and two essentia crystals of '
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
L[f'research.{NS}.thauminite.stage_1'] = ('The recipes: a crucible holding one of each primal, eight vitreus and two fabrico, with a thaumium ingot thrown in, '
    'makes eight nuggets (some of the thaumium is lost). Nine nuggets make an ingot, nine ingots a block. In the arcane workbench, ingots '
    'and sticks make the axe, hoe, shovel, sword and pickaxe, ingots alone the shears, helmet, chestplate, leggings and boots.')
title('cap_thauminite', 'CAP_thauminite')
L[f'research.{NS}.cap_thauminite.stage_0'] = join(sub('CAP_thauminite'), o('tb.rec.capthauminite.page.0'))
L[f'research.{NS}.cap_thauminite.stage_1'] = ('In the arcane workbench: thauminite nuggets across the top and on both sides of the middle row, and Salis Mundus '
    'in the center and across the bottom.')
L[f'research.{NS}.thauminite_compass.title'] = old18['tc.research_name.TB.SpawnerCompass']
L[f'research.{NS}.thauminite_compass.stage_0'] = join(old18['tc.research_text.TB.SpawnerCompass'], old18['tb.rec.sc.page.0'])
L[f'research.{NS}.thauminite_compass.stage_1'] = ('An infusion: a Lodestone in the center; around it four thauminite ingots, two compasses and two '
    'Salis Mundus, alternating.')
# ---------------------------------------------------------------- B4: brass bracelet and cap, crystal clusters, ukuleles (1.8.9 text)
def title18(name, key): L[f'research.{NS}.{name}.title'] = old18[f'tc.research_name.{key}']
def sub18(key): return old18[f'tc.research_text.{key}']
L[f'item.{NS}.brass_bracelet'] = old18['item.tb.bracelet.brass']
L[f'item.{NS}.wand_cap_brass'] = 'Brass Cap'                  # port-only: the original's cap was Thaumcraft 5's
L['wand.thaumaturge.cap.brass'] = 'Brass Banded'             # port-only, in the host's style
L['wand.thaumaturge.rod.bracelet_brass'] = 'Bracelet'        # the host names a wand from its rod id's path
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
L[f'item.{NS}.simple_ukulele'] = old18['item.tb.ukulele.0.name']
# U-2: one ukulele, its song from the bracelet's focus; the original's "simplest one" line read oddly (user, 2026-12-01, card "Bracelet hums")
L[f'item.{NS}.simple_ukulele.desc'] = 'It plays whatever song your bracelet hums'
# U-2: one ukulele; the eight variant items are gone
L[f'message.{NS}.song_needs_ukulele'] = 'Songs can only be cast while playing the Magical Ukulele'
L[f'message.{NS}.no_charge_while_playing'] = 'You cannot hold a charge while playing'
L[f'message.{NS}.graft_too_complex'] = 'The two foci together are too intricate to play as one spell'
L[f'subtitles.{NS}.ukulele.play'] = 'Ukulele plays'           # port-only: subtitle for all nine guitar.* tracks (the original had none)
L[f'subtitles.{NS}.ukulele.cast'] = 'Ukulele strums'       # port-only: the graft cast's accent (guitar.cast.*)
L[f'subtitles.{NS}.ukulele.channel'] = 'Ukulele shimmers'  # port-only: the channelled cast's tremolo (guitar.channel.*)
title18('ukulele', 'TB.Ukulele')
L[f'research.{NS}.ukulele.stage_0'] = join(sub18('TB.Ukulele'), old18['tb.rec.ukulele.base.page.0'], old18['tb.rec.ukulele.base.page.1'])
L[f'research.{NS}.ukulele.stage_1'] = ('An infusion: a greatwood log in the center; around it four note blocks, a jukebox, a redstone lamp, a string, two arcane ears '
    'and a warded jar.<BR><BR>'
    'You have found how it is played. You hold it in your off hand and keep the right mouse button down; if a bracelet is in your main hand, it lets the '
    'click through to the ukulele. That bracelet is your strumming bracelet, and its focus decides the song. Every song in it is played again and again '
    'around you, each at its own pace. Anything else in it does nothing while you merely play, and a ukulele with no song in the bracelet plays for '
    'free. A song can only be played on the ukulele, for you have tried to cast one any other way and it would not come.<BR><BR>'
    'The ukulele holds 300 vis, just as a wand does. While you play, the spells and songs you cast draw on it first and on the strumming bracelet '
    'for the rest, and the songs among them cost a quarter less while the ukulele pays. You have found three ways to fill it: on a recharge '
    'pedestal, from a vis amulet, or slowly from the aura while it rides in your pack.<BR><BR>'
    'Then you wore a second bracelet on the wrist, in a charm slot, and it turned out to be the ukulele\'s headstock. While you '
    'play, press the cast key (V) and the spell in the focus of the worn bracelet leaves the headstock, flying where you look, but it carries the '
    'songs of your strumming focus instead of its own effects. A spell that casts at once casts once, and your strumming bracelet must then rest; '
    'a spell that is channeled goes on for as long as you hold V. A charged spell cannot be held while you play. Without a worn bracelet, V casts '
    'the spell of your strumming focus. Take care, for two foci together may be too intricate for the music, and then nothing is cast.')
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
# U-2 part 2: the infusions are gone, so the original sentences that describe infusing the ukulele are dropped (the flavour and effect
# sentences stay; U-1's song paragraph is added by gen_u1.py). Original CC BY-SA text, altered.
UK_DROP = {'knowledge': ['This infusion makes everyone hearing the ukulele to start thinking.'],
           'calming': ['This infusion of the ukulele calms the mids of everyone hearing it, therefore reducing their warp level and giving them a long lasting warp ward effect.'],
           'electric': ["You have infused your guitar with all sorts of 'electric' things."],
           'resistance': ['This infusion seems to be the best you have achieved so far.'],
           'buffing': ['By infusing the ukulele with all sorts of potions you have managed to create a very interesting effect.'],
           'confusion': ['By infusing the ukulele with all sorts of dark twisted things you have managed to alter the music it plays.'],
           'growth': ['This infusion causes plants in a huge range around you to hear you playing and start growing faster, similar to lamp of growth.'],
           'love': ['This infusion makes a very interesting effect on the animals - they will start falling in love with eachother while they are hearing the song of this ukulele.']}
def uk_page(v, text):
    for s in UK_DROP[v]:
        assert s in text, (v, s)
        text = text.replace(s, '')
    return text.strip()
for v, (key, page, recipe) in UK_RES.items():
    name = f'ukulele_{v}'
    title18(name, f'TB.Ukulele.{key}')
    L[f'research.{NS}.{name}.stage_0'] = join(sub18(f'TB.Ukulele.{key}'), uk_page(v, old18[f'tb.rec.ukulele.{page}.page.0']))
L[f'item.{NS}.casting_bracelet.desc'] = 'Worn or in the shield slot, it casts at a key (V); held, it is a wand. While you play, it is the ukulele\'s headstock'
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
     'In the arcane workbench, for one vis of entropy, six ordinary blocks in two columns make six ancient ones: cobblestone, gravel, mossy cobblestone, '
     'iron, diamond, lapis or gold blocks, or bricks. Three of any of these, of the etched obsidian or of a crystal block in a row make six slabs.'),
    ('advanced_entropy', 'AdvancedEntropy', 'advEntr',
     'A crucible holding one perditio breaks wool into three string, sandstone into three sand and a blaze rod into three blaze powder.'),
    ('alchemy_restoration', 'AlchemyRestoration', 'alcRest',
     'A crucible holding one ordo turns any stone bricks into chiseled stone bricks and gravel into cobblestone; ice becomes packed ice with one terra.'),
    ('backprocessing', 'Backprocessing', 'backProc',
     'In a crucible: blaze powder becomes a blaze rod (six ordo, three ignis, two praecantatio, eight fabrico, six permutatio, three potentia), bone meal a bone '
     '(two ordo, six sensus, two fabrico, one permutatio, four mortuus), sugar sugar cane (one ordo, two victus) and green dye a cactus (one ordo, two victus, one terra).'),
    ('master_entropy', 'MasterEntropy', 'mastEntr',
     'A crucible holding one perditio and one fabrico now gives four string from wool, four sand from sandstone and four blaze powder from a blaze rod.'),
    ('strong_entropy', 'StrongEntropy', 'strEntr',
     'A crucible holding one perditio breaks glass or gravel into sand, and iron bars into three iron nuggets.'),
    ('simple_duplication', 'SimpleDublication', 'simDup',
     'A crucible holding one aversio doubles an arrow, one gelum a snowball, and one machina with one potentia a piece of redstone dust.'),
    ('amber', 'Amber', 'amber', 'A crucible holding two vinculum turns a spruce sapling into amber.'),
    ('quicksilver', 'Quicksilver', 'cinnabar',
     'A crucible holding one ordo and one mortuus turns a silverwood log into three quicksilver.'),
    ('salis_duplication', 'SM', 'sm',
     'A crucible holding two of each primal and three praecantatio turns one Salis Mundus into two.'),
    ('salis_block', 'SMB', 'smb',
     'In the arcane workbench: nine Salis Mundus and one vis of each primal make a Salis Mundus Block (a stabilizer for the infusion altar). '
     'A block alone makes nine Salis Mundus again, in the ordinary crafting grid.'),
    ('ore_destruction', 'OreDestruction', 'oreDestr',
     'A crucible holding two perditio, one praecantatio and three of the primal of a vis crystal cluster turns the cluster (kept whole, with Silk Touch) into '
     'eight essentia crystals of that primal.'),
    ('crystal_blocks', 'CrystalBlocks', 'cBlocks',
     'A crucible holding one of each primal, two fabrico and two more of the cluster\'s own primal (a mixed cluster: one more of each primal) turns a crystal '
     'cluster into a crystal block of its kind, light level seven. With two vitium added, any of the clusters becomes a Tainted Crystal Block. '
     'Every crystal block, and every crystal slab (three blocks make six), stabilizes the infusion altar.'),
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
    ('basic_plants', 'BasicPlants', ['basicPlants.page.0'], 'A crucible holding two motus and one victus turns grass or a fern into Sweed Seeds. Sweed grows on grass or dirt, and spreads.'),
    ('plax', 'Plax', ['plax.page.0'], 'A crucible holding four fabrico turns wheat seeds into Plax Seeds. Plax grows on farmland and gives three string.'),
    ('briar', 'Briar', ['briar.page.0'],
     'A crucible holding eight victus and four herba turns a rose bush into a Briar. In the arcane workbench: a phial, '
     'a Briar Seed Bag and sugar make Rosehip Syrup; it removes harmful effects and lowers six of the Thaumaturge ones by a level.'),
    ('aurelia', 'Aurelia', ['aurelia.page.0', 'aurelia.page.1'],
     'A crucible holding eight herba, two alienis and two auram turns a pink tulip into an Aurelia. It opens under a full moon with a clear sky and drops petals nearby.'),
    ('knose', 'Knose', ['knose.page.0', 'knose.page.1'],
     'A crucible holding 16 cognitio, eight victus and two potentia turns a rose bush into a Rosa Mysteria sprout; it grows only on a crystal block, and the kind of '
     'block gives the kind of fragment. A crucible holding one ordo and one permutatio washes a fragment into an Illuminating Curiosity.'),
    ('primal_shroom', 'Ashroom', ['ashroom.page.0'], 'A crucible holding four perditio and two herba turns a vishroom into a Primal Shroom.'),
    ('glieonia', 'Glieonia', ['glieonia.page.0'], 'A crucible holding eight lux, six praecantatio and four victus turns an azure bluet into Glieonia Seeds.'),
    ('flaxium', 'Flaxium', ['flaxium.page.0'], 'A crucible holding one perditio and two praecantatio turns an allium into a Fluxium.'),
    ('metalleat', 'Metalleat', ['metalleat.page.0'], 'A crucible holding four ordo, twelve metallum and four victus turns wheat seeds into Metalleat Seeds.'),
    ('lazullia', 'Lazullia', ['lazullia.page.0'], 'A crucible holding twelve sensus and three desiderium turns wheat seeds into Lazullia Seeds.'),
    ('rainbow_cacti', 'RainbowCacti', ['rainCacti.page.0'], 'A crucible holding 24 permutatio and six sensus turns a cactus into a Rainbow Cactus.'),
    ('lucrite', 'Lucrite', ['lucrite.page.0'],
     'A crucible holding 16 desiderium and four victus turns a carrot into Lucrite Seeds. It grows on farmland over a Salis Mundus Block.'),
    ('redlon', 'Redlon', ['redlon.page.0'], 'A crucible holding 16 machina and 16 potentia turns melon seeds into Redlon Seeds.'),
    ('void_seed', 'VoidSeed', ['voidSeed.page.0'],
     'An infusion: a void seed in the center; around it wheat, pumpkin and melon seeds, a poisonous potato, a carrot and a nether wart.'),
    ('pyrofluid', 'Pyrofluid', ['pyrofluid.page.0'], 'A crucible holding 24 ignis and eight praecantatio turns a bucket of lava into a Bucket of Pyrofluid.'),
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
    'golden_oak': 'An infusion: an oak sapling in the center; around it two apples and two golden apples.',
    'peaceful': 'An infusion: a birch sapling in the center; around it two slime balls, three Salis Mundus, two shimmerleaf and a Lamp of Fertility.',
    'nether': 'An infusion: a greatwood sapling in the center; around it four cinderpearls, three fire crystals, two ethereal blooms and a bucket of lava. '
              'The essentia is infernum with Thaumic Additions or Forbidden Magic, else 32 ignis.',
    'ender': 'An infusion: a silverwood sapling in the center; around it four balanced shards, four ender pearls, two nitor and an ethereal bloom.',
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

# ---------------------------------------------------------------- B7 part A: fire, spikes, bloody robes, void tools, the Crying Obelisk
L[f'block.{NS}.campfire'] = o('tile.tb.campfire.name')
L[f'block.{NS}.brazier'] = o('tile.tb.brazier.name')
for k in ('iron', 'thaumic', 'void'):
    L[f'block.{NS}.{k}_spikes'] = o(f'tile.spike{k}.name')
L[f'block.{NS}.crying_obelisk'] = 'Crying Obelisk'   # D11 (user): the original's "Crying Obsidian" clashes with vanilla's block
L[f'item.{NS}.bloody_fabric'] = o('item.resourcebloodycloth.name')
L[f'item.{NS}.bloody_robe'] = o('item.bloodyChest.name')
L[f'item.{NS}.bloody_leggings'] = o('item.bloodyLegs.name')
L[f'item.{NS}.bloody_boots'] = o('item.bloodyBoots.name')
L[f'item.{NS}.void_shears'] = o('item.tb.voidShears.name')
L[f'item.{NS}.void_flint_and_steel'] = o('item.tb.voidFAS.name')
L[f'message.{NS}.spawn_set'] = o('tb.txt.spawnSet')
L[f'subtitles.{NS}.fire.loop'] = 'Fire crackles'
B7 = [   # (entry, original research key, page key, the port's recipe line)
    ('campfire', 'TB.Campfire', 'campfire',
     'In the arcane workbench: sticks across the top, cobblestone either side of a piece of coal or charcoal, gravel across the bottom.'),
    ('brazier', 'TB.Brazier', 'brazier',
     'In the arcane workbench: coal between two arcane stone slabs, an arcane stone block under it, three arcane stone slabs along the bottom.'),
    ('iron_spikes', 'TB.Spike.Iron', 'spikeIron',
     'In the arcane workbench: iron nuggets and iron ingots around a heavy weighted pressure plate. A crucible holding one ordo turns Bloody Enchanted '
     'Fabric back into Enchanted Fabric.'),
    ('thaumic_spikes', 'TB.Spike.Thaumic', 'spikeThaumic', 'In the arcane workbench: thaumium nuggets and thaumium ingots around an iron spike.'),
    ('void_spikes', 'TB.Spike.Void', 'spikeVoid', 'In the arcane workbench: void metal nuggets and void metal ingots around a thaumic spike.'),
    ('bloody_robes', 'TB.BloodyRobes', 'bloodyRobes',
     'In the arcane workbench, from Bloody Enchanted Fabric: the robe, the leggings and the boots, each in the usual shape.'),
]
for name, key, page, recipe in B7:
    title(name, key)
    L[f'research.{NS}.{name}.stage_0'] = join(sub(key), o(f'tb.rec.{page}.page.0'))
    L[f'research.{NS}.{name}.stage_1'] = recipe
# the obelisk: D11 renames it in the research title too; the original's subtitle "Never implemented" is left out (the page is the original's)
L[f'research.{NS}.crying_obelisk.title'] = 'Crying Obelisk'
L[f'research.{NS}.crying_obelisk.stage_0'] = o('tb.rec.cryingObs.page.0')
L[f'research.{NS}.crying_obelisk.stage_1'] = 'An infusion: obsidian in the center; around it a diamond, a bed and two ancient lapis blocks.'
# F5: the void tools' own entry; the port's own text (the original's pages were glued onto the Void Metal entry and are not in its lang file)
L[f'research.{NS}.void_tools.title'] = 'Void Tools'
L[f'research.{NS}.void_tools.stage_0'] = ('Void metal does not wear as other metal does. Shears and a flint and steel made of it mend themselves while '
                                          'carried, a little each second, though each carries a point of warp.')
L[f'research.{NS}.void_tools.stage_1'] = ('At the crafting table: two void ingots set diagonally make the shears, and a void ingot and a piece of flint, also '
                                          'set diagonally, make the flint and steel. A block of void metal and a Stabilized Void Block change into one another at '
                                          'the crafting table. The Stabilized one holds an infusion altar steady.')

# ---------------------------------------------------------------- B7 part B: the anvils, the thaumium and void wand rods and staffs, the scythe
for k, orig in (('thaumium', 'thaumicAnvil'), ('void', 'voidAnvil')):
    L[f'block.{NS}.{k}_anvil'] = o(f'tile.{orig}.intact.name')
    L[f'block.{NS}.chipped_{k}_anvil'] = o(f'tile.{orig}.slightlyDamaged.name')
    L[f'block.{NS}.damaged_{k}_anvil'] = o(f'tile.{orig}.veryDamaged.name')
L[f'item.{NS}.thaumium_wand_rod'] = o('item.resourcethaumium_wand_core.name')
L[f'item.{NS}.void_wand_rod'] = o('item.resourcevoid_wand_core.name')
# F6 (user): the staffs are the port's own; named as the host names its staff cores ("Greatwood Staff Core")
L[f'item.{NS}.thaumium_staff_rod'] = 'Thaumium Staff Core'
L[f'item.{NS}.void_staff_rod'] = 'Void Staff Core'
L['wand.thaumaturge.rod.thaumium'] = o('item.Wand.tbthaumium.rod')   # the host names a wand by the rod id's path (a staff drops its "_staff")
L['wand.thaumaturge.rod.void'] = o('item.Wand.tbvoid.rod')
L[f'item.{NS}.herobrines_scythe'] = o('item.herobrinesScythe.name')
# the original's tooltip line is in its code, not its lang file (ItemHerobrinesScythe.func_77624_a); the typographic apostrophe is the original's
L[f'tooltip.{NS}.herobrines_scythe'] = 'Well, they’re nothing...'
title('rod_thaumium', 'ROD_tbthaumium')
L[f'research.{NS}.rod_thaumium.stage_0'] = join(sub('ROD_tbthaumium'), o('tb.rec.thaumRod.page.0'))
L[f'research.{NS}.rod_thaumium.stage_1'] = ('In the arcane workbench: thaumium ingots and quicksilver, woven across the grid, make the rod, which holds 80 vis of each primal. '
                                            'A staff core, which holds 200 of each, is a primal charm and two of these rods set diagonally; staffs need the '
                                            'study of staves as well.')
title('rod_void', 'ROD_tbvoid')
L[f'research.{NS}.rod_void.stage_0'] = join(sub('ROD_tbvoid'), o('tb.rec.voidRod.page.0'))
L[f'research.{NS}.rod_void.stage_1'] = ('An infusion: a thaumium rod in the center; around it four void metal ingots, two Salis Mundus blocks and two '
                                        'tainted crystal blocks. The rod holds 160 vis of each primal. A staff core, which holds 400 of each, is a primal charm '
                                        'and two of these rods set diagonally; staffs need the study of staves as well.')
title('thaumium_anvil', 'TB.ThaumicAnvil')
L[f'research.{NS}.thaumium_anvil.stage_0'] = join(sub('TB.ThaumicAnvil'), o('tb.rec.thaumicAnvil.page.0'))
L[f'research.{NS}.thaumium_anvil.stage_1'] = 'In the arcane workbench: thaumium blocks across the top, a thaumium ingot beneath their center and three along the bottom.'
title('void_anvil', 'TB.VoidAnvil')
# D3: the port's void anvil mends itself over time (random tick), not on a neighbouring block update; that one sentence is altered
# (user rule 2026-12-01: research text describes the mechanic as it is now).
_VA_OLD = 'The anvil will automatically repare itself, should you cause a block update right next to it.'
_VA_NEW = 'The anvil will slowly repair itself as time passes, all on its own.'
assert _VA_OLD in o('tb.rec.voidAnvil.page.0')
L[f'research.{NS}.void_anvil.stage_0'] = join(sub('TB.VoidAnvil'), o('tb.rec.voidAnvil.page.0').replace(_VA_OLD, _VA_NEW), o('tb.rec.voidAnvil.page.1'))
L[f'research.{NS}.void_anvil.stage_1'] = 'An infusion: a thaumium anvil, whole or worn, in the center, and five void metal blocks around it.'
title('herobrines_scythe', 'TB.HerobrinesScythe')
L[f'research.{NS}.herobrines_scythe.stage_0'] = join(sub('TB.HerobrinesScythe'), o('tb.rec.hScythe.page.0'), o('tb.rec.hScythe.page.1'))
L[f'research.{NS}.herobrines_scythe.stage_1'] = ('An infusion: a void hoe in the center; around it a nether star, two buckets of liquid death and a primal staff core.')

# ---------------------------------------------------------------- B8 part A: the five enchantments
for ench, orig in (('elder_knowledge', 'elderKnowledge'), ('eldritch_bane', 'eldritchBane'), ('magic_touch', 'magicTouch'),
                   ('tainted', 'tainted'), ('vaporising', 'vaporising')):
    L[f'enchantment.{NS}.{ench}'] = o(f'enchantment.{orig}')
title('enchantments', 'TB.Enchantments')
L[f'research.{NS}.enchantments.stage_0'] = join(sub('TB.Enchantments'), *[o(f'tb.rec.enchantments.page.{i}') for i in range(6)])
B8A = [   # (entry, original research key, the port's recipe line)
    ('elder_knowledge', 'TB.ElderKnowledge',
     'An infusion enchanting a sword: three paper, a brain and a Salis Mundus around it. Each infusion raises Elder Wisdom by one level, up to five.'),
    ('eldritch_bane', 'TB.EldritchBane',
     'An infusion enchanting a sword: an ender pearl, an eye of ender and two Salis Mundus around it. Each infusion raises Eldritch Bane by one level, up to '
     'five. It does not go with Sharpness, Smite or Bane of Arthropods.'),
    ('magic_touch', 'TB.MagicTouch',
     'An infusion enchanting a sword: three Salis Mundus and a paper around it. Each infusion raises Magic Touched by one level, up to three.'),
    ('vaporising', 'TB.Vaporising',
     'An infusion enchanting a sword: two Salis Mundus and a diamond around it. Each infusion raises Vaporising by one level, up to three.'),
    ('tainted', 'TB.Tainted',
     'An infusion enchanting a sword: taint goo, a taint tendril and a Salis Mundus around it. Each infusion raises Tainted by one level, up to three. '
     'Dropped into the center of a Tainted node and left until it vanishes, a sword gains Tainted of a random level instead.'),
]
for name, key, recipe in B8A:
    title(name, key)
    L[f'research.{NS}.{name}.stage_0'] = sub(key)
    L[f'research.{NS}.{name}.stage_1'] = recipe

# ---------------------------------------------------------------- B8 part B: the four wand foci (parts, settings, research, messages)
L[f'{NS}.focus.preset'] = '%s'
PARTS_B8 = [   # (part, research entry, original research key, original page key, part name, part description)
    ('drain', 'focus_drain', 'TB.Foci.Drain', 'drainFoci', 'Liquid Drain',
     'Removes the liquid you look at without letting the water around it flow in. Channelled, under a beam: one block each pulse.'),
    ('experience', 'focus_experience', 'TB.Foci.Experience', 'expFoci', 'Experience',
     'Breaks the block it touches without drops, for twice the experience the block would drop. Cast with a touch.'),
    ('flux_scrub', 'focus_flux', 'TB.Foci.Flux', 'fluxFoci', 'Flux Scrubber',
     'Removes the first flux goo or gas along your line of sight. Channelled, under a beam: one block each pulse.'),
    ('remote_use', 'focus_activation', 'TB.Foci.Activation', 'actFoci', 'Activation',
     'Sneak-cast at a block to bind it; cast to use it as if you right-clicked it from here, up to 32 blocks away and ten more for each level of Amplify.'),
]
for part, ent, okey, page, pname, pdesc in PARTS_B8:
    L[f'spell.{NS}.{part}.name'] = pname
    L[f'spell.{NS}.{part}.desc'] = pdesc
    title(ent, okey)
L[f'spell.{NS}.setting.mode'] = 'Mode'
for k, v in {'drain.mode.water': 'Water', 'drain.mode.aquatic': 'Aquatic', 'drain.mode.netheric': 'Netheric',
             'experience.mode.blocks': 'Blocks', 'experience.mode.decomposing_1': 'Decomposing I', 'experience.mode.decomposing_2': 'Decomposing II',
             'experience.mode.vaporizing_1': 'Vaporizing I', 'experience.mode.vaporizing_2': 'Vaporizing II',
             'flux_scrub.mode.scrub': 'Scrub', 'flux_scrub.mode.warping': 'Warping', 'flux_scrub.mode.calming': 'Calming',
             'flux_scrub.mode.crystallization_1': 'Crystallization I', 'flux_scrub.mode.crystallization_2': 'Crystallization II'}.items():
    L[f'spell.{NS}.value.{k}'] = v
L[f'message.{NS}.activation.too_far'] = 'The bound block is too far away.'
L[f'message.{NS}.activation.wrong_dimension'] = 'The bound block is in another dimension.'
L[f'message.{NS}.activation.not_bound'] = 'No block is bound: sneak and cast at a block to bind it.'
L[f'tooltip.{NS}.activation.x'] = 'X: %s'
L[f'tooltip.{NS}.activation.y'] = 'Y: %s'
L[f'tooltip.{NS}.activation.z'] = 'Z: %s'
L[f'tooltip.{NS}.activation.dim'] = 'Dim: %s'
# stage 0: the original's subtitle and first page. Stage 1: the recipe line, then the original's upgrade pages reworded for settings of the part (the
# user sees these lines in the build report; "Available at level 3" becomes "a setting of the part", Venenum becomes vitium, Frugal and Potency are the host's)
L[f'research.{NS}.focus_drain.stage_0'] = join(sub('TB.Foci.Drain'), o('tb.rec.drainFoci.page.0'))
L[f'research.{NS}.focus_drain.stage_1'] = join(
    'An infusion on a blank wand focus: two buckets and two void jars around it. It is cast channeled, under a beam, and removes one block each pulse.',
    'In its Aquatic mode, destroyed water drops an essentia crystal of Aqua four times in ten. With a 10% chance the essence gets poisoned '
    'by magic pollution, otherwise known as flux, and is vitium instead.',
    'In its Netheric mode the focus destroys lava as well as water. Destroyed lava stops flowing near it just as water does, and flows again '
    'after some time. Water is still destroyed. Destroying lava costs 0.03 vis more for each block.')
L[f'research.{NS}.focus_experience.stage_0'] = join(sub('TB.Foci.Experience'), o('tb.rec.expFoci.page.0'))
L[f'research.{NS}.focus_experience.stage_1'] = join(
    'An infusion on a blank wand focus: two gold ingots, two emeralds, an iron axe, an iron pickaxe, an iron shovel and shears around it. It is cast '
    'with a touch. Blocks that drop no experience give some for each level of Amplify in the spell.',
    'In its Decomposing mode, with two levels, the part instantly decomposes any living creature that is neither a player nor a boss into experience, based on '
    'its current health, and the vis cost is also based on its health. The creature still drops its regular drops. Level II halves the cost. It excludes '
    'Vaporizing, for the focus holds only one of them.',
    'In its Vaporizing mode, with two levels, consumed blocks also drop some crystallized essentia based on the block\'s aspects, half of the time. '
    'Level II makes it every time. It excludes Decomposing.')
L[f'research.{NS}.focus_flux.stage_0'] = join(sub('TB.Foci.Flux'), o('tb.rec.fluxFoci.page.0'))
L[f'research.{NS}.focus_flux.stage_1'] = join(
    'An infusion on a blank wand focus: a diamond, a flux scrubber, a void jar and two ordo crystal clusters around it. It is cast channeled, under a '
    'beam, and removes one flux block each pulse.',
    'In its Warping mode the part warps the mind of the user, adding some temporary warp every time a flux block is removed. It excludes Crystallization.',
    'In its Calming mode, the opposite of Warping, the part calms the mind of the user, removing some temporary warp, and some regular warp on '
    'occasion, every time a flux block is removed. It excludes Crystallization.',
    'In its Crystallization mode, with two levels, consumed flux blocks also drop some potentia crystallized essentia. Level II drops a random '
    'crystallized essentia instead. It excludes Warping and Calming.')
L[f'research.{NS}.focus_activation.stage_0'] = join(sub('TB.Foci.Activation'), o('tb.rec.actFoci.page.0'))
L[f'research.{NS}.focus_activation.stage_1'] = join(
    'An infusion on a blank wand focus: mirrored glass, two Illuminating Curiosities and two Salis Mundus around it. It is cast alone, under the origin.',
    'Each level of Amplify increases the range of interaction by ten blocks. It will not work in unloaded chunks!')

# ---------------------------------------------------------------- B9 part A: Thaumaturge's Revolver (items, sounds, death message, research)
# Text changes from the original (all listed in the build report): "Atropods" is spelt Arthropods (D3, as "Eldrich"); the host's name of the ammo aspect,
# Aversio, stands for TC4's Telum; the Efficiency line says what the code does (user answer H1); the cost line of the revolver's third page says the cost doubles
# (user answer H1b).
def rev(t): return t.replace('Atropods', 'Arthropods').replace('Telum', 'Aversio')


L[f'item.{NS}.revolver'] = o('item.tb.revolver.name')
L[f'item.{NS}.revolver.shots'] = 'Shots: %s'   # port-only (the original's tooltip listed the jar and the upgrades only)
L[f'death.attack.revolver'] = '%1$s was shot'
L[f'death.attack.revolver.player'] = '%1$s was shot by %2$s'
L[f'subtitles.{NS}.revolver.shot'] = 'Revolver fires'
L[f'subtitles.{NS}.revolver.click'] = 'Revolver clicks'
L[f'subtitles.{NS}.revolver.reload'] = 'Revolver reloads'
REVOLVER_UPGRADES = [   # (id, original upgrade key, original research key, original page key, the port's recipe line)
    ('power', 'POWER', 'Power', 'pow',
     'An infusion on the revolver: gunpowder, a fire charge, a firework rocket and two Salis Mundus around it.'),
    ('accuracy', 'ACCURACY', 'Accuracy', 'acc', 'An infusion on the revolver: four glass panes, a carrot and a Salis Mundus around it.'),
    ('silver', 'SILVER', 'Silver', 'sil',
     'An infusion on the revolver: two Salis Mundus, two quicksilver and a silver ingot around it. A primal charm will do in the '
     'silver ingot\'s place. Where silver weapons are known, the upgrade strikes whatever they strike as well.'),
    ('bane_of_arthropods', 'BANE_OF_ATROPODS', 'Atropods', 'atr',
     'An infusion on the revolver: two spider eyes, a fermented spider eye and a Salis Mundus around it.'),
    ('bane_of_eldritch', 'BANE_OF_ELDRITCH', 'EldritchBane', 'elb',
     'An infusion on the revolver: an eye of ender, a Salis Mundus and an ender pearl around it.'),
    ('piercing', 'PIERCING', 'Piercing', 'pir',
     'An infusion on the revolver (with Thaumic Concilium): the six primal arrows and a diamond sword around it.'),
    ('dueling', 'DUELING', 'Dueling', 'duel', 'An infusion on the revolver: three Salis Mundus, a bed and a ghast tear around it.'),
    ('tainted', 'TAINTED', 'Tainted', 'tai', 'An infusion on the revolver: taint goo, a taint tendril and two Salis Mundus around it.'),
    ('primal', 'PRIMAL', 'Primal', 'primal',
     'An infusion on the revolver: two Salis Mundus, two primordial pearls and a diamond around it. Its shots reach out to 900 blocks, through walls, '
     'and stop at the edge of the loaded world.'),
    ('speed', 'SPEED', 'Speed', 'spe', 'An infusion on the revolver: two Salis Mundus and a feather around it.'),
    ('efficiency', 'EFFICIENCY', 'Efficiency', 'eff',
     'An infusion on the revolver: three Salis Mundus, blaze powder and an enchanted book around it.'),
    ('eldritch', 'ELDRITCH', 'Eldritch', 'eld', 'An infusion on the revolver: two eldritch eyes and two Salis Mundus around it.'),
    ('void', 'VOID', 'Void', 'void', 'An infusion on the revolver: five void ingots around it.'),
    ('knowledge', 'KNOWLEDGE', 'Knowledge', 'kno', 'An infusion on the revolver: scribing tools, two Salis Mundus, a book and paper around it.'),
    ('heavy', 'HEAVY', 'Heavy', 'hev', 'An infusion on the revolver: two Salis Mundus and an iron sword around it.'),
]
LEVELS = ' Each infusion raises the level by one, up to its limit. Each level already on the revolver doubles the cost in essentia and adds to the instability.'
title('revolver', 'TB.Revolver')
_p2 = o('tb.rec.revolver.page.2').replace('The aspect cost will also increase for each level of improvement by the amount it originally cost.',
                                          'The aspect cost will also double for each level of improvement already installed.')
L[f'research.{NS}.revolver.stage_0'] = rev(join(sub('TB.Revolver'), o('tb.rec.revolver.page.0'), o('tb.rec.revolver.page.1'), _p2))
L[f'research.{NS}.revolver.stage_1'] = ('An infusion: an iron block in the center; around it two fire charges, four gunpowder, a primal charm, two greatwood logs, '
                                        'a blank lesser focus with a fire crystal, a precision mechanism (a crossbow, where Create is not to be had) and a repeater. '
                                        'The focus is a blank, which suits it: the revolver fires no '
                                        'bullets at all, only Aversio.')
for up, okey, rkey, page, recipe in REVOLVER_UPGRADES:
    L[f'item.{NS}.revolver.upgrade.{up}'] = rev(o(f'revolverUpgrade.{okey}.name'))
    L[f'research.{NS}.revolver_{up}.title'] = rev(o(f'tc.research_name.TB.Revolver.{rkey}'))
    text = o(f'tb.rec.revolver.{page}.page.0')
    if up == 'efficiency':
        text = ('You have found a way to get more out of the essentia the revolver uses. Each level of this upgrade gives one more shot for every point of '
                'Aversio the revolver is loaded with. With the Primal upgrade, level five brings the cost of a shot down from two points to one.<BR>'
                + text.split('<BR>', 1)[1])
    L[f'research.{NS}.revolver_{up}.stage_0'] = rev(join(sub(f'TB.Revolver.{rkey}'), text))
    L[f'research.{NS}.revolver_{up}.stage_1'] = recipe + LEVELS
# B12b Q6 A: Poisoned. The name is the original's (revolverUpgrade.POISONED.name); the original has no research text, so the page is the port's own.
L[f'item.{NS}.revolver.upgrade.poisoned'] = rev(o('revolverUpgrade.POISONED.name'))
L[f'research.{NS}.revolver_poisoned.title'] = 'Poisoned'
L[f'research.{NS}.revolver_poisoned.stage_0'] = ('Venom is a kind of death that works slowly. Rubbed into the lead and the powder, it should leave a mark on whatever the revolver '
                                                 'hits, and the creature will go on suffering after the shot. It is no friend of the stranger and wilder upgrades, and '
                                                 'will not stay beside them.')
L[f'research.{NS}.revolver_poisoned.stage_1'] = ('An infusion on the revolver: two spider eyes, two fermented spider eyes and a poisonous potato around it. Every hit '
                                                 'poisons the target for ten seconds, whatever the level.' + LEVELS)
# B12b: the Void Block (the host names its own block "Void Metal Block", so ours is told apart) and its two crafting swaps
L[f'block.{NS}.void_block'] = 'Stabilized Void Block'

# ---------------------------------------------------------------- B10: the Thaumic Relocator
L[f'block.{NS}.relocator_push'] = o('tile.thaumicRelocator.name')
# the original named both variants alike (one block, metadata 0 and 6); two blocks need two names (presentation, reported to the lane)
L[f'block.{NS}.relocator_pull'] = o('tile.thaumicRelocator.name') + ' (Pull)'
title('relocator', 'TB.Relocator')
L[f'research.{NS}.relocator.stage_0'] = join(sub('TB.Relocator'), o('tb.rec.relocator.page.0'))
L[f'research.{NS}.relocator.stage_1'] = ('In the arcane workbench: greatwood planks, an air, an earth and a water crystal, and Nitor make the pushing relocator; '
                                         'Alumentum in place of Nitor makes the pulling one. A wand turns either to face the side you click (sneaking: the opposite side).')

# ---- B10 part B: the Overchanting Table and the Entity Deconstructor. Where the user's answers or D3 (the text wins) change what the original text says, the
# sentence is reworded (only the overchanter page 1, J1: one wand click, not two; the deconstructor pages are verbatim).
L[f'block.{NS}.overchanter'] = o('tile.overchanter.name')
L[f'block.{NS}.entity_deconstructor'] = o('tile.entityDeconstructor.name')
title('overchanter', 'TB.Overchanter')
L[f'research.{NS}.overchanter.stage_0'] = join(sub('TB.Overchanter'), o('tb.rec.overchanter.page.0'),
    o('tb.rec.overchanter.page.1').replace('start the overchanting process by using your wand on the table twice', 'start the overchanting process by using your wand on the table'),
    o('tb.rec.overchanter.page.2'))
L[f'research.{NS}.overchanter.stage_1'] = ('An infusion: an enchanting table in the center; around it the six primal crystal blocks, two mixed crystal blocks, two Salis Mundus '
                                           'blocks and two thaumium blocks.')
title('entity_deconstructor', 'TB.EntityDec')
L[f'research.{NS}.entity_deconstructor.stage_0'] = join(sub('TB.EntityDec'), o('tb.rec.eDec.page.0'))
L[f'research.{NS}.entity_deconstructor.stage_1'] = ('An infusion: a thaumometer in the center; around it two light and two heavy weighted pressure plates, two knowledge '
                                                    'fragments and two primal charms.')
title('entity_deconstructor_adv', 'TB.EntityDecAdv')
L[f'research.{NS}.entity_deconstructor_adv.stage_0'] = join(sub('TB.EntityDecAdv'), o('tb.rec.eDeca.page.0'), o('tb.rec.eDeca.page.1'))   # verbatim (user: the text matches the code)

# ---- B11 part A: the Node Focus Manipulator (D11: "Node Focus Manipulator") and its ten foci
L[f'block.{NS}.node_manipulator'] = 'Node Focus Manipulator'
title('node_manipulator', 'TB.NodeMan')
L[f'research.{NS}.node_manipulator.stage_0'] = join(sub('TB.NodeMan'), *[o(f'tb.rec.nodeMan.page.{i}') for i in range(4)])
L[f'research.{NS}.node_manipulator.stage_1'] = ('An infusion: a node transducer in the center; around it two advanced node stabilizers, two magic mirrors, two essentia mirrors, '
                                                'two flux scrubbers and two Salis Mundus blocks.')
B11_FOCI = [   # (id, original name key, research key, page key, the port's recipe line)
    ('brightness', 'brightness', 'Bright', 'bright', 'An infusion: a primordial pearl in the center; around it two lamps of growth, four Salis Mundus and two cinderpearls.'),
    ('destruction', 'destruction', 'Destr', 'destr', 'An infusion: a primal charm in the center; around it two amber, two tainted crystal blocks, two essentia crystalizers and two wand foci.'),
    ('efficiency', 'efficiency', 'Efficiency', 'efficiency', 'An infusion: a primal charm in the center; around it four balanced shards and four Salis Mundus blocks.'),
    ('hunger', 'hunger', 'Hunger', 'hunger', 'An infusion: a primal charm in the center; around it four Salis Mundus, two thaumometers and two node transducers.'),
    ('instability', 'instability', 'Unstable', 'unstable', 'An infusion: a primal charm in the center; around it four ender pearls and four entropy crystal blocks.'),
    ('purity', 'purity', 'Purity', 'pure', 'An infusion: a primal charm in the center; around it a silverwood sapling, two ethereal blooms, two silverwood logs, two shimmerleaf and a silverwood leaves.'),
    ('sinister', 'sinister', 'Sinister', 'sinister', 'An infusion: a primal charm in the center; around it two essentia crystals, two tainted crystal blocks, two pech wands and two mixed crystal blocks.'),
    ('speed', 'speed', 'Speed', 'speed', 'An infusion: a primal charm in the center; around it four mixed crystal blocks and four Salis Mundus blocks.'),
    ('stability', 'stability', 'Stability', 'stability', 'An infusion: a primal charm in the center; around it four Salis Mundus blocks, two mirrored glass and two mixed crystal blocks.'),
    ('taint', 'taint', 'Taint', 'taint', 'An infusion: a primal charm in the center; around it two tainted goo, two taint tendrils, two tainted crystal blocks and two tainted knowledge fragments.'),
]
for fid, okey, rkey, page, recipe in B11_FOCI:
    L[f'item.{NS}.node_focus_{fid}'] = o(f'item.nodeFoci.{okey}.name').replace('§e', '')   # the yellow name is the item's rarity
    title(f'node_focus_{fid}', f'TB.NodeFoci.{rkey}')
    L[f'research.{NS}.node_focus_{fid}.stage_0'] = join(sub(f'TB.NodeFoci.{rkey}'), o(f'tb.rec.foci.{page}.page.0'))
    L[f'research.{NS}.node_focus_{fid}.stage_1'] = recipe

# ---- B11 part B: the Node Linking Device (1.3 text) and the Aura Linking Device (1.8.9 text); "Estabilished" is fixed as the design says
L[f'block.{NS}.node_linker'] = o('tile.nodeLinker.name')
L[f'block.{NS}.aura_linker'] = old18['tile.nodeLinker.name']
L[f'message.{NS}.link_started'] = o('tb.txt.linkStarted')
L[f'message.{NS}.link_established'] = o('tb.txt.linkEstabilished').replace('Estabilished', 'Established')
title('node_linker', 'TB.NodeLinker')
L[f'research.{NS}.node_linker.stage_0'] = join(sub('TB.NodeLinker'), *[o(f'tb.rec.nodeLink.page.{i}') for i in range(3)])
L[f'research.{NS}.node_linker.stage_1'] = ('An arcane workbench recipe: a vis relay on each upper corner around a primal charm, with two arcane stone and an '
                                           'alumentum below it and two arcane bricks and obsidian at the bottom.')
L[f'research.{NS}.aura_linker.title'] = old18['tc.research_name.TB.NodeLinker']
L[f'research.{NS}.aura_linker.stage_0'] = join(old18['tc.research_text.TB.NodeLinker'], *[old18[f'tb.rec.nodeLink.page.{i}'] for i in range(3)])
L[f'research.{NS}.aura_linker.stage_1'] = ('An arcane workbench recipe: an arcane workbench charger in each upper corner around a primal charm, with two obsidian '
                                           'totems and an alumentum below it and two more obsidian totems and obsidian at the bottom.')

# ---- B12b: the Alumentum Alchemical Furnace (Q3 A: the name differs from the original's "Advanced Alchemical Furnace", which the host's multiblock owns;
# the research text is the original's TB.AdvAlc page, unchanged; the subtitle is the original's)
L[f'block.{NS}.alumentum_alchemical_furnace'] = 'Alumentum Alchemical Furnace'
L[f'research.{NS}.advanced_alchemical_furnace.title'] = 'Alumentum Alchemical Furnace'
L[f'research.{NS}.advanced_alchemical_furnace.stage_0'] = join(sub('TB.AdvAlc'), o('tb.rec.advAlc.page.0'))
L[f'research.{NS}.advanced_alchemical_furnace.stage_1'] = ('In the arcane workbench: four thaumium ingots, an essentia smelter and three arcane bellows. '
                                                          'It smelts at the basic smelter\'s efficiency; burning alumentum doubles its pace.')

# ---- B12b part 3: Concentrated Taint. Item name and the three messages are the original's (tb.txt.*, namespaced message.thaumicbases.*).
# The original has NO text for TB.TaintMinor (tb.rec.minorTaint.page.0 is missing from its lang), so the page below is written for the port (ours, not
# the original's; CREDITS.md); the subtitle is the user's wording too. Stage 1 is the recipe line (numbers in gen_b12b.py).
L[f'item.{NS}.concentrated_taint'] = o('item.concentratedTaint.name')
L[f'message.{NS}.howl_below'] = o('tb.txt.howlBelow')
L[f'message.{NS}.howl_deeper'] = o('tb.txt.howlDeeper')
L[f'message.{NS}.taint_develop'] = o('tb.txt.taintDevelop')
L[f'research.{NS}.taint_minor.title'] = 'Concentrated Taint'
L[f'research.{NS}.taint_minor.stage_0'] = join('A flask of the plague',
    'Boil enough Vitium down in the crucible and a single flask holds more taint than a whole blighted grove. Poured out on the ground, '
    'it sends taint fibres through the land around you and turns it into tainted lands; poured into an aura node, it taints the node. '
    'Pressed on a creature, it poisons it with taint, and a person so treated tears off their armor in panic. Drinking it is another '
    'matter. Only one in perfect health survives the draught, and barely; what it does to the mind seems to depend on how deep in the '
    'world it is drunk.')
L[f'research.{NS}.taint_minor.stage_1'] = 'In the crucible: a glass bottle in a cauldron holding 32 vitium and 16 alienis.'

out = f'src/main/resources/assets/{NS}/lang/en_us.json'
os.makedirs(os.path.dirname(out), exist_ok=True)
json.dump(dict(sorted(L.items())), open(out, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
print(len(L), 'keys')
