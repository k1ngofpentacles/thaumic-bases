package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.revolver.Revolvers;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The revolver's client clocks, per entity, read only where a revolver is drawn (no tick handler): when a shot was fired (the shots in the
 * synced stack went down by one and its barrel turned; the muzzle blast is spawned at that moment, {@link RevolverBlast}) and how far the arm is raised to aim (eased over
 * {@link RevolverPose#AIM_TICKS}).
 */
public final class RevolverMotion {
    private static final class Clock {
        float start = -1000.0F;
        int shots = -1;
        int barrel;
        float seen = -1000.0F;
        float aim;
        float aimStamp = -1000.0F;
    }

    private static final Map<LivingEntity, Clock> CLOCKS = new WeakHashMap<>();

    private RevolverMotion() {
    }

    private static float now(LivingEntity entity) {
        return entity.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    private static Clock clock(LivingEntity entity) {
        return CLOCKS.computeIfAbsent(entity, e -> new Clock());
    }

    /** Ticks since the last shot of the revolver {@code stack} that {@code entity} holds, or a large number when none was seen. */
    public static float sinceShot(LivingEntity entity, ItemStack stack) {
        Clock c = clock(entity);
        float now = now(entity);
        int shots = Revolvers.shots(stack);
        int barrel = Revolvers.barrel(stack);
        // a shot: one shot fewer and the barrel a step on, in a stack that was being watched (a reload adds shots, another gun has another barrel)
        if (c.shots - shots == 1 && barrel != c.barrel && now - c.seen < 4.0F) {
            c.start = now + RevolverPose.RECOIL_DELAY;
            RevolverBlast.spawn(entity, stack, aimEased(entity));
        }
        c.shots = shots;
        c.barrel = barrel;
        c.seen = now;
        return now - c.start;
    }


    /** 0 (the low ready) to 1 (aiming), eased: sneaking raises the arm. */
    public static float aim(LivingEntity entity) {
        Clock c = clock(entity);
        float now = now(entity);
        float target = entity.isShiftKeyDown() ? 1.0F : 0.0F;
        float dt = now - c.aimStamp;
        if (dt < 0.0F || dt > 8.0F) {
            c.aim = target;
        } else {
            c.aim = Mth.clamp(c.aim + (target > c.aim ? dt : -dt) / RevolverPose.AIM_TICKS, 0.0F, 1.0F);
        }
        c.aimStamp = now;
        return c.aim;
    }

    /** Smoothstep of {@link #aim}, so the arm eases in and out. */
    public static float aimEased(LivingEntity entity) {
        float a = aim(entity);
        return a * a * (3.0F - 2.0F * a);
    }
}
