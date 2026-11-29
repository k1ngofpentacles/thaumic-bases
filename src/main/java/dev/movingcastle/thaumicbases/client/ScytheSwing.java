package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.item.ScytheReap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/**
 * The clock of the reaping stroke ({@link ScytheReap}). The game's own swing lasts six ticks and has no hook to lengthen it, so the
 * stroke is timed here from the moment a swing starts; the swing reaches every client, so every client sees the stroke. Read only
 * while a scythe is being drawn (the arm pose, the body layer, the first-person hand): no tick handler, nothing for other items.
 */
public final class ScytheSwing {
    private static final class Clock {
        int start = Integer.MIN_VALUE / 2;
        int swung = Integer.MIN_VALUE / 2;
        /** Where the last stroke was when this one began (ticks), or -1. */
        float from = -1.0F;
    }

    private static final Map<LivingEntity, Clock> CLOCKS = new WeakHashMap<>();

    private ScytheSwing() {
    }

    /** The arm {@code entity} is swinging or last swung. */
    static HumanoidArm swingArm(LivingEntity entity) {
        return entity.swingingArm == InteractionHand.OFF_HAND ? entity.getMainArm().getOpposite() : entity.getMainArm();
    }

    private static Clock clock(LivingEntity entity, HumanoidArm arm) {
        Clock clock = CLOCKS.get(entity);
        // a swing has just begun (swingTime is -1 until the entity's next tick, then counts up)
        if (entity.swinging && entity.swingTime <= 1 && swingArm(entity) == arm) {
            if (clock == null) {
                clock = new Clock();
                CLOCKS.put(entity, clock);
            }
            int began = entity.tickCount - Math.max(entity.swingTime, 0);
            clock.swung = Math.max(clock.swung, began);
            float running = began - clock.start;
            if (running >= ScytheReap.RESTART) {
                clock.from = running < ScytheReap.LENGTH ? running : -1.0F;
                clock.start = began;
            }
        }
        return clock;
    }

    private static float partial() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    /** Ticks into the stroke of the scythe in {@code arm}, or -1 when there is none. */
    public static float time(LivingEntity entity, HumanoidArm arm) {
        Clock clock = clock(entity, arm);
        if (clock == null) {
            return -1.0F;
        }
        float time = entity.tickCount - clock.start + partial();
        return time >= 0.0F && time < ScytheReap.LENGTH ? time : -1.0F;
    }

    /** Where the stroke before this one was when it was cut short (ticks), or -1. Call after {@link #time}. */
    public static float from(LivingEntity entity) {
        Clock clock = CLOCKS.get(entity);
        return clock == null ? -1.0F : clock.from;
    }

    /** Ticks since {@code entity} last swung the scythe in {@code arm} (large when it never did). Call after {@link #time}. */
    public static float sinceSwing(LivingEntity entity) {
        Clock clock = CLOCKS.get(entity);
        return clock == null ? Float.MAX_VALUE : entity.tickCount - clock.swung + partial();
    }
}
