# Credits

- **Thaumic Bases** by Modbder (https://www.curseforge.com/minecraft/mc-mods/thaumic-bases, source https://github.com/Modbder/ThaumicBases;
  Creative Commons Attribution 3.0, https://creativecommons.org/licenses/by/3.0/; 1.7.10 version 1.3.1710.4,
  and 1.8.9 version 2.1.189.32 for the finish-without-tobacco fix): the design, numbers, text and art this mod ports. Changes were made:
  the code is a new implementation for NeoForge 1.21.1, and the files below are marked "unaltered" or "altered".
- **Thaumaturge** by Leclowndu93150 and contributors: the host mod this is built on (compile-only, never shipped here). Not affiliated
  with or endorsed by them or by Modbder.
- Port code and adaptation: k1ngofpentacles (MIT).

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
- `item/ThauminiteCompassItem`, `client/CompassClient`, `compass/SpawnerFinder`: from 1.8.9's `ItemSpawnerCompass`, `TBUtils` and
  `TBEventHandler` (the beam numbers and the nearest-spawner search).
- `api/bracelet/*`, `bracelet/*`, `client/Bracelet*`, `network/Bracelet*`: from `ItemCastingBracelet` (the thirteen kinds, capacities, caps,
  rods' recharge, recipes and research). The casting code, key, radial, HUD and rendering are Thaumic Concilium's (WTFPL), moved here.

## Art copied from Thaumic Bases (CC BY 3.0, Modbder), renamed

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
