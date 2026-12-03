"""Generates B8 data: part A, the five enchantments (Elder Wisdom, Eldritch Bane, Magic Touched, Tainted, Vaporising): the datapack enchantments, their
tags, the infusion recipes (`thaumicbases:infusion_enchantment`), the research stub and five entries, and the research icons (the original's 512 px
enchantment art scaled to the host's 32 px icon size, altered, CC BY-SA 4.0, Modbder; CREDITS.md). Part B (the four wand foci) is added below it.
Run from the module root via gen_all.py, after gen_b7.py and before gen_lang.py.

Original sources (1.3.1710.4): tb/common/enchantment/*, TBThaumonomicon.java:293-345 (recipes), :1749-1838 (research), :2996 (warp 3 for Tainted).
Design: docs/design/tb-b8-design.md (section 1).

Numbers chosen here (design section 1 table, 1.7.10 Enchantment defaults):
  min_cost / max_cost (1.21 cost = base + per_level_above_first * (level - 1)):
    elder_knowledge, eldritch_bane (1.7.10 getMinEnchantability = 1 + 5 * lvl, max = min + 5): min 6 / 5, max 11 / 5
    magic_touch, tainted, vaporising (1.7.10 default min = 1 + 10 * lvl, max = min + 5; coordinator 2026-11-29): min 11 / 10, max 16 / 10
  anvil_cost from the weight (1.7.10 book rule: weight >= 10 -> 1, >= 5 -> 2, >= 2 -> 4, else 8): 12 -> 1, 7 -> 2, 11 -> 1, 9 -> 2, 6 -> 2.
"""
import json
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
INFUSION_ENCHANT_ENTRY = f'{T}:infusion_enchantment'
TT_SALIS = it('salis_mundus')


def tag_add(path, values):
    """Adds values to a tag file (creating it)."""
    p = os.path.join(ROOT, path)
    cur = json.load(open(p))['values'] if os.path.exists(p) else []
    for v in values:
        if v not in cur:
            cur.append(v)
    w(path, {'replace': False, 'values': cur})


# ================================================================================================================================== part A
# id: (weight, max level, (min base, per level), (max base, per level), exclusive set, original research key, original icon file)
ENCH = {
    'elder_knowledge': (12, 5, (6, 5), (11, 5), f'#{NS}:exclusive_set/aspect_kill', 'elder_knowledge.png'),
    'eldritch_bane': (7, 5, (6, 5), (11, 5), '#minecraft:exclusive_set/damage', 'eldritch_bane.png'),
    'magic_touch': (11, 3, (11, 10), (16, 10), f'#{NS}:exclusive_set/aspect_kill', 'magic_touched.png'),
    'tainted': (9, 3, (11, 10), (16, 10), f'#{NS}:exclusive_set/aspect_kill', 'tainted.png'),
    'vaporising': (6, 3, (11, 10), (16, 10), f'#{NS}:exclusive_set/aspect_kill', 'vaporising.png'),
}


def anvil_cost(weight):
    return 1 if weight >= 10 else 2 if weight >= 5 else 4 if weight >= 2 else 8


for name, (weight, mx, mn, mxc, excl, _icon) in ENCH.items():
    effects = {}
    if name == 'eldritch_bane':
        # +5 damage per level against endermen and eldritch creatures (the original: 5.0 * level on LivingHurtEvent)
        effects = {'minecraft:damage': [{
            'effect': {'type': 'minecraft:add', 'value': {'type': 'minecraft:linear', 'base': 5.0, 'per_level_above_first': 5.0}},
            'requirements': {'condition': 'minecraft:entity_properties', 'entity': 'this',
                             'predicate': {'type': f'#{NS}:eldritch_bane_targets'}}}]}
    w(f'data/{NS}/enchantment/{name}.json', {
        'anvil_cost': anvil_cost(weight),
        'description': {'translate': f'enchantment.{NS}.{name}'},
        'effects': effects,
        'exclusive_set': excl,
        'max_cost': {'base': mxc[0], 'per_level_above_first': mxc[1]},
        'max_level': mx,
        'min_cost': {'base': mn[0], 'per_level_above_first': mn[1]},
        'primary_items': '#minecraft:enchantable/sword',
        'slots': ['mainhand'],
        'supported_items': '#minecraft:enchantable/sword',
        'weight': weight})

# the aspect-kill set: the original's canApplyTogether (none of these four with each other)
w(f'data/{NS}/tags/enchantment/exclusive_set/aspect_kill.json', {'replace': False, 'values': [
    R('elder_knowledge'), R('magic_touch'), R('tainted'), R('vaporising')]})
# Eldritch Bane refuses every damage enchantment (the original: no EnchantmentDamage, no Sharpness / Smite / Bane of Arthropods), and they refuse it
tag_add('data/minecraft/tags/enchantment/exclusive_set/damage.json', [R('eldritch_bane')])
# the table, random loot and villagers for the four books of 1.7.10; Tainted has none (only the node and the infusion)
FOUR = [R(n) for n in ENCH if n != 'tainted']
for t in ('in_enchanting_table', 'on_random_loot', 'tradeable'):
    tag_add(f'data/minecraft/tags/enchantment/{t}.json', FOUR)
w(f'data/{NS}/tags/entity_type/eldritch_bane_targets.json', {'replace': False, 'values': ['minecraft:enderman', f'#{T}:eldritch']})

# ---------------------------------------------------------------- the infusion recipes (TBThaumonomicon.java:293-345)
# id: (tc4 instability, aspects (host names; TC4 amounts kept), components)
PAPER = it('minecraft:paper')
RECIPES = {
    'elder_knowledge': (2, [('praecantatio', 8), ('cognitio', 8), ('aversio', 8)], [PAPER, PAPER, PAPER, it('brain'), TT_SALIS]),
    'eldritch_bane': (2, [('mortuus', 8), ('alienis', 8), ('aversio', 8)],
                      [it('minecraft:ender_pearl'), it('minecraft:ender_eye'), TT_SALIS, TT_SALIS]),
    'magic_touch': (2, [('praecantatio', 8), ('auram', 8), ('aversio', 8)], [TT_SALIS, TT_SALIS, TT_SALIS, PAPER]),
    'vaporising': (2, [('praecantatio', 8), ('vitreus', 8), ('vinculum', 8)], [TT_SALIS, TT_SALIS, it('minecraft:diamond')]),
    'tainted': (5, [('vitium', 16)], [it('tainted_goo'), it('taint_tendril'), TT_SALIS]),
}
for name, (tc4_instab, pairs, comps) in RECIPES.items():
    w(f'data/{NS}/recipe/infusion_enchantment/{name}.json', {
        'type': f'{NS}:infusion_enchantment', 'enchantment': R(name), 'components': comps, 'aspects': aspects(pairs),
        'display_catalyst': it('minecraft:iron_sword'), 'instability': instab(tc4_instab), 'research': gate(name, 1)})

# ---------------------------------------------------------------- research icons: the original's art, scaled to the host's 32 px icon size


def box_down(src, dst, size=32):
    """The original's 512 px enchantment image reduced by averaging each block (alpha-weighted); altered art, credited in CREDITS.md."""
    if not os.path.exists(src):
        print('Thaumic Bases art not found, icon not refreshed:', src)
        return
    wid, hei, px = read_png(open(src, 'rb').read())
    f = wid // size
    out = []
    for y in range(size):
        for x in range(size):
            sr = sg = sb = sa = 0
            for dy in range(f):
                row = (y * f + dy) * wid + x * f
                for dx in range(f):
                    r_, g, b, a = px[row + dx]
                    sr += r_ * a; sg += g * a; sb += b * a; sa += a
            n = f * f
            if sa:
                out.append((round(sr / sa), round(sg / sa), round(sb / sa), round(sa / n)))
            else:
                out.append((0, 0, 0, 0))
    write_png(os.path.join(A, 'textures', dst), size, size, out)


for name, spec in ENCH.items():
    box_down(os.path.join(GAD, 'textures/enchantments', spec[5]), f'research/{name}.png')
copy_from_tb({'textures/thaumonomicon/enchantments_icon.png': 'research/enchantments.png'})

# ---------------------------------------------------------------- research (TBThaumonomicon.java:1749-1838; the original's cells, TC4 complexity 1)
ICON = lambda n: f'{NS}:textures/research/{n}.png'
entry('enchantments', -3, 2, ICON('enchantments'), [f'~{INFUSION_ENCHANT_ENTRY}'], [], complexity=1, stages=1, autounlock=True, meta=['round'])
POS = {'elder_knowledge': (-5, 3, [('praecantatio', 8), ('cognitio', 8), ('aversio', 8)]),
       'eldritch_bane': (-4, 4, [('mortuus', 8), ('alienis', 8), ('aversio', 8)]),
       'magic_touch': (-4, 2, [('praecantatio', 8), ('auram', 8), ('aversio', 8)]),
       'vaporising': (-3, 3, [('praecantatio', 8), ('vitreus', 8), ('vinculum', 8)]),
       'tainted': (-5, 4, [('vitium', 16)])}
for name, (col, row, notes) in POS.items():
    entry(name, col, row, ICON(name), [R('enchantments'), f'~{INFUSION_ENCHANT_ENTRY}'], notes, [R(f'infusion_enchantment/{name}')],
          warp=3 if name == 'tainted' else 0, complexity=1, meta=['hidden'])


print('B8 part A data written')

# ================================================================================================================================== part B
# The four wand foci as effect parts (design section 2): TBFociUpgrades.java, tb/common/item/foci/*, TBThaumonomicon.java:515-571 (recipes) and
# :2083-2160 (research). Art: the original's 16 px foci icons (CC BY-SA 4.0, Modbder; CREDITS.md), used as the part icons and the research icons.
copy_from_tb({f'textures/items/foci/{o}/foci.png': f'foci/{n}.png' for o, n in
              (('drain', 'drain'), ('experience', 'experience'), ('flux', 'flux_scrub'), ('activation', 'remote_use'))})
FOCI_ICON = lambda n: f'{NS}:textures/foci/{n}.png'

# part id: (focus entry, aspect, colour, complexity, vis, behaviour settings [(key, min, max, default, label keys)])
# complexity and the part aspects are the lane's numbers (the design gives none): the host's parts run 2 to 6.
MODE_LABELS = {
    'drain': ['water', 'aquatic', 'netheric'], 'experience': ['blocks', 'decomposing_1', 'decomposing_2', 'vaporizing_1', 'vaporizing_2'],
    'flux_scrub': ['scrub', 'warping', 'calming', 'crystallization_1', 'crystallization_2']}
PARTS = {
    'drain': ('focus_drain', 'aqua', 0x191770, 4, 1.0),
    'experience': ('focus_experience', 'perditio', 0xF8FFDC, 6, 10.0),
    'flux_scrub': ('focus_flux', 'ordo', 0x64379D, 4, 1.0),
    'remote_use': ('focus_activation', 'terra', 0xAAAAAA, 3, 0.15),
}
for part, (entry_name, aspect, colour, cx, vis) in PARTS.items():
    settings = []
    if part == 'drain':
        settings = [('mode', 1, 3, 1)]
    elif part in ('experience', 'flux_scrub'):
        settings = [('mode', 1, 5, 1)]
    specs = []
    for key, lo, hi, dflt in settings:
        labels = MODE_LABELS[part] if key == 'mode' else ['off', 'on']
        specs.append({'key': key, 'min': lo, 'max': hi, 'default': dflt, 'complexity': 1.0, 'name': f'spell.{NS}.setting.{key}',
                      'labels': [f'spell.{NS}.value.{part}.{key}.{lab}' for lab in labels]})
    w(f'data/{NS}/thaumaturge/spell_part/{part}.json', {
        'aspect': asp(aspect), 'behavior': {'type': R(part)}, 'color': colour, 'complexity': cx, 'vis': vis, 'icon': FOCI_ICON(part),
        'research': {'entry': R(entry_name)}, **({'settings': specs} if specs else {})})


def preset(style, nodes, name_key):
    """A ready-inscribed focus: origin -> nodes (a chain), named after the research title."""
    node = None
    for part, settings in reversed(nodes):
        n = {'part': part, **({'settings': settings} if settings else {})}
        if node:
            n['children'] = [node]
        node = n
    return {'count': 1, 'id': f'{T}:focus_1', 'components': {
        f'{T}:spell': {'style': style, 'root': {'part': f'{T}:origin', 'children': [node]}},
        'minecraft:custom_name': json.dumps({'translate': f'{NS}.focus.preset', 'with': [{'translate': f'research.{NS}.{name_key}.title'}]})}}


# TC4 -> host aspects (the generators' map): greed and hunger -> desiderium, mine -> instrumentum, travel and motion -> motus, void -> vacuos
CATALYST = it('focus_1')
# PROVISIONAL(recipes): the original's catalysts (excavation focus, diamond, mirrored glass) are components here, the blank focus is the catalyst;
# drain and experience also take a terra crystal for the excavation focus they no longer use up (USER card 6b, 2026-12-03);
# TC4's balanced shards have no host item, so two ordo crystal clusters stand in; TC4's knowledge fragment is the host's Illuminating Curiosity (B4).
FOCI = {
    'focus_drain': (0, [('aqua', 3), ('vacuos', 6)], [it('minecraft:bucket'), it('minecraft:bucket'), it('jar_void'), it('jar_void'), it('crystal_terra')],
                    preset('channeled', [(f'{T}:beam', {'range': 8}), (R('drain'), None)], 'focus_drain')),
    'focus_experience': (5, [('desiderium', 64), ('vacuos', 32), ('cognitio', 16), ('instrumentum', 8)],
                         [it('minecraft:gold_ingot'), it('minecraft:gold_ingot'), it('minecraft:emerald'), it('minecraft:emerald'), it('minecraft:iron_axe'),
                          it('minecraft:iron_pickaxe'), it('minecraft:iron_shovel'), it('minecraft:shears'), it('crystal_terra')],
                         preset('instant', [(f'{T}:touch', None), (R('experience'), None)], 'focus_experience')),
    'focus_flux': (3, [('aqua', 16), ('vacuos', 16), ('ordo', 16)],
                   [it('minecraft:diamond'), it('flux_scrubber'), it('jar_void'), it('crystal_ordo'), it('crystal_ordo')],
                   preset('channeled', [(f'{T}:beam', {'range': 8}), (R('flux_scrub'), None)], 'focus_flux')),
    'focus_activation': (0, [('motus', 16), ('sensus', 8)],
                         [it('mirrored_glass'), it('curio_knowledge'), it('curio_knowledge'), it('salis_mundus'), it('salis_mundus')],
                         preset('instant', [(R('remote_use'), None)], 'focus_activation')),
}
for key, (tc4_instab, pairs, comps, result) in FOCI.items():
    infusion(key, key, pairs, CATALYST, comps, tc4_instab, None, result_obj=result)

# research (the original's cells; TC4 complexity 0 -> 1). Concealed -> hidden. Original notes: drain water 6 void 3; experience greed 16 hunger 16
# mine 2 mind 8; flux water 4 order 4 void 4; activation travel 4 motion 4 senses 4.
HOST = lambda x: f'~{T}:{x}'
entry('focus_drain', -1, -20, FOCI_ICON('drain'), [HOST('infusion'), HOST('focus_break'), HOST('warded_jars')], [('aqua', 6), ('vacuos', 3)],
      [R('infusion/focus_drain')], complexity=1, meta=['hidden'])
entry('focus_experience', -2, -20, FOCI_ICON('experience'), [HOST('infusion'), HOST('focus_break')],
      [('desiderium', 32), ('instrumentum', 2), ('cognitio', 8)], [R('infusion/focus_experience')], complexity=1, meta=['hidden'])
entry('focus_flux', -1, -19, FOCI_ICON('flux_scrub'), [HOST('infusion'), HOST('warded_jars'), HOST('flux_scrubber')],
      [('aqua', 4), ('ordo', 4), ('vacuos', 4)], [R('infusion/focus_flux')], complexity=1, meta=['hidden'])
entry('focus_activation', -2, -19, FOCI_ICON('remote_use'), [HOST('infusion'), HOST('mirror_hand')],
      [('motus', 8), ('sensus', 4)], [R('infusion/focus_activation')], complexity=1, meta=['hidden'])

print('B8 part B data written')
