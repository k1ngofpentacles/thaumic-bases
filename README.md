# Thaumic Bases (Thaumaturge port)

Thaumic Bases 1.3 (a Thaumcraft 4 addon by Modbder, Forge 1.7.10) ported to NeoForge 1.21.1 on top of Thaumaturge.
Mod id `thaumicbases`, version 0.15.1 (**beta**: built and pack-tested, not yet played through).

**B1, tobacco:**
- the Tobacco crop (eight growth stages, farmland, light), Tobacco Seeds, Tobacco Leaves Pile;
- the Pestle and Mortar (256 uses, comes back from crafting) and the Tobacco Pile;
- eight flavoured piles: Eldritch, Angry, Saturating, Wisdom, Miner's, Relaxing, Tainted and Wispy;
- the Greatwood and Silverwood Smoking Pipes (hold to draw for 64 ticks; the first tobacco in your inventory is burnt);
- a "Thaumic Bases" tab of ten research entries.

**B2, casting bracelets:**
- thirteen bracelets (iron to primal, 10 to 30 vis), worn in the Curios bracelet slot; V casts, the change-focus key picks the focus;
  a cast costs two thirds of a wand's and cools down in half the time; the elemental, thaumium, void and primal ones recharge themselves;
- the bracelet API (`dev.movingcastle.thaumicbases.api.bracelet`): other mods register their own kinds, stances and cast gates.

**B3, thauminite:**
- Thauminite Nuggets, Ingots and Block (a lossy crucible step from a thaumium ingot), a pickaxe, axe, shovel, hoe, sword, shears and a
  four-piece armour set (5/2/3/1 percent vis discount, 11 for the set), and the Thauminite Cap (a wand cap better than thaumium; the
  thaumium bracelet now wears it);
- the Thauminite Compass: held in the main hand, a red beam points to the nearest loaded spawner (mob spawners and trial spawners);
  infused on a Lodestone.

**B4, 1.8.9 extras:**
- the Brass Wand Cap and Brass Bracelet (Create optional: the brass recipes and research load only with Create); a worn or held brass
  bracelet draws a little vis from the aura of the chunk;
- eight Crystal Clusters (right-click to break one in hand and add aura; the tainted one adds flux too);
- the Magical Ukulele (hold use to play; the original's model and nine guitar tracks). Since 0.14.0 there is one ukulele: the original's
  eight variants became song spell parts (see "Ukulele bracelet casting" below).

**B5, decor, alchemy and plants:**
- decor blocks and slabs: quicksilver block and bricks, salis mundus block, gold-etched obsidian, iron-framed greatwood, nine ancient
  blocks, eight crystal blocks and their slabs; the alchemy entries (entropy, restoration, backprocessing, duplication, ore destruction,
  amber, quicksilver) as crucible recipes;
- fourteen magical plants grown from crafted seeds (sweed, plax, metalleat, lazullia, lucrite, glieonia, void crop, primal shroom, knose,
  aurelia, fluxium, briar, rainbow cactus, redlon), knowledge fragments, aurelia petals, Rosehip Syrup, and Pyrofluid with its bucket.

**B6, trees and wood:**
- four trees from infused saplings: golden oak (golden apples), peaceful (spawns the biome's animals), nether and ender (turn the ground and
  call their mobs); logs, leaves, planks and slabs; on Dynamic Trees as species when it is installed, plain trees otherwise.

**B7, fire, spikes and gear:**
- the Campfire and Brazier (monsters flee them; the brazier burns Ignis essentia from nearby jars), iron, thaumic and void spikes (bloody
  ones stain enchanted fabric), Bloody Robes, void shears and flint and steel, the Crying Obelisk (a respawn point);
- the Thaumium Anvil (cost cap 60, no repair penalty) and Void Anvil (a flat 7 levels, repairs itself), thaumium and void wand rods and
  staffs, and Herobrine's Scythe (each hit sends a pulse bouncing from monster to monster).

**B8, enchantments and foci:**
- five enchantments, infused or from the table: Elder Wisdom (aspect points from kills), Eldritch Bane, Magic Touched (primal orbs),
  Vaporising (essentia crystals) and Tainted (also from a sword left in a tainted node);
- four wand foci as Thaumaturge spell parts with their upgrades as settings: Liquid Drain, Experience, Flux Scrubber and Activation (use a
  block from afar).

**B9, Thaumaturge's Revolver:**
- a revolver loaded with a jar of Aversio essentia (sneak and left-click to open it), its bullets shattering glass and plants; aim by sneaking;
- fifteen upgrades by infusion, each level costing twice the last: Power, Accuracy, Silver (undead, and Witchery's demons and werewolves),
  Bane of Arthropods, Bane of Eldritch, Piercing (with Thaumic Concilium), Dueling, Tainted, Primal (hit-scan through walls), Speed,
  Efficiency, Eldritch, Void, Knowledge and Heavy, and since 0.12.0 Poisoned; the original's model with its turning barrel.

**B10, machines:**
- the Thaumic Relocator (push and pull, chained relocators carry further), the Overchanting Table (one enchantment past its maximum) and the
  Entity Deconstructor with its six crystals.

**B11, nodes:**
- the Node Focus Manipulator and ten node foci; the Node Linking Device and the Aura Linking Device (moves vis between chunks).

**B12, alchemy and void extras:**
- the Alumentum Alchemical Furnace (faster on alumentum), the Stabilised Void Block (an infusion altar stabiliser), the revolver's Poisoned
  upgrade and Concentrated Taint.

**Ukulele bracelet casting (new design, not in the original):**
- 0.13.0: the eight ukulele songs (knowledge, calming, electric, resistance, buffing, confusion, growth, love) are effect spell parts, each
  unlocked by its research entry.
- 0.14.0/0.14.1: play the Magical Ukulele from the off hand with a casting bracelet in the main hand: the main-hand focus's songs play
  around you, paid from the ukulele's own vis store first (songs cost a quarter less while it pays). With a second bracelet worn in the
  Curios slot, V while playing casts a graft: the worn bracelet's deliveries and modifiers carry the main-hand focus's songs, instant or
  channelled, aimed from the eye and drawn from the headstock. A song part is refused in any cast made without the ukulele played.
  Playing pose, aim turn, first-person view and strummed cast sounds.

**Dual casting (0.15.0, new design, not in the original):**
- With a bracelet worn in the Curios slot, press V while the wand (or bracelet) in your main hand channels or charges: the worn bracelet's
  effects join the main-hand spell. A channel carries them while it runs; a charged cast is marked and fires with them on release. The graft
  pays its own aspects and has its own cooldown, shown by a chip right of the hotbar. Unlocked by the "Dual Casting" research after the iron bracelet.
- Only one off-hand bracelet at a time: a bracelet bounces back from the Curios slot while one is held in the off hand, and the reverse.
- The bracelet hand comes to the wand (a stance with the bracelet side leading, the wand levelled from behind), with a sparkle thread to the tip,
  a join sound and a first-person view of its own.
- Every beam, its swirl, bolts and node-drain streams now leave the drawn tip of a Thaumaturge wand in third person, bracelet or not
  (small fail-soft client mixins into Thaumaturge; without them the host's own start points are used).

Requires NeoForge 21.1.265+, Thaumaturge 1.1.x, Curios 9.5.1+ and Castle Lib 0.2.0+ (https://github.com/k1ngofpentacles/castle-lib).
Create, Dynamic Trees 1.7.2+, Thaumic Concilium and Just Another Witchery Remake are optional.

## Download

Players take the newest build from this repository's Releases page. Builds marked pre-release have passed the automated tests but not yet
the in-game test sweep. The `main` branch is development and may be ahead of any release.

## Tests

The GameTest suite and its runner (a headless NeoForge server that loads this mod with the pack mods it depends on) live in
https://github.com/k1ngofpentacles/moving-castle-kit.

Oculifelis' separate "Thaumic/Thaumaturge Bases" port uses the same mod id `thaumicbases`, so the two cannot be installed together.

## Licences

Licence: MIT AND CC-BY-SA-4.0. Our own code is MIT. Everything adapted from Thaumic Bases by Modbder (art, sounds, models, text, and code
and data ported from its classes) is under Creative Commons Attribution-ShareAlike 4.0 (https://creativecommons.org/licenses/by-sa/4.0/);
changes were made (a new implementation for 1.21.1, scaled or recoloured files). Share-alike applies to the adapted parts and anything
built from them. `CREDITS.md` lists every adapted file and the licence boundary; `PERMISSIONS.md` the permissions. Thaumaturge (Leclowndu93150 and contributors) is a dependency and is not included; this
mod is not affiliated with or endorsed by its author or by Modbder.
