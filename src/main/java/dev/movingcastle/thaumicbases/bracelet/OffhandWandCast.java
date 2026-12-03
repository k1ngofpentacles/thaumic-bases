package dev.movingcastle.thaumicbases.bracelet;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.FocusTier;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.SpellProblem;
import com.leclowndu93150.thaumaturge.api.spell.SpellSummary;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.TTSpellParts;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.content.spell.SpellText;
import com.leclowndu93150.thaumaturge.content.spell.casting.SpellCasting;
import com.leclowndu93150.thaumaturge.content.spell.engine.SpellEngine;
import com.leclowndu93150.thaumaturge.content.spell.item.FocusItems;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletCastGate;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletGraft;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.network.BraceletFxPayload;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletChannelEndedEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.jetbrains.annotations.Nullable;

/**
 * The cast key through an off-hand wand (0.16.0 P2a; user's off-hand cards OH2 to OH10, {@code docs/design/dual-casting-decisions.md}).
 * The off hand holds a host wand with a focus: with no bracelet worn the key casts that wand alone (the host's own cast at the host's price,
 * the cooldown becomes V's); with a bracelet worn the wand's spell aims and the bracelet's focus gives the effects ({@link BraceletGraft}),
 * the bracelet pays first and the wand the rest, and the host's Amplify modifier is added at a level set by the bracelet's rarity.
 * Instant spells and the terrasteel volley fire on the press; channelled and charged spells are held (P2b, OH4 "All styles"): see {@code Hold}. Server only.
 */
public final class OffhandWandCast {
    /** Amplify levels by the worn bracelet's rarity (OH3, OH7): common 1, uncommon 2, rare or above 3; the host's own maximum is 3. */
    private static final int AMPLIFY_MAX = 3;
    private static final String AMPLIFY_LEVEL = "level";
    /** The host's held-cast numbers ({@code SpellCasting}: MIN_CHARGE, CHARGE_POWER_BASE, CHARGE_VIS_BASE, CHANNEL_POWER_BONUS, CHARGED_COOLDOWN_DIVISOR; private there). */
    private static final float MIN_CHARGE = 0.25F;
    private static final float CHARGE_POWER_BASE = 0.5F;
    private static final float CHARGE_VIS_BASE = 0.5F;
    private static final float CHANNEL_POWER_BONUS = 1.2F;
    private static final int CHARGED_COOLDOWN_DIVISOR = 2;

    private OffhandWandCast() {
    }

    /** What an off-hand cast casts: the spell, the focus stack it casts through, and the analysis with its price. */
    public record Plan(Spell spell, ItemStack focus, SpellSummary summary) {
    }

    /** The off-hand host wand (not a bracelet) with a focus socketed that the cast key casts through, or empty. */
    public static ItemStack wand(@Nullable net.minecraft.world.entity.LivingEntity entity) {
        if (entity == null || BraceletCasting.mainHandStance(entity)) {
            return ItemStack.EMPTY;
        }
        return wandOf(entity.getOffhandItem());
    }

    /** {@code off} itself when it is an off-hand host wand (not a bracelet) with a focus socketed, else empty. Shared with the mob path. */
    public static ItemStack wandOf(ItemStack off) {
        if (off.getItem() instanceof ItemWand wand && !(off.getItem() instanceof CastingBracelet)
                && FocusItems.isFocus(wand.socketedFocus(off))) {
            return off;
        }
        return ItemStack.EMPTY;
    }

    /** The factor an instant off-hand cast's vis is priced with: the bracelet's own factor for a volley kind, else 1 (as the player's cast). */
    public static float instantFactor(ItemStack bracelet) {
        return bracelet.getItem() instanceof CastingBracelet item && item.kind().volley() ? BraceletCasting.priceFactor(bracelet) : 1.0F;
    }

    /** Amplify's level for a bracelet: by rarity. */
    public static int amplifyLevel(ItemStack bracelet) {
        Rarity rarity = bracelet.getRarity();
        return rarity == Rarity.COMMON ? 1 : rarity == Rarity.UNCOMMON ? 2 : AMPLIFY_MAX;
    }

    /** Returns true when this took the press (cast, or refused/deferred with nothing spent), false to fall through. */
    public static boolean press(ServerPlayer player) {
        if (holding(player)) {
            return true;
        }
        ItemStack wand = wand(player);
        if (wand.isEmpty() || !BraceletApi.mainCaster(player).isEmpty()) {
            return false;   // a main-hand channel or charge is the dual graft's
        }
        ItemWand item = (ItemWand) wand.getItem();
        ItemStack wandFocus = item.socketedFocus(wand);
        ItemStack bracelet = BraceletCasting.curio(player);
        ItemStack braceletFocus = bracelet.getItem() instanceof CastingBracelet cb ? cb.socketedFocus(bracelet) : ItemStack.EMPTY;
        if (!bracelet.isEmpty() && !FocusItems.isFocus(braceletFocus)) {
            return false;   // today's refusal: the bracelet holds no focus
        }
        if (!BraceletCasting.offhandAllows(player)) {
            say(player, Component.translatable("message.thaumicbases.offhand_busy"));
            return true;
        }
        if (BraceletCasting.onCooldown(player)) {
            return true;
        }
        for (BraceletCastGate gate : BraceletApi.gates()) {
            if (!gate.allow(player, wand, wandFocus, false)) {
                return true;
            }
        }
        if (bracelet.isEmpty()) {
            return alone(player, wand, wandFocus);
        }
        return grafted(player, wand, wandFocus, bracelet, (CastingBracelet) bracelet.getItem(), braceletFocus);
    }

    /** OH10: the wand's own cast, at the host's price; its cooldown becomes V's whole. */
    private static boolean alone(ServerPlayer player, ItemStack wand, ItemStack focus) {
        if (SpellCasting.channels(focus)) {
            Spell own = Spells.spellOf(focus);
            SpellSummary summary = Spells.analyze(own, Spells.tierOf(focus).orElse(null), player.level().registryAccess(), player);
            Component fatal = fatal(summary);
            if (fatal != null || !summary.valid()) {
                say(player, fatal != null ? fatal : SpellText.notEnoughVis());
                return true;
            }
            Plan plan = new Plan(own, focus, summary);
            if (own.style() == CastStyle.CHARGED && !canStartCharge(player, ItemStack.EMPTY, wand, plan)) {
                return true;
            }
            start(player, wand, ItemStack.EMPTY, plan, own, null, focus);
            return true;
        }
        BraceletCasting.fx(player, BraceletFxPayload.PREPARE, focus, false, true);
        int cooldown = BraceletCasting.hostCast(player, true, () -> {
            CASTING_OFFHAND.set(Boolean.TRUE);
            try {
                SpellCasting.use(player.level(), player, InteractionHand.OFF_HAND, wand, focus);
            } finally {
                CASTING_OFFHAND.set(Boolean.FALSE);
            }
        });
        if (cooldown > 0) {
            BraceletCasting.setCooldown(player, wand, cooldown, true);
            BraceletCasting.fx(player, BraceletFxPayload.BURST, focus, false, true);
        }
        return true;
    }

    private static boolean grafted(ServerPlayer player, ItemStack wand, ItemStack wandFocus, ItemStack bracelet, CastingBracelet item,
                                   ItemStack braceletFocus) {
        Plan plan = plan(player, wandFocus, bracelet, braceletFocus);
        if (plan == null) {
            return true;
        }
        if (plan.spell().style() != CastStyle.INSTANT) {
            if (plan.spell().style() == CastStyle.CHARGED && !canStartCharge(player, bracelet, wand, plan)) {
                return true;
            }
            start(player, wand, bracelet, plan, Spells.spellOf(wandFocus), Spells.spellOf(braceletFocus), braceletFocus);
            return true;
        }
        BraceletCasting.fx(player, BraceletFxPayload.PREPARE, braceletFocus, false, true);
        boolean volley = item.kind().volley();
        float factor = instantFactor(bracelet);
        int casts = volley ? 10 : 1;
        int done = 0;
        Object token = volley ? BraceletCasting.openVolley() : null;
        try {
            for (int i = 0; i < casts; i++) {
                // the host's order (SpellCasting.cast): Pre first, then the payment at Pre's cost; a cancelled Pre spends nothing
                CASTING_OFFHAND.set(Boolean.TRUE);
                try {
                    SpellCastEvent.Pre pre = SpellEngine.firePre(player, plan.focus(), plan.spell(), 1.0F, plan.summary().vis() * factor);
                    if (pre.isCanceled() || !payVis(player, bracelet, wand, plan, pre.visCost())) {
                        break;
                    }
                    SpellEngine.executeWand(player, InteractionHand.OFF_HAND, plan.focus(), plan.spell(), pre.power());
                } finally {
                    CASTING_OFFHAND.set(Boolean.FALSE);
                }
                done++;
            }
        } finally {
            if (volley) {
                BraceletCasting.closeVolley(token);
            }
        }
        if (done > 0) {
            player.swing(InteractionHand.OFF_HAND);
            int cooldown = plan.summary().cooldown();
            BraceletCasting.setCooldown(player, wand, volley ? cooldown * 3 : Math.max(1, cooldown / 2), true);
            BraceletCasting.fx(player, BraceletFxPayload.BURST, braceletFocus, false, true);
        }
        return true;
    }

    // ------------------------------------------------------------------ held casts (0.16.0 P2b, OH4 "All styles")

    /**
     * One held cast. {@code wand} and {@code bracelet} are the stacks the plan pays from ({@code bracelet} empty: the wand alone); {@code wandSpell} and
     * {@code braceletSpell} are what the hold was planned from (a change ends it); {@code stopped}: a pulse could not pay, so the channel is over
     * and only the key's release is waited for.
     */
    private static final class Hold {
        final ItemStack wand;
        final ItemStack bracelet;
        final Plan plan;
        final Spell wandSpell;
        @Nullable
        final Spell braceletSpell;
        final ItemStack fxFocus;
        final long start;
        boolean stopped;

        Hold(ItemStack wand, ItemStack bracelet, Plan plan, Spell wandSpell, @Nullable Spell braceletSpell, ItemStack fxFocus, long start) {
            this.wand = wand;
            this.bracelet = bracelet;
            this.plan = plan;
            this.wandSpell = wandSpell;
            this.braceletSpell = braceletSpell;
            this.fxFocus = fxFocus;
            this.start = start;
        }
    }

    private static final Map<UUID, Hold> HELD = new HashMap<>();

    /** The cast key is down on a channelled or charged off-hand wand cast (what Concilium's channel gate reads). */
    public static boolean holding(@Nullable net.minecraft.world.entity.LivingEntity entity) {
        return entity != null && !HELD.isEmpty() && HELD.containsKey(entity.getUUID());
    }

    /** A charge starts only when the host's minimum charge could be paid (as the dual graft's press asks). */
    private static boolean canStartCharge(ServerPlayer player, ItemStack bracelet, ItemStack wand, Plan plan) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        float vis = plan.summary().vis() * (CHARGE_VIS_BASE + CHARGE_VIS_BASE * MIN_CHARGE);
        var split = WandVisHelper.primalSplit(Math.round(vis * 100.0F), FocusItems.aspects(plan.summary(), player.level().registryAccess()));
        boolean ok = split.isEmpty() || payable(player, bracelet, wand, split);
        if (!ok) {
            say(player, SpellText.notEnoughVis());
        }
        return ok;
    }

    /** Whether the bracelet's share and the wand's rest together cover {@code split} (nothing spent). */
    private static boolean payable(ServerPlayer player, ItemStack bracelet, ItemStack wand, Map<ResourceKey<IAspect>, Integer> split) {
        Map<ResourceKey<IAspect>, Integer> rest = new LinkedHashMap<>();
        for (Map.Entry<ResourceKey<IAspect>, Integer> entry : split.entrySet()) {
            int take = bracelet.isEmpty() ? 0 : affordable(bracelet, player, entry.getKey(), entry.getValue());
            if (entry.getValue() - take > 0) {
                rest.put(entry.getKey(), entry.getValue() - take);
            }
        }
        return rest.isEmpty() || WandVisHelper.payCosts(wand, player, rest, false, false);
    }

    private static void start(ServerPlayer player, ItemStack wand, ItemStack bracelet, Plan plan, Spell wandSpell, @Nullable Spell braceletSpell,
                              ItemStack fxFocus) {
        HELD.put(player.getUUID(), new Hold(wand, bracelet, plan, wandSpell, braceletSpell, fxFocus, player.level().getGameTime()));
        BraceletCasting.fx(player, BraceletFxPayload.PREPARE, fxFocus, false, true);
        BraceletCasting.fx(player, BraceletFxPayload.HOLD, fxFocus, false, true);
    }

    /** Each tick of a hold: a channel pulses at the host's interval (as {@code SpellCasting.tick}); a charge only waits. Returns whether a hold ran. */
    static boolean tick(ServerPlayer player) {
        if (HELD.isEmpty()) {
            return false;
        }
        Hold hold = HELD.get(player.getUUID());
        if (hold == null) {
            return false;
        }
        if (!player.isAlive() || !unchanged(player, hold)) {
            cancel(player);
            return true;
        }
        if (hold.stopped || hold.plan.spell().style() != CastStyle.CHANNELED) {
            return true;
        }
        int used = (int) (player.level().getGameTime() - hold.start);
        int interval = Math.max(1, hold.plan.summary().pulseInterval());
        if (used > 0 && used % interval == 0) {
            float share = (float) interval / 20.0F;
            if (!pulse(player, hold, share * CHANNEL_POWER_BONUS, share)) {
                hold.stopped = true;
                BraceletCasting.fx(player, BraceletFxPayload.RELEASE, hold.fxFocus, false, true);
                BraceletCasting.stopBeams(player, InteractionHand.OFF_HAND);
            }
        }
        return true;
    }

    /** The off-hand wand (and the worn bracelet) are still what the hold was planned from. */
    private static boolean unchanged(ServerPlayer player, Hold hold) {
        ItemStack wand = wand(player);
        if (wand != hold.wand || !(wand.getItem() instanceof ItemWand item) || !hold.wandSpell.equals(Spells.spellOf(item.socketedFocus(wand)))) {
            return false;
        }
        if (hold.bracelet.isEmpty()) {
            return BraceletCasting.curio(player).isEmpty();
        }
        ItemStack worn = BraceletCasting.curio(player);
        return worn == hold.bracelet && worn.getItem() instanceof CastingBracelet cb && hold.braceletSpell != null
                && hold.braceletSpell.equals(Spells.spellOf(cb.socketedFocus(worn)));
    }

    /** One cast of the held plan: Pre, payment (the bracelet first), then the spell from the off hand. False: nothing was cast. */
    private static boolean pulse(ServerPlayer player, Hold hold, float power, float visShare) {
        CASTING_OFFHAND.set(Boolean.TRUE);
        try {
            SpellCastEvent.Pre pre = SpellEngine.firePre(player, hold.plan.focus(), hold.plan.spell(), power, hold.plan.summary().vis() * visShare);
            if (pre.isCanceled()) {
                return false;
            }
            if (!payVis(player, hold.bracelet, hold.wand, hold.plan, pre.visCost())) {
                return false;
            }
            SpellEngine.executeWand(player, InteractionHand.OFF_HAND, hold.plan.focus(), hold.plan.spell(), pre.power());
            return true;
        } finally {
            CASTING_OFFHAND.set(Boolean.FALSE);
        }
    }

    private static final ThreadLocal<Boolean> CASTING_OFFHAND = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** True on this thread while an off-hand wand cast's Pre and execution run. */
    public static boolean castingNow() {
        return CASTING_OFFHAND.get();
    }

    /** The spell the entity's off-hand hold is casting (graft with Amplify, or the wand's own), or null. */
    @Nullable
    static Spell heldSpell(@Nullable net.minecraft.world.entity.LivingEntity entity) {
        if (entity == null || HELD.isEmpty()) {
            return null;
        }
        Hold hold = HELD.get(entity.getUUID());
        return hold == null ? null : hold.plan.spell();
    }

    /** V let go: a channel ends, a charge fires once at the host's charge power (nothing below the host's minimum). Returns whether a hold ended. */
    static boolean release(ServerPlayer player) {
        if (HELD.isEmpty()) {
            return false;
        }
        Hold hold = HELD.remove(player.getUUID());
        if (hold == null) {
            return false;
        }
        int used = (int) (player.level().getGameTime() - hold.start);
        boolean valid = player.isAlive() && unchanged(player, hold);
        boolean charged = hold.plan.spell().style() == CastStyle.CHARGED;
        boolean graft = !hold.bracelet.isEmpty();
        int cooldown = 0;
        if (!hold.stopped) {
            BraceletCasting.fx(player, BraceletFxPayload.RELEASE, hold.fxFocus, false, true);
        }
        BraceletCasting.stopBeams(player, InteractionHand.OFF_HAND);
        if (charged) {
            float charge = SpellCasting.chargeOf(hold.plan.summary(), used);
            if (valid && !(charge < MIN_CHARGE) && pulse(player, hold, CHARGE_POWER_BASE + charge, CHARGE_VIS_BASE + CHARGE_VIS_BASE * charge)) {
                player.swing(InteractionHand.OFF_HAND);
                BraceletCasting.fx(player, BraceletFxPayload.BURST, hold.fxFocus, false, true);
                int host = hold.plan.summary().cooldown() / CHARGED_COOLDOWN_DIVISOR;   // the host halves a charged cast
                cooldown = graft ? Math.max(1, host / 2) : host;
            }
        }
        // a channel's release sets no cooldown: neither the host's (SpellCasting.release) nor the bracelet's own V channel does
        NeoForge.EVENT_BUS.post(new BraceletChannelEndedEvent(player, hold.plan.spell(), used));
        if (cooldown > 0) {
            BraceletCasting.setCooldown(player, hold.wand, cooldown, true);
        }
        return true;
    }

    /** The focus or hand changed, death, logout: the hold ends, the clients are told, nothing more is spent. */
    static void cancel(ServerPlayer player) {
        if (HELD.isEmpty()) {
            return;
        }
        Hold hold = HELD.remove(player.getUUID());
        if (hold == null) {
            return;
        }
        if (!hold.stopped) {
            BraceletCasting.fx(player, BraceletFxPayload.RELEASE, hold.fxFocus, false, true);
        }
        BraceletCasting.stopBeams(player, InteractionHand.OFF_HAND);
    }

    /** What to cast, or null (refused or deferred; a message was shown where there is one; nothing spent). */
    @Nullable
    private static Plan plan(ServerPlayer player, ItemStack wandFocus, ItemStack bracelet, ItemStack braceletFocus) {
        var registries = player.level().registryAccess();
        Spell wandSpell = Spells.spellOf(wandFocus);
        Spell braceletSpell = Spells.spellOf(braceletFocus);
        if (wandSpell == null || braceletSpell == null) {
            return null;
        }
        Component refusal = BraceletApi.graftRefusal(player, braceletFocus);
        if (refusal != null) {
            say(player, refusal);
            return null;
        }
        return planCore(registries, player, wandFocus, bracelet, braceletFocus, message -> say(player, message));
    }

    /**
     * The grafted off-hand plan, built from stacks only (the player's {@code plan} and the mob path share it): the wand's spell grafted
     * with the bracelet's tone (or the tone alone when there is no graft), amplified by the bracelet, analysed. {@code researcher} is the
     * player whose research the graft is checked against (null for a mob); {@code refuse} gets each refusal's message (null: none shown).
     * Null when either focus holds no spell or anything is refused.
     */
    @Nullable
    public static Plan planCore(net.minecraft.core.HolderLookup.Provider registries, @Nullable ServerPlayer researcher, ItemStack wandFocus,
                                ItemStack bracelet, ItemStack braceletFocus, @Nullable java.util.function.Consumer<Component> refuse) {
        Spell wandSpell = Spells.spellOf(wandFocus);
        Spell braceletSpell = Spells.spellOf(braceletFocus);
        if (wandSpell == null || braceletSpell == null) {
            return null;
        }
        Spell spell;
        ItemStack focus = braceletFocus.copy();
        Spell graft = BraceletGraft.build(wandSpell, braceletSpell, registries);
        int level = amplifyLevel(bracelet);
        if (graft != null) {
            SpellSummary summary = Spells.analyze(graft, null, registries, researcher);
            Component fatal = fatal(summary);
            if (fatal != null) {
                refused(refuse, fatal);
                return null;
            }
            int depth = Math.max(depthOf(wandFocus), depthOf(braceletFocus));
            if (summary.complexity() > complexityOf(wandFocus) + complexityOf(braceletFocus) || summary.depth() > depth) {
                refused(refuse, Component.translatable("message.thaumicbases.graft_too_complex"));
                return null;
            }
            spell = graft;
        } else {
            SpellSummary own = Spells.analyze(braceletSpell, Spells.tierOf(braceletFocus).orElse(null), registries, researcher);
            Component fatal = fatal(own);
            if (fatal != null || !own.valid()) {
                refused(refuse, fatal != null ? fatal : SpellText.notEnoughVis());
                return null;
            }
            spell = braceletSpell;
        }
        spell = amplify(spell, level);
        Spells.setSpell(focus, spell);
        // Analysed again so the vis includes Amplify's price; null tier: the limits were checked before the boost. Null player: the
        // player's research was checked before the boost, and the boost is the bracelet's (Amplify's own research is not asked for).
        SpellSummary summary = Spells.analyze(spell, null, registries, null);
        Component fatal = fatal(summary);
        if (fatal != null) {
            refused(refuse, fatal);
            return null;
        }
        return new Plan(spell, focus, summary);
    }

    private static void refused(@Nullable java.util.function.Consumer<Component> refuse, Component message) {
        if (refuse != null) {
            refuse.accept(message);
        }
    }

    /**
     * The mob path's plan (no gates, no messages): the wand's own spell alone when {@code bracelet} is empty (the player's {@code alone}
     * path), else {@link #planCore}. Null when nothing valid can be cast.
     */
    @Nullable
    public static Plan mobPlan(net.minecraft.core.HolderLookup.Provider registries, ItemStack wand, ItemStack bracelet) {
        ItemStack wandFocus = wandOf(wand).isEmpty() ? ItemStack.EMPTY : ((ItemWand) wand.getItem()).socketedFocus(wand);
        if (wandFocus.isEmpty()) {
            return null;
        }
        if (bracelet.isEmpty()) {
            Spell own = Spells.spellOf(wandFocus);
            if (own == null) {
                return null;
            }
            SpellSummary summary = Spells.analyze(own, Spells.tierOf(wandFocus).orElse(null), registries, null);
            return fatal(summary) != null || !summary.valid() ? null : new Plan(own, wandFocus, summary);
        }
        if (!(bracelet.getItem() instanceof CastingBracelet item)) {
            return null;
        }
        ItemStack braceletFocus = item.socketedFocus(bracelet);
        if (!FocusItems.isFocus(braceletFocus)) {
            return null;
        }
        return planCore(registries, null, wandFocus, bracelet, braceletFocus, null);
    }

    /**
     * Adds the host's Amplify modifier to the whole cast. A modifier node changes the state its subtree runs with
     * ({@code AbstractModifierBehavior.execute}: {@code ctx.proceed(targets, modify(state))}, host {@code StatModifier}: power x (1 + 0.25 x level)),
     * and the origin node has one child, so Amplify goes between the origin and that child. A spell that already has Amplify gets its level
     * raised (the host allows one per spell), to the host's maximum 3.
     */
    static Spell amplify(Spell spell, int add) {
        SpellNode existing = find(spell.root());
        if (existing != null) {
            int now = existing.settings().getOrDefault(AMPLIFY_LEVEL, 1);
            int next = Math.min(AMPLIFY_MAX, now + add);
            return spell.withRoot(replace(spell.root(), existing, existing.withSetting(AMPLIFY_LEVEL, next)));
        }
        SpellNode root = spell.root();
        if (root.children().size() > 1) {
            return spell;
        }
        SpellNode amp = SpellNode.of(TTSpellParts.AMPLIFY).withSetting(AMPLIFY_LEVEL, Math.min(AMPLIFY_MAX, add)).withChildren(root.children());
        return spell.withRoot(root.withChildren(List.of(amp)));
    }

    @Nullable
    private static SpellNode find(SpellNode node) {
        if (node.part().equals(TTSpellParts.AMPLIFY)) {
            return node;
        }
        for (SpellNode child : node.children()) {
            SpellNode found = find(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static SpellNode replace(SpellNode node, SpellNode target, SpellNode with) {
        if (node == target) {
            return with;
        }
        List<SpellNode> children = new ArrayList<>();
        for (SpellNode child : node.children()) {
            children.add(replace(child, target, with));
        }
        return node.withChildren(children);
    }

    /**
     * Pays {@code vis} (the cost the Pre event left), the worn bracelet first as far as it holds, the off-hand wand the rest, each aspect by its
     * own split. Both sides are checked before anything is spent; refused whole (false, nothing spent) when they cannot cover it. An empty
     * {@code bracelet} means the wand pays alone.
     */
    private static boolean payVis(ServerPlayer player, ItemStack bracelet, ItemStack wand, Plan plan, float vis) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        int centivis = Math.round(vis * 100.0F);
        if (centivis <= 0) {
            return true;
        }
        var registries = player.level().registryAccess();
        Map<ResourceKey<IAspect>, Integer> split = WandVisHelper.primalSplit(centivis, FocusItems.aspects(plan.summary(), registries));
        if (split.isEmpty()) {
            say(player, SpellText.notEnoughVis());
            return false;
        }
        Map<ResourceKey<IAspect>, Integer> fromBracelet = new LinkedHashMap<>();
        Map<ResourceKey<IAspect>, Integer> fromWand = new LinkedHashMap<>();
        for (Map.Entry<ResourceKey<IAspect>, Integer> entry : split.entrySet()) {
            int take = bracelet.isEmpty() ? 0 : affordable(bracelet, player, entry.getKey(), entry.getValue());
            if (take > 0) {
                fromBracelet.put(entry.getKey(), take);
            }
            if (entry.getValue() - take > 0) {
                fromWand.put(entry.getKey(), entry.getValue() - take);
            }
        }
        if (!fromWand.isEmpty() && !WandVisHelper.payCosts(wand, player, fromWand, false, false)) {
            say(player, SpellText.notEnoughVis());
            return false;
        }
        if (!fromBracelet.isEmpty()) {
            WandVisHelper.payCosts(bracelet, player, fromBracelet, true, false);
        }
        if (!fromWand.isEmpty()) {
            WandVisHelper.payCosts(wand, player, fromWand, true, false);
        }
        return true;
    }

    /** The most of {@code want} (base centivis) the stack can pay for this aspect, at its own consumption modifier. */
    private static int affordable(ItemStack stack, Player player, ResourceKey<IAspect> aspect, int want) {
        int lo = 0;
        int hi = want;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (WandVisHelper.payCosts(stack, player, Map.of(aspect, mid), false, false)) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    @Nullable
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

    private static void say(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
    }
}
