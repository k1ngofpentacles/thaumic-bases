"""Generates B9 part A data: Thaumaturge's Revolver (the item model stand-in, the jar GUI sheet, the three sounds), the damage type, the silver target tag,
the revolver's infusion, the 15 upgrade recipes (`thaumicbases:revolver_upgrade`), the research entry and 15 upgrade entries, and the research icons
(the original's 128 px art scaled to the host's 32 px icon size, altered, CC BY-SA 4.0, Modbder; CREDITS.md). Run from the module root via gen_all.py,
after gen_b8.py and before gen_lang.py.

Original sources (1.3.1710.4): tb/common/item/ItemRevolver.java, tb/api/RevolverUpgrade.java, tb/utils/RevolverInfusionRecipe.java,
TBThaumonomicon.java:1009-1211 (recipes), :2492-2720 (research), :3010-3013 (warp). Design: docs/design/tb-b9-design.md.

Numbers chosen here (the design gives the rest):
  - TC4 amounts kept in the recipes; TC4 aspects through ASPECT below (the generators' map). undead -> mortuus as the design's table says (the host also has
    exanimis); tree -> herba and cloth -> fabrico as the Forbidden Magic adapter's map; the host has no arbor.
  - Research complexity: the revolver 4 -> 3 (the host's maximum, as B2's Primal Bracelet), upgrades 0 -> 1 (B8's rule).
  - Instability of each recipe: instab(TC4 value) from genlib; the per-level part is added at run time by RevolverUpgradeRecipe.
  - PROVISIONAL(recipes): the revolver's bow (the original's bone bow has no host twin) is the vanilla bow; the fire focus is any host focus (focus_1);
    "any glass pane", "any sword", "any firework" are the vanilla tag or item; Silver takes a silver ingot when the c:ingots/silver tag has one, else a primal
    charm (the original's oredict fallback; one recipe taking either: see SILVER_OR_CHARM, a gap for the lane).
"""
import json
import os
import shutil
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
ICON = lambda n: f'{NS}:textures/research/revolver/{n}.png'
SM = it('salis_mundus')
CONCILIUM = [{'type': 'neoforge:mod_loaded', 'modid': 'thaumicconcilium'}]

# TC4 aspect name -> host aspect (the generators' map, plus the weapon/telum family)
ASPECT = {'weapon': 'aversio', 'metal': 'metallum', 'tree': 'herba', 'tool': 'instrumentum', 'energy': 'potentia', 'mechanism': 'machina',
          'void': 'vacuos', 'fire': 'ignis', 'order': 'ordo', 'senses': 'sensus', 'death': 'mortuus', 'beast': 'bestia', 'undead': 'mortuus',
          'cloth': 'fabrico', 'eldritch': 'alienis', 'man': 'humanus', 'taint': 'vitium', 'motion': 'motus', 'air': 'aer', 'exchange': 'permutatio',
          'mind': 'cognitio', 'aura': 'auram', 'magic': 'praecantatio', 'earth': 'terra', 'water': 'aqua', 'entropy': 'perditio'}


def al(*pairs):
    """Aspect pairs from (tc4 name or host aspect, amount); the same host aspect twice adds up."""
    out = {}
    for a, n in pairs:
        a = ASPECT.get(a, a)
        out[a] = out.get(a, 0) + n
    return list(out.items())


def primals(n):
    return [(p, n) for p in PRIMALS]


# ---------------------------------------------------------------- art and sounds (CC BY-SA 4.0, Modbder; CREDITS.md)
# The item model is a stand-in until part B (the BEWLR): the OBJ's handle texture, flat.
copy_from_tb({'textures/items/revolver/revolverHandleUV.png': 'item/revolver.png', 'textures/gui/revolver.png': 'gui/revolver.png'})
# Part B: client/RevolverRenderer draws the original's OBJ with its nine textures (every view's transform is client/RevolverPose, so the model has none).
REV_NAME = {'revolverHandleUV': 'handle', 'revolverBarrelUV': 'barrel', 'revolverDarkMetal': 'dark_metal', 'revolverGunUV': 'gun', 'revolverPressUV': 'press',
            'revolverDarkMetalEldritch': 'dark_metal_eldritch', 'revolverGunPrimalUV': 'gun_primal', 'revolverGunTaintedUV': 'gun_tainted',
            'revolverHandleVoidUV': 'handle_void'}   # resource paths are lower case
REV_TEX = ['revolverHandleUV', 'revolverBarrelUV', 'revolverDarkMetal', 'revolverGunUV', 'revolverPressUV', 'revolverDarkMetalEldritch',
           'revolverGunPrimalUV', 'revolverGunTaintedUV', 'revolverHandleVoidUV']
copy_from_tb({f'textures/items/revolver/{n}.png': f'item/revolver/{REV_NAME[n]}.png' for n in REV_TEX})
if os.path.isdir(GAD):
    os.makedirs(os.path.join(A, 'models/item'), exist_ok=True)
    shutil.copyfile(os.path.join(GAD, 'models/revolver/revolver.obj'), os.path.join(A, 'models/item/revolver.obj'))
w(f'assets/{NS}/models/item/revolver.json', {'parent': 'minecraft:builtin/entity', 'gui_light': 'side', 'textures': {'particle': R('item/revolver')}})

SOUNDS = {'revolver.shot': 'revolver_shot', 'revolver.click': 'revolver_no_ammo', 'revolver.reload': 'revolver_reload'}
if os.path.isdir(GAD):
    os.makedirs(os.path.join(A, 'sounds'), exist_ok=True)
    for _name in SOUNDS.values():
        shutil.copyfile(os.path.join(GAD, 'sounds', _name + '.ogg'), os.path.join(A, 'sounds', _name + '.ogg'))
else:
    print('Thaumic Bases art not found, revolver sounds not refreshed:', GAD)
_sounds = r(f'assets/{NS}/sounds.json')
for _event, _file in SOUNDS.items():
    _sounds[_event] = {'subtitle': f'subtitles.{NS}.{_event}', 'sounds': [{'name': f'{NS}:{_file}'}]}
w(f'assets/{NS}/sounds.json', _sounds)

# ---------------------------------------------------------------- damage type and the silver targets
# "%s was shot by %s": message_id revolver gives death.attack.revolver and death.attack.revolver.player. Plain damage (armour applies), no difficulty scaling
# (the original's plain DamageSource).
w(f'data/{NS}/damage_type/revolver.json', {'message_id': 'revolver', 'scaling': 'never', 'exhaustion': 0.1})
# H2: undead, and Witchery's demons, vampires and werewolves when Witchery is there (ids checked in the 0.5.41 decompile's data and lang files)
w(f'data/{NS}/tags/entity_type/revolver_silver_targets.json', {'replace': False, 'values': [
    '#minecraft:undead',
    {'id': '#witchery:demonic_entity', 'required': False},
    {'id': 'witchery:vampire', 'required': False},
    {'id': 'witchery:werewolf', 'required': False},
    # lq-22 (user card 2026-12-01, "Revolver = silver rule"): whatever silver weapons hurt (The Silver Age; Castle Lib widens it to monsters)
    {'id': '#thesilverage:sensitive_to_silver', 'required': False}]})

# ---------------------------------------------------------------- the revolver
# TBThaumonomicon.java:1009-1036: iron block catalyst; fire charge x2, gunpowder x4, primal charm, greatwood log x2, a fire focus, a bone bow (PROVISIONAL
# (recipes): the vanilla bow), a repeater. The fire focus is a blank lesser focus plus a fire crystal (USER card 6b, 2026-12-03: "a blank", the pun).
GUNPOWDER = it('minecraft:gunpowder')
LOG = {'tag': f'{T}:greatwood_logs'}
# The bone bow becomes Create's precision mechanism (USER card 6c, 2026-12-03: a revolver is clockwork, not a bow); Create is optional for Bases, so a
# twin with a crossbow loads only when Create is absent (the brass cap's pattern). The research page lists both.
REVOLVER_ASPECTS = al(('weapon', 256), ('metal', 32), ('tree', 16), ('tool', 12), ('energy', 32), ('mechanism', 12), ('void', 16), ('fire', 32))
def revolver_parts(action):
    return ([it('minecraft:fire_charge')] * 2 + [GUNPOWDER] * 4 + [it('primal_charm'), LOG, LOG, it('focus_1'), it('crystal_ignis'), action,
            it('minecraft:repeater')])
CREATE_LOADED = {'type': 'neoforge:mod_loaded', 'modid': 'create'}
for key, action, cond in (('revolver', it('create:precision_mechanism'), CREATE_LOADED),
                          ('revolver_no_create', it('minecraft:crossbow'), {'type': 'neoforge:not', 'value': CREATE_LOADED})):
    infusion(key, 'revolver', REVOLVER_ASPECTS, it('minecraft:iron_block'), revolver_parts(action), 5, 'revolver')
    path = f'data/{NS}/recipe/infusion/{key}.json'
    w(path, {'neoforge:conditions': [cond]} | r(path))

# ---------------------------------------------------------------- the upgrades
ARROWS = [it(f'thaumicconcilium:primal_arrow_{p}') for p in PRIMALS]
PANES = {'tag': 'c:glass_panes'}
# GAP for the lane: the original used a silver ingot when the ore dictionary had one, else a primal charm. Two recipes with load conditions would be exact, but
# a research page may list only recipes that load (PackChecks datapack_references), so this is one recipe taking either. The charm is then also taken when
# a silver ingot exists.
SILVER_OR_CHARM = {'type': 'neoforge:compound', 'children': [{'tag': 'c:ingots/silver'}, it('primal_charm')]}
# id: (research key, original icon, recipe instability (TC4), recipe aspects, components, research cell, research note aspects, warp)
UPGRADES = {
    'power': ('Power', 'POWER', 2, al(('weapon', 16)), [GUNPOWDER, SM, it('minecraft:fire_charge'), SM, it('minecraft:firework_rocket')],
              (-7, -24), al(('weapon', 8), ('mechanism', 8)), 0),
    'accuracy': ('Accuracy', 'ACCURACY', 1, al(('order', 8), ('senses', 8)), [PANES] * 4 + [it('minecraft:carrot'), SM],
                 (-9, -19), al(('order', 8), ('mechanism', 8), ('senses', 4)), 0),
    'silver': ('Silver', 'SILVER', 0, al(('death', 8), ('beast', 8), ('undead', 8)),
               [SM, it('quicksilver'), SILVER_OR_CHARM, it('quicksilver'), SM], (-6, -24), al(('death', 8), ('undead', 8)), 0),
    # B12b Q6 A: Poisoned has no recipe, research, text or icon in the original; this is ours. The recipe (user kept it, 2026-11-30): revolver + 2 spider eyes, 2 fermented
    # spider eyes, a poisonous potato; mortuus 16, vitium 8; instability 1 (the upgrade's own per-level number); research cell and note aspects are ours; no original icon
    # (icon key None: the research icon is the spider eye item).
    'poisoned': ('Poisoned', None, 1, al(('death', 16), ('taint', 8)),
                 [it('minecraft:spider_eye')] * 2 + [it('minecraft:fermented_spider_eye')] * 2 + [it('minecraft:poisonous_potato')], (-4, -25),
                 al(('death', 8), ('taint', 4)), 0),
    'bane_of_arthropods': ('Atropods', 'BANE_OF_ATROPODS', 1, al(('death', 8), ('beast', 8), ('cloth', 8)),
                           [it('minecraft:spider_eye')] * 2 + [it('minecraft:fermented_spider_eye'), SM], (-9, -20),
                           al(('death', 8), ('beast', 8), ('cloth', 4)), 0),
    'bane_of_eldritch': ('EldritchBane', 'BANE_OF_ELDRITCH', 2, al(('death', 8), ('eldritch', 8)),
                         [it('minecraft:ender_eye'), SM, it('minecraft:ender_pearl')], (-10, -20), al(('death', 8), ('eldritch', 4)), 0),
    'piercing': ('Piercing', 'PIERCING', 12, al(('weapon', 32), ('air', 64)), ARROWS + [it('minecraft:diamond_sword')], (-7, -25),
                 al(('weapon', 8), ('air', 8)), 0),
    'dueling': ('Dueling', 'DUELING', 2, al(('death', 8), ('man', 8)), [SM] * 3 + [{'tag': 'minecraft:beds'}, it('minecraft:ghast_tear')],
                (-9, -21), al(('death', 8), ('man', 8)), 0),
    'tainted': ('Tainted', 'TAINTED', 4, al(('taint', 8), ('weapon', 8)), [it('tainted_goo'), it('taint_tendril'), SM, SM], (-4, -24),
                al(('taint', 8), ('magic', 8)), 3),
    'primal': ('Primal', 'PRIMAL', 12, al(('weapon', 64)) + primals(64) + al(('magic', 64)), [SM, SM, it('primordial_pearl'), it('primordial_pearl'),
              it('minecraft:diamond')], (-10, -25), al(('weapon', 8), ('aura', 8)) + primals(16), 4),
    'speed': ('Speed', 'SPEED', 2, al(('motion', 8), ('air', 8)), [SM, SM, it('minecraft:feather')], (-5, -24), al(('motion', 8), ('air', 8)), 0),
    'efficiency': ('Efficiency', 'EFFICIENCY', 0, al(('order', 8), ('exchange', 8)),
                   [SM] * 3 + [it('minecraft:blaze_powder'), it('minecraft:enchanted_book')], (-9, -22), al(('order', 8), ('exchange', 8)), 0),
    'eldritch': ('Eldritch', 'ELDRITCH', 5, al(('eldritch', 8), ('void', 8)), [it('eldritch_eye'), it('eldritch_eye'), SM, SM],
                 (-10, -22), al(('eldritch', 8), ('void', 8)), 2),
    'void': ('Void', 'VOID', 4, al(('void', 8), ('tool', 8)), [it('ingot_void')] * 5, (-5, -25), al(('void', 8), ('metal', 8)), 2),
    'knowledge': ('Knowledge', 'KNOWLEGDE', 0, al(('mind', 8), ('aura', 8)),
                  [it('scribing_tools'), SM, SM, it('minecraft:book'), it('minecraft:paper')], (-8, -24), al(('mind', 8), ('magic', 8)), 0),
    'heavy': ('Heavy', 'HEAVY', 0, al(('weapon', 8), ('metal', 8)), [SM, SM, it('minecraft:iron_sword')], (-9, -23), al(('weapon', 8), ('metal', 8)), 0),
}


def upgrade_recipe(key, upgrade, tc4_instab, pairs, comps, entry_name, conditions=None):
    obj = {'type': R('revolver_upgrade'), 'upgrade': upgrade, 'components': comps, 'aspects': aspects(pairs), 'display_catalyst': it(R('revolver')),
           'instability': instab(tc4_instab), 'research': gate(entry_name, 1)}
    if conditions:
        obj = {'neoforge:conditions': conditions} | obj
    w(f'data/{NS}/recipe/revolver_upgrade/{key}.json', obj)


for up, (_k, _icon, tc4, pairs, comps, _cell, _notes, _warp) in UPGRADES.items():
    ent = f'revolver_{up}'
    if up == 'piercing':
        upgrade_recipe(up, up, tc4, pairs, comps, ent, CONCILIUM)   # the six primal arrows are Thaumic Concilium's
    else:
        upgrade_recipe(up, up, tc4, pairs, comps, ent)


# ---------------------------------------------------------------- research icons (128 px original art scaled to the host's 32 px icons)
def box_down(src, dst, size=32):
    """The original's 128 px image reduced by averaging each block (alpha-weighted); altered art, credited in CREDITS.md."""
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
            out.append((round(sr / sa), round(sg / sa), round(sb / sa), round(sa / n)) if sa else (0, 0, 0, 0))
    write_png(os.path.join(A, 'textures', dst), size, size, out)


for up, spec in UPGRADES.items():
    if spec[1] is None:
        continue
    box_down(os.path.join(GAD, 'textures/thaumonomicon/revolver', spec[1] + '.png'), f'research/revolver/{up}.png')

# ---------------------------------------------------------------- research (the original's cells; concealed -> hidden, special -> spiky)
entry('revolver', -6, -21, R('revolver'), [f'~{T}:infusion'], al(('weapon', 5), ('fire', 5), ('void', 4), ('tool', 2), ('energy', 2)),
      [R('infusion/revolver'), R('infusion/revolver_no_create')], complexity=3, meta=['hidden'])
for up, (_k, _icon, _tc4, _pairs, _comps, cell, notes, warp) in UPGRADES.items():
    recipes = [R(f'revolver_upgrade/{up}')]
    entry(f'revolver_{up}', cell[0], cell[1], ICON(up) if _icon else 'minecraft:spider_eye', [R('revolver')], notes, recipes, warp=warp, complexity=1,
          meta=['hidden', 'spiky'] if up == 'primal' else ['hidden'])
# Piercing's recipe needs Concilium's arrows, so the entry carries the same condition (B4's pattern for Create)
_p = r(f'data/{NS}/thaumaturge/research_entry/revolver_piercing.json')
_p['neoforge:conditions'] = CONCILIUM
w(f'data/{NS}/thaumaturge/research_entry/revolver_piercing.json', _p)

print('B9 part A data written')
