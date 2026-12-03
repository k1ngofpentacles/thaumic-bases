package dev.movingcastle.thaumicbases.bracelet;

import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.content.casters.CasterManager;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.content.spell.casting.SpellCasting;
import com.leclowndu93150.thaumaturge.content.spell.item.FocusItems;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.network.effect.ClientboundStreamEffectPayload;
import com.leclowndu93150.thaumaturge.registry.TTAttachments;
import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletEquipRefusedEvent;
import dev.movingcastle.thaumicbases.network.BraceletCooldownPayload;
import dev.movingcastle.thaumicbases.registry.TBAttachments;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletCastGate;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletChannelEndedEvent;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletStance;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletStanceCast;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import net.neoforged.neoforge.common.NeoForge;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.Supplier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import dev.movingcastle.thaumicbases.network.BraceletFxPayload;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/**
 * Casting from a worn bracelet. The client sends the cast key's press and release
 * ({@link dev.movingcastle.thaumicbases.network.BraceletCastPayload}); this runs Thaumaturge's own casting
 * ({@link SpellCasting}) with the bracelet as the caster, so spells, vis payment and refusals behave exactly as for a
 * wand. Instant spells cast on press; channelled spells pulse every tick while the key is held; charged spells fire on
 * release.
 * <p>
 * Bracelet rules, from the original: casts cost two thirds ({@link #DISCOUNT}) and cool down in half the time; the
 * terrasteel bracelet's volley casts ten times at once at triple cooldown, each cast at the original's 3.0 cost
 * modifier ({@link #VOLLEY_MODIFIER}) instead of its cap's.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class BraceletCasting {
    /** The original divided the cap's cost modifier by 1.5. */
    private static final float DISCOUNT = 2.0F / 3.0F;
    private static final int VOLLEY = 10;
    /** The original terrasteel bracelet's consumption modifier, replacing the cap's (Thaumaturge applies the cap's). */
    private static final float VOLLEY_MODIFIER = 3.0F;
    /** Players holding the cast key on a channelled or charged spell, with the game time they pressed it. */
    private static final Map<UUID, Long> HELD = new HashMap<>();
    /** The bracelet whose cast is running on this thread, read by {@link #discount}. */
    private static final ThreadLocal<ItemStack> CASTING = new ThreadLocal<>();
    /** One token per volley while its ten casts run, so a part can tell casts of one volley apart from separate casts (Riposte). */
    private static final ThreadLocal<Object> VOLLEY_TOKEN = new ThreadLocal<>();

    /** The running volley's token, or null outside a volley. */
    public static Object volleyToken() {
        return VOLLEY_TOKEN.get();
    }

    /** Opens a volley token for a volley cast made outside this class (the off-hand wand's graft); close it with {@link #closeVolley}. */
    static Object openVolley() {
        Object token = new Object();
        VOLLEY_TOKEN.set(token);
        return token;
    }

    static void closeVolley(Object token) {
        VOLLEY_TOKEN.remove();
    }

    private BraceletCasting() {
    }

    /**
     * The bracelet that casts: the first one in the entity's Curios slots, else one held in the off hand (the shield
     * slot), else empty. A bracelet in the main hand only shows on the wrist; it doesn't cast.
     */
    public static ItemStack worn(@Nullable LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        ItemStack curio = curio(entity);
        if (!curio.isEmpty()) {
            return curio;
        }
        ItemStack off = entity.getOffhandItem();
        return off.getItem() instanceof CastingBracelet ? off : ItemStack.EMPTY;
    }

    /**
     * A stance ({@link BraceletStance}, Concilium's drum): a bracelet in the main hand while a registered stance applies. The
     * main-hand bracelet then casts from the cast key, on plain main-hand terms (no bracelet discount, no volley),
     * whatever else is worn.
     */
    public static boolean mainHandStance(@Nullable LivingEntity entity) {
        return entity != null && entity.getMainHandItem().getItem() instanceof CastingBracelet
                && BraceletApi.stanceOf(entity) != null;
    }

    /** The bracelet the cast key uses: the main-hand one in the drum stance, else {@link #worn}. */
    public static ItemStack caster(@Nullable LivingEntity entity) {
        return mainHandStance(entity) ? entity.getMainHandItem() : worn(entity);
    }

    /**
     * Runs a cast at bracelet prices, or plainly (as a wand in the main hand) in the drum stance, where the cast is
     * wrapped by the stance ({@link BraceletStance#run}).
     */
    private static void runAs(ServerPlayer player, ItemStack bracelet, boolean plain, Runnable cast) {
        BraceletStance stance = plain ? BraceletApi.stanceOf(player) : null;
        if (stance != null) {
            stance.run(player, cast);
        } else {
            run(bracelet, cast);
        }
    }

    /** The first bracelet in the entity's Curios slots, or empty. */
    public static ItemStack curio(LivingEntity entity) {
        return curioEntry(entity).stack();
    }

    /** The first bracelet in the Curios slots with its slot's visibility; one walk per tick per entity on a client level. */
    public static WornMemo.Entry curioEntry(LivingEntity entity) {
        return WornMemo.CLIENT.get(entity, () -> CuriosApi.getCuriosInventory(entity) // slot-walk: memo
                .flatMap(inv -> inv.findFirstCurio(stack -> stack.getItem() instanceof CastingBracelet))
                .map(r -> new WornMemo.Entry(r.stack(), r.slotContext().visible())).orElse(WornMemo.Entry.NONE));
    }

    /** Raise the caster's arm on every client that can see them. */
    private static void fx(ServerPlayer player, byte mode, ItemStack focus) {
        fx(player, mode, focus, false);
    }

    private static void fx(ServerPlayer player, byte mode, ItemStack focus, boolean mainHand) {
        fx(player, mode, focus, mainHand, false);
    }

    /** {@code offhandWand}: the cast goes through the off-hand wand (0.16.0, OH2); public for the QA look trigger. */
    public static void fx(ServerPlayer player, byte mode, ItemStack focus, boolean mainHand, boolean offhandWand) {
        int color = FocusItems.isFocus(focus) ? FocusItems.color(focus, player.registryAccess()) : 0xFFFFFF;
        BraceletFxPayload payload = new BraceletFxPayload(player.getId(), mode, color, mainHand, offhandWand);
        java.util.function.Consumer<BraceletFxPayload> spy = fxSpy;
        if (spy != null) {
            spy.accept(payload);
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
    }

    /** Tests only: sees every fx payload before it is sent. Null in play. */
    public static volatile java.util.function.Consumer<BraceletFxPayload> fxSpy;

    /**
     * Server: the spell the cast key's held cast is casting right now, or null when nothing is held. An off-hand hold gives its planned spell
     * (the graft with Amplify, or the wand's own spell); a bracelet's own hold gives the spell of the socketed focus. What Concilium's
     * five-channel check reads.
     */
    @Nullable
    public static com.leclowndu93150.thaumaturge.api.spell.Spell vSpell(LivingEntity entity) {
        if (entity == null) {
            return null;
        }
        com.leclowndu93150.thaumaturge.api.spell.Spell off = OffhandWandCast.heldSpell(entity);
        if (off != null) {
            return off;
        }
        if (!HELD.containsKey(entity.getUUID())) {
            return null;
        }
        ItemStack bracelet = caster(entity);
        if (bracelet.getItem() instanceof CastingBracelet item) {
            ItemStack focus = item.socketedFocus(bracelet);
            return FocusItems.isFocus(focus) ? com.leclowndu93150.thaumaturge.api.spell.Spells.spellOf(focus) : null;
        }
        return null;
    }

    /**
     * Right-click with a bracelet in either hand: Thaumaturge's own wand use (casting, node tapping, blocks that react
     * to a wand), with the bracelet rules applied to any cast: two thirds of the vis, half the cooldown, and the
     * terrasteel volley for instant spells.
     */
    public static InteractionResultHolder<ItemStack> handUse(ServerPlayer player, InteractionHand hand, ItemStack bracelet,
                                                             Supplier<InteractionResultHolder<ItemStack>> wandUse) {
        CastingBracelet item = (CastingBracelet) bracelet.getItem();
        ItemStack focus = item.socketedFocus(bracelet);
        boolean main = hand == InteractionHand.MAIN_HAND;
        boolean instant = FocusItems.isFocus(focus) && !SpellCasting.channels(focus);
        if (instant && item.kind().volley() && !CasterManager.isOnCooldown(player)) {
            if (volley(player, bracelet, item, focus, hand, false)) {
                fx(player, BraceletFxPayload.BURST, focus, main);
            }
            return InteractionResultHolder.success(bracelet);
        }
        InteractionResultHolder<ItemStack>[] result = new InteractionResultHolder[1];
        int cooldown = hostCast(player, false, () -> run(bracelet, () -> result[0] = wandUse.get()));
        if (cooldown > 0) {
            setCooldown(player, bracelet, Math.max(1, cooldown / 2), false);
            fx(player, BraceletFxPayload.BURST, focus, main);
        } else if (player.isUsingItem() && FocusItems.isFocus(focus) && SpellCasting.channels(focus)) {
            fx(player, BraceletFxPayload.HOLD, focus, main);
        }
        return result[0];
    }

    /** A held bracelet's channelling pulse: the cast is priced as a bracelet's. */
    public static void handTick(ItemStack bracelet, Runnable wandTick) {
        run(bracelet, wandTick);
    }

    /** A held bracelet let go: a charged spell fires at bracelet prices and half cooldown; the arm comes down. */
    public static void handRelease(ServerPlayer player, ItemStack bracelet, boolean mainHand, Runnable wandRelease) {
        ItemStack focus = ((CastingBracelet) bracelet.getItem()).socketedFocus(bracelet);
        int cooldown = hostCast(player, false, () -> run(bracelet, wandRelease));
        if (cooldown > 0) {
            setCooldown(player, bracelet, Math.max(1, cooldown / 2), false);
        }
        if (FocusItems.isFocus(focus) && SpellCasting.channels(focus)) {
            fx(player, BraceletFxPayload.RELEASE, focus, mainHand);
        }
    }

    /**
     * Items in the off hand that let the cast key cast (OH1, user 2026-12-01; packs extend the tag): wands, staffs and sceptres, shields,
     * the drum and the ukulele, all through {@code thaumicbases:offhand_casting}. An empty hand, any casting bracelet (its own cast) and any
     * item that blocks like a shield (Concilium's guard stance reads the same ability) are allowed in code as well.
     */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> OFFHAND_CASTING = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, ThaumicBases.id("offhand_casting"));

    /** Whether the off-hand item lets the cast key cast (OH1). */
    public static boolean offhandAllows(LivingEntity entity) {
        ItemStack off = entity.getOffhandItem();
        return off.isEmpty() || off.getItem() instanceof CastingBracelet || off.is(OFFHAND_CASTING)
                || off.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHIELD_BLOCK);
    }

    public static void press(ServerPlayer player) {
        boolean plain = mainHandStance(player);
        // 0.16.0 P2a: an off-hand wand with a focus takes the press (OH2, OH5, OH6, OH10).
        if (!plain && OffhandWandCast.press(player)) {
            return;
        }
        ItemStack bracelet = caster(player);
        if (!(bracelet.getItem() instanceof CastingBracelet item)) {
            return;
        }
        ItemStack focus = item.socketedFocus(bracelet);
        if (!FocusItems.isFocus(focus)) {
            player.displayClientMessage(Component.translatable("message.thaumicbases.bracelet_no_focus")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
            return;
        }
        // OH1 (user): only some off-hand items let the cast key cast; anything else refuses, nothing spent.
        if (!offhandAllows(player)) {
            player.displayClientMessage(Component.translatable("message.thaumicbases.offhand_busy")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
            return;
        }
        // The stance may refuse the cast (Concilium's drum: only spells that need no aim); nothing is spent.
        BraceletStance stance = plain ? BraceletApi.stanceOf(player) : null;
        if (stance != null && !stance.allow(player, focus)) {
            return;
        }
        // Cast gates (Concilium's guard stance behind a shield) refuse with their own message.
        for (BraceletCastGate gate : BraceletApi.gates()) {
            if (!gate.allow(player, bracelet, focus, plain)) {
                return;
            }
        }
        if (onCooldown(player)) {
            return;
        }
        // Dual casting (U-3 B2): V while the main-hand caster channels or charges lends this bracelet's effects to that spell.
        if (!plain && DualGraftCast.press(player, bracelet, focus)) {
            return;
        }
        // A stance's own cast (the ukulele's graft) replaces the branches below.
        BraceletStanceCast over = stance != null ? stance.override(player, bracelet) : null;
        if (over != null && over.press(player, bracelet, focus)) {
            if (over.holding(player)) {
                HELD.put(player.getUUID(), player.level().getGameTime());
            }
            return;
        }
        if (SpellCasting.channels(focus)) {
            HELD.put(player.getUUID(), player.level().getGameTime());
            fx(player, BraceletFxPayload.HOLD, focus, plain);
            return;
        }
        if (plain) {
            int cooldown = hostCast(player, true, () -> runAs(player, bracelet, true,
                    () -> SpellCasting.use(player.level(), player, InteractionHand.MAIN_HAND, bracelet, focus)));
            if (cooldown > 0) {
                setCooldown(player, bracelet, cooldown, true);   // a stance cast is not halved
                fx(player, BraceletFxPayload.BURST, focus, true);
            }
        } else if (item.kind().volley()) {
            fx(player, BraceletFxPayload.PREPARE, focus);   // ahead of the host's spell packets (no visual)
            if (volley(player, bracelet, item, focus, InteractionHand.OFF_HAND, true)) {
                fx(player, BraceletFxPayload.BURST, focus);
            }
        } else {
            fx(player, BraceletFxPayload.PREPARE, focus);   // ahead of the host's spell packets (no visual)
            int cooldown = castInstant(player, bracelet, item, focus, InteractionHand.OFF_HAND, true);
            if (cooldown > 0) {
                setCooldown(player, bracelet, Math.max(1, cooldown / 2), true);
                fx(player, BraceletFxPayload.BURST, focus);
            }
        }
    }

    public static void release(ServerPlayer player) {
        if (OffhandWandCast.release(player)) {
            return;   // 0.16.0 P2b: the off-hand wand's held cast ended; the bracelet's own HELD path never ran
        }
        DualGraftCast.release(player);
        Long start = HELD.remove(player.getUUID());
        boolean plain = mainHandStance(player);
        ItemStack bracelet = caster(player);
        if (start == null || !(bracelet.getItem() instanceof CastingBracelet item)) {
            if (start != null) {
                fx(player, BraceletFxPayload.RELEASE, ItemStack.EMPTY);
                stopBeams(player);
            }
            return;
        }
        ItemStack focus = item.socketedFocus(bracelet);
        int used = (int) (player.level().getGameTime() - start);
        BraceletStance stance = plain ? BraceletApi.stanceOf(player) : null;
        BraceletStanceCast over = stance != null ? stance.override(player, bracelet) : null;
        if (over != null && over.release(player, bracelet, focus, used)) {
            return;
        }
        fx(player, BraceletFxPayload.RELEASE, focus, plain);
        stopBeams(player);
        int cooldown = hostCast(player, true, () -> runAs(player, bracelet, plain,
                () -> SpellCasting.release(player.serverLevel(), player, bracelet, focus, used)));
        Spell spell = Spells.spellOf(focus);
        if (spell != null) {
            NeoForge.EVENT_BUS.post(new BraceletChannelEndedEvent(player, spell, used));   // Concilium: Warp Extraction's throw, Spotlight's overheat...
        }
        if (cooldown > 0) {
            setCooldown(player, bracelet, plain ? cooldown : Math.max(1, cooldown / 2), true);
        }
    }

    /** Stops any held cast, as when the focus changes. */
    public static void cancel(ServerPlayer player) {
        OffhandWandCast.cancel(player);
        DualGraftCast.cancel(player);
        boolean held = HELD.remove(player.getUUID()) != null;
        // The ukulele's own channel (a graft or the strumming spell) shows no wrist fx: end it, send nothing else.
        boolean stance = dev.movingcastle.thaumicbases.ukulele.UkuleleGraftCast.active(player);
        if (stance) {
            dev.movingcastle.thaumicbases.ukulele.UkuleleGraftCast.stop(player);
        }
        if (held && !stance) {
            fx(player, BraceletFxPayload.RELEASE, ItemStack.EMPTY);
            stopBeams(player);
        }
    }

    /**
     * Tells nearby clients the keyed channel is over, as Thaumaturge's wand does when let go ({@code ItemWand.releaseUsing},
     * 1.1.1): otherwise its channel beams stay until they time out. The hand is the one the host tags the pulses with.
     */
    private static void stopBeams(ServerPlayer player) {
        stopBeams(player, player.getUsedItemHand());
    }

    /** As above for a given hand: the off-hand wand's pulses are tagged with the off hand. */
    static void stopBeams(ServerPlayer player, InteractionHand hand) {
        PacketDistributor.sendToPlayersNear(player.serverLevel(), null, player.getX(), player.getY(), player.getZ(), 64.0,
                ClientboundStreamEffectPayload.beamStop(player.getId(), hand));
    }

    /** One cast; returns the cooldown it started (raw), or 0 if nothing was cast. {@code v}: a cast-key cast, which leaves the host's cooldown alone. */
    private static int castInstant(ServerPlayer player, ItemStack bracelet, CastingBracelet item, ItemStack focus, InteractionHand hand,
                                   boolean v) {
        return hostCast(player, v, () -> run(bracelet, () -> SpellCasting.use(player.level(), player, hand, bracelet, focus)));
    }

    /** Returns whether anything was cast. {@code v}: the cooldown goes to V's, not the host's. */
    private static boolean volley(ServerPlayer player, ItemStack bracelet, CastingBracelet item, ItemStack focus, InteractionHand hand,
                                  boolean v) {
        int first = 0;
        VOLLEY_TOKEN.set(new Object());
        try {
            for (int i = 0; i < VOLLEY; i++) {
                if (!v) {
                    CasterManager.setCooldown(player, 0);
                }
                int cooldown = castInstant(player, bracelet, item, focus, hand, v);
                if (cooldown <= 0) {
                    break;
                }
                if (first == 0) {
                    first = cooldown;
                }
            }
        } finally {
            VOLLEY_TOKEN.remove();
        }
        setCooldown(player, bracelet, first * 3, v);
        return first > 0;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (OffhandWandCast.tick(player)) {
            return;   // 0.16.0 P2b: an off-hand wand hold (empty-checked first, so idle costs one map test)
        }
        Long start = HELD.get(player.getUUID());
        if (start == null) {
            return;
        }
        boolean plain = mainHandStance(player);
        ItemStack bracelet = caster(player);
        if (!player.isAlive() || !(bracelet.getItem() instanceof CastingBracelet item)) {
            cancel(player);
            return;
        }
        ItemStack focus = item.socketedFocus(bracelet);
        ServerLevel level = player.serverLevel();
        int used = (int) (level.getGameTime() - start);
        BraceletStance stance = plain ? BraceletApi.stanceOf(player) : null;
        BraceletStanceCast over = stance != null ? stance.override(player, bracelet) : null;
        if (over != null) {
            if (!over.tick(player, bracelet, focus, used)) {
                HELD.remove(player.getUUID());
            }
            return;
        }
        if (!SpellCasting.channels(focus)) {
            cancel(player);
            return;
        }
        int cooldown = hostCast(player, true, () -> runAs(player, bracelet, plain, () -> SpellCasting.tick(level, player, bracelet, focus, used)));
        if (cooldown > 0) {
            setCooldown(player, bracelet, cooldown, true);   // the host sets none on a channel pulse; kept for a part that does
        }
    }

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        HELD.remove(event.getEntity().getUUID());
        if (event.getEntity() instanceof ServerPlayer player) {
            OffhandWandCast.cancel(player);
        }
    }

    /** Bracelet casts cost two thirds; the volley's casts are re-priced from the cap's modifier to 3.0. */
    @SubscribeEvent
    public static void discount(SpellCastEvent.Pre event) {
        ItemStack bracelet = CASTING.get();
        if (bracelet == null || !(bracelet.getItem() instanceof CastingBracelet item)) {
            return;
        }
        event.setVisCost(event.visCost() * priceFactor(bracelet));
    }

    /** The factor a bracelet's cast takes off (or, for the volley kinds, puts on) the vis: 1 for anything that is not a bracelet. */
    public static float priceFactor(ItemStack stack) {
        if (!(stack.getItem() instanceof CastingBracelet item)) {
            return 1.0F;
        }
        if (item.kind().volley()) {
            float cap = Math.max(0.1F, WandVisHelper.getParts(stack).cap().baseCostModifier());
            return VOLLEY_MODIFIER / cap;
        }
        return DISCOUNT;
    }

    /** The bracelet whose cast is running on this thread, or empty. */
    public static ItemStack casting() {
        ItemStack stack = CASTING.get();
        return stack == null ? ItemStack.EMPTY : stack;
    }

    private static void run(ItemStack bracelet, Runnable cast) {
        CASTING.set(bracelet);
        try {
            cast.run();
        } finally {
            CASTING.remove();
        }
    }

    private static long cooldownEnd(Player player) {
        return player.getData(TTAttachments.CASTER_COOLDOWN);
    }

    /** Ticks of cooldown started since {@code before}, or 0 if the cast set none. */
    private static int remaining(Player player, long before) {
        long after = cooldownEnd(player);
        return after == before ? 0 : (int) Math.max(0L, after - player.level().getGameTime());
    }

    /**
     * Runs a host cast and returns the cooldown it started (0 if none). With {@code v} (a cast-key cast) the host's own cooldown is
     * cleared for the cast, so V does not depend on the right-click's, and put back afterwards: the host's value is never changed by V.
     */
    static int hostCast(Player player, boolean v, Runnable cast) {
        if (!v) {
            long before = cooldownEnd(player);
            cast.run();
            return remaining(player, before);
        }
        long saved = cooldownEnd(player);
        player.setData(TTAttachments.CASTER_COOLDOWN, 0L);
        try {
            cast.run();
            long after = cooldownEnd(player);
            return after == 0L ? 0 : (int) Math.max(0L, after - player.level().getGameTime());
        } finally {
            player.setData(TTAttachments.CASTER_COOLDOWN, saved);
        }
    }

    // ------------------------------------------------------------------ V's own cooldown (U-3)

    public static boolean onCooldown(LivingEntity entity) {
        return entity.getData(TBAttachments.BRACELET_COOLDOWN) > entity.level().getGameTime();
    }

    /** Ticks of V's cooldown left, 0 if ready. */
    public static int cooldown(LivingEntity entity) {
        return (int) Math.max(0L, entity.getData(TBAttachments.BRACELET_COOLDOWN) - entity.level().getGameTime());
    }

    /** Sets V's cooldown (0 clears) and tells the owner's client. */
    public static void setCooldown(LivingEntity entity, int ticks) {
        long end = ticks <= 0 ? 0L : entity.level().getGameTime() + ticks;
        entity.setData(TBAttachments.BRACELET_COOLDOWN, end);
        if (entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new BraceletCooldownPayload(end));
        }
    }

    /** V's channel is held on the server (the cast key is down on a channelled or charged spell). */
    public static boolean vChannelling(LivingEntity entity) {
        return entity != null && (HELD.containsKey(entity.getUUID()) || OffhandWandCast.holding(entity));
    }

    /** The main-hand caster stack while the entity is using it, else empty. */
    public static ItemStack mainCaster(LivingEntity entity) {
        if (entity != null && entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.MAIN_HAND
                && entity.getUseItem().getItem() instanceof FocusCaster) {
            return entity.getUseItem();
        }
        return ItemStack.EMPTY;
    }

    /** At most one off-hand bracelet (Q3b): a bracelet moved into the off hand while one is worn goes back to the inventory. */
    @SubscribeEvent
    public static void equipped(LivingEquipmentChangeEvent event) {
        if (event.getSlot() != EquipmentSlot.OFFHAND || !(event.getEntity() instanceof ServerPlayer player)
                || !(event.getTo().getItem() instanceof CastingBracelet)) {
            return;
        }
        ItemStack off = player.getOffhandItem();
        if (!(off.getItem() instanceof CastingBracelet) || curio(player).isEmpty()) {
            return;
        }
        ItemStack refused = off.copy();   // Inventory.add empties the stack it takes
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        if (!player.getInventory().add(off)) {
            player.drop(off, false);
        }
        NeoForge.EVENT_BUS.post(new BraceletEquipRefusedEvent(player, refused));
        PacketDistributor.sendToPlayer(player, new dev.movingcastle.thaumicbases.network.BraceletEquipRefusedPayload());
    }

    static void setCooldown(Player player, ItemStack bracelet, int ticks, boolean v) {
        if (v) {
            // V's cooldown only: no vanilla item cooldown, which would also block right-click on a held bracelet of the same
            // kind (each hand its own cooldown, R3-1). The HUD shows V's cooldown (BraceletCooldownPayload).
            setCooldown(player, ticks);
            // The host's SpellCasting (:149) adds an item cooldown on the caster during the cast: take it off again, unless the
            // host's own (right-click) cooldown is running, which that item cooldown then belongs to.
            if (!CasterManager.isOnCooldown(player)) {
                player.getCooldowns().removeCooldown(bracelet.getItem());
            }
            return;
        }
        CasterManager.setCooldown(player, ticks);
        if (ticks > 0) {
            player.getCooldowns().addCooldown(bracelet.getItem(), ticks);
        } else {
            player.getCooldowns().removeCooldown(bracelet.getItem());
        }
    }
}
