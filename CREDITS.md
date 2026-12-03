# Credits

- **Thaumic Bases** by Modbder (https://www.curseforge.com/minecraft/mc-mods/thaumic-bases, source https://github.com/Modbder/ThaumicBases;
  Creative Commons Attribution-ShareAlike 4.0, https://creativecommons.org/licenses/by-sa/4.0/; 1.7.10 version 1.3.1710.4,
  and 1.8.9 version 2.1.189.32 for the finish-without-tobacco fix): the design, numbers, text and art this mod ports. Changes were made:
  the code is a new implementation for NeoForge 1.21.1, and the files below are marked "unaltered" or "altered".
- **Thaumaturge** by Leclowndu93150 and contributors: the host mod this is built on (compile-only, never shipped here). Not affiliated
  with or endorsed by them or by Modbder.
  The ukulele's first-person cast swirl draws with Thaumaturge's own beam textures and render types (`BeamRenderType.NODE_TYPE`,
  `TRUNK_BEAM`) by reference at run time; nothing of them is copied into or shipped with this mod.
  The dual-cast look (two hands joining) likewise uses Thaumaturge by reference at run time, copying and shipping nothing: the sparkle
  particle through `ClientEffects.drawSimpleSparkle`, the sounds `thaumaturge:hhon`, `thaumaturge:wandfail` and `thaumaturge:hhoff` by id,
  and `WandTipTracker.firstPersonTip()` for the wand tip. In the own view, while joined, it draws the held wand through Thaumaturge's
  public `WandRenderers.render(WandItemSpecialRenderer.context(...))` (with `WandItemSpecialRenderer.extract` and `tipModelY`) and tells the
  host where its tip is with `WandTipTracker.capture(...)`; it reads the main-hand spell's delivery with `FocusCaster.socketedFocus` and
  `FocusItems.spell`. The own view's dots use vanilla's `minecraft:textures/particle/flash.png` by reference.
  Wand-tip starts (0.15.0): four small client mixins into Thaumaturge's classes (`BeamAnchor.castPoint`, `WandTipTracker.WandSource.tip`,
  `StreamEffectClientHandler.dispatch`, `NodeRenderer.drainHand`) hand the host the drawn wand tip as the start of its beams, bolts and
  drain streams. A fifth (0.15.2) into `StreamEffectClientHandler.localWand` answers "no local wand" for the own player's bracelet beam beside
  an idle wand. Each only changes a returned value or one argument; no Thaumaturge code is copied.
  The off-hand wand cast's look (0.16.0) uses Thaumaturge by reference at run time, copying and shipping nothing: the rune ring round the
  wand draws Thaumaturge's script texture `thaumaturge:textures/misc/script.png` (Thaumaturge asset, by its author's permission,
  `docs/licences/thaumaturge-assets-permission.md` in the workspace; unaltered, by reference) through its public render type
  `TTRenderTypes.entityAdditiveEmissive`; the ring's code is our own, laid out to look like the ring Thaumaturge draws round a sceptre
  (ten glyphs, the same turn and pulse). In the own view the off-hand wand is drawn through `WandRenderers.render(...)` and its tip is
  shown to the host with `WandTipTracker.capture(...)`, as for the joined cast. The lights on focus and gem use vanilla's `flash.png`.
- Port code and adaptation: k1ngofpentacles (MIT).

## Licence boundary (0.5.1: all adapted Thaumic Bases material is CC BY-SA 4.0, our own is MIT)

Modbder's statements disagree (repo LICENSE CC0, README CC BY-SA 4.0, CurseForge CC BY 3.0); the strictest reading applies
(`docs/audits/oculifelis-comparison.md` in the workspace). Share-alike: the adapted parts stay CC BY-SA 4.0 in every copy and fork.

**CC BY-SA 4.0 (adapted from Thaumic Bases, or mixed):**
- Java: `block/**`, `item/**`, `tree/**` (the four trees: the aura and fire numbers are the original's) (all classes ported from the original's logic), `bracelet/**`, `api/**`, `compass/**`, `ukulele/**`,
  `client/Bracelet*`, `client/Ukulele*`, `client/Compass*`, `network/Bracelet*`, `registry/TBSounds.java` and `registry/TBMaterials.java`
  (the numbers and tracks come from the original). Their bracelet casting code from Thaumic Concilium (WTFPL) is a permissive source and
  travels with them.
- Art and sounds copied from Thaumic Bases: every row of the art table below that names a Thaumic Bases original (the files under
  `assets/thaumicbases/textures/item`, `textures/block` and `textures/*.png`, `models/item/*.obj`, `sounds/guitar/**`), including the altered ones.
- Text: `assets/thaumicbases/lang/en_us.json` (verbatim original lines mixed with ours: BY-SA as a whole) and `tools/original/*.lang`.
- Data from the original's recipes, research and aspects: `data/thaumicbases/recipe/**`, `data/thaumicbases/thaumaturge/**`, `data/thaumaturge/data_maps/**`.
- Generators `tools/gen_b*.py`, `tools/genlib.py`, `tools/gen_lang.py`, `tools/original/**` (they embed the original's numbers and text).

**MIT (ours):** `ThaumicBases.java` wiring, `registry/TBBlocks|TBItems|TBCreativeTabs|TBDataComponents` structure, `client/TBClient`, `network/TBNetwork`,
build files, tag JSON (`data/**/tags/**`), blockstates and block/item model JSON, `tools/gen_all.py`, `tools/draw_primal_shroom.py`,
the new art marked "new art" below (the bracelet icons, `primal_shroom_stage_3.png`), and the ukulele pose code (`client/UkuleleFirstPerson`,
`UkuleleStrum`, `UkuleleArmPose`, `UkuleleBodyLayer`) where it is not adapted from the original. Where a file above is a mix, it is BY-SA.

**Neither (Thaumaturge assets, its author's permission, `PERMISSIONS.md`):** the rows below that start "Thaumaturge `textures/...`" and their
recoloured thauminite and brass copies. They derive from Thaumaturge's art, not Thaumic Bases', so their terms are Thaumaturge's.

**Unclassified:** none. The thauminite item icons are recoloured Thaumaturge art, not Thaumic Bases art; `thauminite_block.png` and
`thauminite_shears.png` are Thaumic Bases art (BY-SA).

## Code adapted from Thaumic Bases classes (rewritten for NeoForge 1.21.1, behaviour and numbers kept)

- `block/TobaccoCropBlock`: from `BlockTBPlant` (growth delay 16, drops, bonemeal).
- `item/TobaccoItem` and the `api/ITobacco` interface: from `TBTobacco` and `ITobacco` (the nine effects).
- `item/SmokingPipeItem`: from `ItemSmokingPipe` (use, smoke, finish), with the 1.8.9 version's fix for a finish without tobacco.
- `item/MortarItem`: from `ItemMortarAndPestle`.
- `registry/TBMaterials`, `item/ThauminiteArmorItem`: from `TBItems` (tool and armour materials) and `ItemThauminiteArmor` (vis discount 5/2/3/1).
- `item/CrystalClusterItem` (1.8.9 `ItemShardCluster`: amounts and the mixed cluster's colour fade, in `client/TBClient`), `item/UkuleleItem`,
  `ukulele/UkuleleVariant`, `ukulele/UkuleleEffects`, `client/UkuleleClient` (1.8.9 `ItemUkulele` and `TBClient.GuitarSound`: costs, delays,
  intervals, the nine effects, the music; the note particles' original form behind `thaumicbases.ukulele.notes=original`). The ukulele's
  first-person and third-person playing poses (`client/UkuleleFirstPerson`, `UkuleleStrum`, `UkuleleArmPose`, `UkuleleBodyLayer`) are ours,
  changed from 1.8.9 `UkuleleRenderer` (user decisions D7-D9).
  `bracelet/BraceletAuraDraw` and the brass kind are new (the original's text only claimed the draw).
- `block/TBLogBlock`, `block/TBLeavesBlock`, `block/TBPlanksBlock`, `block/TBSaplingBlock`, `tree/TBTree`, `tree/TreeAura`: from `BlockTBLog`,
  `BlockTBLeaves` and `BlockTBSapling` (1.3.1710.4) and 1.8.9's `BlockTBPlanks` and `BlockWoodSlab` (fire values, particles, the ground conversion
  ratios, the spawn lists, the drop chances). The Dynamic Trees glue (`compat/dynamictrees/**`, `tree/OptionalTreeFeature`) is ours (MIT), written
  against the public layout of Dynamic Trees and Thaumaturge.
- `item/ThauminiteCompassItem`, `client/CompassClient`, `compass/SpawnerFinder`: from 1.8.9's `ItemSpawnerCompass`, `TBUtils` and
  `TBEventHandler` (the beam numbers and the nearest-spawner search).
- `api/bracelet/*`, `bracelet/*`, `client/Bracelet*`, `network/Bracelet*`: from `ItemCastingBracelet` (the thirteen kinds, capacities, caps,
  rods' recharge, recipes and research). The casting code, key, radial, HUD and rendering are Thaumic Concilium's (WTFPL), moved here.

## Art copied from Thaumic Bases (CC BY-SA 4.0, Modbder), renamed

| Original (`assets/thaumicbases/textures/`) | Ours (`assets/thaumicbases/textures/`) | State |
|---|---|---|
| `items/smokingPipe.png` | `item/greatwood_pipe.png` | unaltered |
| `items/smokingPipe_silverwood.png` | `item/silverwood_pipe.png` | unaltered |
| `items/mortar.png` | `item/mortar.png` | unaltered |
| `items/tobacco_leaves.png`, `tobacco_seeds.png` | `item/tobacco_leaves.png`, `tobacco_seeds.png` | unaltered |
| `items/tobacco_pile.png`, `tobacco_eldritch.png`, `tobacco_fighting.png`, `tobacco_hunger.png`, `tobacco_knowledge.png`, `tobacco_mining.png`, `tobacco_sanity.png`, `tobacco_tainted.png`, `tobacco_wispy.png` | `item/<same name>.png` | unaltered |
| `blocks/tobacco/stage_0.png` to `stage_7.png` | `block/tobacco_stage_0.png` to `tobacco_stage_7.png` | unaltered |
| `thaumonomicon/bases.png` | `category.png` | unaltered |
| `blocks/sugarcaneblock.png`, `blocks/blazeblock.png` | `block/sugarcaneblock.png`, `block/blazeblock.png` (the reed and blaze bracelet bands) | unaltered |
| (bracelet item icons) | `item/<kind>_bracelet.png` | new art drawn by `tools/gen_b2.py` (colours taken from the original's band materials) |
| `thaumonomicon/background.png` | `researchback.png` | altered: scaled 2x (nearest neighbour) from 512 to 1024 pixels to match the host's research background size |
| `blocks/thauminiteblock.png` (1.3.1710.4) | `block/thauminite_block.png` | unaltered |
| `items/thauminite/thauminiteshears.png` (1.3.1710.4) | `item/thauminite_shears.png` | unaltered |
| Thaumaturge `textures/item/ingot_thaumium.png`, `nugget_thaumium.png`, `thaumium_{axe,hoe,pickaxe,shovel,sword,helm,chest,legs,boots}.png` (Thaumaturge assets, by its author's permission, `docs/licences/thaumaturge-assets-permission.md` in the workspace) | `item/thauminite_{ingot,nugget,axe,hoe,pickaxe,shovel,sword,helmet,chestplate,leggings,boots}.png` | altered: hue rotated to blue and lightened by `tools/gen_b3.py` (handles and outlines kept) |
| Thaumaturge `textures/models/armor/thaumium_layer_1.png`, `thaumium_layer_2.png` (same permission) | `models/armor/thauminite_layer_1.png`, `thauminite_layer_2.png` | altered: hue rotated to blue and lightened by `tools/gen_b3.py` |
| Thaumaturge `textures/item/wand_cap_thaumium.png` and its `.png.mcmeta` (same permission) | `item/wand_cap_thauminite.png` and `.png.mcmeta` | altered: hue rotated to blue and lightened by `tools/gen_b3.py`; the animation file is copied unchanged |
| Thaumaturge `textures/models/wand_cap_thaumium.png` (same permission) | `models/wand_cap_thauminite.png` (the cap's model texture) | altered: hue rotated to blue and lightened by `tools/gen_b3.py` |
| `textures/blocks/spawnerCompassUV.png` (1.8.9, 2.1.189.32) | `item/thauminite_compass_uv.png` | unaltered |
| `models/spawnerCompass/compass.obj` (1.8.9, 2.1.189.32) | `models/item/thauminite_compass.obj` (+ our `.mtl`) | altered: every vertex moved by +0.5 (recentred on the item pivot), material renamed `tex` |
| `assets/thaumicbases/lang/en_US.lang` text of thauminite, its tools, caps and research (1.3.1710.4), and the compass lines (1.8.9) | `lang/en_us.json` | verbatim; port-only recipe lines are ours |
| `textures/items/shardCluster.png` (1.8.9, 2.1.189.32) | `item/crystal_cluster.png` (tinted in game by `client/TBClient`) | unaltered |
| `textures/items/ukulele/ukulelebase.png`, `ukulelestrings.png`, `ukulelehandle.png` (1.8.9) | `item/ukulele_base.png`, `ukulele_strings.png`, `ukulele_handle.png` | unaltered |
| `models/ukulele/ukulele.obj` (1.8.9) | `models/item/ukulele.obj` (+ our `.mtl`) | altered: every vertex moved by +0.5 (recentred on the item pivot), the three materials renamed `base`, `strings`, `handle` |
| `sounds/{simple,knowledge,calming,electric,resistance,buffing,confusion,growth,love}.ogg` (1.8.9) | `sounds/guitar/<same name>.ogg` (`sounds.json`: `thaumicbases:guitar.<name>`) | unaltered |
| `sounds/guitar/<tune>.ogg` above (Thaumic Bases 1.8.9 2.1.189.32, Modbder, treated as CC BY-SA 4.0) | `sounds/guitar/cast/<tune>.ogg` and `sounds/guitar/channel/<tune>.ogg` (nine tunes each) | altered: cut, pitch-shifted, layered, enveloped and level-shaped by `tools/gen_ukulele_cast_sounds.py` (ours, MIT); the files stay under CC BY-SA 4.0 |
| Thaumaturge `textures/models/wand_cap_gold.png` (Thaumaturge assets, by its author's permission, `docs/licences/thaumaturge-assets-permission.md` in the workspace) | `textures/models/wand_cap_brass.png` (the brass cap's model texture) | altered: multiplied by a brass tint by `tools/gen_b4.py`; the cap's item icon references Thaumaturge's `item/wand_cap_gold` and is tinted in game |
| (brass bracelet icon) | `item/brass_bracelet.png` | new art drawn by `tools/gen_b2.py` |
| `assets/thaumicbases/lang/en_US.lang` lines for the brass bracelet, crystal clusters, ukuleles and their research (1.8.9) | `lang/en_us.json` (from `tools/original/en_US_tb18.lang`) | verbatim; port-only recipe lines are ours |
| `blocks/quicksilverBlock.png`, `quicksilverBrick.png`, `dust_block.png`, `eldritchArk.png`, `ironGreatwood.png` (1.3.1710.4) | `block/quicksilver_block.png`, `quicksilver_brick.png`, `salis_mundus_block.png`, `gold_etched_obsidian.png`, `iron_framed_greatwood.png` | unaltered |
| `blocks/cobblestone.png`, `cobblestone_mossy.png`, `gravel.png`, `brick.png`, `lapis_block.png` (1.3.1710.4) | `block/ancient_cobblestone.png`, `ancient_mossy_cobblestone.png`, `ancient_gravel.png`, `ancient_bricks.png`, `ancient_lapis_block.png` | unaltered |
| `blocks/{iron,gold,diamond}_block.png` and `{iron,gold,diamond}_block_side.png` (1.3.1710.4) | `block/ancient_{iron,gold,diamond}_block.png` and `ancient_{iron,gold,diamond}_block_side.png` | unaltered |
| `blocks/crystal/{air,fire,water,earth,order,entropy,mixed,tainted}.png` (1.3.1710.4) | `block/<kind>_crystal_block.png` (the slabs use the same files) | unaltered |
| `assets/thaumicbases/lang/en_US.lang` lines for the decor blocks, slabs, crystal blocks and the alchemy research (1.3.1710.4) | `lang/en_us.json` (from `tools/original/en_US.lang`) | verbatim; port-only recipe lines are ours |
| `blocks/{plax,metalleat,lazullia,lucrite}/stage_0..7.png`, `{glieonia,voidPlant,sweed,knoze}/stage_0..3.png`, `aspectshroom/stage_0..2.png` (1.3.1710.4) | `block/<plant>_stage_N.png` (`void_crop`, `primal_shroom` stages 0-2, `knose`) | unaltered |
| (primal shroom, mature stage) | `block/primal_shroom_stage_3.png`, `block/primal_shroom_stage_3_glow.png` (animated) | new art drawn with the art kit by `tools/draw_primal_shroom.py` (the original's file matched a tier C texture, so it is not used); the fleck colours are the six primal aspect colour values from Thaumaturge's aspect definitions |
| `blocks/briar/stage_N_{bot,top}.png`, `aurelia/{closed,open,petal}.png`, `flaxium.png`, `rainbowCacti/{top,side,bottom}.png`, `redlon/redlon_{disconnected,connected}.png`, `blazingFluid/block.png` (+ `.mcmeta`) and `leftovers.png` (1.3.1710.4) | `block/briar_stage_N_{bot,top}.png`, `aurelia_{closed,open}.png`, `aurelia_petal.png`, `flaxium.png`, `rainbow_cactus_{top,side,bottom}.png`, `redlon_stem.png`, `redlon_stem_connected.png`, `pyrofluid.png` (+ `.mcmeta`), `pyrofluid_hardened.png` | unaltered |
| `items/{plax_seeds,metalleat_seeds,lucrite_seeds,lazullia_seeds,briar_seedbag,aurelia_petal,rosehip_syrup}.png`, `knose_seed.png`, `seeds_sweed.png`, `redlon_seed.png`, `glieonia_seed.png`, `void_seed.png`, `bucket_blazing_fluid.png`, `knose/<kind>Fragment.png` (1.3.1710.4) | `item/<same name>.png`, `knose_sprout.png`, `sweed_seeds.png`, `redlon_seeds.png`, `glieonia_seeds.png`, `void_seeds.png`, `pyrofluid_bucket.png`, `<kind>_fragment.png` | unaltered |
| `blocks/{goldenOak,peacefullTree,netherTree,enderTree}/sapling.png` and `blocks/{peacefullTree,netherTree,enderTree}/leaves.png` (1.3.1710.4) | `block/<tree>_sapling.png`, `block/{peaceful,nether,ender}_leaves.png` (tree = `golden_oak`, `peaceful`, `nether`, `ender`) | unaltered |
| `blocks/{peacefullTree,netherTree,enderTree}/{log,log_top}.png` and `blocks/enderTree/planks.png` (1.3.1710.4) | `block/<tree>_log.png`, `block/<tree>_log_top.png`, `block/ender_planks.png` | unaltered |
| `blocks/goldenOak/{log,log_top,planks}.png`, `blocks/{peacefullTree,netherTree}/planks.png` (1.8.9, 2.1.189.32) | `block/golden_oak_log.png`, `block/golden_oak_log_top.png`, `block/golden_oak_planks.png`, `block/{peaceful,nether}_planks.png` | unaltered |
| `assets/thaumicbases/lang/en_US.lang` lines for the four trees, their wood and research (1.3.1710.4; the wood and slab names 1.8.9, "Peacefull" corrected to "Peaceful") | `lang/en_us.json` (from `tools/original/en_US.lang` and `en_US_tb18.lang`) | verbatim except that spelling; port-only recipe lines are ours |
| Thaumaturge `textures/block/leaves_silverwood.png` (Thaumaturge assets, by its author's permission, `docs/licences/thaumaturge-assets-permission.md` in the workspace; altered Thaumaturge (leaves_silverwood)) | `block/golden_oak_leaves.png` | altered: hue turned to gold, lightness and alpha kept, by `tools/gen_b6.py` (user decision E5; replaces the Thaumic Bases original, which the asset audit found derived from Thaumcraft art) |
| `blocks/peacefullTree/log.png` (1.3.1710.4) | `block/peaceful_log_plain.png` (the side of every peaceful log but the heart-state one) | altered: the heart pixels inpainted from the surrounding bark by `tools/gen_b6.py` (user decision E10); `block/peaceful_log.png` stays the unaltered original with the heart |
| `blocks/campfire.png` (1.3.1710.4) | `item/campfire.png` (the campfire's inventory icon) | unaltered |
| `items/shears.png`, `items/flint_and_steel.png` (1.3.1710.4) | `item/void_shears.png`, `item/void_flint_and_steel.png` | unaltered |
| `blocks/spike/{iron,thaumic,void}.png` and `{iron,thaumic,void}_bloody.png` (1.3.1710.4) | `block/{iron,thaumic,void}_spikes.png` and `block/{iron,thaumic,void}_spikes_bloody.png` | unaltered |
| `blocks/cryingObelisk/cryingObsidian.png`, `cryingObelisk_TB.png`, `cryingObelisk_sideT.png`, `cryingObelisk_sideB.png` (1.3.1710.4) | `block/crying_obelisk.png`, `crying_obelisk_caps.png`, `crying_obelisk_top.png`, `crying_obelisk_bottom.png` | unaltered |
| `sounds/fire_loop.ogg` (1.3.1710.4) | `sounds/fire_loop.ogg` (`thaumicbases:fire.loop`) | unaltered |
| Thaumaturge `textures/item/cloth_chest.png`, `cloth_legs.png`, `cloth_boots.png` (Apprentice's Robes; Thaumaturge assets, by its author's permission, `docs/licences/thaumaturge-assets-permission.md` in the workspace) | `item/bloody_robe.png`, `item/bloody_leggings.png`, `item/bloody_boots.png` | altered Thaumaturge: the grey pixels multiplied by one blood-red colour (`BLOODY_TINT` in `tools/gen_b7.py`); the gold trim icons (`cloth_*_over.png`) are used from Thaumaturge by reference, not copied |
| Thaumaturge `textures/models/armor/robes_layer_1.png`, `robes_layer_2.png` (same permission) | `models/armor/bloody_layer_1.png`, `bloody_layer_2.png` | altered Thaumaturge: the grey pixels multiplied by the same blood-red colour by `tools/gen_b7.py`; the trim layers (`robes_layer_N_over.png`) are used by reference |
| Thaumaturge `textures/block/arcane_stone_1.png`, `log_greatwood.png`, `textures/item/cloth_*_over.png` (same permission) | none: referenced by the brazier, campfire and bloody robe models and the bloody armour material | by reference (not copied) |
| `blocks/thaumiumAnvil/{base,top_damaged_0,top_damaged_1,top_damaged_2}.png`, `blocks/voidAnvil/<same>` (1.3.1710.4) | `block/{thaumium,void}_anvil_base.png`, `block/{thaumium,void}_anvil_top_{0,1,2}.png` | unaltered (the model is vanilla's `template_anvil`) |
| `items/wand_rod_thaumium_uv.png`, `items/wand_rod_void_uv.png` (1.3.1710.4) | `models/wand_rod_thaumium.png`, `models/wand_rod_void.png` (the rod sheets; the staffs use the same sheets, as the host's do) | unaltered |
| `items/thaumium_wand_core.png`, `items/void_wand_core.png`, `items/herobrinesScythe.png` (1.3.1710.4) | `item/thaumium_wand_rod.png`, `item/void_wand_rod.png`, `item/herobrines_scythe.png` | unaltered |
| Thaumaturge `textures/item/staff_rod_obsidian.png` (Thaumaturge assets, by its author's permission, `docs/licences/thaumaturge-assets-permission.md` in the workspace) | `item/thaumium_staff_rod.png`, `item/void_staff_rod.png` | altered Thaumaturge: each pixel's brightness mapped onto the colour ramp of our thaumium or void rod icon by `tools/gen_b7.py` |
| `assets/thaumicbases/lang/en_US.lang` lines for the anvils, the two rods, the scythe and their research (1.3.1710.4); the scythe's tooltip line (from `ItemHerobrinesScythe.java`) | `lang/en_us.json` (from `tools/original/en_US.lang`) | verbatim; the staff names and the recipe lines are ours |
| 1.8.9 `HerobrinesScytheMH.java` display transforms (gui, first and third person scales and rotations) | `models/item/herobrines_scythe.json` `display` | the numbers, in the 1.21 model format |
| Thaumaturge `textures/item/fabric.png` (same permission) | `item/bloody_fabric.png` | altered Thaumaturge: redrawn in the robes' blood red (`redden` in `tools/gen_b7.py`), brightness kept. Audit note: bloody_fabric descends from the host `thaumaturge:item/fabric.png` (permitted host asset); its DERIVED match to Thaumaturge Tinker `spellcloth.png` (corr 0.91) is the host file's own (the unaltered host icon gives the same match) |
| `textures/enchantments/{elder_knowledge,eldritch_bane,magic_touched,tainted,vaporising}.png` (1.3.1710.4, 512 px) | `textures/research/{elder_knowledge,eldritch_bane,magic_touch,tainted,vaporising}.png` (32 px research icons) | altered: reduced to 32 px by averaging each 16x16 block (`box_down` in `tools/gen_b8.py`) |
| `textures/thaumonomicon/enchantments_icon.png` (1.3.1710.4) | `textures/research/enchantments.png` | unaltered |
| `lang/en_US.lang` lines for the five enchantments, the enchantments stub and their research (1.3.1710.4) | `lang/en_us.json` (from `tools/original/en_US.lang`) | verbatim; the recipe lines are ours |
| Our Forbidden Magic adapter, `TtEnchantInfusion` (MIT, same author) | `enchantment/TBEnchantInfusion.java` (`thaumicbases:infusion_enchantment`) | adapted from our Forbidden Magic adapter |
| `textures/items/foci/{drain,experience,flux,activation}/foci.png` (1.3.1710.4) | `textures/foci/{drain,experience,flux_scrub,remote_use}.png` (the four spell-part icons and their research icons) | unaltered |
| `lang/en_US.lang` lines for the four foci, their upgrade names and research (1.3.1710.4) | `lang/en_us.json` (from `tools/original/en_US.lang`) | the first page of each entry verbatim; the upgrade pages reworded for the part settings (ours) |
| `textures/items/revolver/revolverHandleUV.png` (1.3.1710.4) | `textures/item/revolver.png` (stand-in item sprite) | unaltered |
| `textures/items/revolver/*.png` (nine files: handle, barrel, dark metal, gun, press and the four upgrade sets, 1.3.1710.4) | `textures/item/revolver/{handle,barrel,dark_metal,gun,press,dark_metal_eldritch,gun_primal,gun_tainted,handle_void}.png` (lower-case names) | unaltered |
| `models/revolver/revolver.obj` and `.mtl` (1.3.1710.4) | `models/item/revolver.obj` (drawn by the revolver's item renderer) | unaltered |
| `textures/gui/revolver.png` (1.3.1710.4) | `textures/gui/revolver.png` | unaltered |
| `sounds/revolver_shot.ogg`, `revolver_no_ammo.ogg`, `revolver_reload.ogg` (1.3.1710.4) | `sounds/revolver_shot.ogg`, `revolver_no_ammo.ogg`, `revolver_reload.ogg` | unaltered |
| `textures/thaumonomicon/revolver/*.png` (fifteen upgrade icons, 128 px, 1.3.1710.4) | `textures/research/revolver/<upgrade>.png` | altered: scaled to 32 px by block averaging (`box_down` in `tools/gen_b9.py`) |
| `lang/en_US.lang` lines for the revolver, its fifteen upgrades and their research (1.3.1710.4) | `lang/en_us.json` (from `tools/original/en_US.lang`) | verbatim except: Efficiency's line and the cost sentence of the third page reworded, "Telum" is "Aversio", "Atropods" is "Arthropods", the recipe lines are ours |
| `RevolverUpgrade.java`, `ItemRevolver.java`, `EntityRevolverBullet.java`, `RevolverInfusionRecipe.java` (1.3.1710.4) | `revolver/**`, `item/RevolverItem.java`, `entity/RevolverBullet.java`, `menu/RevolverMenu.java`, `client/Revolver*` | the numbers and logic, reimplemented |
| `textures/blocks/relocator/rotatedside.png` (1.3.1710.4) | `textures/block/relocator_rotatedside.png` | unaltered |
| `textures/blocks/voidblock.png` (1.3.1710.4) | `textures/block/void_block.png` | unaltered |
| `textures/items/concentratedTaint.png` (1.3.1710.4) | `textures/item/concentrated_taint.png` | unaltered |
| `ItemConcentratedTaint.java` (1.3.1710.4) | `item/ConcentratedTaintItem.java` | the numbers and logic, reimplemented; its lines `item.concentratedTaint.name` and `tb.txt.howlBelow|howlDeeper|taintDevelop` verbatim (messages renamed `message.thaumicbases.*`) |
| (research `taint_minor` page text and subtitle) | `lang/en_us.json` (`research.thaumicbases.taint_minor.*`) | ours: the original has no text for `TB.TaintMinor`; written for the port (user wording, 2026-11-30), MIT |
| `BlockRelocator.java`, `TileRelocator.java` (1.3.1710.4) | `block/TBRelocatorBlock.java`, `block/entity/RelocatorBlockEntity.java`, `block/RelocatorWand.java` | the numbers and logic (range 10 per chained relocator, thrust 0.1, sneaking reverses, wand turning); the vis charge, speed clamp and fall reset follow the host Levitator (D10) |
| Thaumaturge `textures/block/levitator_{top_on,top_off,bottom,side_on}.png` | referenced (not copied) by `models/block/relocator_*.json` | Thaumaturge assets, by reference; the model geometry is the host Levitator's, re-aimed |
| `textures/blocks/overchanter/{top,side}.png` and their `.mcmeta` (1.3.1710.4) | `textures/block/overchanter_{top,side}.png` (+ `.mcmeta`) | unaltered (the bottom, a copy of a Thaumcraft 4 texture, is replaced by the host `metal_thaumium` by reference) |
| `textures/blocks/entityDeconstructor/glass.png` (1.3.1710.4) | `textures/block/entity_deconstructor_glass.png` | unaltered (the gold frame, a copy of a Thaumcraft 4 texture, is replaced by vanilla `gold_block` by reference) |
| `models/entityDeconstructor/deconstructor.obj` (1.3.1710.4) | `models/block/entity_deconstructor.obj` (+ generated `.mtl`) | altered: vertices scaled by 0.4 and moved to the block centre (the original renderer scale), materials renamed, mtl rewritten (`tools/gen_b10b.py`) |
| `TileOverchanter.java`, `BlockOverchanter.java`, `TileEntityDeconstructor.java`, `BlockEntityDeconstructor.java`, `RenderOverchanter.java`, `ContainerOverchanter.java` (1.3.1710.4) | `block/TBOverchanterBlock.java`, `block/entity/OverchanterBlockEntity.java`, `machine/Overchanting.java`, `block/TBEntityDeconstructorBlock.java`, `block/entity/DeconstructorBlockEntity.java`, `menu/OverchanterMenu.java`, `client/Overchanter*` | the numbers and logic (see the class comments for the fixes); the overchanter text reworded where J1 changes it ("twice" to "once") |
| Thaumaturge `textures/block/smelter_basic_{front_off,front_on,side}.png` | `textures/block/alumentum_furnace_{front_off,front_on,side}.png` | altered: every coloured pixel pulled to an orange-gold hue with more saturation, the Alumentum Alchemical Furnace look (`tools/gen_b12b.py`); the model is the host smelter_basic's shape, its top (`smelter_top`) is referenced |
| `TileAdvAlchemicalFurnace.java`, `BlockAdvAlchemicalFurnace.java`, `tb.rec.advAlc.page.0` and the research text (1.3.1710.4) | `block/AlumentumFurnaceBlock.java`, `block/entity/AlumentumFurnaceBlockEntity.java`, `mixin/SmelterHandOverMixin.java`, research `advanced_alchemical_furnace` | the rule (twice the basic rate on alumentum only) and the research text; the block is named "Alumentum Alchemical Furnace" (decision Q3 A) |
| Thaumaturge `textures/block/levitator_{top_on,side_on}.png` and `relocator/rotatedside.png` (1.3.1710.4) | `textures/block/relocator_pull_{top,side,rotatedside}.png` | altered: every coloured pixel takes a violet hue, the pull variant look (`tools/gen_b10.py`) |
| `textures/blocks/nodeManipulator/{baseUVMap,foci_<name>}.png` (1.3.1710.4) | `textures/block/node_manipulator_base.png`, `textures/block/node_focus_<name>.png` | unaltered |
| `models/nodeManipulator/nodeManipulator.obj`, `foci.obj` (1.3.1710.4) | `models/block/node_manipulator.obj`, `models/item/node_focus.obj` (+ generated `.mtl`) | altered: vertices moved and scaled as the original renderers did (manipulator: rotated 180 degrees about x, scaled 0.5; focus item: scaled 0.25), materials renamed (`tools/gen_b11.py`) |
| `TileNodeManipulator.java`, `BlockNodeManipulator.java`, `ItemNodeFoci.java` (1.3.1710.4) | `block/TBNodeManipulatorBlock.java`, `block/entity/NodeManipulatorBlockEntity.java`, `item/NodeFocusItem.java`, `node/NodeFocus.java`, `client/NodeManipulatorRenderer.java` | the numbers and logic; the D3 fixes are in the class comments |
| `textures/blocks/nodeLinker/nodeLinkerUV.png` (1.3.1710.4) | `textures/block/node_linker.png` | unaltered |
| `textures/blocks/nodeLinker/nodeLinkerUV.png` (1.3.1710.4) | `textures/block/aura_linker.png` | altered: recoloured to a pale teal (hue 0.48), the aura linker look (K3, `tools/gen_b11b.py`) |
| `models/nodeLinker/nodeLinker.obj` (1.3.1710.4) | `models/block/node_linker.obj` (+ generated `.mtl`), used by both linkers | altered: vertices scaled 0.5 and moved to the block as the original renderer drew it, materials renamed (`tools/gen_b11b.py`) |
| `TileNodeLinker.java`, `BlockNodeLinker.java`, `RenderNodeLinker.java` (1.3.1710.4); `TileAuraLinker.java`, `BlockAuraLinker.java` (2.1.189.32) | `block/TBLinkerBlock.java`, `TBNodeLinkerBlock.java`, `TBAuraLinkerBlock.java`, `block/LinkerWand.java`, `block/entity/{Abstract,Node,Aura}LinkerBlockEntity.java`, `client/LinkerRenderer.java` | the numbers and logic; the D3 fixes, K1 and K4 are in the class comments and `docs/PORT_STATUS.md` |
