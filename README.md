# Thaumic Bases (Thaumaturge port)

Thaumic Bases (a Thaumcraft 4 addon by Modbder, Forge 1.7.10) ported to NeoForge 1.21.1 on top of Thaumaturge: tobacco, casting
bracelets, thauminite, magical plants and trees, fire and spikes, enchantments, wand foci, a revolver, machines and node tools.
Mod id `thaumicbases`, version 0.16.0, Minecraft 1.21.1, NeoForge (**beta**: built and pack-tested, not yet played through).

## Requirements

Required: NeoForge 21.1.265+, Minecraft 1.21.1, Thaumaturge 1.1.x (1.1.0 up to, not including, 1.2), Curios 9.5.1+ and Castle Lib 0.2.0+
(https://github.com/k1ngofpentacles/castle-lib; it draws the research tab background).
Optional: Create (brass recipes and research), Dynamic Trees 1.7.2+ (the four trees become its species), Thaumic Concilium (Piercing
revolver upgrade), Just Another Witchery Remake (silver upgrade against its demons and werewolves).

## From the original

**Tobacco**
- Tobacco crop (eight growth stages), seeds, leaves pile, Pestle and Mortar, Tobacco Pile and eight flavoured piles (Eldritch, Angry,
  Saturating, Wisdom, Miner's, Relaxing, Tainted, Wispy).
- Greatwood and Silverwood Smoking Pipes (hold to draw; the first tobacco in your inventory is burnt).

**Casting bracelets**
- Thirteen bracelets (iron to primal, 10 to 30 vis); a cast costs two thirds of a wand's and cools down in half the time; the elemental,
  thaumium, void and primal ones recharge themselves.

**Thauminite**
- Nuggets, ingots and block (a lossy crucible step from a thaumium ingot), pickaxe, axe, shovel, hoe, sword, shears, a four-piece armour
  set (5/2/3/1 percent vis discount) and the Thauminite Cap, a wand cap better than thaumium.
- The Thauminite Compass: a red beam to the nearest loaded spawner.

**Plants, decor and alchemy**
- Fourteen magical plants grown from crafted seeds (sweed, plax, metalleat, lazullia, lucrite, glieonia, void crop, primal shroom, knose,
  aurelia, fluxium, briar, rainbow cactus, redlon), knowledge fragments, aurelia petals, Rosehip Syrup, Pyrofluid and its bucket.
- Decor blocks and slabs (quicksilver, salis mundus, gold-etched obsidian, iron-framed greatwood, ancient and crystal blocks); the
  alchemy entries as crucible recipes.

**Trees**
- Golden oak, peaceful, nether and ender trees from infused saplings, with logs, leaves, planks and slabs; each ground-converts and
  spawns its own creatures.

**Fire, spikes and gear**
- Campfire and Brazier (monsters flee them; the brazier burns Ignis essentia from nearby jars), iron, thaumic and void spikes (bloody
  ones stain enchanted fabric), Bloody Robes, void shears and flint and steel, the Crying Obelisk (a respawn point).
- Thaumium Anvil (cost cap 60, no repair penalty) and Void Anvil (a flat 7 levels, repairs itself), thaumium and void wand rods and
  staffs, Herobrine's Scythe (hits bounce from monster to monster).

**Enchantments and foci**
- Elder Wisdom, Eldritch Bane, Magic Touched, Vaporising and Tainted.
- Wand foci as Thaumaturge spell parts: Liquid Drain, Experience, Flux Scrubber, Activation (use a block from afar).

**Thaumaturge's Revolver**
- Loaded with a jar of Aversio essentia; fifteen upgrades by infusion (Power, Accuracy, Silver, Bane of Arthropods, Bane of Eldritch,
  Piercing, Dueling, Tainted, Primal, Speed, Efficiency, Eldritch, Void, Knowledge, Heavy) and Poisoned.

**Machines and nodes**
- Thaumic Relocator, Overchanting Table, Entity Deconstructor with six crystals, Alumentum Alchemical Furnace, Node Focus Manipulator
  with ten node foci, Node Linking Device.

**From the 1.8.9 version**
- Brass Wand Cap and Brass Bracelet (a worn or held one draws a little vis from the chunk aura), eight Crystal Clusters, the Magical
  Ukulele (original model and nine guitar tracks), the Aura Linking Device.

Not ported: nothing known; the 1.3 mod's content is all in. The ukulele's eight 1.8.9 variants became one ukulele with song spell parts
(see below).

## New in this port

- **Worn bracelets:** bracelets sit in the Curios bracelet slot; V casts, the change-focus key picks the focus, a radial menu and a HUD
  show the focus and cooldown (the 1.3 bracelets were held items).
- **Bracelet API** (`dev.movingcastle.thaumicbases.api.bracelet`): other mods register their own bracelet kinds, stances and cast gates.
- **Ukulele songs:** the eight songs (knowledge, calming, electric, resistance, buffing, confusion, growth, love) are effect spell
  parts, each unlocked by a research entry.
- **Ukulele casting:** play the ukulele from the off hand with a casting bracelet in the main hand and the focus's songs play around you,
  paid from the ukulele's own vis first. With a second bracelet worn, V while playing grafts the worn bracelet's delivery and modifiers
  onto the songs. Playing pose, aim turn, first-person view and sounds.
- **Dual casting:** press V while your main-hand wand or bracelet channels or charges and the worn bracelet's effects join the spell,
  paying its own aspects with its own cooldown. Unlocked by the "Dual Casting" research. Only one off-hand bracelet at a time. Own
  stance, sparkle thread and first-person view; beams now leave the drawn wand tip in third person (small fail-soft client mixins into
  Thaumaturge).
- **Dynamic Trees species** for the four trees when Dynamic Trees is installed.
- **Poisoned** revolver upgrade, **Stabilised Void Block** (an infusion altar stabiliser) and **Concentrated Taint**.
- **Add-on aspect packs** when Thaumic Additions or Forbidden Magic are present.

## Experimental (moving to Interstice)

Nothing: everything in this jar stays in the port. Off-hand casting (using a wand held in the off hand with a bracelet) is not finished
and is not part of this release.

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
