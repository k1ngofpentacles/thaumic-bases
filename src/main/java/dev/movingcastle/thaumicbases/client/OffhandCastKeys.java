package dev.movingcastle.thaumicbases.client;

import net.minecraft.util.Mth;

/**
 * The look rebuild's keys, phases and eases for the off-hand casts (U-5, consult {@code bases-offhand-dual-casting-rebuild-look}
 * sections 3 to 5), kept pure (no client or NeoForge classes) so that a headless GameTest can call it. Every table is a
 * {@code static float[]}, tunable and read at use (R9).
 *
 * <p>Spaces: view space in blocks (x right, y up, -z ahead), written for a right-handed player. <b>Left-handed:</b> the caller
 * applies one {@code side} factor (+1 right-handed, -1 left-handed) to every x, every roll and every yaw it reads from here
 * (a frame is a turn, not a reflection: the band and gem still need {@code across()} as the ukulele's arm does).
 *
 * <p>Camera values: {@code camPitch} degrees, positive = view tilts up; {@code camRoll} degrees, positive = towards the off hand
 * (the caller applies {@code side}); {@code camZoom} a fraction (0.05 = 5% zoom).
 */
public final class OffhandCastKeys {
    private static boolean legacy = "r9".equals(System.getProperty("thaumicbases.offwand"));
    private static long legacyReadAt = System.nanoTime();

    /**
     * Development switch: true when the system property {@code thaumicbases.offwand} equals {@code r9}. Keeps the 0.16.2 look for
     * before/after pairs. Re-read at most once a second (the render harness sets it mid-run with its {@code sysprop} action), so a
     * normal game pays one clock read per call.
     */
    public static boolean legacy() {
        long now = System.nanoTime();
        if (now - legacyReadAt > 1_000_000_000L) {
            legacyReadAt = now;
            legacy = "r9".equals(System.getProperty("thaumicbases.offwand"));
        }
        return legacy;
    }

    private OffhandCastKeys() {
    }

    // ---- eases (section 3) ----

    public static float out3(float u) {
        float v = 1.0F - u;
        return 1.0F - v * v * v;
    }

    public static float smooth(float u) {
        return u * u * (3.0F - 2.0F * u);
    }

    public static float in2(float u) {
        return u * u;
    }

    /** Overshoots about 8% (peak 1.0857...), then lands on 1. */
    public static float back(float u) {
        float v = u - 1.0F;
        return 1.0F + 2.2F * v * v * v + 1.2F * v * v;
    }

    /** Ease ids for {@link #pw}. */
    public static final int LIN = 0, SMOOTH = 1, OUT3 = 2, IN2 = 3, BACK = 4;

    public static float ease(int id, float u) {
        return switch (id) {
            case SMOOTH -> smooth(u);
            case OUT3 -> out3(u);
            case IN2 -> in2(u);
            case BACK -> back(u);
            default -> u;
        };
    }

    private static float ramp(float t, float a, float b) {
        return Mth.clamp((t - a) / (b - a), 0.0F, 1.0F);
    }

    private static float lerp(float a, float b, float u) {
        return a + (b - a) * u;
    }

    /**
     * A camera kick: in over one tick from {@code start} ({@code smooth}), then the eased decay ({@code out3}) to nothing at
     * {@code end}. No step: the user wants every move eased like the ukulele's. PROVISIONAL(kick-ramp): the consult gives a step.
     */
    public static float kickCurve(float tau, float start, float end) {
        if (tau <= start) {
            return 0.0F;
        }
        if (tau < start + 1.0F) {
            return smooth(tau - start);
        }
        return 1.0F - out3(ramp(tau, start + 1.0F, end));
    }

    /** Piecewise value: segment i runs {@code ts[i]} to {@code ts[i+1]}, {@code vs[i]} to {@code vs[i+1]} on ease {@code es[i]}; clamped outside. */
    public static float pw(float t, float[] ts, float[] vs, int[] es) {
        if (t <= ts[0]) {
            return vs[0];
        }
        for (int i = 0; i < es.length; i++) {
            if (t < ts[i + 1]) {
                return lerp(vs[i], vs[i + 1], ease(es[i], (t - ts[i]) / (ts[i + 1] - ts[i])));
            }
        }
        return vs[es.length];
    }

    // ---- keys (4.1, 4.3) ----

    /** Index into a key row. */
    public static final int GX = 0, GY = 1, GZ = 2, AX = 3, AY = 4, AZ = 5, EX = 6, EY = 7, EZ = 8, ITEM = 9, ARM = 10, ROLL = 11;
    /** Length of a key row. */
    public static final int KEY = 12;

    /**
     * K0, the carry key (consult section 4's opening): where Thaumaturge carries an off-hand wand. G (-0.56, -0.52, -0.72), A upright,
     * wand size 0.4, no arm (arm size 0; E far below, so the forearm rises into view with the first key).
     */
    // Look round 2 (2026-12-01): the first keys put the hand 0.74 ahead and its elbow point 0.30 ahead, so the forearm pointed at the eye
    // and left the view after a third of its length: only the band showed, an end-on stump. Now the hand is 0.9 ahead and the elbow
    // point out to the side, so the forearm crosses the view from its lower corner (half of it in view: sleeve, band, hand), and the
    // wand or staff stands off the forearm at the wrist. The ARM column is the arm's presence (0: below the view; any other value: in
    // the hand), its size is K1's.
    // Look round 3 (2026-12-01, the user: "the arm should come from the bottom of the screen in the corner instead of the side"): only
    // the elbow points (E) changed. They were 0.45 to 0.5 out to the side of the hand, so the forearm ran 21 to 38 degrees above the
    // picture's level and a staff's left by the side edge. Now E is under and behind the hand and only 0.08 to 0.3 to its side: the
    // forearm leaves by the bottom edge between 0.54 and 0.71 of the way to the left edge and stands 46 to 51 degrees on the picture.
    // A wand's forearm climbs (it is still 33 degrees off the wand); a staff's reaches forward nearly level, and it is the view's
    // depth that makes it rise from the bottom edge (34 degrees off the staff at the hold).
    // Look round 4 (2026-12-01, on Castle Lib's rig; the user on round 3: "the offhand arm should maybe be rotated inward a little
    // bit", "the wand positioning could use work so it doesn't look stretched"): the elbow points of the six arm keys are 0.06 further
    // out to the side, so the forearm heads further in towards the middle of the view; the wand's size at the thrust and the hold is
    // 0.66 (was 0.8: it doubled from the carry's 0.4) and 0.5 at the cock (was 0.6), and the grip and elbow point of K2 and K3 went
    // 0.1085 forward along the axis, so the tip is where it was and the arm reaches further out. The arm itself is no longer one box
    // stretched from the elbow point: OffhandWandFirstPerson draws it at its own length with an elbow and a wrist (the elbow point
    // now only gives the forearm's direction).
    // Look round 5 (2026-12-01, own view only; the council's ruling FPO-1 after the user called round 4's own view "cursed"): the
    // wand's four keys are one fixed corner frame, as the game's own hand is. The hold's tip is a constant on the picture, low and
    // left of the crosshair: 0.27 of the half width to the left and 0.28 of the half height under it, 15.5% of the picture's
    // width from the crosshair (the thrust's overshoot 15%, the cock 16%), so the crosshair stays clear at every pitch. The wand
    // lies along the look (it points at the crosshair and stops short of it), at size 0.6, the grip 1.0 ahead and the tip 1.7, so
    // it is not stretched by the view's depth. The first shot of this round had the tip at 11%: the keys' length factor was 0.775
    // and the drawn wand is 1.2 sizes from the grip to the tip (TUNE[T_WAND_LEN], measured from the harness probe). The arm is a stub at its own length: the elbow point is 0.52 from the grip (the arm's box, no stretch),
    // under it and a little out and nearer, so the hand, the band and a rim of sleeve stand in the picture (6 to 8 of the arm's
    // pixels) and the box leaves by the bottom edge 0.68 of the way to the side. No upper arm, no elbow, nothing from the model
    // seen from the eye. The staff's keys are round 4's (round 3's placement and the inward turn).
    public static final float[] K0 = {-0.56F, -0.52F, -0.72F, 0.0F, 1.0F, 0.0F, -0.704F, -0.875F, -0.375F, 0.4F, 0.0F, 35.0F};
    /** K0 for a staff: the same carry (4.3 recovers "S3 to K0"); only the size is the staff's 0.5. */
    public static final float[] S0 = {-0.56F, -0.52F, -0.72F, 0.0F, 1.0F, 0.0F, -0.70F, -0.84F, -0.21F, 0.5F, 0.0F, 35.0F};
    /** 4.1 K1 cock: the hand low and near, the wand nearly upright. */
    public static final float[] K1 = {-0.473F, -0.390F, -0.839F, 0.06F, 0.88F, -0.47F, -0.617F, -0.745F, -0.494F, 0.5F, 0.75F, 35.0F};
    /** 4.1 K2 thrust (overshoot, 0.06 past K3 along A). */
    public static final float[] K2 = {-0.584F, -0.352F, -1.049F, 0.025F, 0.028F, -0.999F, -0.790F, -0.646F, -0.678F, 0.60F, 0.75F, 35.0F};
    /** 4.1 K3 hold; tip (-0.566, -0.336, -1.706): on the picture 0.27 of the half width left of and 0.28 of the half height under the crosshair (round 5). */
    public static final float[] K3 = {-0.570F, -0.385F, -0.990F, 0.005F, 0.068F, -0.998F, -0.776F, -0.679F, -0.619F, 0.60F, 0.75F, 35.0F};
    /** 4.3 S1 lift: the staff upright and high, the hand drawn back. */
    public static final float[] S1 = {-0.44F, -0.25F, -0.80F, 0.02F, 0.97F, -0.24F, -0.64F, -0.57F, -0.29F, 0.5F, 0.75F, 35.0F};
    /** 4.3 S2 strike: the arm out, the head thrown forward and down by the wrist. */
    public static final float[] S2 = {-0.36F, -0.34F, -1.08F, 0.16F, 0.50F, -0.85F, -0.49F, -0.45F, -0.39F, 0.5F, 0.75F, 35.0F};
    /**
     * 4.3 S3 hold; head about (-0.30, 0.21, -1.50). The arm reaches out level, from under the view (the user, 2026-12-01: "outstretched,
     * angling the tip of the staff forward with its wrist / grip"; round 3: from the bottom edge, not the side): the staff stands about
     * 34 degrees off the forearm.
     */
    public static final float[] S3 = {-0.39F, -0.30F, -1.02F, 0.12F, 0.72F, -0.68F, -0.53F, -0.45F, -0.36F, 0.5F, 0.75F, 35.0F};

    /**
     * Tunables of the phases: [0] wand length factor (tip = G + L A, L = factor * size; 1.197 measured in look round 5 from the
     * harness probe, it was 0.775 and the drawn tip lay further out than the keys said), [1] staff length factor, [2] kick
     * distance back along A, [3] kick angle up (degrees), [4] charged kick distance, [5] charged kick angle, [6] flick of the
     * channel's release (degrees), [7] breathing amplitude (wand, blocks), [8] breathing period (wand, ticks), [9] breathing
     * amplitude (staff), [10] breathing period (staff), [11] breathing turn (degrees), [12] pulse shove (blocks), [13] pulse
     * ticks, [14] camera pitch of the instant wand (degrees), [15] of the staff (degrees, negative = down), [16] charged camera,
     * [17] channel camera roll (degrees), [18] channel zoom, [19] camera ease-in ticks.
     */
    public static final float[] TUNE = {1.197F, 1.42F, 0.04F, 4.0F, 0.08F, 8.0F, 6.0F, 0.006F, 40.0F, 0.008F, 50.0F, 0.5F, 0.015F,
            4.0F, 0.8F, -1.2F, 1.6F, 1.5F, 0.05F, 6.0F};
    public static final int T_WAND_LEN = 0, T_STAFF_LEN = 1, T_KICK_BACK = 2, T_KICK_DEG = 3, T_CKICK_BACK = 4, T_CKICK_DEG = 5,
            T_FLICK_DEG = 6, T_BREATH_W = 7, T_PERIOD_W = 8, T_BREATH_S = 9, T_PERIOD_S = 10, T_BREATH_DEG = 11, T_PULSE = 12,
            T_PULSE_TICKS = 13, T_CAM_WAND = 14, T_CAM_STAFF = 15, T_CAM_CHARGED = 16, T_CAM_ROLL = 17, T_CAM_ZOOM = 18,
            T_CAM_IN = 19;

    /** The wand: instant phase times, from the cast's first fx. */
    public static final float WAND_ANTICIPATION = 2.0F;
    /**
     * Phase times counted from the release (4.1 with its 2 ticks of anticipation removed): thrust end, recoil end, settle end,
     * hold end, recovery end; and the share of the recovery in which the axis leads (A upright at 16 of 12 to 19: 4 of 7).
     */
    public static final float[] WAND_REL = {2.0F, 3.0F, 7.0F, 10.0F, 17.0F};
    public static final float WAND_AXIS_LEAD = 4.0F / 7.0F;
    /** The staff: anticipation, and the times from the strike (release 3 to 5, settle to 11, hold to 14, recovery to 23). */
    public static final float STAFF_ANTICIPATION = 3.0F;
    public static final float[] STAFF_REL = {2.0F, 8.0F, 11.0F, 20.0F};
    /** The share of the staff's recovery in which the head (axis) leads. PROVISIONAL(staff-recovery): the consult says only "the head leads". */
    public static final float STAFF_AXIS_LEAD = 0.5F;
    /** The channel's entry: K0 to K1 until 2, K1 to K3 until 6. The recovery after a channel's release: 7 ticks. */
    public static final float CHANNEL_K1 = 2.0F, CHANNEL_K3 = 6.0F, CHANNEL_FLICK_TICKS = 2.0F, CHANNEL_RECOVERY = 7.0F;

    /** Kinds for {@link #firstPerson}. */
    public static final int WAND_INSTANT = 0, WAND_CHANNEL = 1, STAFF_INSTANT = 2, STAFF_CHANNEL = 3;

    /** One first-person frame: a key row plus the camera. Reused by the caller. */
    public static final class Out {
        /** G, A (unit), E, item size, arm size, roll (degrees): indexed by {@link #GX} and the rest. */
        public final float[] key = new float[KEY];
        public float camPitch, camRoll, camZoom;

        public void set(float[] row) {
            System.arraycopy(row, 0, key, 0, KEY);
        }

        public Out copyFrom(Out o) {
            System.arraycopy(o.key, 0, key, 0, KEY);
            camPitch = o.camPitch;
            camRoll = o.camRoll;
            camZoom = o.camZoom;
            return this;
        }
    }

    private static void normalize(float[] k) {
        float l = Mth.sqrt(k[AX] * k[AX] + k[AY] * k[AY] + k[AZ] * k[AZ]);
        if (l > 1.0E-6F) {
            k[AX] /= l;
            k[AY] /= l;
            k[AZ] /= l;
        }
    }

    /** Fills {@code out.key} with the blend of two keys: grip, elbow, sizes and roll by {@code uPos}, the axis by nlerp on {@code uAxis}. */
    private static void blend(Out out, float[] a, float[] b, float uPos, float uAxis) {
        float[] k = out.key;
        for (int i = 0; i < KEY; i++) {
            k[i] = lerp(a[i], b[i], (i >= AX && i <= AZ) ? uAxis : uPos);
        }
        // nlerp: the unit axes of both ends, lerped, renormalised
        float[] na = {a[AX], a[AY], a[AZ]};
        float[] nb = {b[AX], b[AY], b[AZ]};
        unit(na);
        unit(nb);
        for (int i = 0; i < 3; i++) {
            k[AX + i] = lerp(na[i], nb[i], uAxis);
        }
        normalize(k);
    }

    private static void unit(float[] v) {
        float l = Mth.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l > 1.0E-6F) {
            v[0] /= l;
            v[1] /= l;
            v[2] /= l;
        }
    }

    /** Turns the axis {@code deg} degrees upwards (towards +y, keeping its plane). */
    private static void turnUp(float[] k, float deg) {
        float ax = k[AX], ay = k[AY], az = k[AZ];
        float l = Mth.sqrt(ax * ax + ay * ay + az * az);
        ax /= l;
        ay /= l;
        az /= l;
        // up perpendicular to A
        float ux = -ay * ax, uy = 1.0F - ay * ay, uz = -ay * az;
        float ul = Mth.sqrt(ux * ux + uy * uy + uz * uz);
        if (ul < 1.0E-6F) {
            return;
        }
        float tan = (float) Math.tan(Math.toRadians(deg));
        k[AX] = ax + tan * ux / ul;
        k[AY] = ay + tan * uy / ul;
        k[AZ] = az + tan * uz / ul;
        normalize(k);
    }

    /** K4, the recoil: K3 with G moved {@code -d A}, A turned {@code deg} up (4.1: 0.04 and 4 degrees; charged: 0.08 and 8). */
    public static float[] kick(float[] k3, float back, float deg) {
        float[] k = k3.clone();
        normalize(k);
        k[GX] -= back * k[AX];
        k[GY] -= back * k[AY];
        k[GZ] -= back * k[AZ];
        turnUp(k, deg);
        return k;
    }

    /** The tip of a frame: G + L A, with L = {@code factor} times the item size. */
    public static void tip(float[] k, float factor, float[] dst) {
        float l = factor * k[ITEM];
        dst[0] = k[GX] + l * k[AX];
        dst[1] = k[GY] + l * k[AY];
        dst[2] = k[GZ] + l * k[AZ];
    }

    // ---- first person: the evaluator ----

    /**
     * The first-person frame of a cast, filled into {@code out}.
     *
     * @param kind          {@link #WAND_INSTANT}, {@link #WAND_CHANNEL}, {@link #STAFF_INSTANT} or {@link #STAFF_CHANNEL}
     * @param t             ticks since the cast's PREPARE, with the partial tick
     * @param tSinceRelease ticks since the channel's RELEASE; NaN or negative while it runs (channel kinds only)
     * @param tSincePulse   ticks since the last channel pulse; NaN when none (channel kinds only)
     * @param held          whether the channel is still held (channel kinds only)
     *
     * <p>A second cast during settle, hold or recovery: the caller copies the current frame ({@link Out#copyFrom}) and plays
     * {@link #releaseFrom} with the ticks since the restart, K1 skipped.
     */
    public static void firstPerson(Out out, int kind, float t, float tSinceRelease, float tSincePulse, boolean held) {
        boolean staff = kind == STAFF_INSTANT || kind == STAFF_CHANNEL;
        out.camPitch = 0.0F;
        out.camRoll = 0.0F;
        out.camZoom = 0.0F;
        if (kind == WAND_INSTANT) {
            if (t < WAND_ANTICIPATION) {
                blend(out, K0, K1, smooth(Math.max(t, 0.0F) / WAND_ANTICIPATION), smooth(Math.max(t, 0.0F) / WAND_ANTICIPATION));
            } else {
                releaseFrom(out, WAND_INSTANT, K1, t - WAND_ANTICIPATION, 1.0F);
            }
            return;
        }
        if (kind == STAFF_INSTANT) {
            if (t < STAFF_ANTICIPATION) {
                blend(out, S0, S1, smooth(Math.max(t, 0.0F) / STAFF_ANTICIPATION), smooth(Math.max(t, 0.0F) / STAFF_ANTICIPATION));
            } else {
                releaseFrom(out, STAFF_INSTANT, S1, t - STAFF_ANTICIPATION, 1.0F);
            }
            return;
        }
        boolean released = !held && tSinceRelease == tSinceRelease && tSinceRelease >= 0.0F;
        float tHold = released ? t - tSinceRelease : t;
        if (staff) {
            staffChannelHeld(out, tHold, released ? Float.NaN : tSincePulse);
        } else {
            wandChannelHeld(out, tHold, released ? Float.NaN : tSincePulse);
        }
        if (!released) {
            return;
        }
        float[] held0 = out.key.clone();
        float camRoll = out.camRoll, camZoom = out.camZoom;
        float[] rest = staff ? S0 : K0;
        float tau = tSinceRelease;
        float flickEnd = 0.0F;
        if (!staff) {
            float[] f = held0.clone();
            turnUp(f, TUNE[T_FLICK_DEG] * out3(ramp(tau, 0.0F, CHANNEL_FLICK_TICKS)));
            if (tau < CHANNEL_FLICK_TICKS) {
                out.set(f);
                out.camRoll = camRoll;
                out.camZoom = camZoom;
                return;
            }
            held0 = f;
            flickEnd = CHANNEL_FLICK_TICKS;
        }
        float dur = staff ? STAFF_REL[3] - STAFF_REL[2] : CHANNEL_RECOVERY;
        recover(out, held0, rest, tau - flickEnd, dur, staff ? STAFF_AXIS_LEAD : WAND_AXIS_LEAD);
        float fade = 1.0F - smooth(ramp(tau - flickEnd, 0.0F, dur));
        out.camRoll = camRoll * fade;
        out.camZoom = camZoom * fade;
    }

    private static void wandChannelHeld(Out out, float t, float tSincePulse) {
        float tt = Math.max(t, 0.0F);
        if (tt < CHANNEL_K1) {
            float u = smooth(tt / CHANNEL_K1);
            blend(out, K0, K1, u, u);
        } else if (tt < CHANNEL_K3) {
            float u = back((tt - CHANNEL_K1) / (CHANNEL_K3 - CHANNEL_K1));
            blend(out, K1, K3, u, u);
        } else {
            out.set(K3);
            normalize(out.key);
            breathe(out, tt - CHANNEL_K3, tSincePulse, TUNE[T_BREATH_W], TUNE[T_PERIOD_W]);
        }
        channelCamera(out, tt);
    }

    private static void staffChannelHeld(Out out, float t, float tSincePulse) {
        float tt = Math.max(t, 0.0F);
        float end = STAFF_ANTICIPATION + STAFF_REL[1];
        if (tt < STAFF_ANTICIPATION) {
            float u = smooth(tt / STAFF_ANTICIPATION);
            blend(out, S0, S1, u, u);
        } else if (tt < end) {
            releaseFrom(out, STAFF_INSTANT, S1, tt - STAFF_ANTICIPATION, 1.0F);
        } else {
            out.set(S3);
            normalize(out.key);
            breathe(out, tt - end, tSincePulse, TUNE[T_BREATH_S], TUNE[T_PERIOD_S]);
        }
        out.camZoom = 0.0F;
        out.camRoll = 0.0F;
    }

    /** 4.2 camera (U9): roll and zoom eased in over the first ticks. */
    private static void channelCamera(Out out, float t) {
        float e = smooth(ramp(t, 0.0F, TUNE[T_CAM_IN]));
        out.camRoll = TUNE[T_CAM_ROLL] * e;
        out.camZoom = TUNE[T_CAM_ZOOM] * e;
    }

    /**
     * Breathing and the pulse shove on a held key already in {@code out}: G moves {@code amp * sin(2 pi h / period)} in y and A
     * turns {@link #TUNE}[T_BREATH_DEG] degrees with it ({@code h} = ticks since the hold began, so the hold starts on the key); on a pulse G is shoved
     * back along -A and returns over the pulse ticks (out3).
     */
    private static void breathe(Out out, float h, float tSincePulse, float amp, float period) {
        float[] k = out.key;
        float s = (float) Math.sin(2.0 * Math.PI * h / period);
        k[GY] += amp * s;
        turnUp(k, TUNE[T_BREATH_DEG] * s);
        if (tSincePulse == tSincePulse && tSincePulse >= 0.0F && tSincePulse < TUNE[T_PULSE_TICKS]) {
            float shove = TUNE[T_PULSE] * (1.0F - out3(tSincePulse / TUNE[T_PULSE_TICKS]));
            k[GX] -= shove * k[AX];
            k[GY] -= shove * k[AY];
            k[GZ] -= shove * k[AZ];
        }
    }

    /**
     * 4.1 / 4.3 from the release on, from any start frame {@code from} (K1 / S1 for a first cast, the current frame for a second
     * cast, the charge's frame for a charged release). {@code tau}: ticks since the release. {@code kickScale} 1 for the normal
     * recoil, 2 for the charged release (kick doubled: 8 degrees, 0.08 A, camera 1.6).
     */
    public static void releaseFrom(Out out, int kind, float[] from, float tau, float kickScale) {
        boolean staff = kind == STAFF_INSTANT || kind == STAFF_CHANNEL;
        tau = Math.max(tau, 0.0F);
        out.camRoll = 0.0F;
        out.camZoom = 0.0F;
        out.camPitch = 0.0F;
        if (staff) {
            float u2 = STAFF_REL[0], u8 = STAFF_REL[1], u11 = STAFF_REL[2], u20 = STAFF_REL[3];
            if (tau < u2) {
                float u = in2(tau / u2);
                blend(out, from, S2, u, u);
            } else if (tau < u8) {
                float u = back((tau - u2) / (u8 - u2));
                blend(out, S2, S3, u, u);
                out.camPitch = TUNE[T_CAM_STAFF] * kickCurve(tau, u2, u8);
            } else if (tau < u11) {
                out.set(S3);
                normalize(out.key);
            } else {
                recover(out, S3, S0, Math.min(tau - u11, u20 - u11), u20 - u11, STAFF_AXIS_LEAD);
            }
            if (tau < u2) {
                out.camPitch = 0.0F;
            }
            return;
        }
        float[] r = WAND_REL;
        float[] k4 = kickScale > 1.0F ? kick(K3, TUNE[T_CKICK_BACK], TUNE[T_CKICK_DEG]) : kick(K3, TUNE[T_KICK_BACK], TUNE[T_KICK_DEG]);
        if (tau < r[0]) {
            float u = out3(tau / r[0]);
            blend(out, from, K2, u, u);
        } else if (tau < r[1]) {
            float u = out3((tau - r[0]) / (r[1] - r[0]));
            blend(out, K2, k4, u, u);
        } else if (tau < r[2]) {
            float u = smooth((tau - r[1]) / (r[2] - r[1]));
            blend(out, k4, K3, u, u);
        } else if (tau < r[3]) {
            out.set(K3);
            normalize(out.key);
        } else {
            recover(out, K3, K0, Math.min(tau - r[3], r[4] - r[3]), r[4] - r[3], WAND_AXIS_LEAD);
        }
        float cam = kickScale > 1.0F ? TUNE[T_CAM_CHARGED] : TUNE[T_CAM_WAND];
        out.camPitch = cam * kickCurve(tau, 0.0F, 5.0F);
    }

    /** 4.2's charged channel: K3 to K1 as the charge fills (0 to 1, {@code in2}); the hand creeps back. */
    public static void charge(Out out, float fill) {
        float u = in2(Mth.clamp(fill, 0.0F, 1.0F));
        blend(out, K3, K1, u, u);
        out.camPitch = 0.0F;
        out.camRoll = 0.0F;
        out.camZoom = 0.0F;
    }

    /** The recovery: the axis leads (reaches rest after {@code axisShare} of {@code dur}), the grip, elbow and sizes follow over all of it. */
    private static void recover(Out out, float[] from, float[] to, float tau, float dur, float axisShare) {
        float ug = smooth(ramp(tau, 0.0F, dur));
        float ua = smooth(ramp(tau, 0.0F, dur * axisShare));
        blend(out, from, to, ug, ua);
    }

    // ---- third person (5.1 to 5.3) ----

    /**
     * Third-person blend weights and angle offsets (model space, radians unless named). {@code turn} and {@code stride} are shares of
     * {@link OffhandWandStance#TUNE}[TURN] and [STRIDE]. The caller multiplies the sides ({@code side}) of {@code freeZ} and of yaws.
     */
    public static final class Third {
        /** 0 (arm down) to 1 (on the line): the casting arm's raise. */
        public float arm;
        /** Weight of the drawn-back pose (xRot = pitch - pi/2 + {@link #DRAW_X}, yaw + out * {@link #DRAW_YAW}) against the line. */
        public float draw;
        /** The wand's angle above the look, radians (30 degrees in the anticipation, swinging down to 0). */
        public float wandAbove;
        public float turn, stride;
        /** Rear leg's extra xRot, radians (weight on the rear leg). */
        public float rear;
        /** The body's lean towards the target, degrees. */
        public float lean;
        /** The free (main) arm: xRot and the magnitude of zRot (times side). */
        public float freeX, freeZ;
        /** The off arm's overshoot upwards (radians), the kick on xRot (negative), the flick up (radians), the arm's shudder on a pulse. */
        public float overshoot, kick, flick, shudder;
        /** The body's sway (the turn, radians) and the free arm's counter-sway. */
        public float sway, freeSway;
        /** Staff: the hand's xRot constant (to which the caller adds pitch*0.5), the staff's tilt from upright in degrees, its lift in pixels. */
        public float staffHandX, staffTilt, staffLift;
    }

    public static final float DRAW_X = 0.75F, DRAW_YAW = 0.35F, WAND_ABOVE = (float) Math.toRadians(30.0);

    private static void zero(Third o) {
        o.arm = o.draw = o.wandAbove = o.turn = o.stride = o.rear = o.lean = o.freeX = o.freeZ = 0.0F;
        o.overshoot = o.kick = o.flick = o.shudder = o.sway = o.freeSway = 0.0F;
        o.staffHandX = o.staffTilt = o.staffLift = 0.0F;
    }

    private static float[] A(float... v) {
        return v;
    }

    private static int[] E(int... v) {
        return v;
    }

    /** 5.1, tick table. Recovery: arm and free arm 12 to 17, legs and turn 14 to 19. */
    public static void wandInstant(Third o, float t) {
        zero(o);
        t = Math.max(t, 0.0F);
        float armDown = 1.0F - smooth(ramp(t, 12, 17));
        float legsDown = 1.0F - smooth(ramp(t, 14, 19));
        o.arm = smooth(ramp(t, 0, 2)) * armDown;
        o.draw = pw(t, A(0, 2, 4), A(0, 1, 0), E(SMOOTH, OUT3));
        o.wandAbove = WAND_ABOVE * o.draw;
        o.turn = pw(t, A(0, 2, 4, 9), A(0, 0.20F, 1.15F, 1.0F), E(SMOOTH, OUT3, SMOOTH)) * legsDown;
        o.stride = pw(t, A(2, 4, 9), A(0, 1.2F, 1.0F), E(OUT3, SMOOTH)) * legsDown;
        o.rear = pw(t, A(0, 2, 4), A(0, 0.10F, 0), E(SMOOTH, SMOOTH));
        o.lean = pw(t, A(2, 4, 9), A(0, 7, 5), E(OUT3, SMOOTH)) * legsDown;
        o.freeX = pw(t, A(0, 2, 4, 9), A(0, -0.20F, 0.60F, 0.45F), E(SMOOTH, OUT3, SMOOTH)) * armDown;
        o.freeZ = pw(t, A(2, 4, 9), A(0, 0.35F, 0.30F), E(OUT3, SMOOTH)) * armDown;
        o.overshoot = pw(t, A(2, 4, 9), A(0, 0.06F, 0), E(OUT3, SMOOTH));
        o.kick = -pw(t, A(2, 4, 9), A(0, 0.10F, 0), E(OUT3, SMOOTH));
    }

    /**
     * 5.2. In over 0 to 6 (no overshoot); held with a 40 tick sway of 0.02 rad, a 0.03 shudder on each pulse (4 ticks, out3), the free
     * arm moving 0.03 against the sway, the stride widening to 1.1 over the first 20 ticks of the hold; on release the tip flicks up
     * 0.10 rad over 2 ticks, then 5.1's recovery (arm and free arm 0 to 5, legs and turn 2 to 7 after the release).
     */
    public static void wandChannel(Third o, float t, float tSinceRelease, float tSincePulse, boolean held) {
        zero(o);
        t = Math.max(t, 0.0F);
        boolean released = !held && tSinceRelease == tSinceRelease && tSinceRelease >= 0.0F;
        float tHold = released ? t - tSinceRelease : t;
        float in = smooth(ramp(tHold, 0, 6));
        float h = Math.max(tHold - 6.0F, 0.0F);
        float sway = 0.02F * (float) Math.sin(2.0 * Math.PI * h / 40.0) * in;
        float armDown = 1.0F;
        float legsDown = 1.0F;
        if (released) {
            armDown = 1.0F - smooth(ramp(tSinceRelease, 0, 5));
            legsDown = 1.0F - smooth(ramp(tSinceRelease, 2, 7));
        }
        o.arm = in * armDown;
        o.draw = 1.0F - in;
        o.wandAbove = WAND_ABOVE * o.draw;
        o.turn = in * legsDown;
        o.stride = in * (1.0F + 0.10F * smooth(ramp(h, 0, 20))) * legsDown;
        o.lean = 5.0F * in * legsDown;
        o.freeX = 0.45F * in * armDown;
        o.freeZ = 0.30F * in * armDown;
        o.sway = sway * legsDown;
        o.freeSway = -0.03F * (sway / 0.02F) * armDown * (in > 0 ? 1.0F : 0.0F);
        if (!released && tSincePulse == tSincePulse && tSincePulse >= 0.0F && tSincePulse < 4.0F) {
            o.shudder = 0.03F * (1.0F - out3(tSincePulse / 4.0F));
        }
        if (released) {
            o.flick = 0.10F * (tSinceRelease < 2.0F ? out3(tSinceRelease / 2.0F) : 1.0F - smooth(ramp(tSinceRelease, 2, 7)));
        }
    }

    /**
     * 5.3, the staff: strike. Recovery times are PROVISIONAL(staff-recovery) (the consult gives 14 to 23 only: the staff upright first
     * 14 to 18, the arm and free arm 17 to 22, legs and turn last 19 to 23).
     */
    public static void staffInstant(Third o, float t) {
        zero(o);
        t = Math.max(t, 0.0F);
        float tiltDown = 1.0F - smooth(ramp(t, 14, 18));
        float armDown = 1.0F - smooth(ramp(t, 17, 22));
        float legsDown = 1.0F - smooth(ramp(t, 19, 23));
        o.arm = smooth(ramp(t, 0, 3)) * armDown;
        o.staffHandX = pw(t, A(0, 3, 5, 11), A(-1.60F, -1.60F, -1.15F, -1.25F), E(LIN, IN2, SMOOTH));
        o.staffTilt = pw(t, A(0, 3, 5, 11), A(0, 0, 45, 35), E(LIN, IN2, SMOOTH)) * tiltDown;
        o.staffLift = pw(t, A(0, 3, 5), A(0, 2, 0), E(SMOOTH, IN2));
        o.turn = pw(t, A(0, 3, 5), A(0, 0.3F, 1.0F), E(SMOOTH, IN2)) * legsDown;
        o.stride = pw(t, A(3, 5), A(0, 1.0F), E(IN2)) * legsDown;
        o.lean = pw(t, A(3, 5, 11), A(0, 8, 5), E(IN2, SMOOTH)) * legsDown;
        o.freeX = pw(t, A(0, 3, 5, 11), A(0, -0.10F, 0.55F, 0.45F), E(SMOOTH, IN2, SMOOTH)) * armDown;
        o.freeZ = pw(t, A(3, 5, 11), A(0, 0.35F, 0.30F), E(IN2, SMOOTH)) * armDown;
    }

    // ---- dual cast (4.4 timing, 5.4) ----

    /** Dual-cast timing and offsets (first person in blocks and degrees; third person in radians where named). */
    public static final class Dual {
        /** The bracelet hand's rise (0 below to 1 at H) and the caster's swing (0 the host's hold to 1 its line); both fall on parting. */
        public float bracelet, caster;
        /** The meeting light's size factor (swelling 1 to 1.3 over the tick before contact, shrinking to 1 over 3 ticks after; 1 otherwise). */
        public float light = 1.0F;
        /** The contact dip, 0 to 1 and back to 0 over 2 ticks: multiply by 0.01 (first person) or 0.04 rad (third). */
        public float dip;
        /** Held breathing, in phase for both hands: sin of the 40 tick period, -1 to 1 (0 before contact). */
        public float breath;
        /** Charged release: offset along the line in blocks (back 0.05, forward 0.10, settle), the third-person draw-back in radians, the camera kick in degrees. */
        public float along, back3, camKick;
    }

    /** The dual join: the tick the caster's tip meets the bracelet hand, and the length of the contact dip (a sin squared bell). */
    public static final float DUAL_CONTACT = 8.0F, DUAL_DIP_TICKS = 6.0F;

    /**
     * @param t        ticks since the cast's first fx
     * @param tCharged ticks since the charged release; NaN when none
     * @param tParting ticks since the parting began; NaN when none
     */
    public static void dual(Dual o, float t, float tCharged, float tParting) {
        t = Math.max(t, 0.0F);
        // Look round 2: every weight starts and ends at rest (the ukulele's rule). out3 on the bracelet hand started at full speed (the
        // "jump into the transition"), the two-tick dip read as a one-frame flicker, and the breath began at full speed.
        float c = DUAL_CONTACT;
        o.bracelet = smooth(ramp(t, 0, c - 1.0F));
        o.caster = smooth(ramp(t, 1, c));
        o.light = t < c ? lerp(1.0F, 1.3F, smooth(ramp(t, c - 3.0F, c))) : lerp(1.3F, 1.0F, smooth(ramp(t, c, c + 5.0F)));
        float ds = (float) Math.sin(Math.PI * ramp(t, c, c + DUAL_DIP_TICKS));
        o.dip = ds * ds;
        o.breath = t > c ? (float) Math.sin(2.0 * Math.PI * (t - c) / 40.0) * smooth(ramp(t, c, c + 10.0F)) : 0.0F;
        o.along = 0.0F;
        o.back3 = 0.0F;
        o.camKick = 0.0F;
        if (tCharged == tCharged && tCharged >= 0.0F) {
            o.along = pw(tCharged, A(0, 2, 4, 10), A(0, -0.05F, 0.05F, 0), E(SMOOTH, OUT3, SMOOTH));
            o.back3 = pw(tCharged, A(0, 2, 4), A(0, 0.08F, 0), E(SMOOTH, OUT3));
            o.camKick = pw(tCharged, A(2, 4, 10), A(0, TUNE[T_CAM_CHARGED], 0), E(OUT3, OUT3));
        }
        if (tParting == tParting && tParting >= 0.0F) {
            o.caster *= 1.0F - smooth(ramp(tParting, 0, 5));
            o.bracelet *= 1.0F - smooth(ramp(tParting, 2, 8));
        }
    }
}
