"""Builds assets/thaumicbases/lang/en_us.json. Original text (CC BY 3.0, Modbder) comes from tools/original/en_US.lang through o():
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
for line in open('tools/original/en_US_tb18.lang', encoding='utf-8'):   # Thaumic Bases 1.8.9 (the compass), CC BY 3.0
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

out = f'src/main/resources/assets/{NS}/lang/en_us.json'
os.makedirs(os.path.dirname(out), exist_ok=True)
json.dump(dict(sorted(L.items())), open(out, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
print(len(L), 'keys')
