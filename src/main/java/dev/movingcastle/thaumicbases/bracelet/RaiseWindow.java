package dev.movingcastle.thaumicbases.bracelet;

/**
 * The raise and lower arithmetic of the bracelet casting arm (client {@code BraceletCastState}), kept pure and common so a test can
 * run it at any world age (lq-144). Game times stay {@code long}; only the small differences become floats, so tick precision holds
 * past 2^24 ticks (about 9.7 days of world age).
 */
public final class RaiseWindow {
    private RaiseWindow() {
    }

    /**
     * 0 (down) to 1 (fully raised) at {@code gameTime + partial}. {@code lowerAt} is {@link Long#MAX_VALUE} until a lowering is set.
     */
    public static float raise(long raisedAt, long lowerAt, boolean holding, long gameTime, float partial,
                              float raiseTicks, float lowerTicks) {
        float up = clamp01(((gameTime - raisedAt) + partial) / raiseTicks);
        // partial is below 1, so gameTime + partial < lowerAt exactly when gameTime < lowerAt (lowerAt is a whole tick)
        if (holding || gameTime < lowerAt) {
            return up;
        }
        return Math.min(up, 1.0F - clamp01(((gameTime - lowerAt) + partial) / lowerTicks));
    }

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
    }
}
