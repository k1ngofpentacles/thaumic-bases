package dev.movingcastle.thaumicbases.bracelet;

import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.wands.WandVis;
import com.leclowndu93150.thaumaturge.content.casters.CasterManager;
import com.leclowndu93150.thaumaturge.api.spell.FocusTier;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.SpellProblem;
import com.leclowndu93150.thaumaturge.api.spell.SpellSummary;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellNodeEvent;
import com.leclowndu93150.thaumaturge.content.spell.SpellText;
import com.leclowndu93150.thaumaturge.content.spell.engine.SpellEngine;
import com.leclowndu93150.thaumaturge.content.spell.item.FocusItems;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletGraft;
import dev.movingcastle.thaumicbases.api.bracelet.DualGraftEvent;
import dev.movingcastle.thaumicbases.network.DualGraftPayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Dual casting, the held-caster graft (U-3 B2). The cast key pressed while the main-hand caster channels or charges a spell lends the worn
 * bracelet's effects to it: the main-hand spell's deliveries and modifiers aim, the bracelet's effects are the tone ({@link BraceletGraft}).
 * The main-hand caster pays the whole grafted spell from its own store (the graft's own aspects, the caster's discounts, a held bracelet's
 * own price, {@code BraceletCasting.priceFactor}: two thirds, or the volley factor for the volley kinds) and cools down for it; the bracelet pays nothing and V's cooldown is untouched. Server only.
 * <p>
 * How it rides the host (order in {@code SpellCasting.cast}: Pre, payment, {@code executeWand} with the cast sounds, then the caller's
 * cooldown; a cancelled Pre returns false before payment and sounds):
 * <ul>
 * <li>Charged: on the host's release {@code Pre} for the main-hand spell this class cancels it (nothing is paid, no sound, no cooldown from the
 * host), pays the graft itself, casts it with the host's power, and sets the host cooldown from the graft's own summary (halved as the host
 * halves a charged cast; a held bracelet halves it again in its own release). A release below the host's minimum makes no host cast, so nothing happens.</li>
 * <li>Channel: a cancelled pulse makes the host call {@code stopUsingItem}, which would end the main-hand channel, so the host's pulse runs:
 * its payment is replaced afterwards (the wand's vis is put back to what it was at {@code Pre} and the graft's cost is paid from the graft's
 * own aspects), the main-hand root node is cancelled ({@code SpellNodeEvent}) so nothing of the main spell runs, and on {@code Post} the graft
 * is cast through the host's wand path ({@code SpellEngine.executeWand}, main hand), so its beam is a channel beam from the drawn wand tip
 * and not a one-shot beam from the raw origin. The host's cast sounds of the main-hand spell still play on that pulse (no event precedes them). Channels set no cooldown.</li>
 * </ul>
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class DualGraftCast {
    /** The research entry the graft needs (Q8). */
    public static final ResourceLocation RESEARCH = ThaumicBases.id("dual_casting");
    /** The host's minimum charge and the vis share it pays at that charge (SpellCasting.MIN_CHARGE, 0.5 + 0.5 x charge). */
    public static final float MIN_CHARGE_VIS_SHARE = 0.5F + 0.5F * 0.25F;

    /** {@code toneSpell}: the worn bracelet's spell the graft was built from (null for a refusal's shell), so the per-tick tone check
     * rebuilds the graft only when that spell changed (triage 2026-12-01). */
    private record Graft(Spell mainSpell, Spell graft, SpellSummary summary, float mainVis, ItemStack focus, int aimColor, int toneColor,
            @Nullable Spell toneSpell) {
    }

    private record Pending(Graft graft, SpellNode root, float power, float share, WandVis vis) {
    }

    private static final Map<UUID, Graft> CHANNELS = new HashMap<>();
    private static final Map<UUID, Graft> MARKS = new HashMap<>();
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    /** Set while the graft's own cast runs, so its Pre and Post are not taken for the host's. */
    private static final ThreadLocal<Boolean> INSIDE = new ThreadLocal<>();

    private DualGraftCast() {
    }

    /** Whether a graft channel runs for this player. */
    public static boolean channelling(@Nullable ServerPlayer player) {
        return player != null && !CHANNELS.isEmpty() && CHANNELS.containsKey(player.getUUID());
    }

    /** Whether a charge of this player is marked for the graft. */
    public static boolean marked(@Nullable ServerPlayer player) {
        return player != null && !MARKS.isEmpty() && MARKS.containsKey(player.getUUID());
    }

    /**
     * V pressed with the worn bracelet {@code bracelet} (its focus {@code tone}). Returns whether the graft took the press (started, or was
     * refused with a message); false leaves V to cast the bracelet alone, as before.
     */
    static boolean press(ServerPlayer player, ItemStack bracelet, ItemStack tone) {
        if (!PlayerResearchAccess.of(player).hasCompleted(RESEARCH) || BraceletApi.stanceOf(player) != null) {
            return false;
        }
        ItemStack main = BraceletApi.mainCaster(player);
        if (main.isEmpty() || !(main.getItem() instanceof FocusCaster caster)) {
            return false;
        }
        ItemStack mainFocus = caster.socketedFocus(main);
        Spell mainSpell = FocusItems.isFocus(mainFocus) ? Spells.spellOf(mainFocus) : null;
        if (mainSpell == null || mainSpell.style() == CastStyle.INSTANT) {
            return false;   // an instant main-hand focus never combines
        }
        UUID id = player.getUUID();
        if (CHANNELS.containsKey(id) || MARKS.containsKey(id)) {
            return true;   // already grafted (a charge mark stays after V is let go)
        }
        var registries = player.level().registryAccess();
        Spell toneSpell = Spells.spellOf(tone);
        if (toneSpell == null || !BraceletGraft.hasEffect(toneSpell, registries)) {
            return refuse(player, mainFocus, tone, Component.translatable("message.thaumicbases.dual_no_effects"));
        }
        Component gate = BraceletApi.graftRefusal(player, tone);
        if (gate != null) {
            return refuse(player, mainFocus, tone, gate);
        }
        Built built = buildGraft(mainFocus, mainSpell, tone, toneSpell, registries, player);
        if (built.failure() != null) {
            return refuse(player, mainFocus, tone, built.failure());
        }
        Spell graft = built.graft();
        SpellSummary summary = built.summary();
        SpellSummary mainSummary = Spells.analyze(mainSpell, Spells.tierOf(mainFocus).orElse(null), registries, player);
        boolean charged = mainSpell.style() == CastStyle.CHARGED;
        float share = visShare(mainFocus, mainSpell, registries, player);
        if (!affordable(player, main, summary, share)) {
            return refuse(player, mainFocus, tone, SpellText.notEnoughVis());
        }
        ItemStack focus = mainFocus.copy();
        Spells.setSpell(focus, graft);
        Graft g = new Graft(mainSpell, graft, summary, mainSummary.vis(), focus, FocusItems.color(mainFocus, registries),
                FocusItems.color(tone, registries), toneSpell);
        if (charged) {
            MARKS.put(id, g);
            announce(player, DualGraftEvent.Phase.CHARGE_MARK, g, null);
        } else {
            CHANNELS.put(id, g);
            announce(player, DualGraftEvent.Phase.CHANNEL_START, g, null);
        }
        return true;
    }

    /** V let go: a running graft channel ends (the main-hand channel goes on as itself). A charge mark stays. */
    static void release(ServerPlayer player) {
        if (!CHANNELS.isEmpty()) {
            Graft g = CHANNELS.remove(player.getUUID());
            if (g != null) {
                PENDING.remove(player.getUUID());
                announce(player, DualGraftEvent.Phase.CHANNEL_END, g, null);
            }
        }
    }

    /** The cast key's focus changed, or a stop was forced: ends the channel and drops a mark. */
    static void cancel(ServerPlayer player) {
        endAll(player);
    }

    private static void endAll(ServerPlayer player) {
        UUID id = player.getUUID();
        PENDING.remove(id);
        Graft channel = CHANNELS.remove(id);
        if (channel != null) {
            announce(player, DualGraftEvent.Phase.CHANNEL_END, channel, null);
        }
        Graft mark = MARKS.remove(id);
        if (mark != null) {
            announce(player, DualGraftEvent.Phase.CHARGE_CANCEL, mark, null);   // a mark that ended without firing
        }
    }

    private static boolean refuse(ServerPlayer player, ItemStack mainFocus, ItemStack tone, Component message) {
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
        var registries = player.level().registryAccess();
        Graft shell = new Graft(null, null, null, 0.0F, ItemStack.EMPTY, FocusItems.color(mainFocus, registries), FocusItems.color(tone, registries),
                null);
        announce(player, DualGraftEvent.Phase.REFUSED, shell, message);
        return true;
    }

    private static void announce(ServerPlayer player, DualGraftEvent.Phase phase, Graft g, @Nullable Component refusal) {
        Spell spell = phase == DualGraftEvent.Phase.REFUSED ? null : g.graft();
        NeoForge.EVENT_BUS.post(new DualGraftEvent(player, phase, spell, refusal));
        if (QA_LOG) {
            ThaumicBases.LOG.info("[tb qa dual] phase {} ({})", phase.id(), phase);
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new DualGraftPayload(player.getId(), phase.id(), g.toneColor()));
    }

    /** QA: the server logs each phase as a [tb qa dual] line (set by the QA command). */
    public static volatile boolean QA_LOG;

    /**
     * The share of the graft's vis one dual cast pays, by the main-hand spell's style: a charged spell the minimum charge's share, a pulse
     * or channel spell one pulse's share ({@code pulseInterval / 20}). The player's press and the mob's dual share it.
     */
    public static float visShare(ItemStack mainFocus, Spell mainSpell, net.minecraft.core.HolderLookup.Provider registries, @Nullable ServerPlayer researcher) {
        if (mainSpell.style() == CastStyle.CHARGED) {
            return MIN_CHARGE_VIS_SHARE;
        }
        SpellSummary mainSummary = Spells.analyze(mainSpell, Spells.tierOf(mainFocus).orElse(null), registries, researcher);
        return mainSummary.pulseInterval() / 20.0F;
    }

    private static boolean affordable(ServerPlayer player, ItemStack main, SpellSummary summary, float share) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        int centivis = Math.round(summary.vis() * share * BraceletCasting.priceFactor(main) * 100.0F);
        if (centivis <= 0) {
            return true;
        }
        var split = WandVisHelper.primalSplit(centivis, FocusItems.aspects(summary, player.level().registryAccess()));
        return !split.isEmpty() && WandVisHelper.payCosts(main, player, split, false, false);
    }

    @Nullable
    /** The graft, its analysis, or why there is none ({@code failure}: the message the player is shown). */
    public record Built(@Nullable Spell graft, @Nullable SpellSummary summary, @Nullable Component failure) {
    }

    /**
     * The graft of {@code mainSpell} with {@code toneSpell}, from stacks only (the player's press and the mob's dual share it): built, analysed
     * with a null tier (the host skips every tier limit; research of every part and the part rules still apply, for {@code researcher}, null for
     * a mob), and held to the two foci's complexity and depth.
     */
    public static Built buildGraft(ItemStack mainFocus, Spell mainSpell, ItemStack tone, Spell toneSpell,
                                   net.minecraft.core.HolderLookup.Provider registries, @Nullable ServerPlayer researcher) {
        Spell graft = BraceletGraft.build(mainSpell, toneSpell, registries);
        if (graft == null) {
            return new Built(null, null, Component.translatable("message.thaumicbases.dual_no_aim"));
        }
        SpellSummary summary = Spells.analyze(graft, null, registries, researcher);
        Component fatal = fatal(summary);
        if (fatal != null) {
            return new Built(null, null, fatal);
        }
        int depth = Math.max(depthOf(mainFocus), depthOf(tone));
        if (summary.complexity() > complexityOf(mainFocus) + complexityOf(tone) || summary.depth() > depth) {
            return new Built(null, null, Component.translatable("message.thaumicbases.graft_too_complex"));
        }
        return new Built(graft, summary, null);
    }

    private static Component fatal(SpellSummary summary) {
        for (SpellProblem problem : summary.problems()) {
            if (problem.fatal()) {
                return problem.message();
            }
        }
        return null;
    }

    private static int complexityOf(ItemStack focus) {
        return Spells.tierOf(focus).map(FocusTier::complexity).orElse(0);
    }

    private static int depthOf(ItemStack focus) {
        return Spells.tierOf(focus).map(FocusTier::depth).orElse(0);
    }

    // ------------------------------------------------------------------ riding the host's cast

    @Nullable
    private static Graft graftFor(ServerPlayer player, Spell spell) {
        if (CHANNELS.isEmpty() && MARKS.isEmpty()) {
            return null;
        }
        Graft g = spell.style() == CastStyle.CHARGED ? MARKS.get(player.getUUID()) : CHANNELS.get(player.getUUID());
        return g != null && spell.equals(g.mainSpell()) ? g : null;
    }

    /** The host's cast of the main-hand spell, before payment and sounds. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void pre(SpellCastEvent.Pre event) {
        if (INSIDE.get() != null || !(event.caster() instanceof ServerPlayer player)) {
            return;
        }
        Graft g = graftFor(player, event.spell());
        if (g == null) {
            return;
        }
        float share = g.mainVis() > 0.0F ? event.visCost() / g.mainVis() : 1.0F;
        ItemStack use = player.getUseItem();
        if (event.spell().style() == CastStyle.CHARGED) {
            event.setCanceled(true);   // the host pays nothing, plays nothing and sets no cooldown; the graft does all three
            fireCharged(player, use, g, event.power(), share);
            return;
        }
        // channel: the host's pulse runs (cancelling it would stop the channel); its payment is replaced on Post
        PENDING.put(player.getUUID(), new Pending(g, event.spell().root(), event.power(), share, WandVisHelper.getAllVis(use)));
        event.setVisCost(g.summary().vis() * share);
    }

    /** Takes the power other handlers settled on. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void preFinal(SpellCastEvent.Pre event) {
        if (PENDING.isEmpty() || INSIDE.get() != null || !(event.caster() instanceof ServerPlayer player)) {
            return;
        }
        Pending pending = PENDING.get(player.getUUID());
        if (pending != null) {
            PENDING.put(player.getUUID(), new Pending(pending.graft(), pending.root(), event.power(), pending.share(), pending.vis()));
        }
    }

    /** The main-hand spell's root node does not run (a channel pulse): the graft replaces it. */
    @SubscribeEvent
    public static void node(SpellNodeEvent event) {
        if (PENDING.isEmpty() || INSIDE.get() != null || !(event.context().caster() instanceof ServerPlayer player)) {
            return;
        }
        Pending pending = PENDING.get(player.getUUID());
        if (pending != null && event.context().partKey().equals(Spell.ORIGIN) && event.context().node().equals(pending.root())) {
            event.setCanceled(true);
        }
    }

    /** The host's channel pulse is done: its payment is put back, the graft's own is paid, and the graft goes out. */
    @SubscribeEvent
    public static void post(SpellCastEvent.Post event) {
        if (PENDING.isEmpty() || INSIDE.get() != null || !(event.caster() instanceof ServerPlayer player)) {
            return;
        }
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null || !event.spell().root().equals(pending.root())) {
            return;
        }
        PENDING.remove(player.getUUID());
        ItemStack use = player.getUseItem();
        WandVisHelper.setAllVis(use, pending.vis());
        Graft g = pending.graft();
        if (!payGraft(player, use, g, pending.share())) {
            player.stopUsingItem();   // as the host does when a pulse cannot be paid
            endAll(player);
            return;
        }
        castGraft(player, g, pending.power());
    }

    /** A marked charge released at or above the host's minimum: the graft fires in place of the main-hand spell. */
    private static void fireCharged(ServerPlayer player, ItemStack use, Graft g, float power, float share) {
        MARKS.remove(player.getUUID());
        if (!payGraft(player, use, g, share)) {
            announce(player, DualGraftEvent.Phase.CHARGE_CANCEL, g, null);
            return;
        }
        castGraft(player, g, power);
        // as the host halves a charged cast; a held bracelet's own halving is applied by BraceletCasting.handRelease, which reads this value
        int ticks = g.summary().cooldown() / 2;
        CasterManager.setCooldown(player, ticks);
        if (ticks > 0) {
            player.getCooldowns().addCooldown(use.getItem(), ticks);
        }
        announce(player, DualGraftEvent.Phase.CHARGE_RELEASE, g, null);
    }

    private static void castGraft(ServerPlayer player, Graft g, float power) {
        INSIDE.set(Boolean.TRUE);
        try {
            // the host's wand path: a channel graft then sends a channel beam pinned to the drawn wand tip (0.16.7); its Pre is fired
            // first, as Spells.cast did (vis 0: the graft pays itself; a cancel stops it; the power is what Pre settled on)
            SpellCastEvent.Pre pre = SpellEngine.firePre(player, g.focus(), g.graft(), power, 0.0F);
            if (pre.isCanceled()) {
                return;
            }
            SpellEngine.executeWand(player, InteractionHand.MAIN_HAND, g.focus(), g.graft(), pre.power());
        } finally {
            INSIDE.remove();
        }
    }

    /** Pays {@code share} of the graft's vis from the main-hand caster: the graft's aspects, the caster's discounts, a held bracelet's price. */
    private static boolean payGraft(ServerPlayer player, ItemStack use, Graft g, float share) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        int centivis = Math.round(g.summary().vis() * share * BraceletCasting.priceFactor(use) * 100.0F);
        if (centivis <= 0) {
            return true;
        }
        var split = WandVisHelper.primalSplit(centivis, FocusItems.aspects(g.summary(), player.level().registryAccess()));
        if (split.isEmpty() || !WandVisHelper.payCosts(use, player, split, true, false)) {
            player.displayClientMessage(SpellText.notEnoughVis().copy().withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ ends

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        if ((CHANNELS.isEmpty() && MARKS.isEmpty() && PENDING.isEmpty()) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        PENDING.remove(id);   // a host cast that was cancelled or short of vis between Pre and Post
        Graft channel = CHANNELS.get(id);
        Graft mark = MARKS.get(id);
        if (channel == null && mark == null) {
            return;
        }
        if (!player.isAlive()) {
            endAll(player);
            return;
        }
        ItemStack main = BraceletApi.mainCaster(player);
        Spell mainSpell = main.isEmpty() ? null : mainSpellOf(main);
        if (channel != null && (mainSpell == null || !mainSpell.equals(channel.mainSpell()) || toneChanged(player, channel))) {
            CHANNELS.remove(id);
            announce(player, DualGraftEvent.Phase.CHANNEL_END, channel, null);
        }
        // a mark whose charge is no longer held and did not fire (released below the minimum, switched away): nothing fires, nothing is spent
        if (mark != null && (mainSpell == null || !mainSpell.equals(mark.mainSpell()))) {
            MARKS.remove(id);
            announce(player, DualGraftEvent.Phase.CHARGE_CANCEL, mark, null);
        }
    }

    @Nullable
    private static Spell mainSpellOf(ItemStack main) {
        return main.getItem() instanceof FocusCaster caster ? Spells.spellOf(caster.socketedFocus(main)) : null;
    }

    /** The worn bracelet's spell is no longer the one the graft took its tone from. */
    private static boolean toneChanged(ServerPlayer player, Graft g) {
        ItemStack bracelet = BraceletCasting.worn(player);
        if (!(bracelet.getItem() instanceof dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet item)) {
            return true;
        }
        Spell tone = Spells.spellOf(item.socketedFocus(bracelet));
        if (tone != null && tone.equals(g.toneSpell())) {
            // the spell the graft was built from: it had effects then and builds the same graft now, so nothing is rebuilt per tick
            return false;
        }
        return tone == null || !BraceletGraft.hasEffect(tone, player.level().registryAccess())
                || !sameTone(g, tone, player);
    }

    private static boolean sameTone(Graft g, Spell tone, ServerPlayer player) {
        Spell rebuilt = BraceletGraft.build(g.mainSpell(), tone, player.level().registryAccess());
        return g.graft().equals(rebuilt);
    }

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            endAll(player);   // every end path tells the clients that can still see them
        }
        UUID id = event.getEntity().getUUID();
        CHANNELS.remove(id);
        MARKS.remove(id);
        PENDING.remove(id);
    }

    @SubscribeEvent
    public static void died(LivingDeathEvent event) {
        if ((!CHANNELS.isEmpty() || !MARKS.isEmpty()) && event.getEntity() instanceof ServerPlayer player) {
            endAll(player);
        }
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            endAll(player);
        }
    }

    @SubscribeEvent
    public static void respawned(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            endAll(player);
        }
    }
}
