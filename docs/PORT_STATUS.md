# Thaumic Bases port status

## 0.4.3 (2026-11-28): ukulele music loops seamlessly (user deviation), not deployed

- **Deviation (user, 2026-11-28):** "If there's no mechanic tied to the sound being played where looping it instead of having the
  timer silence would change how it functionally plays, then, yes, loop it." The original restarts each track on a fixed timer
  (1.8.9 `soundDelays`), which does not match the tracks (love: 5.33 s track every 10 s, 4.67 s of silence; simple overlaps itself by
  2.8 s, buffing by 0.67 s, the rest by 0.1-0.4 s; confusion and growth exact). Now one looping instance per play session: it starts
  when playing starts, repeats with no gap, and stops eight ticks after playing stops (as before); switching to another ukulele
  replaces it. No mechanic is tied to the sound: every effect keeps its own server interval (`UkuleleVariant.interval`, the
  original's `count % N`). `UkuleleVariant.soundDelay` is removed.
- Code: `client/UkuleleClient` (one `current` track, `looping = true`), pure `ukulele/UkuleleMusic.shouldStart`; test
  `bases_ukulele_music_loops_once` replaces the delay-table assertion in `BasesB4Tests`. QA check text: the tune loops with no gap.

## 0.4.2 (2026-11-28): audio pass (launch sweep step 3), hygiene only

- The nine `guitar.*` events carry one shared subtitle, `subtitles.thaumicbases.ukulele.play` = "Ukulele plays" (port-only: the
  original 1.8.9 had no subtitles; all nine tracks are the one instrument). Generators: `gen_b4.py` (sounds.json), `gen_lang.py`.
- Every sound call in both originals was checked: the ukulele's two `thaumcraft:jacobs` plays are ported (`TTSounds.JACOBS`); the
  crystal cluster has none in the original (our `GLASS_BREAK` is an addition); every other call (revolver, brazier and campfire
  `fire.loop`, crying obelisk, pyrofluid, overchanter, relocator, scythe, concentrated taint, aspect orb, 1.3 foci, slabs) is in
  content outside the port's picks (U4, V-decisions).
- Test `bases_sounds_have_subtitles` (`BasesAudioTests`): each event has a subtitle under `subtitles.thaumicbases.`, its key is in
  `en_us.json`, its files are in the jar, it is registered, and every registered `thaumicbases` sound has an entry.
- Nothing to test in game (no QA check: hygiene).

## 0.4.1 (2026-11-28): launch audit fixes, deployed, look approved by the user (steel-blue, SAT 1.4)

- **Thauminite art (launch audit D1, user answer a):** the 14 textures inherited from Thaumic Bases 1.7.10 were recolours of Thaumcraft 4.
  They are replaced by recolours of Thaumaturge's thaumium set (`tools/gen_b3.py` `recolour_thaumium`: hue rotated to blue, lightened;
  handles, outlines and gems kept). The cap model texture is replaced the same way. The cap icon now animates like the host's. This is an
  art change from the original: the user approves the look (`../../docs/consults/thaumic-bases-launch-thauminite-art.md`).
- Bracelet focus payload key capped at 256 characters. The `neoforge.mods.toml` description covers B1-B4. `CREDITS.md` links the original.
- Needs in-game testing: nothing new beyond the look (icons, worn armour, the cap on a wand), which belongs to the existing B3 QA check.

## B4 (0.4.0): deployed 2026-11-28, pack-tested, not tested in game

Content (1.8.9 extras): the Brass Wand Cap and Brass Bracelet; eight Crystal Clusters (fire, water, earth, air, order, entropy, mixed,
tainted); the Magical Ukulele and its eight variants (knowledge, calming, electric, resistance, buffing, confusion, growth, love) with
the original's OBJ model, three textures and nine guitar tracks; 12 recipes, 11 research entries (`brass_bracelet` -10,-2; `crystal_clusters`
2,-4; `ukulele` -12,-14 and eight variants on the original's cells). Design: `../../docs/design/tb-b4-design.md`; decisions
`tb-b4-decisions.md`. Generator `tools/gen_b4.py`; tests `BasesB4Tests`.

### Decisions answered by the user (2026-11-28)
- **D1 A:** cap `thaumicbases:brass` (0.95 on every aspect, craft cost 4); Brass Bracelet capacity 18, greatwood rod (no rod recharge).
- **D2 A:** a worn (Curios) or held brass bracelet draws 1 vis from the chunk aura into its lowest primal every 20 ticks while it has room
  (`BraceletAuraDraw.DRAW_VIS`, `TBBracelets.BRASS_DRAW_INTERVAL`). Additive API: `BraceletKind.auraDrawInterval()` / `Builder.auraDraw(int)`.
- **D3 A:** Create is optional: all items are always registered; the brass cap recipe, the brass bracelet recipe and research load only with
  Create (`neoforge:conditions mod_loaded create`). Without Create the bracelet's band sprite (`create:block/brass_block`) is the missing texture.
- **D4 A:** ukuleles are host rechargeables: one pool of 300 vis (`ChargeProfile(300, ALWAYS)`, set as a default component), filled at the recharge
  pedestal, by a vis amulet, and by itself (1 vis every 5 ticks, hotbar or off hand, from the aura; none when full).
- **X1 (chief):** the Mixed Crystal Cluster stays its own item `thaumicbases:mixed_crystal_cluster`, in no shared tag (no `PROVISIONAL` mark).

### Lane calls and builder notes (for the lane to review)
- Ukulele costs: the original's largest single-primal cost x 0.75 x (10 where the original multiplies by 10: resistance, growth, love), in
  vis, rounded, at least 1 (`UkuleleVariant`): knowledge 2, calming 2, electric 1, resistance 1, buffing 15, confusion 2, growth 1, love 1.
  The multiplier is applied before rounding (rounding first would give 10 for resistance and make it spend 13 times the original per charge).
  One payment per target for knowledge, calming and buffing (as the original); one per pulse otherwise. No player vis discount is applied.
- **Deviation (user, 2026-11-28, via the chief: follow the research text):** Resistance pins health both ways. Every paid pulse sets health back
  to the value held when play began, whether it fell or rose; a heal never raises the held value. The original's code (1.8.9 `ItemUkulele.java:259-266`)
  let health rise (the held value followed it).
- Confusion also gives a monster a random creature within 16 as its last attacker and last victim (`setLastHurtByMob`, `setLastHurtMob`), the
  original's two calls; whether a given mob then retargets depends on its goals.
- Growth: the original's `IPlantable` no longer exists in 1.21; the plants random-ticked are `BushBlock` (crops, saplings, flowers, stems,
  grass), sugar cane and cactus. Electric: the decorative random arcs are sent from the server (the original drew them on the client).
- Knowledge: the orbs appear at the player, as the original's (also for other players that get the roll).
- Use duration 72000 ticks (an hour) where the original used the maximum int; releasing ends it. Music: only the local player's, following them,
  cut 8 ticks after they stop (`UkuleleClient`, as the original's `GuitarSound`); note particles for every playing player.
- Brass cap recipe: the host gold cap's pattern with `create:brass_nugget`, vis 12 (gold 9 for craft cost 3), no crystals. **Lane call:** it is gated
  on the Brass Bracelet research (the pack test requires a research page to list every gated recipe) and listed on that page.
- Cluster recipes: arcane shapeless, a stick (`c:rods/wooden`) and six vis crystals of the aspect (mixed: one of each of the six primals, tainted:
  six vitium), vis 1, no crystal cost. Parent research: the hidden host `thaumaturge:crystal_farmer` (the original's `TB.AlchemyRestoration` is
  not ported). Tint colours are the host's primal aspect colours (`CrystalClusterItem.Kind.color`); the mixed one fades once a second.
- Research `meta`: the original's "secondary" ukulele entries have no equivalent (no meta); notes are the original's, divided by 2.5.
  Base ukulele parent: the hidden host `thaumaturge:arcane_ear`. Complexity 1 (the original's 0).
- Brass bracelet icon and the nine ukulele icons: the bracelet icon is drawn by `gen_b2.py` (a `brass` palette); the ukulele is its 3D model in
  the GUI. The brass cap icon references the host's gold cap icon and is tinted in game (`TBClient.BRASS_TINT`); its model texture is a tinted copy.
- Model: `neoforge:obj`, one OBJ with three materials (`base`, `strings`, `handle`) mapped by `#key` in the mtl, so no BEWLR. Third person, ground
  and fixed display transforms are tuned in the harness (the original's third-person matrix is not expressible); first person see below.
- Look and motion (the chief's Fable agent, approved by the user 2026-11-28 after watching the harness; decisions D7-D9): `client/UkuleleFirstPerson`
  (rewritten), `UkuleleStrum`, `UkuleleArmPose` (an `ArmPose` enum extension, `META-INF/enumextensions.json`), `UkuleleBodyLayer`, a
  `thaumicbases:playing` item-model override (`gen_b4.py`), `UkuleleItem.shouldCauseReequipAnimation` (client only: no hand dip).
  - **D7 (user deviation):** note particles are one per beat, spaced and drifting; the original's one per tick near the face is kept behind the
    system property `thaumicbases.ukulele.notes=original`.
  - **D8:** first person looks down at the top rim, with the base in the crook of the right arm and the left arm extended. The fretting hand
    stays on the fretboard. The original's arm numbers no longer drive it.
  - **D9:** the third-person playing pose is accepted as is (fretting hand near the head; arm and model sizes limit it). The original had
    no third-person playing pose.

### Recipe substitutions (accepted by the user 2026-11-28, decision D6; `PROVISIONAL(recipes)` markers in `tools/gen_b4.py` kept for the post-port pass)

| Original component | Used here | Recipes |
|---|---|---|
| Knowledge Fragment | `thaumaturge:curio_knowledge` (Illuminating Curiosity) | knowledge |
| Scribing Tools (any damage) | `thaumaturge:scribing_tools` | knowledge |
| Thaumonomicon | `thaumaturge:thaumonomicon` | knowledge |
| Bath Salts | `thaumaturge:bath_salts` | calming |
| Bucket of pure fluid | `thaumaturge:purifying_bucket` | calming |
| Bucket of death | `thaumaturge:liquid_death_bucket` | confusion |
| Shock focus | `thaumaturge:focus_1` (blank lesser focus; the host has no shock focus item) | electric |
| Crystal block 0 and 5 (TB crystal blocks, not ported) | `thaumaturge:crystal_ignis`, `thaumaturge:crystal_aer` | electric |
| Essentia mirror | `thaumaturge:mirror_essentia` | electric |
| Fire shard cluster | `thaumicbases:fire_crystal_cluster` | electric |
| Potions 8229, 8226, 8233, 8225 | vanilla potions of water breathing, strong swiftness, strong strength, strong regeneration | buffing |
| Dust block | `thaumaturge:salis_mundus` | growth |
| Earth shard | vis crystal of terra | growth |
| Lamp of Growth / Fertility, arcane ear, warded jar, primal charm, primordial pearl, Salis Mundus | the host's (`lamp_growth`, `lamp_fertility`, `arcane_ear`, `jar_normal`, `primal_charm`, `primordial_pearl`, `salis_mundus`) | various |
| Redstone lamp (`field_150379_bu`, read as `redstone_lamp`) | `minecraft:redstone_lamp` | base |

Aspects: SENSES sensus, ENERGY potentia, MAN humanus, TOOL instrumentum, MIND cognitio, AURA auram, LIFE victus, PROTECT praemunio (the host
has no tutamen), EXCHANGE permutatio, LIGHT lux, BEAST bestia, PLANT herba; amounts are the original's (duplicate lines summed:
buffing potentia 60, love victus 84), instability divided by 2.5. The base recipe keeps the original's ten components.

- **D6 (user):** the substitution table is accepted.
- `BasesB2Tests.bases_bracelet_parts` now expects 14 Bases kinds (lane fix).

### Needs testing in game (for the QA sweep, written as a chapter by the chief)
Brass cap and bracelet crafting (with Create), the aura draw while worn and held; each cluster (right-click, aura, flux for tainted, glass sound,
colours, the mixed fade); the ukulele: play (hold use), the music and notes, each of the eight effects, vis cost, recharge pedestal, self-charge in the
hotbar, the first-person two-arm strum and the third-person pose, the nine recipes and ten research entries.

## B3 (0.3.0): built 2026-11-28, pack-tested (batch `bases_`), not tested in game

Content: Thauminite Nugget, Ingot and Block; Thauminite sword, pickaxe, axe, shovel, hoe, shears; helmet, chestplate, leggings, boots
(vis discount 5/2/3/1, 11 for the set); the Thauminite Cap (wand cap `thaumicbases:thauminite`, 0.85, craft cost 6) which the thaumium
bracelet now wears; the Thauminite Compass (full 3D model; a red beam to the nearest loaded spawner while held in the main hand);
three research entries (`thauminite` 9,0; `cap_thauminite` 10,-2; `thauminite_compass` 11,0) and 20 recipes. Design:
`../../docs/design/tb-b3-design.md`; open decisions `tb-b3-decisions.md`.

### Decisions answered by the user (2026-11-28, `docs/design/tb-b3-decisions.md`)
- **D1 A:** the compass is infused on a vanilla `minecraft:lodestone` (the original's Sinister Lodestone has no host counterpart); its
  research parents are `thauminite` and the hidden host `thaumaturge:infusion`. One constant at the top of `tools/gen_b3.py`.
- **D2 A:** the compass finds mob spawners and trial spawners: block tag `thaumicbases:compass_targets` (a data change).

### Lane calls (design note section 3)
1. No Repair infusion target in the host: TC4 `IRepairable` dropped. `IRunicArmor` returned 0: nothing to port.
2. Armour toughness 1.0 and the iron equip sound, as the host's thaumium and void armour.
3. Thaumium bracelet: cap `thaumicbases:thauminite`, recipe takes `wand_cap_thauminite`; its research parents are unchanged.
4. A wand with the cap is named "Thauminite Bossed" (the host builds the key from the cap id's path: `wand.thaumaturge.cap.thauminite`).
5. Ids by the original's names; `c:` tags `ingots/thauminite`, `nuggets/thauminite`, `storage_blocks/thauminite`; `thaumaturge:wand_caps`;
   vanilla tool and armour tags (and the `enchantable/*` tags, which is how enchantability follows them in 1.21).
6. Item icons and the block texture are 1.3's PNGs; the cap model texture and armour layers are 1.3's; the compass model and its UV
   texture are 1.8.9's (CC BY 3.0, `CREDITS.md`). The OBJ is recentred (+0.5) and its material renamed (marked altered).

### Builder notes
- Crucible: thaumium ingot catalyst, one of each primal, vitreus 8, fabrico 2 (the original's `Aspect.CRYSTAL`, `CRAFT`), 8 nuggets.
- Arcane costs: tools 15 of each primal, armour and cap 25 (raw TC4 amounts, as B1 and B2 pass them to `arcane_costs`).
- Compass infusion: instability 3 (TC4) through `instab()`; ring ingot, compass, ingot, Salis Mundus, ingot, compass, ingot, Salis Mundus.
- Compass search: client side, chunk radius = the client's render distance, only chunks already loaded (`getChunkNow`); the first held tick
  and every 20 ticks after it; the cache is dropped when no compass is in the main hand; no work at all on other ticks. The original
  scanned every 20 ticks regardless of what was held (and had no radius limit beyond the loaded world).
- Beam: host `BeamInstance` 13-argument constructor (the brief said 9), type 2, age 8, end 0.08, red, no source entity, added each tick.
  0.3.1: checked against `ItemSpawnerCompass.java:25-61` (offset = spawner centre - eye, clamped +-10 per axis, /20; from = eye + look): the
  code already matched, and the host beam runs source to target. Shot with the spawner left, right and behind (`tb_b3_compass_beam_left/right/behind`):
  the stub leans toward the spawner each time. `BoreStreamInstance` is an entity-seeking particle stream (needs a target entity id), so
  `BeamInstance` stays. The pink/orange look is colour 0xFF0000 at the host's 0.4 beam opacity, additive, over sky and grass.
- **Deviation (user, 2026-11-28), beam reach:** "Longer reach": per-axis clamp stays 10, divisor 20 -> 6 (max offset 0.5 -> 1.67 blocks per
  axis), not widened (end 0.08 unchanged). `CompassClient.REACH_DIVISOR`.
- **Deviation (user, 2026-11-28), calmer flicker** ("tone down its noisiness ... less spastic"): per-tick beams kept, but a new beam every
  2 ticks (was every tick: `BEAM_EVERY`) and age 8 -> 6 (`BEAM_AGE`), so at most three overlap (was up to eight). Start point (eye + look) unchanged.
  Open look question: the harness's recorded frames do not show the beam (only its stills do), so flicker is unjudged; 0.3.1 frames not taken.
- Display transforms: third person 0.125 (the original's 1.8.9 matrices halve the 0.25), GUI and ground ours, judged in the harness.
  First person (0.3.2): `client/CompassFirstPerson` (`RenderHandEvent`, HIGH, main hand only) draws vanilla's one-handed-map arm (a copy of
  `renderPlayerArm`, private in vanilla, as `BraceletFirstPerson` does) and the ring through the model's firstperson display transform
  (rotation [30, +-45, 0], translation [-+2, -1, 0], scale 0.08), face-up in the palm. A compass in the off hand keeps a plain display transform.
- Research notes: the originals' amounts divided by 2.5 (`note()`, at least 1); the compass's 3s become 1s.
- The research page for each recipe set is a single text page (stage 1) listing the recipes; stage 0 is the original's text.
- Vanilla (non-arcane) recipes (nugget, ingot, block round trips) are not research gated, as in the original.

### Needs testing in game (for the QA sweep, written as a chapter by the chief)
Crucible step and the three-way ingot/nugget/block round trips; the six tools and the four armour pieces (stats, enchanting, set vis
discount 11 percent shown on the wand's costs); a wand with the cap and the thaumium bracelet; the compass: held in the main hand it
shows a red beam toward the nearest spawner (mob and trial spawners) and stops when not held; rescan after moving to a new area.

## B2 (0.2.0): built 2026-11-28, pack-tested (batch `bases_`), not tested in game

Content: the thirteen casting bracelets (iron, gold, greatwood, thaumium, silverwood, reed, bone, obsidian, blaze, ice, quartz, void,
primal), worn in the Curios bracelet slot, cast with the cast key (V), focus by the change-focus radial; their thirteen recipes (arcane
workbench for the first four, infusion for the rest), thirteen research entries on the original's cells, the bracelet API
(`api/bracelet`) and the moved casting code. The code, keys, payloads and rendering are Concilium 0.23.0's (`7f1ad9a`), moved here;
Concilium's own seven bracelets become a client of the API in its next build (lane thaumic-concilium).
Design: `../../docs/design/tb-b2-design.md`.

### Lane calls (design note)
1. Thaumium and void bracelets recharge (`WandRodPrimalOnUpdate`, all primals), as 1.3's rods did.
2. Thaumium bracelet cap: thaumium until B3 added thauminite (B3 gives it the thauminite cap).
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
