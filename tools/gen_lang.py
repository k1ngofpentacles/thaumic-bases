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

out = f'src/main/resources/assets/{NS}/lang/en_us.json'
os.makedirs(os.path.dirname(out), exist_ok=True)
json.dump(dict(sorted(L.items())), open(out, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)
print(len(L), 'keys')
