"""U-3 part B2: the research entry `thaumicbases:dual_casting` (Q8: one new Bases entry after the bracelet entry unlocks the held-caster graft;
casting each hand on its own needs nothing new) and the graft's action-bar messages. Text in the original author's voice, rules from
docs/design/dual-casting-decisions.md. Lang is read-modify-write, so this generator runs AFTER gen_lang.py (and gen_u1.py).
Cost: the tab's FORMULA (gen_all.py) is the tab's; the entry's own note aspects follow the neighbouring bracelet entries (3 each).
Run from the module root via gen_all.py.
"""
import json
import os
import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

R = lambda x: f'{NS}:{x}'

# The casting bracelet's first entry is the parent; the cell below it was free on the tab map (2026-12-01).
entry('dual_casting', -5, 1, R('iron_bracelet'), [R('iron_bracelet')],
      [('praecantatio', 3), ('instrumentum', 3), ('potentia', 3), ('auram', 3)], complexity=2)

TITLE = 'Two Hands, One Spell'
STAGE_0 = ('A wand in one hand, a bracelet on the other wrist<BR><BR>You have been casting from both hands for a while now: the wand or staff '
           'on the right-click, the bracelet at the cast key (V). Each has its own rest between casts, and neither troubles the other. But one '
           'evening, holding a channeled spell with the wand and pressing V without thinking, you saw the two spells run into one another.<BR><BR>'
           'You have found that the wand may keep the shape of its spell while the bracelet lends it what it does. The wand aims; the bracelet '
           'gives the effects.')
STAGE_1 = ('While a staff, sceptre, wand or bracelet in your main hand holds a channeled or a charged spell, '
           'press V. The spell in your main hand keeps its deliveries and its modifiers, but the effects of the focus in your worn bracelet '
           'take the place of its own. A spell that casts at once cannot be joined this way. With such a focus in your main hand, or with nothing '
           'in use there, V casts the worn bracelet alone, as it always did, unless a wand waits in your off hand.<BR><BR>'
           'A channeled spell goes out as the combined spell at every pulse for as long as you hold V; let go of V and your main hand goes on '
           'channeling its own spell. A charged spell is marked when you press V, and the combined spell leaves your hand when you '
           'let go of the charge. Let it go too soon and nothing is cast.<BR><BR>'
           'Your main hand pays for the whole combined spell from its own store and takes its own rest. The worn '
           'bracelet pays nothing, and the rest of V is untouched. But while V still rests from a cast of the bracelet alone, it cannot join the two spells either. Take care: two foci together may be too intricate, and a spell made '
           'for a shield cannot be lent. Then nothing is cast and nothing is spent. '
           'While you play the ukulele or the drum, V is theirs and the spells are not joined.<BR><BR>'
           'A wand, staff or sceptre may also ride in the off hand. Then V fires the whole off hand: the wand aims and the worn '
           'bracelet gives the effects, in whatever way the wand casts, at once, channeled for as long as you hold V, or charged and let go. '
           'The bracelet pays first from its own store and the wand pays the rest; if the two together cannot pay, nothing is cast. '
           'The bracelet strengthens the spell as it passes, as the color of its name tells. A common bracelet adds one step of Amplify, '
           'an uncommon one two and a rare one three, never past the third step, and the price grows with it. With no bracelet worn, '
           'V casts the wand in your off hand alone. A wand in the off hand no longer casts on the right-click, though it still taps '
           'nodes and still changes the focus.<BR><BR>'
           'Only a few things leave the off hand open for V: a bracelet, a wand, a shield, the ukulele or the drum. Anything '
           'else held there keeps the spell from passing.')

lp = f'src/main/resources/assets/{NS}/lang/en_us.json'
L = json.load(open(lp, encoding='utf-8'))
L[f'research.{NS}.dual_casting.title'] = TITLE
L[f'research.{NS}.dual_casting.stage_0'] = STAGE_0
L[f'research.{NS}.dual_casting.stage_1'] = STAGE_1
L[f'message.{NS}.dual_no_effects'] = 'Your worn bracelet has no effect to lend'
L[f'message.{NS}.bracelet_equip_refused'] = 'The wrist will bear only one bracelet.'
L[f'message.{NS}.dual_no_aim'] = 'The spell in your hand has nothing to aim'
L[f'message.{NS}.offhand_busy'] = 'Your off hand is too full for a spell to pass'
json.dump(dict(sorted(L.items())), open(lp, 'w', encoding='utf-8'), indent=2, ensure_ascii=False)

# OH1 (user, 2026-12-01, "Tagged list"): off-hand items that let the cast key cast; packs extend it. An empty hand, any casting bracelet
# and anything that blocks like a shield are allowed in code too (BraceletCasting.offhandAllows). Concilium's drums only when it is loaded.
w(f'data/{NS}/tags/item/offhand_casting.json', {'replace': False, 'values': [
    'thaumaturge:wand',
    '#c:tools/shield',
    f'{NS}:simple_ukulele',
    {'id': 'thaumicconcilium:thaumaturge_drum', 'required': False},
    {'id': 'thaumicconcilium:warped_drum', 'required': False},
]})
print('U3 written: research entry dual_casting, four messages, the off-hand casting tag')
