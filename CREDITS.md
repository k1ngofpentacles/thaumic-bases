# Credits

- **Thaumic Bases** by Modbder (Creative Commons Attribution 3.0, https://creativecommons.org/licenses/by/3.0/; 1.7.10 version 1.3.1710.4,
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
