# Thaumic Bases port status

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
