package dev.movingcastle.thaumicbases.ukulele;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.items.RechargeAccess;
import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.FocusTier;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellProblem;
import com.leclowndu93150.thaumaturge.api.spell.SpellSummary;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import com.leclowndu93150.thaumaturge.content.spell.SpellText;
import com.leclowndu93150.thaumaturge.content.spell.item.FocusItems;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletChannelEndedEvent;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletStanceCast;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.network.UkuleleGraftPayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The ukulele stance's cast while playing (U-2 part 2): the cast key casts the graft of the headstock bracelet's spell and the strumming
 * focus's effects, or the strumming focus's own spell when there is no usable headstock spell. Plugged into the stance through
 * {@code BraceletStance.override}. The host refuses a wand or bracelet cast its own store cannot afford before {@code SpellCastEvent.Pre},
 * so this path pays itself (the song discount and the ukulele first, the rest from the strumming bracelet through
 * {@code WandVisHelper.payCosts}), then calls {@code Spells.cast}, which fires {@code Pre} with vis 0 so {@code UkuleleCasting.battery}
 * pays nothing a second time. Server only.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class UkuleleGraftCast implements BraceletStanceCast {
    public static final UkuleleGraftCast INSTANCE = new UkuleleGraftCast();

    public record Plan(Spell spell, ItemStack focus, SpellSummary summary, boolean graft) {
    }

    private record Channel(Plan plan) {
    }

    private static final Map<UUID, Channel> ACTIVE = new HashMap<>();
    /** How far the eye ray looks for what a graft hits. */
    private static final double AIM_RANGE = 64.0D;
    /** Closer than this to the eye, the graft keeps the eye's origin and look. */
    private static final double TOUCH_RANGE = 1.5D;

    private UkuleleGraftCast() {
    }

    /** Whether a graft or ukulele channel is running for this player. */
    public static boolean active(@Nullable Player player) {
        return player != null && !ACTIVE.isEmpty() && ACTIVE.containsKey(player.getUUID());
    }

    @Override
    public boolean press(ServerPlayer player, ItemStack bracelet, ItemStack focus) {
        if (!UkuleleStance.isPlaying(player) || ACTIVE.containsKey(player.getUUID())) {
            return true;
        }
        Plan plan = plan(player, focus, null);
        if (plan == null) {
            return true;
        }
        if (plan.spell().style() != CastStyle.INSTANT) {
            ACTIVE.put(player.getUUID(), new Channel(plan));
            if (plan.graft()) {
                send(player, UkuleleGraftPayload.CHANNEL_START, target(player, plan));
            }
            return true;
        }
        if (!pay(player, bracelet, plan, 1.0F)) {
            return true;
        }
        SpellTarget target = target(player, plan);
        Spells.cast(player, plan.focus(), plan.spell(), List.of(target), 1.0F);
        int cooldown = plan.summary().cooldown();
        BraceletApi.setCooldown(player, cooldown);   // a stance V cast is a V cast: V's own cooldown
        if (plan.graft()) {
            send(player, UkuleleGraftPayload.INSTANT, target);
        }
        return true;
    }

    @Override
    public boolean tick(ServerPlayer player, ItemStack bracelet, ItemStack focus, int usedTicks) {
        Channel channel = ACTIVE.get(player.getUUID());
        if (channel == null) {
            return false;
        }
        if (!player.isAlive() || !UkuleleStance.isPlaying(player)) {
            end(player, usedTicks);
            return false;
        }
        Plan plan = channel.plan();
        int pulse = Math.max(1, plan.summary().pulseInterval());
        if (usedTicks > 0 && usedTicks % pulse == 0) {
            float share = (float) pulse / 20.0F;
            if (!pay(player, bracelet, plan, share)) {
                end(player, usedTicks);
                return false;
            }
            Spells.cast(player, plan.focus(), plan.spell(), List.of(target(player, plan)), share * 1.2F);
        }
        return true;
    }

    @Override
    public boolean release(ServerPlayer player, ItemStack bracelet, ItemStack focus, int usedTicks) {
        end(player, usedTicks);
        return true;
    }

    @Override
    public boolean holding(ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    private static void end(ServerPlayer player, int usedTicks) {
        Channel channel = ACTIVE.remove(player.getUUID());
        if (channel == null) {
            return;
        }
        NeoForge.EVENT_BUS.post(new BraceletChannelEndedEvent(player, channel.plan().spell(), usedTicks));
        if (channel.plan().graft()) {
            send(player, UkuleleGraftPayload.CHANNEL_END, target(player, channel.plan()));
        }
    }

    /** Ends a running channel (the cast key's focus changed, say), telling the clients; nothing if none runs. */
    public static void stop(ServerPlayer player) {
        end(player, 0);
    }

    /**
     * The cast's origin target. A graft is cast from the eye and shown from the tip: what it hits is what the eye ray hits (blocks and
     * entities, {@link #AIM_RANGE}), the target starts at the headstock tip and heads for that point. A point closer than
     * {@link #TOUCH_RANGE} to the eye keeps the eye's origin and look (touch range stays the eye's). Not a graft: the player as a normal cast.
     * The host's ray ({@code RayDelivery.execute}) and projectile ({@code SpellProjectile}, start = position + 0.6 x direction) both start
     * from the target's position and direction.
     */
    private static SpellTarget target(ServerPlayer player, Plan plan) {
        if (!plan.graft()) {
            return SpellTarget.wandOrigin(player, InteractionHand.MAIN_HAND);
        }
        Vec3 eye = UkuleleHeadstock.origin(player, 1.0F);
        Vec3 look = UkuleleHeadstock.direction(player, 1.0F).normalize();
        Vec3 aim = aimPoint(player, eye, look);
        if (aim.distanceToSqr(eye) < TOUCH_RANGE * TOUCH_RANGE) {
            return new SpellTarget(new EntityHitResult(player, eye), eye, look);
        }
        Vec3 tip = UkuleleFrame.tip(player, 1.0F);
        Vec3 way = aim.subtract(tip);
        Vec3 direction = way.lengthSqr() < 1.0E-6 ? look : way.normalize();
        return new SpellTarget(new EntityHitResult(player, tip), tip, direction);
    }

    /** The target a graft cast from this player's pose would use (tests, QA). */
    public static SpellTarget graftTarget(ServerPlayer player) {
        return target(player, new Plan(null, ItemStack.EMPTY, null, true));
    }

    /** The first thing the eye ray meets (blocks as colliders, entities but the player), or its end at {@link #AIM_RANGE}. */
    public static Vec3 aimPoint(ServerPlayer player, Vec3 eye, Vec3 look) {
        Vec3 end = eye.add(look.scale(AIM_RANGE));
        var level = player.level();
        HitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 blockEnd = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        AABB box = player.getBoundingBox().expandTowards(blockEnd.subtract(eye)).inflate(1.0D);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level, player, eye, blockEnd, box,
                e -> !e.isSpectator() && e.isPickable() && e != player);
        if (entity == null) {
            return blockEnd;
        }
        // the host's entity hit carries the entity's feet, not the point the ray met
        return entity.getEntity().getBoundingBox().inflate(entity.getEntity().getPickRadius() + 0.3D).clip(eye, blockEnd).orElse(entity.getLocation());
    }

    /** QA: set by the QA command; the next payload sent logs at INFO. */
    public static boolean logNextSend;

    /** Why a press with this focus would be refused by the plan, or null when it plans. Nothing is shown to the player or spent. */
    @Nullable
    public static Component explain(ServerPlayer player, ItemStack focus) {
        Component[] why = new Component[1];
        return plan(player, focus, why) != null ? null : (why[0] != null ? why[0] : Component.literal("no plan (no refusal message)"));
    }

    private static void refuse(ServerPlayer player, @Nullable Component[] why, Component message) {
        if (why != null) {
            why[0] = message;
        } else {
            say(player, message);
        }
    }

    private static void send(ServerPlayer player, byte phase, SpellTarget target) {
        if (logNextSend) {
            logNextSend = false;
            ThaumicBases.LOG.info("[tb qa ukulele] payload phase {} sent", phase);
        } else {
            ThaumicBases.LOG.debug("ukulele graft payload phase {} sent", phase);
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new UkuleleGraftPayload(player.getId(), phase, target.position(), target.direction()));
    }

    private static void say(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
    }

    private static int complexityOf(ItemStack focus) {
        return Spells.tierOf(focus).map(FocusTier::complexity).orElse(0);
    }

    private static int depthOf(ItemStack focus) {
        return Spells.tierOf(focus).map(FocusTier::depth).orElse(0);
    }

    /**
     * What to cast, or null (refused, with a message, nothing spent). The graft when the headstock bracelet holds a focus spell and the
     * strumming focus has an effect; else the strumming focus's own spell, analysed against its own tier.
     */
    @Nullable
    private static Plan plan(ServerPlayer player, ItemStack strumFocus, @Nullable Component[] why) {
        return planCore(player.level().registryAccess(), strumFocus, UkuleleStance.headstockBracelet(player), player,
                message -> refuse(player, why, message));
    }

    /**
     * The plan itself, for the player (researcher and refusal messages given) and the mob ({@code researcher} null, {@code refuse} a no-op).
     * {@code head} is the headstock bracelet.
     */
    @Nullable
    public static Plan planCore(net.minecraft.core.HolderLookup.Provider registries, ItemStack strumFocus, ItemStack head,
            @Nullable Player researcher, java.util.function.Consumer<Component> refuse) {
        Spell own = Spells.spellOf(strumFocus);
        ItemStack headFocus = head.getItem() instanceof CastingBracelet hb ? hb.socketedFocus(head) : ItemStack.EMPTY;
        Spell headSpell = FocusItems.isFocus(headFocus) ? Spells.spellOf(headFocus) : null;
        if (headSpell != null) {
            if (headSpell.style() == CastStyle.CHARGED) {
                refuse.accept(Component.translatable("message.thaumicbases.no_charge_while_playing"));
                return null;
            }
            Spell graft = own == null ? null : UkuleleGraft.build(headSpell, own, registries);
            if (graft != null) {
                // Null tier: the host skips every tier limit; research of every part (the player) and the part rules still apply.
                SpellSummary summary = Spells.analyze(graft, null, registries, researcher);
                Component fatal = fatal(summary);
                if (fatal != null) {
                    refuse.accept(fatal);
                    return null;
                }
                int depth = Math.max(depthOf(headFocus), depthOf(strumFocus));
                if (summary.complexity() > complexityOf(headFocus) + complexityOf(strumFocus) || summary.depth() > depth) {
                    refuse.accept(Component.translatable("message.thaumicbases.graft_too_complex"));
                    return null;
                }
                ItemStack copy = headFocus.copy();
                Spells.setSpell(copy, graft);
                return new Plan(graft, copy, summary, true);
            }
        }
        if (own == null) {
            refuse.accept(Component.literal("the strumming focus has no spell"));
            return null;
        }
        SpellSummary summary = Spells.analyze(own, Spells.tierOf(strumFocus).orElse(null), registries, researcher);
        Component fatal = fatal(summary);
        if (fatal != null || !summary.valid()) {
            refuse.accept(fatal != null ? fatal : SpellText.notEnoughVis());
            return null;
        }
        return new Plan(own, strumFocus.copy(), summary, false);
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

    /**
     * Pays {@code share} of the summary's vis: the song discount and the ukulele first, the rest from the strumming bracelet. Refused (false,
     * nothing spent) when the bracelet cannot pay its part.
     */
    private static boolean pay(ServerPlayer player, ItemStack bracelet, Plan plan, float share) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        float vis = plan.summary().vis() * share;
        if (vis <= 0.0F) {
            return true;
        }
        var registries = player.level().registryAccess();
        ItemStack ukulele = player.getUseItem();
        int stored = RechargeAccess.storedVis(ukulele);
        float cost = vis;
        int fromUkulele = 0;
        if (stored > 0) {
            cost = UkuleleCasting.discounted(vis, plan.spell(), registries);
            fromUkulele = Math.min(stored, (int) Math.ceil(cost));
        }
        int centivis = Math.round(Math.max(0.0F, cost - fromUkulele) * 100.0F);
        Map<ResourceKey<IAspect>, Integer> split = null;
        if (centivis > 0) {
            split = WandVisHelper.primalSplit(centivis, FocusItems.aspects(plan.summary(), registries));
            if (split.isEmpty() || !WandVisHelper.payCosts(bracelet, player, split, false, false)) {
                say(player, SpellText.notEnoughVis());
                return false;
            }
        }
        if (fromUkulele > 0) {
            RechargeAccess.spendVis(ukulele, fromUkulele);
        }
        if (split != null) {
            WandVisHelper.payCosts(bracelet, player, split, true, false);
        }
        return true;
    }

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        if (ACTIVE.isEmpty() || !(event.getEntity() instanceof ServerPlayer player) || !ACTIVE.containsKey(player.getUUID())) {
            return;
        }
        if (!player.isAlive() || !UkuleleStance.inStance(player) || !UkuleleStance.isPlaying(player)) {
            end(player, 0);
        }
    }

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!ACTIVE.isEmpty() && event.getEntity() instanceof ServerPlayer player) {
            end(player, 0);
        }
    }

    @SubscribeEvent
    public static void respawned(PlayerEvent.PlayerRespawnEvent event) {
        if (!ACTIVE.isEmpty() && event.getEntity() instanceof ServerPlayer player) {
            end(player, 0);
        }
    }
}
