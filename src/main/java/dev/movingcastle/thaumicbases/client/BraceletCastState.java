package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.bracelet.RaiseWindow;
import dev.movingcastle.thaumicbases.network.BraceletFxPayload;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

/**
 * Who is casting from a bracelet, as the server reports it ({@link BraceletFxPayload}), and how far their casting arm is
 * raised: up over a few ticks, held while a channelled or charged spell runs, down after a single cast. Also spawns the
 * cast's particles at the raised wrist: a bright spray in the spell's colour on each cast, and a slow swirl of motes
 * while channelling.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class BraceletCastState {
    private static final float RAISE_TICKS = 3.0F;
    private static final float LOWER_TICKS = 5.0F;
    /** A single cast holds the arm up this long. */
    private static final int BURST_HOLD = 9;

    private static final class State {
        long raisedAt;
        long lowerAt = Long.MAX_VALUE;
        boolean holding;
        int color;
        boolean mainHand;
        boolean offhandWand;
    }

    private static final Map<Integer, State> STATES = new HashMap<>();
    /** Entity id to the game time until which a {@link BraceletFxPayload#PREPARE} counts as casting. */
    private static final Map<Integer, Long> PENDING = new HashMap<>();
    /** The pending casts (PENDING) that go through an off-hand wand. */
    private static final java.util.Set<Integer> PENDING_WAND = new java.util.HashSet<>();
    /** Long enough to cover the host's spell packets and the first tick of the arm's raise. */
    private static final long PENDING_TICKS = 2L;

    /** Entity id to the game time of the last PREPARE, of the last burst, of the last RELEASE (read by the look: {@link #prepareAt} and the like). */
    private static final Map<Integer, Long> PREPARE_AT = new HashMap<>();
    private static final Map<Integer, Long> BURST_AT = new HashMap<>();
    private static final Map<Integer, Long> RELEASED_AT = new HashMap<>();
    /** Times older than this many ticks are dropped. */
    private static final long TIMES_KEEP = 200L;

    private BraceletCastState() {
    }

    /** The game time the look clock counts from, fixed at the first read of a session (lq-144: floats stay small, so tick precision holds). */
    private static long clockBase = Long.MIN_VALUE;

    /** Game time plus partial tick on the look clock: the long difference first, then a float. Same clock as {@link #prepareAt} and the like. */
    public static float clock(long gameTime, float partial) {
        if (clockBase == Long.MIN_VALUE) {
            clockBase = gameTime;
        }
        return (gameTime - clockBase) + partial;
    }

    private static float onClock(Long v) {
        return v == null ? Float.NaN : clock(v, 0.0F);
    }

    /** The look-clock time of that entity's last cast-start notice (PREPARE), or NaN when unknown. */
    public static float prepareAt(LivingEntity entity) {
        return onClock(PREPARE_AT.get(entity.getId()));
    }

    /** The look-clock time of that entity's last burst, or NaN when unknown. */
    public static float burstAt(LivingEntity entity) {
        return onClock(BURST_AT.get(entity.getId()));
    }

    /** The look-clock time of that entity's last RELEASE, or NaN when unknown. */
    public static float releasedAt(LivingEntity entity) {
        return onClock(RELEASED_AT.get(entity.getId()));
    }

    /** Whether that entity is holding the cast key on a channel or charge (from the server's HOLD until its RELEASE). */
    public static boolean holding(LivingEntity entity) {
        State state = STATES.get(entity.getId());
        return state != null && state.holding;
    }

    public static void receive(BraceletFxPayload fx) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        if (fx.mode() == BraceletFxPayload.PREPARE) {
            // A cast is about to start: count it as casting until the arm is up, without raising the arm.
            PENDING.put(fx.entityId(), now + PENDING_TICKS);
            PREPARE_AT.put(fx.entityId(), now);
            if (fx.offhandWand()) {
                PENDING_WAND.add(fx.entityId());
            } else {
                PENDING_WAND.remove(fx.entityId());
            }
            return;
        }
        State state = STATES.get(fx.entityId());
        if (state == null || raise(state, now, 0.0F) <= 0.0F) {
            state = new State();
            state.raisedAt = now;
            STATES.put(fx.entityId(), state);
        }
        if (fx.mode() != BraceletFxPayload.RELEASE) {
            state.color = fx.color();
            state.mainHand = fx.mainHand();
            state.offhandWand = fx.offhandWand();
        }
        switch (fx.mode()) {
            case BraceletFxPayload.HOLD -> {
                state.holding = true;
                state.lowerAt = Long.MAX_VALUE;
            }
            case BraceletFxPayload.RELEASE -> {
                state.holding = false;
                state.lowerAt = now + 2;
                RELEASED_AT.put(fx.entityId(), now);
            }
            default -> {
                BURST_AT.put(fx.entityId(), now);
                if (!state.holding) {
                    state.lowerAt = now + BURST_HOLD;
                }
                Entity entity = level.getEntity(fx.entityId());
                if (entity instanceof LivingEntity living) {
                    burst(level, living, state.color);
                }
            }
        }
    }

    /** 0 (down) to 1 (fully raised). */
    public static float raise(LivingEntity entity, float partialTick) {
        State state = STATES.get(entity.getId());
        return state == null ? 0.0F : raise(state, entity.level().getGameTime(), partialTick);
    }

    private static float raise(State state, long gameTime, float partialTick) {
        return RaiseWindow.raise(state.raisedAt, state.lowerAt, state.holding, gameTime, partialTick, RAISE_TICKS, LOWER_TICKS);
    }

    /** Whether that entity's bracelet arm is up for a cast-key cast or a held bracelet's (from the first fx until the arm is down again). */
    public static boolean casting(LivingEntity entity) {
        if (!PENDING.isEmpty()) {
            Long until = PENDING.get(entity.getId());
            if (until != null && entity.level().getGameTime() <= until) {
                return true;
            }
        }
        return !STATES.isEmpty() && raise(entity, 0.0F) > 0.0F;
    }

    /**
     * Whether that entity's cast-key cast goes through the wand in its off hand (0.16.0, OH2): from the cast-start notice until the arm
     * state ends. Read by the look (pose, ring, tip); written only by the server's fx.
     */
    public static boolean offhandWand(LivingEntity entity) {
        if (PENDING_WAND.contains(entity.getId()) && casting(entity)) {
            return true;
        }
        State state = STATES.get(entity.getId());
        return state != null && state.offhandWand;
    }

    /**
     * Whether that entity holds the cast key on a channel or charge through its off-hand wand (0.16.0): from the server's HOLD until
     * its RELEASE. The host's channel beam reads this through {@code OffhandChannelBeamMixin} as "the off hand is in use".
     */
    public static boolean offhandHolding(LivingEntity entity) {
        if (STATES.isEmpty()) {
            return false;
        }
        State state = STATES.get(entity.getId());
        return state != null && state.offhandWand && state.holding;
    }

    /** The cast's colour (the focus colour the server sent), or white when none is known. */
    public static int color(LivingEntity entity) {
        State state = STATES.get(entity.getId());
        return state != null ? state.color : 0xFFFFFF;
    }

    /** The casting arm: the main arm for a bracelet held in the main hand, else the off arm (worn or shield slot). */
    public static HumanoidArm castingArm(LivingEntity entity) {
        State state = STATES.get(entity.getId());
        return state != null && state.mainHand ? entity.getMainArm() : entity.getMainArm().getOpposite();
    }

    /** Roughly where the raised casting hand is, in the world. */
    public static Vec3 hand(LivingEntity entity, float partialTick) {
        Vec3 look = entity.getViewVector(partialTick);
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        Vec3 right = new Vec3(-flat.z, 0, flat.x);
        double side = castingArm(entity) == HumanoidArm.RIGHT ? 1 : -1;
        Vec3 eye = entity.getEyePosition(partialTick);
        return eye.add(0, -0.3, 0).add(right.scale(0.33 * side)).add(look.scale(0.7));
    }

    /**
     * Where the cast's spray and motes start: the drawn tip of the off-hand wand when the cast goes through it (0.16.0; the look
     * tooling lane's real-cast shots had them at the cuff), else the raised casting hand. Own view: the host's tracked tip.
     */
    private static Vec3 particlePoint(LivingEntity entity) {
        Vec3 hand = hand(entity, 1.0F);
        return OffhandWandLook.through(entity) ? WandTip.source(entity, hand) : hand;
    }

    private static DustParticleOptions dust(int color, float size) {
        return new DustParticleOptions(new Vector3f((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F), size);
    }

    private static void burst(ClientLevel level, LivingEntity entity, int color) {
        RandomSource random = level.getRandom();
        Vec3 hand = particlePoint(entity);
        Vec3 look = entity.getViewVector(1.0F);
        for (int i = 0; i < 14; i++) {
            Vec3 v = look.scale(0.15 + random.nextDouble() * 0.2).add((random.nextDouble() - 0.5) * 0.12,
                    (random.nextDouble() - 0.5) * 0.12, (random.nextDouble() - 0.5) * 0.12);
            level.addParticle(dust(color, 0.6F + random.nextFloat() * 0.5F), hand.x, hand.y, hand.z, v.x, v.y, v.z);
        }
        for (int i = 0; i < 4; i++) {
            level.addParticle(ParticleTypes.END_ROD, hand.x, hand.y, hand.z, look.x * 0.06 + (random.nextDouble() - 0.5) * 0.04,
                    look.y * 0.06 + (random.nextDouble() - 0.5) * 0.04, look.z * 0.06 + (random.nextDouble() - 0.5) * 0.04);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            STATES.clear();
            PENDING.clear();
            PENDING_WAND.clear();
            PREPARE_AT.clear();
            BURST_AT.clear();
            RELEASED_AT.clear();
            return;
        }
        long now = level.getGameTime();
        if (!PREPARE_AT.isEmpty()) {
            PREPARE_AT.values().removeIf(at -> now - at > TIMES_KEEP);
        }
        if (!BURST_AT.isEmpty()) {
            BURST_AT.values().removeIf(at -> now - at > TIMES_KEEP);
        }
        if (!RELEASED_AT.isEmpty()) {
            RELEASED_AT.values().removeIf(at -> now - at > TIMES_KEEP);
        }
        if (!PENDING.isEmpty()) {
            PENDING.values().removeIf(until -> now > until);
            PENDING_WAND.retainAll(PENDING.keySet());
        }
        Iterator<Map.Entry<Integer, State>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, State> e = it.next();
            State state = e.getValue();
            Entity entity = level.getEntity(e.getKey());
            if (!(entity instanceof LivingEntity living) || (!state.holding && raise(state, now, 0.0F) <= 0.0F && now > state.lowerAt)) {
                it.remove();
                continue;
            }
            if (state.holding && raise(state, now, 0.0F) >= 1.0F) {
                // Channelling: motes circling the wrist, drifting in.
                RandomSource random = level.getRandom();
                Vec3 hand = particlePoint(living);
                double a = now * 0.5 + random.nextDouble();
                double r = 0.35;
                level.addParticle(dust(state.color, 0.5F), hand.x + Math.cos(a) * r, hand.y + (random.nextDouble() - 0.5) * 0.3,
                        hand.z + Math.sin(a) * r, -Math.cos(a) * 0.04, 0.0, -Math.sin(a) * 0.04);
            }
        }
    }
}
