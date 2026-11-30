package dev.movingcastle.thaumicbases.client;

/**
 * The maths of the Thaumic Bases research tab's background (no client imports, so the pack test can call it on the server).
 * Thaumcraft 4 ({@code GuiResearchBrowser.genResearchBackground}) showed ONE window of the texture and mapped the clamped map
 * position over the whole pan range onto the rest of the texture; this is that mapping per axis, the texture as a unit square.
 * Same shape as the Gadomancy pilot's class of the same name.
 */
public final class ResearchBackdrop {
    /** The texture spans this many pose units at least (zoom 1: 512 GUI px, TC4's 2x scale). */
    public static final int MIN_SPAN = 512;

    private ResearchBackdrop() {
    }

    /** The window's size as a fraction of the texture: {@code rect / max(512, w, h)}. Always in (0, 1]. */
    public static float span(int rect, int w, int h) {
        return rect / (float) Math.max(MIN_SPAN, Math.max(w, h));
    }

    /** The pan position in 0..1: {@code loc} clamped between the host's clamp ends {@code lo}, {@code hi}; 0.5 when {@code hi <= lo}. */
    public static float pan(int loc, int lo, int hi) {
        if (hi <= lo) {
            return 0.5F;
        }
        float t = (loc - lo) / (float) (hi - lo);
        return t < 0.0F ? 0.0F : Math.min(t, 1.0F);
    }

    /** The host's lower clamp end: {@code (int) (boundsMin * zoom)}. */
    public static int lo(int boundsMin, float zoom) {
        return (int) (boundsMin * zoom);
    }

    /** The host's upper clamp end: {@code (int) (boundsMax * zoom - 1)}. */
    public static int hi(int boundsMax, float zoom) {
        return (int) (boundsMax * zoom - 1.0F);
    }

    /** The window's start: {@code t * (1 - span)}. */
    public static float start(float t, float span) {
        return t * (1.0F - span);
    }
}
