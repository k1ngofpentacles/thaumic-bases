# Credits

- **Thaumic Bases** by Modbder (https://www.curseforge.com/minecraft/mc-mods/thaumic-bases, source https://github.com/Modbder/ThaumicBases;
  Creative Commons Attribution-ShareAlike 4.0, https://creativecommons.org/licenses/by-sa/4.0/; 1.7.10 version 1.3.1710.4,
  and 1.8.9 version 2.1.189.32 for the finish-without-tobacco fix): the design, numbers, text and art this mod ports. Changes were made:
  the code is a new implementation for NeoForge 1.21.1, and the files below are marked "unaltered" or "altered".
- **Thaumaturge** by Leclowndu93150 and contributors: the host mod this is built on (compile-only, never shipped here). Not affiliated
  with or endorsed by them or by Modbder.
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
