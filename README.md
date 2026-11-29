# Thaumic Bases (Thaumaturge port)

Thaumic Bases 1.3 (a Thaumcraft 4 addon by Modbder, Forge 1.7.10) ported to NeoForge 1.21.1 on top of Thaumaturge.
Mod id `thaumicbases`, version 0.4.0 (**beta**: built and pack-tested, not yet played through).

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
- the Magical Ukulele and eight variants (hold use to play: knowledge, warp ward, lightning, steady health, party buffs, confusion, growth,
  love), vis from the host's rechargeable pool, the original's model and nine guitar tracks.

Requires NeoForge 21.1.265+, Thaumaturge 1.1.x and Curios 9.5.1+. Create is optional.

## Licences

Licence: MIT AND CC-BY-SA-4.0. Our own code is MIT. Everything adapted from Thaumic Bases by Modbder (art, sounds, models, text, and code
and data ported from its classes) is under Creative Commons Attribution-ShareAlike 4.0 (https://creativecommons.org/licenses/by-sa/4.0/);
changes were made (a new implementation for 1.21.1, scaled or recoloured files). Share-alike applies to the adapted parts and anything
built from them. `CREDITS.md` lists every adapted file and the licence boundary; `PERMISSIONS.md` the permissions. Thaumaturge (Leclowndu93150 and contributors) is a dependency and is not included; this
mod is not affiliated with or endorsed by its author or by Modbder.
