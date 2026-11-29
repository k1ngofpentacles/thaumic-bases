package dev.movingcastle.thaumicbases.ukulele;

import org.jetbrains.annotations.Nullable;

/** The ukulele's music decision, kept pure so it can be tested without a client. */
public final class UkuleleMusic {
    private UkuleleMusic() {
    }

    /**
     * Whether a new track must start this tick. One looping track per play session: it starts when playing starts and a
     * switch to another variant replaces it; while the same variant's track is still sounding nothing starts.
     *
     * @param playing the variant the local player is playing now, or null when not playing
     * @param live    the variant of the track still sounding, or null when none is
     */
    public static boolean shouldStart(@Nullable UkuleleVariant playing, @Nullable UkuleleVariant live) {
        return playing != null && playing != live;
    }
}
