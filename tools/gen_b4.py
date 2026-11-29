"""Generates B4 data: the brass wand cap and bracelet (recipes, research), the eight crystal clusters, the nine Magical Ukuleles (OBJ model,
textures, sounds, recipes, research), the item models, and copies the art and sounds (Thaumic Bases 1.8.9 2.1.189.32, CC BY-SA 4.0, Modbder;
CREDITS.md). Run from the module root via gen_all.py, after gen_b3.py and before gen_lang.py.
Design: docs/design/tb-b4-design.md (workspace). Decisions: tb-b4-decisions.md (D1 A brass cap, D2 A aura draw, D3 A Create optional,
D4 A host rechargeable ukulele, X1: the mixed cluster stays its own item, in no shared tag; all answered 2026-11-28).

Original sources (TB18 = 1.8.9): TBThaumonomicon.java:465-482 (clusters), :1127-1132 (brass bracelet), :1295-1440 (ukulele recipes), :1506
(clusters research), :2523-2534 (brass research), :2680-2805 (ukulele research).
TC5 -> Thaumaturge: shard -> essentia crystal of the aspect (as gen_b2.py), aspects SENSES sensus, ENERGY potentia, MAN humanus, TOOL
instrumentum, MIND cognitio, AURA auram, LIFE victus, PROTECT praemunio, EXCHANGE permutatio, LIGHT lux, BEAST bestia, PLANT herba, METAL metallum,
VOID vacuos (the host has no tutamen); arcane ear -> arcane_ear, jar -> jar_normal, greatwood log -> log_greatwood.
"""
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'
TB18 = os.environ.get('TB18_REFERENCE', '../../reference/src/ThaumicBases-2.1.189.32') + '/assets/thaumicbases'
HOST = os.environ.get('TT_REFERENCE', '../../reference/src/thaumaturge-1.1.1') + '/assets/thaumaturge'
CREATE = [{'type': 'neoforge:mod_loaded', 'modid': 'create'}]   # D3 A: the brass cap recipe, the bracelet recipe and its research need Create

UKULELES = ['simple', 'knowledge', 'calming', 'electric', 'resistance', 'buffing', 'confusion', 'growth', 'love']
CLUSTERS = ['fire', 'water', 'earth', 'air', 'order', 'entropy', 'mixed', 'tainted']
CLUSTER_ASPECT = {'fire': 'ignis', 'water': 'aqua', 'earth': 'terra', 'air': 'aer', 'order': 'ordo', 'entropy': 'perditio'}
BRASS_TINT = (0xD8, 0xCF, 0xA0)   # must equal TBClient.BRASS_TINT


def with_conditions(path):
    """Add the Create condition to a generated file (read back, set, write)."""
    obj = r(path)
    obj['neoforge:conditions'] = CREATE
    w(path, obj)


# ---------------------------------------------------------------- art and sounds (CC BY-SA 4.0, Modbder; see CREDITS.md)
os.makedirs(os.path.join(A, 'sounds/guitar'), exist_ok=True)
if os.path.isdir(TB18):
    def copy(src, dst):
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        with open(src, 'rb') as f, open(dst, 'wb') as g:
            g.write(f.read())
    copy(os.path.join(TB18, 'textures/items/shardCluster.png'), os.path.join(A, 'textures/item/crystal_cluster.png'))
    for part in ('base', 'strings', 'handle'):
        copy(os.path.join(TB18, f'textures/items/ukulele/ukulele{part}.png'), os.path.join(A, f'textures/item/ukulele_{part}.png'))
    for u in UKULELES:
        copy(os.path.join(TB18, f'sounds/{u}.ogg'), os.path.join(A, f'sounds/guitar/{u}.ogg'))
    # The OBJ. Altered: materials renamed base, strings, handle (texture keys #base, #strings, #handle) and every vertex moved by +0.5 so the
    # item pivot (the model cube's centre) is the original's origin, as for the compass; the display transforms below are in the original's units.
    names = {'Material.001': 'base', 'Material.002': 'strings', 'Material.003': 'handle'}
    out = []
    for line in open(os.path.join(TB18, 'models/ukulele/ukulele.obj'), encoding='utf-8'):
        line = line.rstrip('\r\n')
        if line.startswith('v '):
            x, y, z = (float(p) + 0.5 for p in line.split()[1:4])
            line = f'v {x:.6f} {y:.6f} {z:.6f}'
        elif line.startswith('mtllib'):
            line = 'mtllib ukulele.mtl'
        elif line.startswith('usemtl'):
            line = 'usemtl ' + names[line.split()[1]]
        out.append(line)
    p = os.path.join(ROOT, f'assets/{NS}/models/item/ukulele.obj')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, 'w', newline='\n').write('\n'.join(out) + '\n')
    open(os.path.join(ROOT, f'assets/{NS}/models/item/ukulele.mtl'), 'w', newline='\n').write(
        ''.join(f'newmtl {n}\nmap_Kd #{n}\n' for n in ('base', 'strings', 'handle')))
else:
    print('Thaumic Bases 1.8.9 art not found, not refreshed:', TB18)

# the brass cap's wand texture: the host gold cap's texture multiplied by the brass tint (Thaumaturge assets, by the author's permission; CREDITS.md)
gold = os.path.join(HOST, 'textures/models/wand_cap_gold.png')
if os.path.exists(gold):
    wid, hei, px = read_png(open(gold, 'rb').read())
    tinted = [(r_ * BRASS_TINT[0] // 255, g * BRASS_TINT[1] // 255, b * BRASS_TINT[2] // 255, a) for r_, g, b, a in px]
    write_png(os.path.join(A, 'textures/models/wand_cap_brass.png'), wid, hei, tinted)
else:
    print('Thaumaturge assets not found, brass cap texture not refreshed:', gold)

# one shared subtitle: the original (1.8.9) had no subtitles, and all nine tracks are the one instrument playing (audio pass, 2026-11-28)
w(f'assets/{NS}/sounds.json', {f'guitar.{u}': {'subtitle': f'subtitles.{NS}.ukulele.play', 'sounds': [{'name': f'{NS}:guitar/{u}', 'stream': True}]} for u in UKULELES})

# ---------------------------------------------------------------- models
w(f'assets/{NS}/models/item/wand_cap_brass.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{T}:item/wand_cap_gold'}})  # tinted in TBClient
for c in CLUSTERS:
    w(f'assets/{NS}/models/item/{c}_crystal_cluster.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/crystal_cluster'}})


def tr(t, rot, s):
    return {'translation': t, 'rotation': rot, 'scale': s if isinstance(s, list) else [s] * 3}


# Display transforms: the original's own where they can be written (GUI: scale 0.4 then rotate x 90, z 45, translate 0.5/-2.6/0, z scale 0.7);
# the third-person matrix of the original is not expressible, so these are tuned in the harness (tb_b4 scenes).
UKULELE_DISPLAY = {
    'gui': tr([0.5, -0.5, -1.1], [90, 45, 0], 0.2),
    'ground': tr([0, 2, 0], [0, 0, 0], 0.18),
    'fixed': tr([0, 0, 0], [90, 0, 0], 0.15),
}


def uke_display(at, neck, face, scale, point):
    """A display transform that puts the model point `point` (OBJ units) at `at` (blocks from the display origin), the neck (-z of the model)
    along `neck` and the strings (+y) towards `face`, made square to the neck: the same construction as UkuleleArmPose.turn. Rotation is the
    game's order (ItemTransform: x, then y, then z about the turned axes)."""
    import math
    unit = lambda v: [c / math.sqrt(sum(d * d for d in v)) for c in v]
    z = unit([-c for c in neck])
    dot = sum(a * b for a, b in zip(face, z))
    y = unit([f - dot * c for f, c in zip(face, z)])
    x = [y[1] * z[2] - y[2] * z[1], y[2] * z[0] - y[0] * z[2], y[0] * z[1] - y[1] * z[0]]
    rot = [math.degrees(math.atan2(-z[1], z[2])), math.degrees(math.asin(max(-1.0, min(1.0, z[0])))), math.degrees(math.atan2(-y[0], x[0]))]
    d = [0.5 - p for p in point]   # the item renderer's pivot, from the placed point
    pivot = [at[i] + scale * (x[i] * d[0] + y[i] * d[1] + z[i] * d[2]) for i in range(3)]
    return tr([round(16 * c, 3) for c in pivot], [round(c, 2) for c in rot], scale)


# First person, held at rest: UkuleleFirstPerson.HELD (view space: where the middle of the instrument's body is, the neck, the strings) and
# SCALE; the game's hand frame is at (0.56, -0.52, -0.72). The same transform serves the left hand (the game mirrors it).
UKE_MID = [0.5, 0.8, 1.8]                       # UkuleleArmPose.MID_*
FP_HELD_AT, FP_HELD_NECK, FP_HELD_FACE, FP_SCALE = [0.58, -0.55, -0.75], [-0.55, 0.35, -0.75], [-0.20, 0.60, 0.77], 0.2
UKULELE_DISPLAY['firstperson_righthand'] = UKULELE_DISPLAY['firstperson_lefthand'] = uke_display(
    [FP_HELD_AT[0] - 0.56, FP_HELD_AT[1] + 0.52, FP_HELD_AT[2] + 0.72], FP_HELD_NECK, FP_HELD_FACE, FP_SCALE, UKE_MID)
# Third person, held at rest: carried by the neck in the hanging hand, the body of the instrument down and ahead, the strings outwards.
# Hand space of the item layer: x to the player's right, y ahead, z up the arm; the hand closes on the model point TP_GRIP.
TP_GRIP, TP_SCALE = [0.5, 1.05, -0.9], 0.17    # scale = UkuleleArmPose.SCALE
UKULELE_DISPLAY['thirdperson_righthand'] = UKULELE_DISPLAY['thirdperson_lefthand'] = uke_display(
    [0.0, 0.0, 0.0], [0.0, -0.259, 0.966], [1.0, 0.0, 0.0], TP_SCALE, TP_GRIP)
# While it is played the instrument is drawn across the chest by UkuleleBodyLayer, so the copy in the hand has no size: the item property
# thaumicbases:playing (TBClient) switches to ukulele_played, the same model with third-person scale 0.
UKULELE_MODEL = {
    'loader': 'neoforge:obj', 'model': f'{NS}:models/item/ukulele.obj', 'flip_v': True, 'automatic_culling': False,
    'textures': {'base': f'{NS}:item/ukulele_base', 'strings': f'{NS}:item/ukulele_strings', 'handle': f'{NS}:item/ukulele_handle',
                 'particle': f'{NS}:item/ukulele_base'}}
w(f'assets/{NS}/models/item/ukulele_played.json', dict(UKULELE_MODEL, display=dict(
    UKULELE_DISPLAY, thirdperson_righthand=tr([0, 0, 0], [0, 0, 0], 0), thirdperson_lefthand=tr([0, 0, 0], [0, 0, 0], 0))))
for u in UKULELES:
    w(f'assets/{NS}/models/item/{u}_ukulele.json', dict(UKULELE_MODEL, display=UKULELE_DISPLAY,
                                                        overrides=[{'predicate': {f'{NS}:playing': 1}, 'model': f'{NS}:item/ukulele_played'}]))

# ---------------------------------------------------------------- tags
w(f'data/{T}/tags/item/wand_caps.json', {'replace': False, 'values': [R('wand_cap_thauminite'), R('wand_cap_brass')]})

# ---------------------------------------------------------------- brass cap and bracelet (D1 A, D2 A, D3 A)
# The cap: the host gold cap's pattern (nuggets in a ring open at the bottom), with Create's brass; gold craft cost 3 is vis 9, brass 4 is 12.
# Gated on the Brass Bracelet research (lane call, listed in PORT_STATUS): the pack test requires a research page to list every gated
# recipe, and the cap is only wanted for the bracelet and wands; its page lists both.
w(f'data/{NS}/recipe/arcane_workbench/wand_cap_brass.json', {
    'neoforge:conditions': CREATE, 'type': f'{T}:arcane_workbench_shaped', 'crystals': [], 'vis': 12,
    'key': {'N': {'item': 'create:brass_nugget'}}, 'pattern': ['NNN', 'N N'],
    'research': gate('brass_bracelet'), 'result': {'count': 1, 'id': R('wand_cap_brass')}})
arcane_shaped('brass_bracelet', 'brass_bracelet', ['CIC', 'I I'], {'C': it(R('wand_cap_brass')), 'I': it('log_greatwood')},
              [(p, 25) for p in PRIMALS], 'brass_bracelet')
with_conditions(f'data/{NS}/recipe/arcane_workbench/brass_bracelet.json')
entry('brass_bracelet', -10, -2, R('brass_bracelet'), [R('gold_bracelet'), f'~{T}:rod_greatwood'], [('herba', 3), ('praecantatio', 6)],
      [R('arcane_workbench/wand_cap_brass'), R('arcane_workbench/brass_bracelet')], complexity=1)
with_conditions(f'data/{NS}/thaumaturge/research_entry/brass_bracelet.json')

# ---------------------------------------------------------------- crystal clusters
# Arcane shapeless: a stick and six crystals of the kind (mixed: one of each primal; tainted: six vitium), vis 1 (the original's order 1) and no
# crystal cost (arcane_costs would ask for an order crystal the original never asked for).
for c in CLUSTERS:
    if c == 'mixed':
        crystals = [crystal(a) for a in ('ignis', 'aqua', 'terra', 'aer', 'ordo', 'perditio')]
    elif c == 'tainted':
        crystals = [crystal('vitium')] * 6
    else:
        crystals = [crystal(CLUSTER_ASPECT[c])] * 6
    w(f'data/{NS}/recipe/arcane_workbench/{c}_crystal_cluster.json', {
        'type': f'{T}:arcane_workbench_shapeless', 'ingredients': [{'tag': 'c:rods/wooden'}] + crystals, 'vis': 1, 'crystals': [],
        'research': gate('crystal_clusters'), 'result': {'count': 1, 'id': R(f'{c}_crystal_cluster')}})
# 1.8.9's parent (TB.AlchemyRestoration) is not ported; the host's crystal research stands in as a hidden parent.
entry('crystal_clusters', 2, -4, R('fire_crystal_cluster'), [f'~{T}:crystal_farmer'], [(p, 8) for p in PRIMALS],
      [R(f'arcane_workbench/{c}_crystal_cluster') for c in CLUSTERS], complexity=1)

# ---------------------------------------------------------------- ukuleles (PROVISIONAL(recipes): every substitution is in PORT_STATUS for lane review)
NOTE, JUKE, EAR, STR, LAMP, JAR = it('minecraft:note_block'), it('minecraft:jukebox'), it('arcane_ear'), it('minecraft:string'), \
    it('minecraft:redstone_lamp'), it('jar_normal')
SALIS = it('salis_mundus')
# PROVISIONAL(recipes): knowledge fragment -> Illuminating Curiosity; scribing tools any damage -> scribing tools
FRAGMENT, SCRIBE, BOOK = it('curio_knowledge'), it('scribing_tools'), it('thaumonomicon')
# PROVISIONAL(recipes): bath salts -> bath salts, bucket of pure -> purifying bucket, bucket of death -> liquid death bucket
SALTS, PURE, DEATH = it('bath_salts'), it('purifying_bucket'), it('liquid_death_bucket')
# PROVISIONAL(recipes): shock focus -> blank lesser focus (the host has no shock focus item), crystal blocks 0 and 5 -> fire and air crystal blocks,
# essentia mirror -> mirror_essentia
SHOCK, CBLOCK_A, CBLOCK_B, MIRROR = it('focus_1'), it('crystal_ignis'), it('crystal_aer'), it('mirror_essentia')
# PROVISIONAL(recipes): potions by id 8229 water breathing, 8226 swiftness II, 8233 strength II, 8225 regeneration II
def potion(p): return {'type': 'neoforge:components', 'items': 'minecraft:potion', 'components': {'minecraft:potion_contents': {'potion': f'minecraft:{p}'}}}
# PROVISIONAL(recipes): dust block -> salis mundus; shard 3 (earth) -> terra crystal; lamps of growth and fertility are the host's
DUST, LGROW, LFERT = SALIS, it('lamp_growth'), it('lamp_fertility')
SIMPLE = it(R('simple_ukulele'))

infusion('ukulele_simple', 'ukulele', [('sensus', 64), ('potentia', 64), ('humanus', 32), ('instrumentum', 48)], it('log_greatwood'),
         [NOTE, JUKE, NOTE, EAR, STR, NOTE, LAMP, NOTE, EAR, JAR], 5, 'simple_ukulele')
VARIANTS = {
    'knowledge': ([('cognitio', 72), ('auram', 18)], [FRAGMENT, SCRIBE, FRAGMENT, BOOK, FRAGMENT, SCRIBE, FRAGMENT, BOOK], 4),
    'calming': ([('auram', 48), ('victus', 36), ('ordo', 64), ('cognitio', 12)], [SALIS, SALTS, SALIS, PURE, SALIS, SALTS, SALIS, PURE], 6),
    'electric': ([('auram', 16), ('aer', 36), ('potentia', 64), ('perditio', 12), ('aversio', 24)],
                 [SHOCK, CBLOCK_B, MIRROR, CBLOCK_A, SHOCK, CBLOCK_B, it(R('fire_crystal_cluster')), CBLOCK_A], 3),
    'resistance': ([('auram', 64), ('praemunio', 48), ('victus', 64), ('permutatio', 36)], [it('primal_charm'), it('primordial_pearl'), it('primal_charm')], 8),
    'buffing': ([('auram', 48), ('victus', 36), ('potentia', 60)],
                [potion('water_breathing'), potion('strong_swiftness'), potion('strong_strength'), potion('strong_regeneration')] * 2, 3),
    'confusion': ([('auram', 48), ('mortuus', 24), ('perditio', 36), ('cognitio', 24)],
                  [it('minecraft:ghast_tear'), DEATH, it('minecraft:nether_wart'), EAR, it('minecraft:fermented_spider_eye'), DEATH,
                   it('minecraft:ender_pearl'), EAR], 5),
    'growth': ([('auram', 12), ('victus', 24), ('lux', 36), ('aqua', 24), ('terra', 24)], [DUST, LGROW, crystal('terra'), LGROW] * 2, 3),
    'love': ([('auram', 12), ('victus', 84), ('bestia', 24), ('herba', 24)],
             [it('minecraft:golden_apple'), LFERT, it('minecraft:carrot'), LFERT, it('minecraft:wheat_seeds'), LFERT, it('minecraft:wheat'), LFERT], 3),
}
for v, (asp_, comps, inst) in VARIANTS.items():
    infusion(f'ukulele_{v}', f'ukulele_{v}', asp_, SIMPLE, comps, inst, f'{v}_ukulele')

# ---------------------------------------------------------------- ukulele research (the original's cells; base parent the host's arcane ear)
entry('ukulele', -12, -14, R('simple_ukulele'), [f'~{T}:arcane_ear'], [('auram', 3), ('herba', 3), ('vacuos', 3), ('sensus', 3)],
      [R('infusion/ukulele_simple')], complexity=1)
CELLS = {
    'knowledge': (-10, -12, [('cognitio', 3), ('auram', 3), ('permutatio', 3)]),
    'calming': (-15, -15, [('auram', 3), ('victus', 3), ('cognitio', 3)]),
    'electric': (-15, -13, [('potentia', 3), ('aversio', 3), ('ignis', 3)]),
    'resistance': (-14, -12, [('praemunio', 3), ('terra', 3), ('metallum', 3)]),
    'buffing': (-14, -16, [('auram', 3), ('humanus', 3), ('bestia', 3)]),
    'confusion': (-13, -17, [('perditio', 3), ('mortuus', 3), ('cognitio', 3)]),
    'growth': (-13, -11, [('herba', 6), ('victus', 3)]),
    'love': (-16, -14, [('victus', 3), ('bestia', 6)]),
}
for v, (col, row, notes) in CELLS.items():
    entry(f'ukulele_{v}', col, row, R(f'{v}_ukulele'), [R('ukulele')], notes, [R(f'infusion/ukulele_{v}')], complexity=1)

print('B4 data written')
