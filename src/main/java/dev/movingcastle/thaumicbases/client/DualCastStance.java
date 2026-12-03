package dev.movingcastle.thaumicbases.client;

import net.minecraft.util.Mth;

/**
 * The numbers and the geometry of the dual-casting stance ({@link DualCastArmPose} applies them to the model). Pure: no client
 * classes besides the game's maths helper and no state, so the offline pose check ({@code tools/pose-check}) can run it without the
 * game, and the render harness can try other numbers without a rebuild: {@link #STANCES} and {@link #TUNE} are plain tables that
 * development tools may write into (a harness scene's {@code "tables"} key, a pose candidates file). Nothing here reads a file or a
 * property; a normal game only ever reads the tables.
 * <p>
 * Space: the player model's, in pixels: x to the player's left, y down from the neck, -z ahead. {@code side} is 1 when the caster is
 * in the right hand.
 */
public final class DualCastStance {
    /** Index into a row of {@link #STANCES}. */
    static final int MODE = 0, TURN = 1, LEAD_IN = 2, REACH = 3, STRIDE = 4;
    /** {@link #MODE}: the caster drawn back and levelled at the leading hand; turned on the caster itself. */
    static final float DRAWN = 0.0F, SELF = 2.0F;
    /**
     * The two stances (the user, 2026-12-01: first every delivery but those centred on the caster and those on the caster itself
     * in the base stance; then the raised-wand stance for those centred on the caster removed, so they use the base stance too): the
     * mode; how far the body turns side-on (radians); how far the leading hand is brought in from the line towards the body's front
     * (radians); how far the caster's tip passes the leading hand (pixels); the stride (radians at the hip).
     * <ul>
     * <li>base (line, lob, touch, fan, ground, around): bladed, the bracelet side and its leg leading, the caster levelled from behind
     *     so its tip meets the leading hand.</li>
     * <li>inward: the caster itself: the caster upright before the face, its tip turned back, the bracelet hand on the chest.</li>
     * </ul>
     */
    static final float[][] STANCES = {
            {DRAWN, 1.05F, 0.12F, 1.0F, 0.36F},
            {SELF, 0.0F, 0.0F, 0.0F, 0.0F}};

    /** The rebuilt path's rows (U-5 part D, 5.4): the base stance's {@code LEAD_IN} 0.12 to 0.06, the rest as {@link #STANCES}. */
    static final float[][] STANCES_R9 = {
            {DRAWN, 1.05F, 0.06F, 1.0F, 0.36F},
            {SELF, 0.0F, 0.0F, 0.0F, 0.0F}};

    /** Index into {@link #TUNE}. */
    static final int ARM = 0, GEM = 1, WAND = 2, FRONT = 3, DROP = 4, SHOULDER = 5, OVER = 6, KICK = 7, JAB = 8;
    /**
     * Pixels unless said: an arm from the shoulder to the middle of the hand; the gem behind the hand; the caster from the hand to its
     * tip; the caster's hand, drawn back: this far out in front of the chest from the line, this far below it, and its shoulder brought
     * forward this far; the tip rides this far over the leading hand; a released charge kicks both arms up this far (radians) and jabs
     * the caster forward this far.
     */
    static final float[] TUNE = {10.0F, 3.0F, 11.0F, 5.5F, 0.5F, 2.0F, 1.5F, 0.22F, 3.0F};

    /** What {@link #drawn} works out; one instance is reused by the pose (nothing is allocated per frame). */
    public static final class Out {
        /** The caster's arm (main) and the bracelet's arm (off): pitch, yaw, roll of the model part (radians). */
        public float tx, ty, tz, ox, oy, oz;
        /** The line the caster lies along (not normalised when {@link #drawnBack}: it runs from the caster's hand to over the leading hand). */
        public float ax, ay, az;
        /** The aim line (unit), the leading hand, the caster hand's target and where that hand really is (at the arm's length). */
        public float dx, dy, dz, lx, ly, lz, hx, hy, hz, px, py, pz;
        /** The caster arm's shoulder is brought forward to this z when {@link #drawnBack}. */
        public float shoulderZ;
        public boolean drawnBack;
    }

    private DualCastStance() {
    }

    /**
     * The base stance. {@code k} is a row of {@link #STANCES}; {@code head} the head's yaw against the turned body and {@code pitch}
     * its pitch (radians, as the model has them); {@code join} 0 to 1 how far the stance has come in; {@code kick} 0 to 1 a released
     * charge; {@code tilt} whether the held caster can be turned onto the line (else both arms are held out along it); {@code wand}
     * the caster's length from hand to tip (pixels).
     */
    static void drawn(Out o, float[] k, float side, float head, float pitch, float join, float kick, boolean tilt, float wand) {
        float arm = TUNE[ARM];
        float lead = head + side * k[LEAD_IN];
        float dx = -Mth.sin(lead) * Mth.cos(pitch), dy = Mth.sin(pitch), dz = -Mth.cos(lead) * Mth.cos(pitch);
        // the leading hand, out along the line from its shoulder
        float lx = side * 5.0F + arm * dx, ly = 2.0F + arm * dy, lz = arm * dz;
        o.dx = dx;
        o.dy = dy;
        o.dz = dz;
        o.lx = lx;
        o.ly = ly;
        o.lz = lz;
        o.ox = pitch - Mth.HALF_PI;
        o.oy = lead;
        o.oz = 0.0F;
        o.drawnBack = tilt;
        if (tilt) {
            // the caster's hand: back along the line by the caster's length, and out in front of the chest
            float length = wand - k[REACH];
            float flat = Mth.sqrt(dx * dx + dz * dz);
            float nx = flat < 1.0E-3F ? 0.0F : side * dz / flat, nz = flat < 1.0E-3F ? -1.0F : -side * dx / flat;
            if (nz > 0.0F) {
                nx = -nx;
                nz = -nz;
            }
            float jab = TUNE[JAB] * kick;
            float hx = lx - (length - jab) * dx + TUNE[FRONT] * nx, hy = ly - (length - jab) * dy + TUNE[DROP],
                    hz = lz - (length - jab) * dz + TUNE[FRONT] * nz;
            float sx = -side * 5.0F, sy = 2.0F, sz = -TUNE[SHOULDER] * join;
            float vx = hx - sx, vy = hy - sy, vz = hz - sz;
            float len = Mth.sqrt(vx * vx + vy * vy + vz * vz);
            vx /= len;
            vy /= len;
            vz /= len;
            float sin = -Mth.sqrt(Math.max(1.0E-6F, 1.0F - vy * vy));
            o.tx = -((float) Math.acos(Mth.clamp(vy, -1.0F, 1.0F)));
            o.ty = (float) Mth.atan2(vx / sin, vz / sin);
            o.tz = 0.0F;
            o.shoulderZ = sz;
            // the caster runs from where that hand really is to just over the leading hand
            float px = sx + arm * vx, py = sy + arm * vy, pz = sz + arm * vz;
            o.hx = hx;
            o.hy = hy;
            o.hz = hz;
            o.px = px;
            o.py = py;
            o.pz = pz;
            o.ax = lx - px;
            o.ay = ly - TUNE[OVER] - py;
            o.az = lz - pz;
        } else {
            // no say over the caster's angle: both arms out along the line, as the host holds it
            o.tx = pitch - Mth.HALF_PI;
            o.ty = head - side * 0.1F;
            o.tz = 0.0F;
            o.ax = dx;
            o.ay = dy;
            o.az = dz;
            o.shoulderZ = 0.0F;
            o.hx = o.px = -side * 5.0F + arm * dx;
            o.hy = o.py = 2.0F + arm * dy;
            o.hz = o.pz = arm * dz;
        }
    }
}
