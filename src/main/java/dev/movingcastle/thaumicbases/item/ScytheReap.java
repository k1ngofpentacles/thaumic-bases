package dev.movingcastle.thaumicbases.item;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The scythe's carry and its reaping stroke, as pure curves of time in ticks (no client classes, so tests can read them). Ours: the
 * original only had static per-view transforms and the vanilla swing (user, 2026-11-29: a real scythe held as a reaper holds it, and
 * "a reaping swing for both first and third person").
 * <p>
 * <b>The carry:</b> the shaft near upright in front of the holding shoulder, gripped in its lower part, its foot just off the ground;
 * the blade above the head, pointing ahead, its edge down and back.
 * <p>
 * <b>The stroke</b> ({@link #LENGTH} ticks, longer than the game's six-tick swing, so the client times it itself):
 * the holder turns away to the holding side and lays the scythe down and out to that side, both hands at the foot of the shaft and the
 * blade flat and low, pointing ahead of the turn; then the body turns back through and the blade sweeps a low arc across the front,
 * the other hand letting go as the holding arm carries it out to the far side; then the scythe is stood back up into the carry.
 * <p>
 * Everything is given for a right hand in a space with x to the holding side, y up and -z ahead; {@link Pose#frame} mirrors it for a
 * left hand. A scythe pose is: where the holding hand is, how the scythe is turned (yaw: the shaft's heading, positive away from the
 * holding side; tilt: how far the shaft leans over from upright, 90 is level; roll: the blade about the shaft, 0 is ahead of an
 * upright shaft, 90 is flat to the far side of a lowered one), and how far up the shaft the hand grips.
 */
public final class ScytheReap {
    /** Ticks of the whole stroke; a new swing may start a new stroke from {@link #RESTART}; it is blended in over {@link #BLEND}. */
    public static final float LENGTH = 18.0F, RESTART = 10.0F, BLEND = 3.0F;

    /** The sprite (32 x 32, one model unit): the middle of the shaft, its foot, and the model's thickness. */
    static final float SHAFT_X = 15.0F / 32.0F, FOOT_Y = 1.0F / 32.0F;

    /** Third person: size of the model in player-model blocks (16 pixels), so the shaft is 37.5 pixels long, and its thickness. */
    public static final float THIRD_SCALE = 2.5F, THIRD_THICK = 0.8F;
    /** Third person, pixels of the player model: the shoulder joint of the holding arm (y up from the neck) and the arm's reach. */
    static final float SHOULDER_X = 6.0F, SHOULDER_Y = -2.0F, REACH = 9.5F;
    /** How far below the holding hand, along the shaft, the other hand closes (pixels). */
    public static final float OTHER_HAND = 3.0F;

    /**
     * Third person, in the space of the player's body (it turns with the twist). Rows: tick; hand x, y, z (pixels, before the reach of
     * the arm is applied); yaw, tilt, roll (degrees); the body's twist to the holding side (radians); the grip above the shaft's foot
     * (pixels); how much the other hand is on the shaft.
     */
    static final float[][] THIRD = {
            {0.0F, 4.0F, -9.5F, -4.5F, 0.0F, 6.0F, 0.0F, 0.00F, 11.0F, 0.0F},
            {4.0F, 2.5F, -8.0F, -5.0F, -88.0F, 106.0F, 90.0F, 0.65F, 4.0F, 1.0F},
            {6.5F, 1.5F, -8.5F, -5.3F, -45.0F, 108.0F, 92.0F, -0.20F, 4.0F, 1.0F},
            {9.0F, -0.5F, -8.5F, -6.0F, 40.0F, 104.0F, 98.0F, -0.70F, 4.0F, 0.0F},
            {LENGTH, 4.0F, -9.5F, -4.5F, 0.0F, 6.0F, 0.0F, 0.00F, 11.0F, 0.0F}};
    /**
     * First person, view space in blocks. The first and last rows are the resting view (the item model's first-person display
     * transform, tools/gen_b7.py: its numbers are {@link #FIRST_REST}); the stroke is raised to waist height so it crosses the view.
     * Rows: tick; x, y, z of the gripped point; yaw, tilt, roll.
     */
    static final float[][] FIRST = {
            {0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 25.0F, 0.0F},
            {4.0F, 0.72F, -0.44F, -0.50F, -80.0F, 95.0F, 85.0F},
            {6.5F, 0.40F, -0.40F, -0.68F, -15.0F, 93.0F, 92.0F},
            {9.0F, -0.12F, -0.42F, -0.70F, 55.0F, 94.0F, 98.0F},
            {LENGTH, 0.0F, 0.0F, 0.0F, 0.0F, 25.0F, 0.0F}};
    /**
     * The resting first-person view, right hand: the game's place for a held item, then the model's display translation (sixteenths),
     * its turn about z (after the quarter turn about y that points the blade ahead) and its scale. Must equal SCYTHE_DISPLAY's
     * firstperson_righthand in tools/gen_b7.py.
     */
    static final float[] FIRST_REST = {0.56F, -0.52F, -0.72F, /* translation */ -1.0F, 3.0F, 1.13F, /* scale x, y */ 1.5F, 1.5F};
    /** The point of the shaft the first-person stroke is described by (model units above the foot). */
    static final float FIRST_GRIP = 0.37F;

    /** How each part of the stroke is paced: the wind-up eases in and out, the sweep speeds up and then runs out, the return eases. */
    private static final int[] PACE = {0, 1, 2, 0};

    static {
        Vector3f rest = firstRestGrip();
        for (int row : new int[]{0, FIRST.length - 1}) {
            FIRST[row][1] = rest.x;
            FIRST[row][2] = rest.y;
            FIRST[row][3] = rest.z;
        }
    }

    private ScytheReap() {
    }

    /** One pose of the scythe (see the class comment). {@code hand} is in pixels in third person, blocks in first. */
    public static final class Pose {
        public final Vector3f hand = new Vector3f();
        /** Yaw, tilt and roll as one turn (right hand), without the quarter turn that points the sprite's blade ahead. */
        public final Quaternionf turn = new Quaternionf();
        public float twist, grip, two;

        Pose set(float[] row) {
            this.hand.set(row[1], row[2], row[3]);
            this.turn.identity().rotateY((float) Math.toRadians(row[4])).rotateX((float) Math.toRadians(-row[5]))
                    .rotateY((float) Math.toRadians(row[6]));
            if (row.length > 7) {
                this.twist = row[7];
                this.grip = row[8];
                this.two = row[9];
            }
            return this;
        }

        Pose mix(Pose to, float f) {
            this.hand.lerp(to.hand, f);
            this.turn.slerp(to.turn, f);
            this.twist += (to.twist - this.twist) * f;
            this.grip += (to.grip - this.grip) * f;
            this.two += (to.two - this.two) * f;
            return this;
        }

        /** The turn for a hand: {@code side} 1 right, -1 left (mirrored). */
        public Quaternionf turn(float side) {
            return side > 0.0F ? new Quaternionf(this.turn) : new Quaternionf(this.turn.x, -this.turn.y, -this.turn.z, this.turn.w);
        }

        /** The shaft's direction, foot to head. */
        public Vector3f shaft(float side) {
            return turn(side).transform(new Vector3f(0.0F, 1.0F, 0.0F));
        }

        /**
         * Third person: the item model (centred, as the item renderer draws it with no display transform) to the body's space, in
         * player-model blocks with y up and -z ahead. The gripped point of the shaft is in the holding hand.
         */
        public Matrix4f frame(float side) {
            return new Matrix4f()
                    .translate(side * this.hand.x / 16.0F, this.hand.y / 16.0F, this.hand.z / 16.0F)
                    .rotate(turn(side))
                    .rotateY((float) (Math.PI / 2.0D))
                    .scale(THIRD_SCALE, THIRD_SCALE, THIRD_SCALE * THIRD_THICK)
                    .translate(0.5F - SHAFT_X, 0.5F - FOOT_Y - this.grip / (16.0F * THIRD_SCALE), 0.0F);
        }
    }

    /**
     * Third person at {@code time} ticks into the stroke (below 0 or past the end: the carry). The hand is put at the arm's reach
     * from the shoulder, so the fist closes on the shaft.
     */
    public static Pose third(float time) {
        Pose pose = sample(THIRD, time);
        Vector3f arm = new Vector3f(pose.hand).sub(SHOULDER_X, SHOULDER_Y, 0.0F);
        pose.hand.set(SHOULDER_X, SHOULDER_Y, 0.0F).add(arm.normalize(REACH));
        return pose;
    }

    /** Third person, a stroke that began while the last one was still at {@code from} ticks: blended in over {@link #BLEND}. */
    public static Pose third(float time, float from) {
        Pose pose = third(time);
        return from < 0.0F || time >= BLEND ? pose : third(from).mix(pose, ease(time / BLEND));
    }

    /**
     * First person: what moves the resting view to the view at {@code time} (view space, blocks; identity outside the stroke).
     * {@code from} as for {@link #third(float, float)}, or below 0.
     */
    public static Matrix4f first(float time, float from, float side) {
        Pose rest = new Pose().set(FIRST[0]);
        Pose pose = sample(FIRST, time);
        if (from >= 0.0F && time < BLEND) {
            pose = sample(FIRST, from).mix(pose, ease(time / BLEND));
        }
        return new Matrix4f()
                .translate(side * pose.hand.x, pose.hand.y, pose.hand.z)
                .rotate(pose.turn(side))
                .rotate(rest.turn(side).conjugate())
                .translate(-side * rest.hand.x, -rest.hand.y, -rest.hand.z);
    }

    /** Where the gripped point of the shaft is in the resting first-person view (right hand). */
    static Vector3f firstRestGrip() {
        float[] r = FIRST_REST;
        Vector3f point = new Vector3f((SHAFT_X - 0.5F) * r[6], (FOOT_Y + FIRST_GRIP - 0.5F) * r[7], 0.0F);
        point.rotateZ((float) Math.toRadians(-FIRST[0][5])).rotateY((float) (Math.PI / 2.0D));
        return point.add(r[0] + r[3] / 16.0F, r[1] + r[4] / 16.0F, r[2] + r[5] / 16.0F);
    }

    static Pose sample(float[][] keys, float time) {
        if (!(time > 0.0F) || time >= keys[keys.length - 1][0]) {
            return new Pose().set(keys[0]);
        }
        int k = 1;
        while (time > keys[k][0]) {
            k++;
        }
        float f = (time - keys[k - 1][0]) / (keys[k][0] - keys[k - 1][0]);
        int pace = PACE[k - 1];
        f = pace == 1 ? f * f : pace == 2 ? 1.0F - (1.0F - f) * (1.0F - f) : ease(f);
        return new Pose().set(keys[k - 1]).mix(new Pose().set(keys[k]), f);
    }

    static float ease(float t) {
        return t * t * (3.0F - 2.0F * t);
    }
}
