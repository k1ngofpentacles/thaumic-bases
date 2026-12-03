package dev.movingcastle.thaumicbases.client;

import net.minecraft.util.Mth;

/**
 * The numbers and the geometry of the off-hand wand cast's third-person stance ({@link OffhandWandLook}), kept apart from the
 * model and the game so that tools can run them without either: {@code tools/pose-check} samples {@link #aim} and
 * {@link #legs}, and the render harness tunes the tables per scene. Nothing here is read from a file or a property; a normal
 * game reads the tables as it read the constants they replace.
 */
public final class OffhandWandStance {
    /** Index into {@link #TUNE}. */
    public static final int ARM_UNDER = 0, ARM_IN = 1, ARM_ROLL = 2, WAND_FORWARD = 3, STAFF_FORWARD = 4, TURN = 5, STRIDE = 6,
            REAR = 7, IN_TICKS = 8, OUT_TICKS = 9;
    /**
     * The arm: this far under the line of sight, in towards the middle and rolled (radians). The wand is pushed forward through
     * the fist this far (blocks; a staff further), so that little of it is left behind the hand, over the cuff. The stance: the
     * body's turn under the head, the stride at the hip (radians), the rear leg's share of the stride; its way in and out (ticks).
     */
    public static final float[] TUNE = {0.20F, 0.12F, 0.06F, 0.10F, 0.22F, 0.50F, 0.36F, 0.6F, 5.0F, 7.0F};

    /** Index into {@link #RING}. */
    public static final int RING_Y = 0, RING_RADIUS = 1, RING_HALF = 2, RING_SPIN = 3, HAND_RING_Y = 4, HAND_RING_RADIUS = 5,
            HAND_RING_HALF = 6;
    /**
     * The ring, in the wand's own model space as Thaumaturge draws it (its emitting end near y 0, the grip near 0.9): where along
     * the wand, its radius, a glyph's half height, its spin (degrees a tick); then the alternative round the hand and the cuff.
     */
    public static final float[] RING = {0.35F, 0.25F, 0.078F, 1.2F, 1.02F, 0.40F, 0.085F};

    /** What {@link #aim} and {@link #legs} answer; reused by the caller. */
    public static final class Out {
        /** The line of sight in model space (x to the body's left, y down, -z ahead). */
        public float dx, dy, dz;
        /** The casting arm's angles when fully up. */
        public float armX, armY, armZ;
        /** The leading and the rear leg's targets, before the caller's blend with the walk. */
        public float leadX, leadZ, leadY, rearX, rearZ;
    }

    private OffhandWandStance() {
    }

    /**
     * The line of sight and the raised arm. {@code out}: 1 when the casting arm is the right arm; {@code head}, {@code pitch}:
     * the head against the (turned) body, radians; {@code sneak}: what the game lowers the arms by afterwards.
     */
    public static void aim(Out o, float out, float head, float pitch, float sneak) {
        o.dx = -Mth.sin(head) * Mth.cos(pitch);
        o.dy = Mth.sin(pitch);
        o.dz = -Mth.cos(head) * Mth.cos(pitch);
        o.armX = pitch - Mth.HALF_PI + TUNE[ARM_UNDER] - sneak;
        o.armY = head - out * TUNE[ARM_IN];
        o.armZ = out * TUNE[ARM_ROLL];
    }

    /**
     * The same numbers on the rebuilt look (U-5, not {@link OffhandCastKeys#legacy()}): the front view's two changes, {@code ARM_IN}
     * 0.12 to 0.04 and {@code ARM_UNDER} 0.20 to 0.30 (consult 5, the front view). Look round 4 (the user: "the offhand arm should maybe be
     * rotated inward a little bit"): {@code ARM_IN} 0.04 to 0.14. {@link #TUNE} is the 0.16.2 table and is left as it was.
     */
    public static final float[] TUNE_R9 = {0.30F, 0.14F, 0.06F, 0.10F, 0.22F, 0.50F, 0.36F, 0.6F, 5.0F, 7.0F};

    /**
     * {@link #aim} for the rebuilt look: the line is {@code above} radians above the look (the wand's tip in the anticipation), the arm
     * is on the look as before. Fills the same {@link Out}.
     */
    public static void aimR9(Out o, float out, float head, float pitch, float sneak, float above) {
        float lifted = pitch - above;
        o.dx = -Mth.sin(head) * Mth.cos(lifted);
        o.dy = Mth.sin(lifted);
        o.dz = -Mth.cos(head) * Mth.cos(lifted);
        o.armX = pitch - Mth.HALF_PI + TUNE_R9[ARM_UNDER] - sneak;
        o.armY = head - out * TUNE_R9[ARM_IN];
        o.armZ = out * TUNE_R9[ARM_ROLL];
    }

    /** The staff's axis (model space, y down): {@code tiltDeg} degrees forward of upright, towards where the head looks. */
    public static void staffAxis(Out o, float head, float tiltDeg) {
        float tilt = tiltDeg * Mth.DEG_TO_RAD;
        o.dx = -Mth.sin(head) * Mth.sin(tilt);
        o.dy = -Mth.cos(tilt);
        o.dz = -Mth.cos(head) * Mth.sin(tilt);
    }

    /** The legs' targets for the line {@link #aim} left in {@code o}: the leading leg towards the target, the other braced behind. */
    public static void legs(Out o, float head) {
        legs(o, head, TUNE[STRIDE], TUNE[REAR]);
    }

    /** {@link #legs(Out, float)} with the stride and the rear leg's share given (the rebuilt look scales the stride with its beats). */
    public static void legs(Out o, float head, float stride, float rear) {
        float flat = Math.max(1.0E-3F, Mth.sqrt(o.dx * o.dx + o.dz * o.dz));
        float ex = o.dx / flat, ez = o.dz / flat;
        o.leadX = (float) Math.asin(stride * ez);
        o.leadZ = (float) -Math.asin(stride * ex);
        o.leadY = 0.8F * head;
        o.rearX = (float) Math.asin(-rear * stride * ez);
        o.rearZ = (float) -Math.asin(-rear * stride * ex);
    }

    /**
     * One player's off-hand cast as seen from outside (U-5 part C): the clock over {@link OffhandCastKeys}' third-person phase
     * functions. Pure (only {@link Mth} and the keys), so a test can drive it. It reads the same cast as the own view
     * ({@code OffhandWandFirstPerson.Cast}): {@code id} is the game time of the first fx (PREPARE, or the burst when no PREPARE was
     * seen), the cast ends where the own view's does (instant: 19 ticks after the id for a wand, 23 for a staff; held: 9 ticks after
     * the release). Nothing is set outright: a cast that starts while the last frame is still drawn, or with no PREPARE (the
     * anticipation is skipped), blends in from the frame that was drawn (or from rest) over the anticipation's two ticks.
     */
    public static final class Clock {
        public float id;
        public boolean staff, hasPrep = true, channel;
        /** The host's pulse interval of the channel's spell (ticks); 0 when not known. */
        public int pulse;
        /** The frame this cast blends in from (a restart or a cast with no PREPARE); null for a fresh cast with its PREPARE. */
        public OffhandCastKeys.Third from;
        private float relFallback = Float.NaN;

        /** Ticks the staff's third-person table holds its settled pose while a staff channel is held (before its recovery at 14). */
        public static final float STAFF_HOLD = 13.0F;
        public static final float BLEND_TICKS = OffhandCastKeys.WAND_ANTICIPATION;

        /**
         * Fills {@code out} with the frame at {@code time}; false once the cast is over (the frame is then all zero: the arm down, no turn).
         *
         * @param holding whether the server's hold is on
         * @param rel     the game time of the last RELEASE, NaN when none
         */
        public boolean eval(OffhandCastKeys.Third out, float time, boolean holding, float rel) {
            float t = Math.max(time - id, 0.0F);
            boolean ok;
            if (!channel) {
                float tt = t + (hasPrep ? 0.0F : staff ? OffhandCastKeys.STAFF_ANTICIPATION : OffhandCastKeys.WAND_ANTICIPATION);
                if (staff) {
                    OffhandCastKeys.staffInstant(out, tt);
                    ok = tt < OffhandCastKeys.STAFF_ANTICIPATION + OffhandCastKeys.STAFF_REL[3];
                } else {
                    OffhandCastKeys.wandInstant(out, tt);
                    ok = tt < OffhandCastKeys.WAND_ANTICIPATION + OffhandCastKeys.WAND_REL[4];
                }
            } else {
                boolean released = !holding;
                float since = Float.NaN;
                if (released) {
                    float relT;
                    if (rel == rel && rel >= id - 0.01F) {
                        relT = rel;
                    } else {
                        if (relFallback != relFallback) {
                            relFallback = time;
                        }
                        relT = relFallback;
                    }
                    since = Math.max(time - relT, 0.0F);
                }
                if (staff) {
                    OffhandCastKeys.staffInstant(out, released ? 14.0F + since : Math.min(t, STAFF_HOLD));
                    ok = !released || since < OffhandCastKeys.STAFF_REL[3] - OffhandCastKeys.STAFF_REL[2];
                } else {
                    OffhandCastKeys.wandChannel(out, t, since, pulseSince(t), !released);
                    ok = !released || since < OffhandCastKeys.CHANNEL_FLICK_TICKS + OffhandCastKeys.CHANNEL_RECOVERY;
                }
            }
            if (from != null && t < BLEND_TICKS) {
                float w = OffhandCastKeys.smooth(t / BLEND_TICKS);
                mix(out, from, out, w);
            }
            return ok;
        }

        /** Ticks since the host's last pulse (the server pulses when the hold's age is a multiple of the interval), NaN before the first. */
        private float pulseSince(float t) {
            if (!channel || pulse <= 0) {
                return Float.NaN;
            }
            int n = (int) (t / pulse);
            return n < 1 ? Float.NaN : t - n * pulse;
        }
    }

    /** {@code dst = a + (b - a) * u}, every field ({@code dst} may be {@code b}). */
    public static void mix(OffhandCastKeys.Third dst, OffhandCastKeys.Third a, OffhandCastKeys.Third b, float u) {
        dst.arm = Mth.lerp(u, a.arm, b.arm);
        dst.draw = Mth.lerp(u, a.draw, b.draw);
        dst.wandAbove = Mth.lerp(u, a.wandAbove, b.wandAbove);
        dst.turn = Mth.lerp(u, a.turn, b.turn);
        dst.stride = Mth.lerp(u, a.stride, b.stride);
        dst.rear = Mth.lerp(u, a.rear, b.rear);
        dst.lean = Mth.lerp(u, a.lean, b.lean);
        dst.freeX = Mth.lerp(u, a.freeX, b.freeX);
        dst.freeZ = Mth.lerp(u, a.freeZ, b.freeZ);
        dst.overshoot = Mth.lerp(u, a.overshoot, b.overshoot);
        dst.kick = Mth.lerp(u, a.kick, b.kick);
        dst.flick = Mth.lerp(u, a.flick, b.flick);
        dst.shudder = Mth.lerp(u, a.shudder, b.shudder);
        dst.sway = Mth.lerp(u, a.sway, b.sway);
        dst.freeSway = Mth.lerp(u, a.freeSway, b.freeSway);
        dst.staffHandX = Mth.lerp(u, a.staffHandX, b.staffHandX);
        dst.staffTilt = Mth.lerp(u, a.staffTilt, b.staffTilt);
        dst.staffLift = Mth.lerp(u, a.staffLift, b.staffLift);
    }

    /** {@code dst = src}. */
    public static void copy(OffhandCastKeys.Third dst, OffhandCastKeys.Third src) {
        mix(dst, src, src, 0.0F);
    }
}
