package dev.movingcastle.thaumicbases.ukulele;

import java.util.Collection;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** The pure choices of the electric song's chain (user card 2, 2026-12-03): how many arcs, and where the next one jumps. */
public final class UkuleleChain {
    /** How far from the last creature hit an arc can jump to a new target, in blocks. */
    public static final double ELECTRIC_CHAIN_RANGE = 6.0D;
    /** The damage of an arc that strikes the last creature again: half of {@link UkuleleEffects#ELECTRIC_DAMAGE}. */
    public static final float REPEAT_FACTOR = 0.5F;

    private UkuleleChain() {
    }

    /** Power one potency level adds: the host's potency modifier multiplies power by 1 + 0.25 x level (SpellPartBootstrap.java:394, :494-500). */
    public static final float POWER_PER_POTENCY_LEVEL = 0.25F;

    /**
     * One arc, plus one more for each potency level (user, 2026-12-03, card answer after 0.16.10): {@code 1 + round((power - 1) / 0.25)}, at least
     * one. Power is 1.0 by default; fan, scatter and echo share it out below 1, which leaves the single arc.
     */
    public static int arcs(float power) {
        return Math.max(1, 1 + Math.round((power - 1.0F) / POWER_PER_POTENCY_LEVEL));
    }

    /**
     * The nearest living hostile ({@link Enemy}) within {@link #ELECTRIC_CHAIN_RANGE} of {@code last} that the cast has not hit yet (ids in {@code hit}); never the
     * caster, a player or a tamed animal. {@code null} when there is none.
     */
    @Nullable
    public static LivingEntity next(Collection<? extends LivingEntity> candidates, LivingEntity last, Set<Integer> hit, @Nullable LivingEntity caster) {
        LivingEntity best = null;
        double bestDist = ELECTRIC_CHAIN_RANGE * ELECTRIC_CHAIN_RANGE;
        for (LivingEntity e : candidates) {
            if (e == caster || e == last || !e.isAlive() || hit.contains(e.getId()) || !(e instanceof Enemy) || e instanceof Player
                    || (e instanceof TamableAnimal t && t.isTame())) {
                continue;
            }
            double d = e.distanceToSqr(last);
            if (d <= bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }
}
