# Thaumic Bases port status

## B2 (0.2.0): built 2026-11-28, pack-tested (batch `bases_`), not tested in game

Content: the thirteen casting bracelets (iron, gold, greatwood, thaumium, silverwood, reed, bone, obsidian, blaze, ice, quartz, void,
primal), worn in the Curios bracelet slot, cast with the cast key (V), focus by the change-focus radial; their thirteen recipes (arcane
workbench for the first four, infusion for the rest), thirteen research entries on the original's cells, the bracelet API
(`api/bracelet`) and the moved casting code. The code, keys, payloads and rendering are Concilium 0.23.0's (`7f1ad9a`), moved here;
Concilium's own seven bracelets become a client of the API in its next build (lane thaumic-concilium).
Design: `../../docs/design/tb-b2-design.md`.

### Lane calls (design note)
1. Thaumium and void bracelets recharge (`WandRodPrimalOnUpdate`, all primals), as 1.3's rods did.
2. Thaumium bracelet cap: thaumium until B3 adds thauminite.
3. All bracelet rods are wand rods, not staffs (the primal one too).
4. Cast key, radial, HUD, Curios slot and band rendering moved as built; the drum stance and the guard stance become `BraceletStance` and
   `BraceletCastGate`; the volley stays a kind flag (no Bases kind sets it).
5. Ids and lang keys move to `thaumicbases` without migration; payloads `thaumicbases:bracelet_cast/_focus/_fx`.

### Builder notes (to be checked against the original by the lane)
- Primal bracelet complexity: the original's 4 is clamped to the host's maximum 3 (the host refuses 4 at load).
- Original complexity 0 becomes 1 (the host's minimum), as in B1; "concealed" is `hidden`; `setSpecial` is `spiky`.
- `iron_bracelet` (a parentless root in 1.3) has the host crucible entry `thaumaturge:base_alchemy` as its parent, as the tobacco root does.
- The hidden host parents of 1.3's copies (`TB.CAP_gold`, `TB.ROD_greatwood`, ..., `TB.ROD_primal_staff`) are `~thaumaturge:cap_gold`,
  `rod_greatwood`, `rod_silverwood`, `rod_reed`, `rod_blaze`, `rod_obsidian`, `rod_ice`, `rod_quartz`, `rod_bone`, `staff_primal`.
- Recipes: TC4 shards become essentia crystals of the element; the balanced shard and mixed cluster become the tags
  `c:balanced_shards` and `c:balanced_crystal_clusters` (as Gadomancy; Thaumic Horizons supplies them); the void bracelet recipe is
  Concilium's translation of the same recipe (void ingot catalyst, Salis Mundus, void nugget, vacuos crystal) with the original's thaumium
  caps; the primal one uses the primal charm and two void caps (cap meta 7).
- Void bracelet cap: thaumium, as 1.3's `caps[11]` (lane call, review round 2; the spec table row is corrected).
- **Deviation (user, 2026-11-28, D1 answer A, `docs/design/tb-b2-decisions.md`):** the primal bracelet has no free Potency level
  (1.3 text and behaviour; Thaumaturge's primal staff has none). The sentence is cut from its research page (altered).
- Accepted deviations / lane calls (review round 2): primal research complexity 4 -> 3 (host maximum); `iron_bracelet` parented on
  `thaumaturge:base_alchemy`; silverwood recipe uses `c:balanced_shards` / `c:balanced_crystal_clusters` (needs Thaumic Horizons);
  rarity ours; void recipe via Concilium's translation; band sprites `bone_block_side` and `arcane_stone_1` chosen.
- Rarity is ours (1.3 sets none): common to 20 vis, uncommon from 23, void uncommon, primal rare.
- Item warp: primal bracelet 3 (`:1436`); research warp: void 2 (`:3014`).
- The band sprites `sugarcaneblock` and `blazeblock` are copied from 1.3 (CC BY 3.0, `CREDITS.md`); the other bands are host or vanilla block
  sprites by reference. The primal band is the host's `arcane_stone_1` (1.3: TC4 `deco_3`).
- Item icons are drawn by `tools/gen_b2.py` (Concilium's ring shape, band and rim colours); art-style lint: no FAIL.
- Unmigrated by design: Concilium's own bracelet ids stay Concilium's until its next build.

### Needs testing in game (for the QA sweep, written as a chapter by the chief)
Wearing each kind in the Curios slot and casting with V (two thirds of the vis, half the cooldown), the F radial, the arm and band in first
and third person, the four elemental recharges, the thirteen recipes and entries in order.

## B1 (0.1.0): built 2026-11-28, pack-tested (batch `bases_`), not tested in game

Content: tobacco crop, seeds, leaves, Pestle and Mortar, nine powders, two pipes, ten research entries, thirteen recipes.

### Deviations and lane calls (design note section 3, `docs/design/tb-b1-design.md`)

1. Ids: `thaumicbases:tobacco` (block), the nine powders by the original's texture names, tags `thaumicbases:tobacco` and
   `thaumicbases:pestle_and_mortar`; API `ITobacco` (stack in place of the meta), `TobaccoApi.findTobacco` / `smoke`.
2. Tab root: `tobacco` has the host crucible entry (`thaumaturge:base_alchemy`) as its parent in place of TB.CRUCIBLE, Plax and
   BasicPlants; TB.INFUSION is the host `thaumaturge:infusion`. The category shows once `base_alchemy` is known.
3. Grid unchanged; complexity 0 becomes 1; "concealed" is `hidden`; "secondary" dropped.
4. Wisdom draws its aspects from those whose components the smoker has discovered (the host's rule), so it can discover a new one.
5. Smoke particles are sent from the server (other players see them); same positions, velocities and counts.
6. "Eldrich" is written "Eldritch". Research text verbatim otherwise.
7. Tab background scaled 2x to the host's 1024 px (marked altered).
8. Tobacco is always on (no `allowTobacco` config).

### Added by the builder (mechanical, no gameplay effect unless noted)

- Aspect mapping: messis, meto, arbor -> herba; perfodio -> instrumentum; telum -> aversio; fames -> desiderium; sano and
  corpus (flesh) -> victus. The tobacco entry's two herba notes (messis 4 and meto 4) are one herba 8 note.
- Item aspects keep TC4 amounts (pile herba 1, humanus 1; mortar herba 6, instrumentum 1).
- Stage text: the root entry's pages 0 / 1 / 2 split as stage 0 = page 0, stage 1 = pages 1 and 2 plus one line naming the recipes
  (the host cannot interleave recipes between pages); the nine other entries have stage 1 = one port-written line naming the recipe.
- Crop loot table: exact for fortune 0 to 5 (a pool per level matched on the tool: the original's re-rolled loops are written as
  exact weights); fortune 6 and above use the level-5 tables.
- Light check reads the block above the crop, as the original (`light >= 9` at y+1); vanilla's reads the crop's own cell.
- Tab formula (herba 20, humanus 10, cognitio 10, praecantatio 5) is a lane call (kept 2026-11-28; `FORMULA` in `tools/gen_all.py`):
  the original tab had none and the host requires one.

### Settled

- Silverwood pipe + Tainted tobacco: the original **destroys** the stack in the hand used (`renderBrokenItemStack`: break sound and
  particles, then an empty slot); the design note's "drops" was a misread. Built so (`onEquippedItemBroken`, slot emptied, the
  finish returns empty); the tobacco is still consumed.

### Needs testing in game (for the QA sweep)

Crop growth, drops and bonemeal on farmland; seeds from the crucible; the mortar's wear in the arcane workbench; each of the nine
flavours with each pipe (the effects, the smoke, the animation), including Wisdom's research points and the wisp; the research
entries appear in order and the eldritch (warp 2) and tainted (warp 3) entries cost their warp.
