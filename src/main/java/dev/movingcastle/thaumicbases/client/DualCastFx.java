package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.client.casters.WandTipTracker;
import com.leclowndu93150.thaumaturge.client.effect.ClientEffects;
import dev.movingcastle.thaumicbases.ThaumicBases;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Dual casting (U-3): the light and sound of the bracelet joining the caster. All of it is the host's own, by reference: its vis
 * sparkle (the mote that flies into a wand when it draws vis) runs from the bracelet's gem into the caster's tip in the bracelet's
 * colour while the two are joined; its plain sparkle makes the small bursts at the joining and at a marked charge's release; its
 * sounds mark the joining and a refusal. Nothing is drawn on the hands themselves.
 * <p>
 * Ticks only while {@link DualCast#STATES} holds a player; spawns only while that player's hands are together.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class DualCastFx {
    /** The host's sounds used, by id (nothing is shipped): the joining, a refusal, a bracelet that would not go on. */
    private static final SoundEvent JOIN = host("hhon"), REFUSE = host("wandfail"), BOUNCE = host("hhoff");
    /** A mote leaves the gem every this many ticks while joined; a marked charge gathers them faster. */
    static final int FEED_EVERY = 1, MARK_EVERY = 1;
    /** A mote's size (the host's sparkle scale: tenths of a block) and its base age (it lives four times that, in ticks). */
    static final float FEED_SIZE = 0.32F, MARK_SIZE = 0.42F;
    static final int FEED_AGE = 2;
    /** The motes run on this far past the tip (blocks). */
    static final double PAST = 0.45;

    /** Development: "off" hides the motes and bursts, "nosound" keeps them and drops the sounds. */
    public static final String FX_PROPERTY = "thaumicbases.dual.fx";
    /** Development: "bar" (action-bar line and sound), "sound", or "none" for a refused equip. */
    public static final String BOUNCE_PROPERTY = "thaumicbases.dual.bounce";

    private DualCastFx() {
    }

    private static SoundEvent host(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thaumaturge", name));
    }

    private static boolean sparks() {
        return !"off".equals(System.getProperty(FX_PROPERTY));
    }

    private static boolean sounds() {
        return !"nosound".equals(System.getProperty(FX_PROPERTY));
    }

    /** Called by {@link DualCast#graft} for every phase. */
    static void phase(LivingEntity entity, int phase, int color) {
        if (!(entity.level() instanceof ClientLevel level)) {
            return;
        }
        Vec3 at = entity.getEyePosition();
        switch (phase) {
            case DualCast.CHANNEL_START, DualCast.CHARGE_MARK -> {
                if (sounds()) {
                    level.playLocalSound(at.x, at.y, at.z, JOIN, SoundSource.PLAYERS, 0.6F, phase == DualCast.CHARGE_MARK ? 1.35F : 1.15F, false);
                }
                if (sparks() && !ownView(entity)) {
                    burst(level, wrist(entity), entity.getViewVector(1.0F), color, 4, 0.03);
                }
            }
            case DualCast.CHARGE_RELEASE -> {
                if (sparks()) {
                    burst(level, tip(entity), entity.getViewVector(1.0F), color, 8, 0.14);
                }
            }
            case DualCast.REFUSED -> {
                if (sounds()) {
                    level.playLocalSound(at.x, at.y, at.z, REFUSE, SoundSource.PLAYERS, 0.45F, 1.25F, false);
                }
            }
            default -> {
            }
        }
    }

    /**
     * A bracelet that was not allowed on (a second off-hand bracelet, decision Q3b): the cue for the own player. The lane calls
     * it on the client where the equip is refused, with its own line (the wording is the lane's).
     */
    public static void equipRefused(LocalPlayer player, Component line) {
        String mode = System.getProperty(BOUNCE_PROPERTY, "");
        mode = mode.isEmpty() ? "bar" : mode;
        if ("none".equals(mode)) {
            return;
        }
        player.level().playLocalSound(player.getX(), player.getEyeY(), player.getZ(), BOUNCE, SoundSource.PLAYERS, 0.5F, 0.9F, false);
        if ("bar".equals(mode)) {
            player.displayClientMessage(line, true);
        }
    }

    private static void burst(ClientLevel level, Vec3 at, Vec3 look, int color, int count, double speed) {
        RandomSource random = level.getRandom();
        float r = (color >> 16 & 0xFF) / 255.0F, g = (color >> 8 & 0xFF) / 255.0F, b = (color & 0xFF) / 255.0F;
        for (int i = 0; i < count; i++) {
            ClientEffects.drawSimpleSparkle(level, random, at.x, at.y, at.z,
                    look.x * speed + (random.nextDouble() - 0.5) * 0.05, look.y * speed + (random.nextDouble() - 0.5) * 0.05,
                    look.z * speed + (random.nextDouble() - 0.5) * 0.05, 0.5F + random.nextFloat() * 0.3F, r, g, b, random.nextInt(2), 0.85F,
                    0.0F, 2);
        }
    }

    /** Whether the own player is seen from its own eyes: then the hands are where the first-person draw puts them. */
    private static boolean ownView(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        return entity == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    private static Vec3 right(LivingEntity entity) {
        Vec3 look = entity.getViewVector(1.0F);
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        flat = flat.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
        return new Vec3(-flat.z, 0.0, flat.x);
    }

    /** Where the bracelet's gem is while joined, in the world: where the stance last drew it, or by the eye in the own view. */
    static Vec3 wrist(LivingEntity entity) {
        Vec3 look = entity.getViewVector(1.0F);
        double side = entity.getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0;
        DualCast.State state = DualCast.STATES.get(entity);
        if (ownView(entity) || state == null || !state.drawn) {
            return entity.getEyePosition().add(look.scale(0.62)).add(0.0, -0.22, 0.0).add(right(entity).scale(-0.10 * side));
        }
        return DualCastArmPose.world(entity, state.gemX, state.gemY, state.gemZ, state.turned);
    }

    /** Where the caster's tip is, in the world: the host's own tracked tip in the own view, else where the stance last drew it. */
    static Vec3 tip(LivingEntity entity) {
        Vec3 look = entity.getViewVector(1.0F);
        DualCast.State state = DualCast.STATES.get(entity);
        if (ownView(entity) || state == null || !state.drawn) {
            Vec3 tracked = ownView(entity) ? WandTipTracker.firstPersonTip() : null;
            return tracked != null ? tracked : entity.getEyePosition().add(look.scale(0.9)).add(0.0, -0.1, 0.0);
        }
        Vec3 drawn = WandTip.of(entity, InteractionHand.MAIN_HAND);
        if (drawn != null) {
            return drawn;
        }
        return DualCastArmPose.world(entity, state.tipX, state.tipY, state.tipZ, state.turned);
    }

    /** A point past the tip along the cast's line: the motes pass the tip and go on the way the cast leaves. */
    static Vec3 beyond(LivingEntity entity, Vec3 tip) {
        DualCast.State state = DualCast.STATES.get(entity);
        if (ownView(entity) || state == null || !state.drawn) {
            return tip.add(entity.getViewVector(1.0F).scale(PAST));
        }
        float reach = (float) PAST * 17.0F;
        return DualCastArmPose.world(entity, state.tipX + reach * state.lineX, state.tipY + reach * state.lineY,
                state.tipZ + reach * state.lineZ, state.turned);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (DualCast.STATES.isEmpty()) {
            return;
        }
        if (System.getProperty(DualCast.DEV_PROPERTY) == null) {
            // a finished look leaves its state behind: drop it, so an idle player costs nothing per tick (the next cue makes a new one)
            DualCast.STATES.entrySet().removeIf(entry -> {
                float time = entry.getKey().tickCount;
                DualCast.State state = entry.getValue();
                return DualCast.raw(state, time) <= 0.0F && time - state.thrustAt >= DualCast.THRUST_TICKS
                        && time - state.flinchAt >= DualCast.FLINCH_TICKS;
            });
            if (DualCast.STATES.isEmpty()) {
                return;
            }
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Minecraft.getInstance().isPaused() || !sparks()) {
            return;
        }
        for (Map.Entry<LivingEntity, DualCast.State> entry : DualCast.STATES.entrySet()) {
            DualCast.State state = entry.getValue();
            LivingEntity entity = entry.getKey();
            int now = entity.tickCount;
            if (!state.joined || now - state.joinedAt < DualCast.JOIN_TICKS || !entity.isAlive() || entity.level() != level) {
                continue;
            }
            if (now % (state.marked ? MARK_EVERY : FEED_EVERY) != 0 || ownView(entity)) {
                // the own view draws its thread with the hands (DualCastFirstPerson): world particles cannot be held to them
                continue;
            }
            if (!(entity.getMainHandItem().getItem() instanceof FocusCaster)) {
                // no caster in the hand: nothing for the bracelet to feed (the harness's cue reaches every drawn player)
                continue;
            }
            Vec3 from = wrist(entity), to = beyond(entity, tip(entity));
            RandomSource random = level.getRandom();
            int color = state.color;
            double life = 4.0 * FEED_AGE + 1.0;
            ClientEffects.drawSimpleSparkle(level, random, from.x + (random.nextDouble() - 0.5) * 0.02,
                    from.y + (random.nextDouble() - 0.5) * 0.02, from.z + (random.nextDouble() - 0.5) * 0.02,
                    (to.x - from.x) / life, (to.y - from.y) / life, (to.z - from.z) / life, state.marked ? MARK_SIZE : FEED_SIZE,
                    (color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 0, 1.0F, 0.0F, FEED_AGE);
        }
    }
}
