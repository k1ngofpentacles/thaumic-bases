## 0.16.8: integrate/0.16.0 merged into master; the beam start shared with Castle Lib (lq-199)
The 0.16.1-0.16.7 work (off-hand casting, U-5 looks as they stand, B1 mob entry points, the dual join fix) is on master by a merge
commit (user's order, 2026-12-03). The staged tests moved into the workspace's `tools/pack-test` and the `offhand_casting` QA check
into the spec. Castle Lib 0.7.9.5+ injects into the same host method as `WandTipBeamSourceMixin` (`BeamAnchor.castPoint`, its
`CastTip`): Bases' inject now steps aside whenever `CastTip` answers, so the two never both set the start and the order of the two
mixins no longer matters; Bases still fills the off-hand wand through V and wand casts Castle Lib does not pose. Requires Castle Lib
0.7.9.5+. UPDATE WATCH unchanged (five soft host mixin targets). Off-hand and dual animations wait for the Castle Lib joints rebuild
(lq-214). Needs in-game testing: a channelled main-hand beam seen from outside (Castle Lib pose) and an off-hand V channel beam seen
from outside both start at the drawn wand tip.

## 0.16.7: the grafted channel beam (bug fix)
`DualGraftCast.castGraft` casts through the host wand path (`SpellEngine.executeWand`, main hand), so a channel graft draws a channel beam from the drawn wand tip instead of a one-shot beam from the raw origin (the beam vanished for the whole join). Pin: `BasesJoinBeamTests.bases_join_graft_casts_through_the_wand_path` (packtest-staging). Not deployed.

## 0.16.0: off-hand casting, the cast key fires the whole off hand (user, 2026-12-01, cards OH1-OH11 in `docs/design/dual-casting-decisions.md`; server side built, look round 9 with the chief's look worker; NOT deployed)

- OH1: only tagged off-hand items let V cast (`thaumicbases:offhand_casting`: host wand, `#c:tools/shield`, the ukulele, Concilium's drums when loaded;
  bracelets and anything that blocks like a shield in code, `BraceletCasting.offhandAllows`); anything else refuses with a line, nothing spent.
- `bracelet/OffhandWandCast`: with a host wand with a focus in the off hand (and no main-hand stance), V casts through it.
  - No bracelet worn (OH10): the wand's own cast at the host price; V takes the host's cooldown whole.
  - A worn bracelet (OH2, OH5, OH6): the graft (`BraceletGraft.build`): the wand aims, the bracelet's focus gives the effects; limits and the
    fallback as the ukulele graft; the bracelet pays first, the wand the rest, both checked before anything is spent.
  - Amplify by the worn bracelet's rarity (OH3, OH7, OH11): host `thaumaturge:amplify` placed under the origin (covers the whole cast), +1 common,
    +2 uncommon, +3 rare, added to an existing Amplify and clamped at 3; checked after the graft limits, priced in the vis; it asks no research.
  - All styles (OH4): instant, the volley kind, channel (pulse while V is held) and charged (fires on release).
  - UPDATE WATCH: the held styles mirror the host's private charge and pulse numbers (`SpellCasting`: charge = ticks / charge ticks capped at 1,
    fires at 0.25 or more with power 0.5 + charge and vis share 0.5 + 0.5 x charge; pulse every interval, share interval / 20, power share x 1.2)
    because the host's own `tick`/`release` name the main hand. Re-check on every Thaumaturge update.
- `bracelet/OffhandWandUse` (OH9, OH10): right-click casts nothing from an off-hand wand with a focus (a `RightClickItem` listener, both sides,
  no mixin); sneaking (focus picker) and a node in view (tapping) stay the host's.
- API (additive, for Concilium P6): `BraceletApi.offhandWand(LivingEntity)`; `vChannelling` is also true while the off-hand wand holds.
- Payload: `BraceletFxPayload.offhandWand` (P3a); the look (pose, off-hand leg forward, glowing foci, the host sceptre rune ring) is look round 9.
- Research text: the Dual Casting entry describes off-hand casting (text lint 0 FAIL). QA check `offhand_casting` in the Thaumic Bases chapter.
- Tests `BasesU4Tests` (batch `bases_u4_`, 9), `bases_u3_offhand_items_gate_the_cast_key`.
- Needs in-game testing: the QA check `offhand_casting` (feel, the look, the price per bracelet), and a second player watching.

## 0.15.3: a cast-key bolt beside an idle off-hand wand starts at the bracelet (user, 2026-12-01, "Go ahead with the cast-key bolt fix"; look round 8 confirms it; DEPLOYED on "Deploy now, no push (Recommended)", not pushed)

- The fault: the host's bolt packet goes out inside the host cast, before our BURST fx, so the client did not yet know a bracelet cast was
  starting when it picked the bolt's start (idle wand). Also `BraceletCastState.casting` was false on the tick the arm state was created.
- Fix: a new `BraceletFxPayload.PREPARE` (mode 3), sent to the caster and tracking players just before the cast key's instant or volley cast
  reaches the host. The client marks that player as casting for 2 ticks (`BraceletCastState.PENDING`): no arm raise, no particles, nothing if
  the cast is refused. `WandTip` rules (`wandCast`, `notTheWands`) read it through `casting`. No change to aim, cost, cooldown, hit or the host.
- QA preset `/thaumicbases qa dual bolt` (bracelet instant fire bolt in the Curios slot, idle wand with a frost bolt in the off hand, main hand
  empty), then `/thaumicbases qa dual press` (the real cast key path). Run the preset again before each press (V's cooldown).
- Test `bases_u3_cast_key_bolt_prepares_first` (payload order PREPARE, host BOLT, BURST on the caster's connection).
- Needs in-game testing: the cast-key bolt with an idle off-hand wand starts at the raised bracelet hand, for the caster and for a second player.

## 0.15.2: the own player's cast-key beam no longer flickers beside an idle wand (user, 2026-12-01, "Client mixin, next build")

- New soft client mixin `mixin/client/BraceletBeamLocalWandMixin` (RETURN of Thaumaturge's `StreamEffectClientHandler.localWand`): while the own
  player's bracelet arm is up and the hand the host picked is not in use (and holds no bracelet), the host gets "no local wand", so the beam
  is built and ended as with an empty hand (`WandTip.notTheWands`). Once per stream packet of the own player, never per tick. Nothing changes on
  the server or for other players. Development value `thaumicbases.localwand=host` restores the host's pick. Look worker round 7.
- **Update watch: now six client mixins, five of them soft into Thaumaturge** (the five in the U-3 list below, plus
  `StreamEffectClientHandler.localWand(LocalPlayer, ClientboundStreamEffectPayload) : WandTipTracker$WandSource`, private static, 1.1.1). Re-check all
  five on every Thaumaturge update.
- Open (no change): a real host bolt from the cast key with an idle off-hand wand (needs a server change); a worn bracelet's channel while
  another bracelet is held idle.

## 0.15.1: only a wand in use gives the tip (user, 2026-12-01, "Fix in a follow-up build")

- `client/WandTip.source` (beams and the node drain seen from outside) answers only for the hand in use; a held idle wand gives nothing, so
  a worn bracelet's cast-key beam no longer starts on it. Hand-tagged effects (bolts, the own wand source) use `wandCast`: the hand in use,
  or, with no use held (the host's instant cast and charged release), any hand unless the bracelet arm is up (`BraceletCastState.casting`).
  The 0.15.0 rule only behind the development value `thaumicbases.wandtip=held`. Look worker round 6 (notes, section "Round 6").
- Known, fixed in 0.15.2 (client mixin): with a wand in the main hand the own player's cast-key channel beam flickered (since 0.14); the host tags the
  pulse with the main hand and expires a channel beam whose wand is not in use. Other players see it steady. Unshot: a cast-key instant cast
  with an idle off-hand wand may start its bolt on that wand for the first frames.
- Needs in-game testing: within the `dual_casting` check (wand-tip starts), with an idle wand held during bracelet casts.

## U-3 (0.15.0): dual casting, a worn bracelet joined to the main-hand caster (new design, `docs/design/dual-casting-decisions.md`)

- Bracelet API (B1, additive; hook contract in `docs/design/dual-casting-design.md` section 6): V has its own cooldown everywhere (attachment
  `BRACELET_COOLDOWN`, `BraceletApi.onCooldown/cooldown/setCooldown`, `BraceletCooldownPayload` for the HUD); V sets no vanilla item cooldown, so a
  same-kind bracelet still answers right-click (the host's own cooldown is kept). One off-hand bracelet: a bracelet bounces back from the Curios
  slot while one is in the off hand and the reverse (`CastingBracelet.canEquip`, `BraceletEquipRefusedEvent`, a line and a sound). Graft gates
  `registerGraftGate`/`graftRefusal`; queries `vChannelling`, `mainCaster`, `BraceletStance.priority()`.
- Graft (B2, `api/bracelet/BraceletGraft`, `bracelet/DualGraftCast`, `DualGraftEvent`): V while the main-hand wand or bracelet channels joins the
  worn bracelet's effects to it; V while it charges marks the cast and the release fires it with them; an instant main focus does not join (V casts
  the bracelet alone). The graft pays its own aspects and its cooldown (charged: the host's Pre is cancelled, cooldown = the graft's summary / 2,
  a held bracelet halves it again; channel: the root node is cancelled, the wand's vis put back on Post, the graft paid and cast). Drum and ukulele
  stances keep their own V. V's cooldown blocks the press. Research `thaumicbases:dual_casting` (under `iron_bracelet`, cell -5,1). Payloads
  `DualGraftPayload` (phases 1-6) and `BraceletEquipRefusedPayload`. QA command `/thaumicbases qa dual channel|charged|instant|press|release`.
- Look (chief's look worker, five rounds, approved by the user 2026-12-01): `client/DualCast`, `DualCastArmPose` (two stances: base for every
  aimed and caster-centred delivery, inward for self casts), `DualCastFirstPerson` (view B, along; the own view draws the held wand through the
  host's public `WandRenderers.render` while joined), `DualCastFx` (sparkle thread from the gem to the tip, join sound, refused-equip line and
  sound, release kick), `DualCastHud` (the V cooldown chip right of the hotbar). `client/WandTip`: every drawn Thaumaturge wand's tip is sampled
  in the item-in-hand layer, so beams, their swirl, bolts and the node-drain stream leave the drawn tip in third person, bracelet or not.
- **Update watch (not a licence exception):** five client mixins, each fail-soft (`require = 0`; the four into Thaumaturge `@Pseudo` with
  string targets), copying no code. Vanilla `ItemInHandLayer.renderArmWithItem` (`DualCastItemAngleMixin`); Thaumaturge 1.1.1
  `BeamAnchor.castPoint(LivingEntity, float)`, `WandTipTracker$WandSource.tip()`, `StreamEffectClientHandler.dispatch(ClientboundStreamEffectPayload)`
  (the `BoltInstance` constructor's first argument), `NodeRenderer.drainHand(Player, LocalPlayer, float)`. Re-check all four on every
  Thaumaturge update; a changed signature only drops the effect back to the host's own start point (proved by renaming the targets).
- Left as they are (chief, on cards for the user): other players' cast particles and carriers (projectile, mine, cloud...) still start where
  the server puts them; `WandTip.source` answers with a held idle wand; a bracelet held in the hand is sampled like a wand.
- Under watch: the main spell's own cast sounds still play on each channel-graft pulse.
- Tests `BasesU3Tests` (`bases_u3_`, 21). Render harness: the look worker's 45 scenes (`bases_dual_casting.json`) plus a real graft
  driven by the QA commands (base channel, own view, charged, inward).
- Needs in-game testing (QA check `dual_casting`): the join's feel and the pose (to be tuned in game), the first-person view, charged mark and
  release, the chip, the refused equip, wand-tip starts from every angle and for other players, sneaking/riding/left-handed/shaders,
  the sounds.

## U-2 (0.14.1): the ukulele stance, one ukulele, the graft cast (new design, `docs/design/ukulele-bracelet-decisions.md`)

- One ukulele: the eight variant items, their infusions and models are gone (pre-launch, no migration); the `ukulele_<v>` research entries keep
  their cells, show the simple ukulele, lose the infusion page and the original's infusion sentences (altered CC BY-SA text; listed in
  `docs/agents/retro/tb-u2-part2-notes.md`).
- Stance (`ukulele/UkuleleStance`, a Bases `BraceletStance`): main-hand bracelet + off-hand ukulele. Plain play runs every song on the
  main-hand (strumming) focus on its variant's interval around the player, paid from the ukulele; the tune follows the first song.
- Gate and battery (`ukulele/UkuleleCasting`, `SpellCastEvent.Pre`): a spell with a song part is refused unless its caster is playing; casts
  while playing pay from the ukulele first, song parts x0.75 while it pays. Charged casts refused while playing.
- Graft (`ukulele/UkuleleGraft`, `UkuleleGraftCast`): V while playing with a Curios (headstock) bracelet casts the headstock spell's deliveries
  and modifiers carrying the strumming focus's effects, from `UkuleleHeadstock.origin/direction`; instant or channelled; every stance cast
  while playing pays through this path (the host refuses unaffordable casts before `Pre`). Instant casts cool down the main-hand bracelet;
  channels set none (as the host). Additive API: `BraceletStance.override`, `BraceletStanceCast`. Payload `UkuleleGraftPayload` -> `UkuleleClient.onGraft`.
- The graft is traced from the eye (what the crosshair hits) and leaves `UkuleleFrame.tip` aimed at that point; a channel's end reaches the
  client on every path (let go, stop playing, focus change, death, dimension change, respawn). No wrist fx for a graft.
- Look (chief's look worker, approved by the user): playing pose, head and body turn while casting (first person too, slight zoom, smaller
  arms, elbowed headstock arm); `client/Ukulele{ArmPose,BodyLayer,FirstPerson,Strum,AimLook}`, `ukulele/UkuleleFrame`. 0.14.1: the headstock
  bead, its glow and the motes are gone (user); a first-person swirl of three ribbons winds round the drawn headstock for beam grafts, coloured
  from the host's spell look (Thaumaturge's beam render types by reference, CREDITS.md).
- Sound: a strummed accent per tune on each cast and a channel tremolo that fades at the end; the loop dips while they sound (local player's
  loop only). 18 events `guitar.cast|channel.<tune>`; files adapted from Thaumic Bases' tracks (CREDITS.md, CC BY-SA 4.0, altered).
- Text: ukulele, the eight song entries and two tooltips rewritten for the current mechanic in the original author's voice; void anvil's
  repair sentence matches D3. QA command `/thaumicbases qa ukulele instant|channel|press|release|stop` (op; grants all research).
- Tests `BasesU2Tests` (`bases_u2_`, 20) + `bases_u2_cast_sounds_registered`; full run 1127/1127 PASS. Channel pulses untested headless.
- Needs in-game testing (QA checks `magical_ukulele`, `ukulele_graft`): the stance and plain play, the graft's feel and aim, sneaking/
  swimming/riding/steep pitch/other players/shaders, the sound levels over the loop, the rewritten text.

## U-1 (0.13.0): ukulele song parts (new design beyond the port, `docs/design/ukulele-bracelet-decisions.md`)

- Eight EFFECT spell parts `thaumicbases:song_<variant>` (knowledge, calming, electric, resistance, buffing, confusion, growth, love): the
  variants' effects acting on what a spell hits (`spell/SongEffect`, one class with a variant; targeted cores `UkuleleEffects.*At`, dispatcher
  `applyAt`). Resistance pins any living target's health for its `duration` setting (data attachment `TBAttachments.HEALTH_PIN`, enforced in
  `ukulele/HealthPinEvents` on damage and heal, no tick handler). Part JSON, lang and the research paragraph from `tools/gen_u1.py`; each
  `ukulele_<variant>` research entry unlocks its part (cells, parents and infusion pages unchanged). Tests `BasesU1Tests` (`bases_u1_`, 18).
- Lane calls: part vis = the original's undiscounted per-use cost (the x0.75 discount comes with the ukulele battery in U-2);
  `PROVISIONAL(song-numbers)` complexity, aspects, resistance 40 t per step; `PROVISIONAL(song-power)` electric 6 x power. Icons and colours: the chief's
  look work, approved by the user 2026-12-01 (`tools/gen_song_icons.py`, original drawings).
- Not yet: the gate (song parts cast only while the ukulele is played) and removal of the variant items come in U-2, so in 0.13.0 songs cast
  from any caster. Not tested in game.

## 0.12.2

- Refactor, no behaviour change: the research tab background (one clamped copy, panning with the map) is now drawn by Castle Lib (`castlelib` [0.2.0,), required) from `assets/thaumicbases/castlelib/research_backgrounds.json`. The module's own `BasesResearchBackgroundMixin` and `ResearchBackdrop` are deleted, and so are their host watch items. Test `research_background_registered_with_castlelib` (`BasesB1Tests`).

## B12b (0.12.0)

- Part 1, Alumentum Alchemical Furnace (Q2 A, Q3 A): a host-smelter block and block entity of our own (`block/AlumentumFurnaceBlock`, `block/entity/AlumentumFurnaceBlockEntity`), basic stats from the data map, hand-off interval 6 on alumentum (module's first mixin, `mixin/SmelterHandOverMixin`), 15 without; arcane recipe and research `advanced_alchemical_furnace` at (7, 3); generator `tools/gen_b12b.py`; tests `BasesB12bTests` (batch `bases_b12b_`); not tested in game.
- Part 2, Void Block and Poisoned (Q5 A, Q6 A): `block/VoidBlock` (`thaumicbases:void_block`, "Stabilised Void Block": hardness 5, bedrock resistance, diamond pickaxe, `AltarStabiliser`, sparkle), 1:1 shapeless swaps with the host `metal_void` (listed on `void_tools`), the void anvil takes five of them again; upgrade `POISONED` (max 3, instability 1, conflicts primal/tainted/knowledge; Poison II for 200 ticks on a hit, `BulletTrace.afterHit`) with a `PROVISIONAL(Q6)` upgrade infusion and research `revolver_poisoned`; the revolver has 16 upgrades; generators `gen_b12b.py` (block), `gen_b9.py` (upgrade); tests `BasesB12bTests`; not tested in game.
- Part 3, Concentrated Taint (Q4 A): `item/ConcentratedTaintItem` (`thaumicbases:concentrated_taint`, stack 1: block use taints a node or 100 tries in the 16x16 at +0..15 with host biome `tainted_lands` and `taint_fibre`; mob use Flux Taint 200 ticks amp 1, a player drops its armour; drunk with research `taint_minor` it kills below full health, else HP 1, five effects and warp by depth), `registry/TBAttachments.TAINT_PROGRESS` (boolean player attachment, nothing reads it, as the original), crucible recipe (`PROVISIONAL(Q4)` in `gen_b12b.py`) and research `taint_minor` at (14, 4) under host `bottle_taint` (page text ours); tests `BasesB12bTests` (`bases_b12b_taint_*`); not tested in game.

## B12a (0.11.2)

- Drain focus (decision Q1 A): one `mode` setting 1..3 (Water, Aquatic, Netheric); the separate `aquatic` setting is gone. Aquatic = crystals, Netheric = water and lava.
- `void_seed` research parent is `base_eldritch` (was `metallurgy`), as every other void entry (the original's `TB.VOIDMETAL` copy).

## B11 (0.11.1, nodes): 0.11.0 deployed 2026-11-30, 0.11.1 beam fix (beam age 8 so the host beam stays opaque; harness nodes need aspects), not tested in game

Design `../../docs/design/tb-b11-design.md` (answers K1 the node linker drains stock first, then capacity, then the transmitter fades; K2 the Speed
focus is 5x the host node's own regeneration; K3 the aura linker is the node linker's model in a teal tint (hue 0.48, `gen_b11b.py` `AURA_HUE`);
K4 flux goo and gas go only into air or replaceable blocks). Node Focus Manipulator (D11 name) and ten foci: times from the original, one shared
work counter kept across swaps, ticker only with a focus, every 20 ticks; regular nodes only (energized refused). Speed mirrors the host's private
`handleFeeding` (4 extra refills per host interval, 3 chunk vis each, flux for a tainted node). Fixes (D3): Destruction drains the node per orb and
removes the node at the end (the original removed the manipulator); Efficiency refunds each drained point at 50%; Stability with nothing to
restore resets the counter as the original does. Node Linking Device (1.3): wand receiver then transmitter, chat "Link Established" (typo fixed),
receiver stock capped at its base (the original's `<=` let it pass by one), instability 0 never fires (1.3 crashed at 0), receiver never harmed.
Aura Linking Device (1.8.9): different chunks only (real chunk coordinates; the original's `x / 16` was wrong below 0), redstone on either device
stops both, 1 vis per 10 ticks by `AuraHelper`, nothing drained when the receiver's chunk is full (lane call: the host caps chunk vis); the
1.8.9 effects act on the drained device, the text's transmitter (harm, explosion, zap), flux and wisps at either end. A wand whose stored receiver
is gone restarts the link (D3: the original left the wand stuck). Recipe substitutions `PROVISIONAL(recipes)` in `tools/gen_b11.py` and
`gen_b11b.py` (the aura recipe uses `obsidian_totem` twice: the host's charged totem has no item). In-game checks: QA `tb_node_manipulator`,
`tb_node_linker`, `tb_aura_linker`.

## B10 (0.10.1, machines): deployed 2026-11-30, pack-tested (full run: every Bases test passes; two other-lane fails, FM `empty_cage_sleeps_attuned_cage_spawns` FLAKY alone and `ritual_damages_the_effigy_and_can_kill_it` FLAKY), not tested in game

Design `../../docs/design/tb-b10-design.md` (answers J1 the overchanter starts with one wand click, J2 the deconstructor as coded: the aspect
always reaches an online owner, distance only raises the owner's temporary-warp chance, J3 the installed crystals drop on break, J4 the pull
relocator is named "Thaumic Relocator (Pull)" with a violet glow). Thaumic Relocator push and pull (range 10 per chained relocator, host levitator
vis cost and 0.35 speed cap per the text, sneaking reverses), Overchanting Table (32 Praecantatio within 8 blocks, 30 levels, +1 past max on the
first enchantment in tooltip order, each once), Entity Deconstructor and its six crystals (fixes: fires at 4-5 crystals, the owner takes the warp,
only living entities or dropped items count). Text: overchanter page 1 "twice" -> "once" (J1); deconstructor pages verbatim. Art: the overchanter
bottom and the deconstructor frame were Thaumcraft 4 copies in the original: host `metal_thaumium` and vanilla `gold_block` by reference.
Recipe substitutions (`PROVISIONAL(recipes)` in `tools/gen_b10b.py`): weighted pressure plates; the knowledge fragment is `curio_knowledge`;
two mixed crystal blocks and two salis blocks in the overchanter ring; thaumium block `metal_thaumium`. Overchanter screen: vanilla chest art,
one slot. In-game checks: QA `tb_overchanter`, `tb_entity_deconstructor`, `tb_relocator`. Unshot: the overchanter bolt (3 ticks), the
deconstructor's GUI icon. 0.10.0 (deployed briefly, archived) carried a half-built B11 manipulator by mistake: 0.10.1 is B10 alone. 0.9.1 (before B10, deployed by a bug-fix session): bracelet wand-rod texture path `textures/models/`.

## B9 (0.9.0, Thaumaturge's Revolver): deployed 2026-11-29, pack-tested (full run 943/943, `bases_` 151), not tested in game

Design `../../docs/design/tb-b9-design.md` (the user's answers H1 Efficiency as coded with the install order fixed, H1b cost doubles per
level, H2 Silver hits undead, Witchery demons, vampires, werewolf mobs and werewolf players (level > 0, by reflection), H3 Primal reach 900
blocks). The revolver, jar ammo of aversio, the bullet (shatters glass and plants, 14 damage), 15 upgrades by the `thaumicbases:revolver_upgrade`
infusion (Poisoned came back in B12b: Q6 A), 16 research entries. Look: the original OBJ and textures; hold, aim (sneak) and the recoil kick by the chief's Fable
agent on the Sonnet builder's code, approved by the user. Recipe substitutions (`PROVISIONAL(recipes)` in `tools/gen_b9.py`): the bone bow -> a
bow; the fire focus -> a blank `focus_1`; Silver's middle slot takes a silver ingot or a primal charm (`SILVER_OR_CHARM`); Piercing loads only
with Thaumic Concilium (its primal arrows). Text: "Telum" -> "Aversio", "Atropods" -> "Arthropods", the Efficiency and cost lines reworded.
In-game checks: the QA chapter (`tb_revolver`, `tb_revolver_look`, `tb_revolver_upgrades`, `tb_revolver_upgrade_effects`).
Asset audit note: `block/briar_stage_0_top.png` and `briar_stage_1_top.png` are fully transparent 16x16 sprites (the short briar stages have
no top half), so the audit's CHECK rows for them are false matches of an empty image against every source (chief, 2026-11-29); they ship.
Not shot in the harness: a zombie holding the revolver after the last `RevolverPose.THIRD` fix (x 25°, pivot (0, 2.0, -1.8)).

## 0.7.1 (2026-11-29, deployed): B7 plus the scythe's look
- Herobrine's Scythe: carry and reaping stroke (chief's Fable agent; approved by the user), own 18-tick stroke timer, attack speed 0.8/s (user). The blade travels tip first, edge toward the wielder. Design `../../docs/design/tb-b7-design.md` section 7.
- Needs in-game testing: every B7 QA check (`tools/qa-quests/specs/thaumic_bases.json`, ids `tb_*` from `tb_campfire` to `tb_herobrines_scythe`); for the scythe also left hand, sneaking, multiplayer, mobs holding it.

# Thaumic Bases port status

## B8 (five enchantments, four wand foci): built 2026-11-29, version not bumped (the lane bumps to 0.8.0), pack-tested (batch `bases_`, `BasesB8Tests`), not tested in game

- **Enchantments** (`enchantment/`): datapack enchantments `elder_knowledge`, `eldritch_bane`, `magic_touch`, `tainted`, `vaporising` (`data/thaumicbases/enchantment`, sword tag
  `#minecraft:enchantable/sword`, which already holds the thauminite sword and Herobrine's Scythe). Eldritch Bane is the data effect `minecraft:damage` (+5 a level against endermen and
  `#thaumaturge:eldritch`, tag `thaumicbases:eldritch_bane_targets`); Tainted runs on `LivingDamageEvent.Pre`; the three kill effects on `LivingDeathEvent` (direct player hit, main hand,
  server only), each a pure static method with a `RandomSource`; G2 `HOST_SCALE = 2.5` on Magic Touched and Vaporising. `TBEnchantInfusion` (`thaumicbases:infusion_enchantment`, adapted from
  our Forbidden Magic adapter) and five recipes; D3: Eldritch Bane is gated on its own entry. The tainted node route is `TaintedNodeRoute` (`ItemExpireEvent`, extra life 1000).
- Costs: elder_knowledge and eldritch_bane min 6 / max 11 plus 5 a level; the other three min 11 / max 16 plus 10 a level (1.7.10 `getMinEnchantability`, coordinator 2026-11-29); anvil costs 1, 2, 1, 2, 2.
- **Foci** (`spell/`, `registry/TBSpellBehaviors`): four EFFECT parts `drain`, `experience`, `flux_scrub`, `remote_use` (`data/thaumicbases/thaumaturge/spell_part`, settings `mode` and `aquatic`),
  `TBFocusCosts` (extra vis draws through the caster's `FocusCaster.drawVis`, wand in a hand or a bracelet; `potency(power)` = G3), data component `thaumicbases:activation_target` (`GlobalPos`),
  `client/ActivationTooltip`. Four ready-inscribed focus recipes `infusion/focus_*`; research `focus_drain` (-1,-20), `focus_experience` (-2,-20), `focus_flux` (-1,-19), `focus_activation` (-2,-19).
- Lane numbers (design gave none): part complexity drain 4, experience 6, flux_scrub 4, remote_use 3; setting complexity 1.0; part aspects aqua, cognitio, ordo, motus; Experience orbs follow the
  original (`xp * 2` also on the `potency + 1` fallback); Vaporising stacks capped at 64.
- `PROVISIONAL(recipes)`: components that replace TC4's: the blank focus is every catalyst (the original's excavation focus, diamond and mirrored glass became components, the diamond and mirrored glass kept as items);
  TC4's balanced shards (none in the host) = two `thaumaturge:crystal_ordo`; TC4's knowledge fragment = `thaumaturge:curio_knowledge` (B4's choice).
- Open for the lane: extra draws (Netheric lava, block hardness, mob health, binding) do not get the host Efficient discount; the engine draws a part's own `vis` split by the spell's aspects
  (`FocusItems.aspects`), not evenly; an instant cast starts at power 1.0 (potency 0), channelled pulses at `pulse / 20 x 1.2` (below 1, so also potency 0; drain and flux ignore it).
- Needs testing in game: each focus cast from a wand and a bracelet (the sneak-bind writes the focus in place; a real cast has not been run), the Activation tooltip, the channel rhythm of Drain and Flux
  Scrubber, the node route (a sword on a Tainted node), the research pages.

## B7 part A (fire, spikes, bloody robes, void tools, the Crying Obelisk): built 2026-11-28, version not bumped (the lane bumps to 0.7.0); part B is the next section

- Built: campfire and brazier (block entities whose ticker exists only while burning or lit; scare scan every 10 ticks; avoid goal priority 1, F1 speeds 4.0 within
  7 blocks and 2.0 beyond; brazier Ignis drain through the host `EssentiaSources(pos, 6)`, F2 retry every 200 ticks by a scheduled block tick; `thaumicbases:fire.loop`);
  iron, thaumic and void spikes (cactus damage, fake player `[TB]Spikes`, F3 void boots, blood, the fabric wash) and Bloody Enchanted Fabric (crucible back to the host
  fabric); bloody robe, leggings and boots (F4); void shears and void flint and steel (F5, own entry `void_tools` at (14, 3)); the Crying Obelisk (parts, spawn point,
  respawn through `IBlockExtension.getRespawnPosition`, which `ServerPlayer.findRespawnAndUseSpawnBlock` calls after its bed and anchor branches); nine research entries.
  Generator `tools/gen_b7.py`; tests `BasesB7Tests`.
- `PROVISIONAL(recipes)` substitutions (for the user to accept): TC4 arcane stone slab and arcane stone block are the host's `slab_arcane_stone` and `stone_arcane`
  (brazier); TC4 enchanted fabric is the host `fabric` (wash and spike research parent `unlock_infusion`); TC4 `ingotVoid`/`nuggetVoid`/`ingotThaumium`/`nuggetThaumium`
  are `thaumaturge:ingot_void` etc.; the old lapis block is our `ancient_lapis_block`; cobblestone and sticks are the common tags `c:cobblestones` and `c:rods/wooden`,
  coal "any meta" is `minecraft:coals`; the bed is `minecraft:beds`. The spikes' and robes' vis costs are all under 10 per aspect and take no crystals (as B4 and B5a);
  vis = the sum of the TC4 costs.
- Lane calls and gaps for review: resistances converted to 1.21's scale (x 0.6, as B5a): campfire and brazier 0.6, spikes 1.8, obelisk 6.0 (the design wrote the 1.7.10 numbers);
  the campfire and brazier keep the original's full-cube collision; the campfire's pebbles are eight fixed ones (the original scattered 6 to 10 by position); the obelisk's
  respawn search skips its own column and returns nothing (world spawn) when no spot is free, where the original's contradictory condition fell through to the bed
  routine; the robes use the host's Apprentice's Robes (the ordinary model and layers recoloured, F4), not the void robes' tailed model; the research text of the
  obelisk omits the original's subtitle "Never implemented"; `void_tools` notes are TC4 VOIDMETAL's aspects.

## B7 part B (anvils, rods and staffs, the scythe): built 2026-11-28, version not bumped (the lane bumps to 0.7.0)

- Built: Thaumium Anvil and Void Anvil (six `AnvilBlock`s, three damage states each, none in `minecraft:anvil`, in `thaumaturge:infusion_stabilisers` and `AltarStabiliser`
  counting as the intact block; void: random-tick repair (D3), void sparkle); `menu/TBAnvilMenu` (an `AnvilMenu` subclass: it overrides `getType()` to its own `MenuType` per kind,
  and `createResult`/`onTake` with the 60 cap and no penalty growth (thaumium, break chance 0.04) or a flat 7 (void, 0.192), D6 D7 D3) with `client/TBAnvilScreen` (vanilla's
  `AnvilScreen` with its cost line redrawn: vanilla hard-codes the 40 cutoff in `AnvilMenu.createResult` and in `AnvilScreen.renderLabels`, and fixes `MenuType.ANVIL` in the
  `AnvilMenu` constructor); the thaumium and void wand rods and the two staffs (F6) as `WandRod`s in `registry/TBRods` with four items; Herobrine's Scythe
  (`item/HerobrinesScytheItem`, F7); research `rod_thaumium` (9,2), `rod_void` (12,2), `thaumium_anvil` (9,4), `void_anvil` (12,4), `herobrines_scythe` (15,1). Tests in `BasesB7Tests`.
- `PROVISIONAL(recipes)`: the void anvil's five Void Blocks are our `void_block`, as in the original (the host's `metal_void` was an earlier stand-in); its catalyst is the item tag `thaumicbases:thaumium_anvils` (any damage state); the
  thaumium rod's TC4 itemResource:14 is Salis Mundus, the host `salis_mundus` (quicksilver by mistake until 0.16.10); salis mundus and tainted crystal blocks are B5's; telum (scythe and void anvil) is `aversio`
  as everywhere in B7; the scythe's primal staff rod is the host's `staff_rod_primal`.
- Lane calls and gaps for review: the thaumium rod's arcane cost is every primal 50 (crystals 5 each) and the thaumium anvil's every primal 25 (3 each), the original's amounts
  through `arcane_costs`; the staff icons are the host's `staff_rod_obsidian` redrawn in the ramp of our rod icons (altered Thaumaturge); a stack of enchantable items cannot be
  enchanted at once (vanilla prices it at its cutoff 40; here at the kind's cap, and the void anvil refuses it, because it has no cutoff); the scythe's chain counts the first mob
  as struck (the original did not, so a pulse could return to it); the scythe's arc bolt colour `BOLT_COLOUR` and the void anvil sparkle colour `VOID_SPARKLE` are mine.

- **Audit notes (B7 look pass, 2026-11-29):**
  - Bloody robes and Bloody Enchanted Fabric red (#B21C1E on the host robe layers and fabric icon): approved by the user 2026-11-29 ("Approve the red").
  - `bloody_fabric.png` descends from the host `thaumaturge:item/fabric.png` (permitted host asset). Its DERIVED match to Thaumaturge Tinker's `spellcloth.png` (corr 0.91) is the host file's own: the chief probed the unaltered host icon and it matches the same.
  - The resistances x0.6 are the exact 1.7.10 conversion (`setResistance(r)` stores r*3, explosions divide by 5), not a deviation.
  - Deviation (lane call): Crying Obelisk respawn spot. The original's `getBedSpawnPosition` check contradicts itself; implemented its stated intent (clear spot x/z +-2, y 0..-2, solid ground, two clear blocks above).
  - Scythe held look: `display` block in `herobrines_scythe.json` (`SCYTHE_DISPLAY` in `tools/gen_b7.py`): the original's oversize factors (1.3 first person x3, 1.8.9 first person x3 and third person x2) applied on top of vanilla handheld's 0.68 and 0.85, giving 1.7 and 1.7 (first, third) with the thickness scale kept at the vanilla value; translations tuned by harness shots (`tb_b7_scythe_*`). GUI keeps the default (the 32x32 sprite fits the slot).

## B6 (the four trees and their wood): built 2026-11-28, pack-tested (batch `bases_`, 15 new tests in `BasesB6Tests`), version not bumped (the lane bumps to 0.6.0)

- Built: four logs (`golden_oak_log` is 1.8.9's), leaves, saplings, planks and wood slabs (20 blocks, 20 items); fire rules (logs 5/5, leaves 30/60,
  planks 5/20; nether wood, leaves and planks never burn and are fire sources; ender log, leaves, planks in `minecraft:dragon_immune`, ender leaves light
  11; E4); leaves loot with sticks, the sapling at 1/50 (golden) and 1/30 (others) with 1.7.10's fortune steps, the golden oak's golden apple 1/200 (E1),
  shears and silk touch give the leaves (peaceful too); planks 1 log to 4, slabs 3 to 6, every log smelts to charcoal; four infusions (the nether one in two
  files, with and without Thaumic Additions: infernum 32, else ignis 48) and four hidden research entries on the original's cells.
- Dynamic Trees (data in `trees/thaumicbases/`, generator `tools/gen_b6.py`): family, species and leaves properties `thaumicbases:tb_<tree>`; DT names its
  blocks after the path alone, so the blocks are `dynamictrees:tb_<tree>_branch`, `_leaves`, `_sapling`, `_seed`. `compat/dynamictrees/`: the
  `thaumicbases:tree_aura` `GenFeature` (property `kind`), registered on DT's `RegistryEvent` (`TBDynamicTrees.init`, behind a mod-list check), the built-in
  client pack (`resourcepacks/dynamictrees`). A sapling's grower places the species' first stage (`Species.transitionToTree`: a twig on rooty soil), which
  Dynamic Trees then grows; the host places a full tree from a JoCode. Without DT the same sapling grows the vanilla tree (`<tree>_tree` configured features,
  `OptionalTreeFeature`) and the leaves roll `1/60` of the aura on their random tick (`TreeAura.LEAF_SCALE`).
- Gaps and lane calls for review: the tree names `tb_<tree>` also name the species and leaves properties (the design named only the families);
  `dynamictrees:branches` lists the nether and ender branches (the design left them out of `branches_that_burn` only; without a `branches` entry they are not
  in `minecraft:logs`, so Sable Trees cannot fell them); the aura scans from a branch end, so a tall tree's ends can be above the scan depth (6, 8, 11) and
  the roll then misses (see the report); DT leaves are Dynamic Trees' own block, which has no light level: the ender tree's leaves glow only as the
  primitive block (placed by hand or in the vanilla fallback tree); the golden oak log smelts (the original's 1.8.9 list stopped at the other three);
  planks 45 and slab 1.0 are converted to 1.21's scale (27 and 0.6, as B5a); the slabs have no fire values (the original sets none); peaceful planks and
  slab read "Peaceful" (1.8.9's "Peacefull" corrected); the nether research notes use ignis for both `fire` and `nether` (a note cannot name an add-on aspect).
- Fix round (lane review): the four DT tree shots looked identical because the harness scene's `/fill` exceeded the 32768-block limit and failed, so later trees were never placed (scenes now place the trees side by side). The nether recipe, research notes and item aspects use infernum when Thaumic Additions or Forbidden Magic is loaded (recipe `neoforge:or`; notes and item aspects in the pack `resourcepacks/addon_infernum`, added through Castle Lib's `shared.aspect.AddonAspectPacks` since 0.16.9), else fire 32 (`nether_sapling_no_infernum`). The aura reach counts from the lowest tree block of the column (`TreeAura.canopyFloor`). Golden oak leaves: host silverwood leaves recoloured gold (E5). (Ender DT leaves: see E7 below.)
- Needs testing in game (the QA chapter is the chief's): see the report.

## 0.5.0 (2026-11-28): B5 close-out, not deployed

- B5a and B5b together (below). Close-out fixes: the briar is a `CropBlock` (mature lower half) so golems harvest it, as the original's standard golem crop
  (`TBRecipes.java:143`); redlon's stem turns into the connected (attached) stem when its fruit grows and back when the fruit is gone, and a stem with a
  redstone block beside it grows no more (`BlockRedlonStem`); the primal shroom's mature sprite is new art (D12, `tools/draw_primal_shroom.py`, CREDITS.md).
  A mature sweed now keeps spreading (vanilla `CropBlock` stops random ticks at max age; `TBCropBlock.isRandomlyTicking`; no other B5 plant acts once mature).
  Asset audit: briar `stage_0_top`/`stage_1_top` and the pyrofluid `.mcmeta` are byte-identical to the original TB files.

## B5b (plants, fragments, syrup, pyrofluid): built 2026-11-28, pack-tested (batch `bases_`, 12 new tests), version not bumped

- Built: `block/TBCropBlock` (+ `Short`, four ages): plax, metalleat, lazullia, lucrite, void crop, sweed, glieonia, primal shroom, knose, as vanilla
  `CropBlock`s (golems harvest them: the host's `CropUtils` takes any `CropBlock` at max age; tobacco keeps `TobaccoCropBlock`); `AureliaBlock` and
  `AureliaPetalBlock`, `FlaxiumBlock`, `BriarBlock` (two high), `RainbowCactusBlock`, `RedlonStemBlock`, `PyrofluidBlock` (stage 0-8, not a fluid);
  items: ten seeds and plant items, eight `FragmentItem`s, `RosehipSyrupItem`, `PyrofluidBucketItem`. Generator `tools/gen_b5b.py`; 15 research entries on the
  original's cells; 15 crucible recipes, the void seed infusion, the syrup. Random ticks only. The fragment wash gives the host's `curio_knowledge`.
- Text over code (D3): Redlon, text "much more time than melons or pumpkins" (`tb.rec.redlon.page.0`), code the melon rate 25
  (`BlockRedlonStem`, copy of `BlockStem`): delay 50, `PROVISIONAL(D3)`. Lucrite, text "infusing a carrot" and "obtain one from the crop"
  (`tb.rec.lucrite.page.0`), code a golden carrot as catalyst and drop (`TBThaumonomicon` lucriteRec, `BlockLucritePlant`): a plain carrot. Fluxium, text "actively
  absorbs flux from nearby air ... releases it as Flux Gas above itself" (`tb.rec.flaxium.page.0`), code a gas block placed on every random tick
  (`BlockFlaxium.java:15-25`): each gas block takes 0.25 flux from the aura first, as much as that gas gives back to the aura (`FlaxiumBlock.FLUX_PER_GAS`; USER card 2026-12-03, decisions 27bc917).
- Fixed original bugs: the primal shroom's orb count re-rolled each pass of its loop (`BlockAshroom.java:37`): one roll, 8 to 39. The pyrofluid bucket set its
  block with no check: here only into a replaceable block.
- Presentation: the crop light rule is vanilla's 8 to survive, the original's 9 to grow. (Redlon's connected stem model was added in 0.5.0.)

## B5a (alchemy recipes and decor blocks): built 2026-11-28, pack-tested (batch `bases_`, 11 new tests in `BasesB5Tests`), version not bumped

- Built: 37 blocks and block items (quicksilver block and brick, salis mundus block, gold etched obsidian, iron framed greatwood, the eight
  ancient blocks, eight crystal blocks, eight crystal slabs, eight ancient/etched slabs), 13 research entries (`deco_blocks`,
  `advanced_entropy`, `alchemy_restoration`, `crystal_blocks`, `backprocessing`, `master_entropy`, `strong_entropy`, `simple_duplication`, `amber`,
  `quicksilver`, `salis_duplication`, `salis_block`, `ore_destruction`), 42 crucible recipes, the ancient-block and salis-block arcane recipes,
  the crafting-grid recipes and 16 slab recipes. Generator `tools/gen_b5.py`; code `registry/TBBlocks.DECOR`, `block/GlassyBlock`.
  The B3 thauminite block now joins the `thaumaturge:infusion_stabilisers` tag (the original's `stabilise()`; B3 had left it out).
- Stabilisers (original `TBBlock.stabilise()`, `BlockCrystalBlock`, `BlockCrystalSlab`): quicksilver block and brick, salis mundus block, thauminite
  block, crystal blocks and crystal slabs. Ancient and etched slabs and blocks do not stabilise (`BlockHalfSlab.parents` are all non-stabilisers).
- `PROVISIONAL(recipes)` substitutions (for the user to accept): the **mixed** crystal block's catalyst is our `mixed_crystal_cluster` (the host has no
  mixed cluster; the original's was `blockCrystal` meta 6); the **Ore Destruction** catalyst is the host's `crystal_<primal>` cluster block (TC4's
  infused stone `blockCustomOre` 1-6 has no host twin; the original gives `shardsFromOre` = 8 shards, here 8 essentia crystals of the primal).
- Original differences kept faithful on purpose: the crystal blocks are opaque full cubes (the original's `BlockCrystalBlock` never overrides
  `isOpaqueCube`; only the quicksilver brick has the `isGlass` flag: non-opaque, light opacity 7, translucent texture). The ancient blocks are
  eight, not nine (cobblestone, mossy cobblestone, gravel, bricks, lapis, iron, gold, diamond). Ancient bricks come from vanilla `bricks`
  (the original's `Blocks.field_150336_V`, clay bricks), not stone bricks.
- Aspect mapping as `forbidden-magic-thaumaturge`'s `TtAspects.CONCEPTS` (poison -> mortuus: the original text says Venenum; tree -> herba; weapon -> aversio;
  greed -> desiderium). The two 1-vis arcane costs (ancient blocks, salis block) use `vis` with no crystals, as the B4 cluster recipes do.
- Research cells: the original's, except `crystal_blocks` at 3,-6 (1.8.9's cell; 1.3's 2,-4 is taken by B4's `crystal_clusters`) with parents
  `crystal_clusters` and `alchemy_restoration`. B4's `crystal_clusters` keeps its stand-in parent `~crystal_farmer` (BasesB4Tests checks it): its
  original parent `alchemy_restoration` now exists and could replace it.
- Needs testing in game (QA quests, written by the chief): light 7 and the crystal step sound, the brick's translucency, the sided iron/gold/diamond
  look, slab placement and doubling, ancient gravel falling, the infusion altar counting the stabilisers.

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
   texture are 1.8.9's (CC BY-SA 4.0, `CREDITS.md`). The OBJ is recentred (+0.5) and its material renamed (marked altered).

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
- The band sprites `sugarcaneblock` and `blazeblock` are copied from 1.3 (CC BY-SA 4.0, `CREDITS.md`); the other bands are host or vanilla block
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

### 0.5.1: licence

All adapted Thaumic Bases material is now CC BY-SA 4.0 (our own code stays MIT); user decision 2026-11-28, evidence `docs/audits/oculifelis-comparison.md`
(Modbder: repo LICENSE CC0, README CC BY-SA 4.0, CurseForge CC BY 3.0; strictest applies). Changed: `LICENSE`, `CREDITS.md` (licence boundary list),
`PERMISSIONS.md`, `README.md`, `neoforge.mods.toml` (`MIT AND CC-BY-SA-4.0`), source comments, generator comments, `CLAUDE.md`. No behaviour change.

- User deviations from the original (decisions E6, E8, E9, E10 in `docs/design/tb-b6-decisions.md`): E6 the aura reach counts from the lowest tree block of the column (6/8/11), not from each leaf; E7 ender DT leaves give light 11 (`"light": 11` in `tb_ender` leaves properties; replaces the earlier "no light" note); E8 the golden oak log smelts to one gold nugget (0.15 xp), the other three to charcoal; E9 saplings grow by Dynamic Trees growth, not a full tree at once; E10 the peaceful log shows its heart only on the trunk block two above the soil of a grown tree (a client model, `compat/dynamictrees/client/HeartBranch`, for Dynamic Trees; `heart=true` set by the `thaumicbases:heart_log` decorator for the vanilla fallback tree); every other peaceful log, item and branch is plain bark (`peaceful_log_plain.png`).
