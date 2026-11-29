package dev.movingcastle.thaumicbases.fire;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

/**
 * The scare scan the campfire and the brazier share ({@code TileCampfire.func_145845_h}, {@code TileBraizer.func_145845_h}): every mob that is an
 * {@link Enemy} and a {@link PathfinderMob} within the fire's box grown by 12/6/12 gets the {@link AvoidFireGoal} (added at priority 1 the first
 * time) and is scared for 100 ticks. The original ran it every tick; here it runs every {@link #INTERVAL} ticks (design: the timer is reset to 100
 * by each scan, so a mob in the box is never released and one that leaves is released within the same 100 ticks).
 */
public final class FireScare {
    public static final int INTERVAL = 10;
    public static final double REACH_XZ = 12.0D;
    public static final double REACH_Y = 6.0D;

    private FireScare() {
    }

    /** Scares every enemy path-finder near {@code fire}; returns how many were scared. */
    public static int scare(ServerLevel level, BlockPos fire) {
        List<PathfinderMob> mobs = level.getEntitiesOfClass(PathfinderMob.class, new AABB(fire).inflate(REACH_XZ, REACH_Y, REACH_XZ),
                mob -> mob instanceof Enemy);
        for (PathfinderMob mob : mobs) {
            AvoidFireGoal goal = find(mob);
            boolean added = goal == null;
            if (added) {
                goal = new AvoidFireGoal(mob);
            }
            goal.scare(fire);
            if (added) {
                mob.goalSelector.addGoal(1, goal);
            }
        }
        return mobs.size();
    }

    /** The mob's avoid goal, or null before its first scare. */
    public static AvoidFireGoal find(PathfinderMob mob) {
        for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof AvoidFireGoal goal) {
                return goal;
            }
        }
        return null;
    }
}
