package dev.movingcastle.thaumicbases.fire;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * The original's {@code EntityAIAvoidCampfire} (Thaumic Bases 1.3.1710.4, {@code common/entity/EntityAIAvoidCampfire.java}): a movement goal that
 * flees from a fire while it is scared. {@link FireScare} adds it at priority 1 the first time the mob is scared and re-arms it every scan.
 * Flee target: {@code DefaultRandomPos.getPosAway(mob, 16, 10, fire)}; the goal runs while the navigation has a path and the timer is above zero;
 * the timer drops by one per goal tick (hence {@link #requiresUpdateEveryTick()}).
 */
public final class AvoidFireGoal extends Goal {
    /** F1 (user, 2026-11-28): speed modifier within 7 blocks of the fire (the original's code had the two values the other way round). */
    public static final double WITHIN_SPEED = 4.0D;
    /** F1: speed modifier beyond 7 blocks. */
    public static final double BEYOND_SPEED = 2.0D;
    /** The distance squared (7 blocks) that separates the two speeds. */
    public static final double NEAR_DISTANCE_SQR = 49.0D;
    public static final int SCARE_TICKS = 100;

    private final PathfinderMob mob;
    public boolean scared;
    public int scareTimer = SCARE_TICKS;
    public BlockPos fire = BlockPos.ZERO;
    private Path path;

    public AvoidFireGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    /** Scares the mob for {@link #SCARE_TICKS} more ticks, away from {@code firePos}. */
    public void scare(BlockPos firePos) {
        this.scared = true;
        this.scareTimer = SCARE_TICKS;
        this.fire = firePos;
    }

    private Vec3 fireCentre() {
        return new Vec3(fire.getX() + 0.5D, fire.getY(), fire.getZ() + 0.5D);
    }

    private double speed() {
        return mob.distanceToSqr(fireCentre()) < NEAR_DISTANCE_SQR ? WITHIN_SPEED : BEYOND_SPEED;
    }

    @Override
    public boolean canUse() {
        if (!scared) {
            return false;
        }
        Vec3 away = DefaultRandomPos.getPosAway(mob, 16, 10, fireCentre());
        if (away == null) {
            return false;
        }
        path = mob.getNavigation().createPath(away.x, away.y, away.z, 0);
        return path != null && path.canReach();
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.getNavigation().isDone() && scareTimer > 0;
    }

    @Override
    public void start() {
        mob.getNavigation().moveTo(path, WITHIN_SPEED);
    }

    @Override
    public void stop() {
        path = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (path != null && mob.getNavigation().getPath() != path) {
            mob.getNavigation().moveTo(path, WITHIN_SPEED);
        }
        scareTimer--;
        if (scareTimer <= 0) {
            scared = false;
        }
        mob.getNavigation().setSpeedModifier(speed());
    }
}
