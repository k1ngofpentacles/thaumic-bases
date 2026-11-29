package dev.movingcastle.thaumicbases.client;

/**
 * Where the revolver's OBJ sits in every view (pure numbers, no client imports: tests and a future tool can read them). The original's
 * {@code RenderRevolver} chose them per 1.7.10 render type with its own base frames, which 1.21 does not have, so these are the same ideas in 1.21's frames and are
 * tuned by eye in the harness scene {@code tb_b9}.
 *
 * <p>A pose is applied in the frame whose origin is the middle of the item's unit cube (the BEWLR undoes vanilla's centring): translate by {@code (x, y, z)} blocks, rotate
 * Z, Y, X (degrees), scale by {@code scale} blocks per model unit, then move the model's {@code pivot} (model units) to the origin. The model is 11.4 units
 * long along -z (the muzzle at z = -10.8), about 4.7 high, handle at the origin end.
 */
public final class RevolverPose {
    /** The middle of the model's bounds: the pivot for views that show the whole gun. */
    public static final float[] CENTRE = {0.0F, 2.3F, -5.1F};
    /** The grip: the hand holds the gun here. */
    public static final float[] GRIP = {0.0F, 1.6F, -1.2F};

    /** One view: translation (blocks), rotation about Z, Y, X (degrees), scale (blocks per model unit), the model point that sits at the origin. */
    public record Pose(float x, float y, float z, float rz, float ry, float rx, float scale, float[] pivot) {
    }

    public static final Pose GUI = new Pose(0.0F, 0.0F, 0.0F, 0.0F, 135.0F, 25.0F, 0.09F, CENTRE);
    public static final Pose GROUND = new Pose(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.08F, CENTRE);
    public static final Pose FIXED = new Pose(0.0F, 0.0F, 0.0F, 0.0F, 90.0F, 0.0F, 0.075F, CENTRE);
    /** First person, standing: the gun forward from the hand, the muzzle turned a little toward the middle of the view (the original: yaw 45 of its frame). */
    public static final Pose FIRST_STANDING = new Pose(0.0F, 0.12F, 0.0F, 0.0F, 12.0F, -8.0F, 0.06F, GRIP);
    /** First person, sneaking (aiming): the gun comes up and in toward the crosshair, which the zoom has hidden. */
    public static final Pose FIRST_SNEAKING = new Pose(-0.30F, 0.22F, 0.15F, 0.0F, 3.0F, -3.0F, 0.06F, GRIP);
    /** Third person, any holder that is not a posed player (a zombie, an armour stand): the gun along the forearm (item -z), the muzzle a little above its line. */
    public static final Pose THIRD = new Pose(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 25.0F, 0.055F, new float[]{0.0F, 2.0F, -1.8F});

    /** The barrel eases to its target by this many degrees a client tick (the original's {@code renderedRotation}). */
    public static final float BARREL_STEP = 10.0F;
    /** The barrel's pivot offset: the chamber ring swings on a radius of 2.8 about (0, 2.9), the original's numbers. */
    public static final float BARREL_RADIUS = 2.8F;
    public static final float BARREL_HEIGHT = 2.9F;

    /** First person with a jar: the red pulse's period in ticks (alpha rises and falls over it). */
    public static final int PULSE_TICKS = 40;
    /** The pulse copy of the middle metal: scale 1.1, translated (-0.11, -0.25, 1.0) in model units (the original's). */
    public static final float PULSE_SCALE = 1.1F;
    public static final float[] PULSE_OFFSET = {-0.11F, -0.25F, 1.0F};

    // ---- Round 2 and 3 (user, 2026-11-29): in the hand, aiming, firing, from how a real revolver is held and behaves.
    //
    // GRIP. The web of the hand sits high on the backstrap, the fingers round the handle, so the fist closes just behind the cylinder with
    // the hammer over it; the barrel is in line with the forearm (the gun is centred on the hand, the bore a little above the forearm's
    // line). Standing, one hand, a low ready: the arm down and forward, the wrist cocked so the muzzle is ahead. Aiming (sneaking), the arm
    // is extended along the line of sight and, when the other hand is free, it comes up and cups the firing hand.
    // FIRING. The hammer falls; flash and smoke leave the muzzle and, sideways, the gap in front of the cylinder (RevolverBlast). The bore
    // is above the grip, so the gun turns up about the wrist (the muzzle flip) at once, peaking within a tick; the forearm is driven back
    // and up a moment later (peak near two ticks) and soaks it up; both come back over about six ticks, running a little past the aim
    // before they settle. Two hands damp it. Then the cylinder turns one chamber (the original's turning barrel, 4.5 ticks).

    /** Ticks the arm takes to come up to the aim and go back down (sneak pressed or released). */
    public static final float AIM_TICKS = 4.0F;
    /** The recoil is over by {@link #RECOIL_TICKS}; the wrist's flip peaks at {@link #FLIP_PEAK} ticks, the forearm's shove at {@link #SHOVE_PEAK}. */
    public static final float RECOIL_TICKS = 10.0F;
    public static final float FLIP_PEAK = 1.0F, SHOVE_PEAK = 2.0F;
    /** The recoil starts this long after the shot is seen: particles first show on the tick after they are made, and the flash comes first. */
    public static final float RECOIL_DELAY = 1.0F;
    /** A second hand on the gun takes this share of the recoil off. */
    public static final float TWO_HAND_DAMP = 0.3F;

    /**
     * First person. The hand's middle in view space (blocks; x right, y up, -z ahead, mirrored for a left hand), the gun's yaw (toward the
     * middle of the view) and pitch (muzzle up) in degrees, its roll, the scale, and where the elbow is relative to the hand: back along the gun's
     * line, out to the side and down (the forearm lies on the gun's line, as the wrist is straight).
     */
    public record FirstView(float x, float y, float z, float yaw, float pitch, float roll, float scale, float elbowBack, float elbowOut,
                            float elbowDrop) {
        public FirstView lerp(FirstView to, float t) {
            return new FirstView(m(x, to.x, t), m(y, to.y, t), m(z, to.z, t), m(yaw, to.yaw, t), m(pitch, to.pitch, t), m(roll, to.roll, t),
                    m(scale, to.scale, t), m(elbowBack, to.elbowBack, t), m(elbowOut, to.elbowOut, t), m(elbowDrop, to.elbowDrop, t));
        }

        private static float m(float a, float b, float t) {
            return a + (b - a) * t;
        }
    }

    /** Standing: the arm low and to the right as a held item, the gun forward and a little up. */
    public static final FirstView HAND_STANDING = new FirstView(0.40F, -0.33F, -0.60F, 6.0F, 6.0F, 0.0F, 0.06F, 0.60F, 0.10F, 0.24F);
    /** Aiming (sneaking): the arm up and in, the muzzle to the middle of the view. */
    public static final FirstView HAND_AIMING = new FirstView(0.10F, -0.26F, -0.56F, 2.5F, 5.0F, 0.0F, 0.075F, 0.45F, 0.10F, 0.30F);
    /**
     * First person: the model point in the middle of the fist (up the swept handle from {@link #GRIP}, so the fist closes just behind the cylinder, the
     * hammer shows over it and the foot of the handle is inside the forearm), and the size of the drawn forearm against the game's own.
     */
    public static final float[] FIRST_GRIP = {0.0F, 2.4F, -2.2F};
    public static final float FIRST_ARM_SIZE = 0.8F;
    /**
     * First person: after an item change the game's lowering and raising of the hand is followed for this many ticks; otherwise it is
     * ignored, because the game also drops the hand on every use of an item, which made a shot read as a re-equip.
     */
    public static final float EQUIP_TICKS = 8.0F;
    /** The recoil in first person: the wrist's flip (degrees of muzzle up), and the forearm's shove: degrees up, blocks back and up. */
    public static final float KICK_PITCH = 24.0F, SHOVE_PITCH = 7.0F, KICK_BACK = 0.09F, KICK_LIFT = 0.045F;
    /**
     * First person, the other hand when aiming with it free: where its middle is from the firing hand (to the other side, down, toward the
     * viewer; blocks) and where its elbow is from there (to the other side, down, toward the viewer).
     */
    public static final float[] SUPPORT_HAND = {0.07F, -0.07F, 0.02F, 0.30F, -0.42F, 0.34F};
    /** Melee swing (the arm moves forward and the muzzle down) at its peak, blocks and degrees. */
    public static final float JAB_FORWARD = 0.22F, JAB_PITCH = -22.0F;

    /** Third person arm (radians of the model's arm pitch, 0 hanging, -pi/2 straight ahead): the low ready, and the kick of a shot. */
    public static final float THIRD_STANDING_PITCH = -0.75F;
    public static final float THIRD_KICK_PITCH = -0.16F;
    /**
     * Third person, aiming: the shoulders are below the eyes, so the arm is raised this much (radians) above the line of the look to bring the
     * gun up to the face, and the wrist is bent down by as much so the barrel stays on that line.
     */
    public static final float THIRD_AIM_RAISE = 0.22F;
    /** Third person, aiming with the other hand free: the firing arm turns in by this much (radians) so the two hands meet in front of the face. */
    public static final float THIRD_TWO_HAND_YAW = 0.42F;
    /**
     * Third person: the wrist, in degrees of muzzle above the forearm's line. Standing, the arm hangs forward and the wrist is cocked so the
     * muzzle is ahead; aiming, the wrist is straight and the gun runs along the arm; a shot flips the muzzle up.
     */
    public static final float THIRD_WRIST_STANDING = 30.0F, THIRD_WRIST_KICK = 26.0F;
    /** Third person: the gun along the forearm (the hand layer's frame has the forearm along item -z). */
    public static final Pose THIRD_ALIGNED = new Pose(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.055F, new float[]{0.0F, 2.0F, -1.8F});

    private RevolverPose() {
    }

    /**
     * The wrist's flip (1 at its peak) {@code t} ticks after a shot: up within {@link #FLIP_PEAK}, back by about four ticks, a little
     * below the line (the hand pulling the muzzle back down) and settled by {@link #RECOIL_TICKS}.
     */
    public static float flip(float t) {
        return recoil(t, FLIP_PEAK, 1.6F, 0.55F);
    }

    /** The forearm's shove back and up, later and slower than the flip. */
    public static float shove(float t) {
        return recoil(t, SHOVE_PEAK, 2.0F, 0.4F);
    }

    /** The larger of the two, 0 to 1: "a shot is being absorbed" (for anything that only needs to know that). */
    public static float kick(float t) {
        return Math.max(0.0F, Math.max(flip(t), shove(t)));
    }

    private static float recoil(float t, float peak, float decay, float swing) {
        if (t < 0.0F || t >= RECOIL_TICKS) {
            return 0.0F;
        }
        if (t < peak) {
            float x = 1.0F - t / peak;
            return 1.0F - x * x;
        }
        float fade = 1.0F - (t - peak) / (RECOIL_TICKS - peak);   // brings the tail exactly to rest at the end
        return (float) (Math.exp(-(t - peak) / decay) * Math.cos(swing * (t - peak))) * Math.min(1.0F, fade * 3.0F);
    }

    /** The pulse's alpha at a tick: a triangle from 0 up to 1 and back over {@link #PULSE_TICKS}. */
    public static float pulseAlpha(float ticks) {
        float t = (ticks % PULSE_TICKS) / (PULSE_TICKS / 2.0F);
        return t > 1.0F ? 2.0F - t : t;
    }

    /** Eases the drawn angle toward the target: +10 degrees a tick, never past it; a target behind snaps (a wrap or another revolver). */
    public static float ease(float rendered, float target, float ticks) {
        if (rendered > target) {
            return target;
        }
        return Math.min(target, rendered + BARREL_STEP * ticks);
    }
}
