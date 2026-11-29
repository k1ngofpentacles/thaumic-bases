package dev.movingcastle.thaumicbases.revolver;

import java.util.Map;

/**
 * What one reload costs and gives (pure, for the tests). User answer H1 (2026-11-29, "code, order fixed"): one point of aversio gives
 * {@code 2 + Efficiency} shots; with Primal a shot costs 2 points, or 1 point at Efficiency 5, whatever order the upgrades were installed in
 * (the original's result depended on the order of its upgrade list).
 */
public final class RevolverAmmo {
    /** Shots one point of aversio gives with no upgrade. */
    public static final int BASE_SHOTS_PER_POINT = 2;
    /** The Efficiency level at which a Primal shot costs 1 point instead of 2. */
    public static final int PRIMAL_FREE_LEVEL = 5;

    /** One reload: the points of aversio it takes from the jar and the shots it loads. */
    public record Reload(int points, int shots) {
    }

    private RevolverAmmo() {
    }

    public static Reload reload(Map<RevolverUpgrade, Integer> upgrades) {
        int efficiency = upgrades.getOrDefault(RevolverUpgrade.EFFICIENCY, 0);
        if (upgrades.containsKey(RevolverUpgrade.PRIMAL)) {
            return new Reload(efficiency >= PRIMAL_FREE_LEVEL ? 1 : 2, 1);
        }
        return new Reload(1, BASE_SHOTS_PER_POINT + efficiency);
    }
}
