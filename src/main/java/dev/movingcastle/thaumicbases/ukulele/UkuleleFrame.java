package dev.movingcastle.thaumicbases.ukulele;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where a played ukulele is on its player's body: the one set of numbers behind the third-person pose
 * ({@code client/UkuleleArmPose}, {@code client/UkuleleBodyLayer}) and the headstock point a graft cast leaves from. Pure (no client
 * classes, no state), so the server can ask for the headstock tip of the same pose every client draws.
 * <p>
 * The instrument lies across the chest, its body at the hip of the strumming arm, the neck out to the other side and up. While a graft
 * is cast ("aim" 0 to 1) the fretting hand swings the neck part of the way towards where the player looks, the body of the instrument
 * staying at the hip: the headstock points the cast.
 */
public final class UkuleleFrame {
    /** Blocks per model unit, third person (the instrument is 6.3 units long: a little over a block). */
    public static final float SCALE = 0.17F;
    /** The model point that is placed: the middle of the instrument's body (OBJ units; the neck runs to -z, the strings face +y). */
    public static final float MID_X = 0.5F, MID_Y = 0.8F, MID_Z = 1.8F;
    /** Model points: the end of the headstock (where a graft cast leaves), and the strings over the sound hole. */
    public static final float TIP_X = 0.5F, TIP_Y = 1.16F, TIP_Z = -2.95F;
    public static final float HOLE_X = 0.5F, HOLE_Y = 1.14F, HOLE_Z = 1.5F;
    /**
     * Body space of the player model, in pixels (x to the player's left, y down from the neck, -z ahead), for a right arm that strums;
     * mirrored in x for the left. Where the middle of the instrument's body is, which way the neck runs, which way the strings face.
     */
    private static final float AT_X = -3.2F, AT_Y = 10.0F, AT_Z = -4.2F;
    private static final float NECK_X = 0.90F, NECK_Y = -0.26F, NECK_Z = -0.20F;
    private static final float FACE_X = 0.0F, FACE_Y = -0.30F, FACE_Z = -1.0F;
    /**
     * Aiming. How far the arms turn the neck from its playing line towards straight ahead (0 = the arms do not move it, 1 = the neck
     * points straight ahead of the chest); the rest of the way to the look is the body's turn. The look's pitch that the neck
     * follows at most (radians); how far the instrument comes up and across
     * towards the fretting shoulder so that hand still reaches the neck (pixels); and how far the fretting hand slides back along the
     * neck towards the body (model units). PROVISIONAL(L2-swing): the user picks the swing from shots.
     */
    public static final float AIM_SWING = 0.30F;
    private static final float AIM_PITCH_MAX = 0.87F;
    private static final float AIM_SHIFT_X = 1.5F, AIM_SHIFT_Y = -1.5F;
    public static final float AIM_FRET_SLIDE = 1.0F;
    /** The player model is drawn at this size (PlayerRenderer.scale), its neck 24 pixels above the feet. */
    private static final float MODEL_SCALE = 0.9375F;

    private UkuleleFrame() {
    }

    /** A turn that takes the model's axes to: -z along {@code neck}, +y towards {@code face} (made square to the neck). */
    public static Quaternionf turn(float neckX, float neckY, float neckZ, float faceX, float faceY, float faceZ) {
        Vector3f z = new Vector3f(-neckX, -neckY, -neckZ).normalize();
        Vector3f y = new Vector3f(faceX, faceY, faceZ);
        y.sub(new Vector3f(z).mul(y.dot(z))).normalize();
        Vector3f x = new Vector3f(y).cross(z);
        return new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
    }

    /** The playing frame, not aiming. */
    public static Matrix4f third(float side) {
        return third(side, 0.0F, 0.0F, AIM_SWING);
    }

    /**
     * OBJ coordinates of the instrument to the player's body space, in blocks. {@code side} is 1 for a strumming right arm, -1 for a
     * left; {@code aim} 0 to 1 is how far the aiming pose has come up; {@code pitch} is the look's pitch in radians (down is positive,
     * as {@code head.xRot}); {@code swing} is {@link #AIM_SWING} (a parameter so candidates can be compared).
     * <p>
     * Fully aimed, the neck lies {@link #neckYaw} to the side of straight ahead and at the look's pitch: the model is then turned by
     * that angle (render only, {@code client/UkuleleArmPose}), so the headstock points exactly where the player looks.
     */
    public static Matrix4f third(float side, float aim, float pitch, float swing) {
        float nx = NECK_X, ny = NECK_Y, nz = NECK_Z;
        float ax = AT_X, ay = AT_Y;
        if (aim > 0.0F) {
            float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
            nx /= length;
            ny /= length;
            nz /= length;
            float yaw = neckYaw(1.0F, swing);
            float p = Mth.clamp(pitch, -AIM_PITCH_MAX, AIM_PITCH_MAX);
            float cos = Mth.cos(p);
            nx = Mth.lerp(aim, nx, Mth.sin(yaw) * cos);
            ny = Mth.lerp(aim, ny, Mth.sin(p));
            nz = Mth.lerp(aim, nz, -Mth.cos(yaw) * cos);
            float shift = aim * Math.min(1.0F, swing / 0.3F);
            ax += AIM_SHIFT_X * shift;
            ay += AIM_SHIFT_Y * shift;
        }
        return new Matrix4f()
                .translate(side * ax / 16.0F, ay / 16.0F, AT_Z / 16.0F)
                .rotate(turn(side * nx, ny, nz, side * FACE_X, FACE_Y, FACE_Z))
                .scale(SCALE)
                .translate(-MID_X, -MID_Y, -MID_Z);
    }

    /**
     * The angle (radians) between straight ahead of the body and the fully aimed neck, seen from above: positive when the neck is
     * to the player's left (a strumming right arm). The neck's playing line turned {@code swing} of the way towards straight ahead.
     */
    public static float neckYaw(float side, float swing) {
        float length = Mth.sqrt(NECK_X * NECK_X + NECK_Y * NECK_Y + NECK_Z * NECK_Z);
        float x = NECK_X / length * (1.0F - swing);
        float z = NECK_Z / length * (1.0F - swing) - swing;
        return side * (float) Mth.atan2(x, -z);
    }

    /**
     * The end of the headstock in the world for the pose a graft is cast in: fully aimed, the body turned so the neck lies along the
     * look. From the position, the look's yaw and pitch and the main arm only (no body yaw, no model), so the server and every client
     * agree. Sneaking is not followed (the point is a few pixels high then). Cheap: one small matrix, no state.
     */
    public static Vec3 tip(LivingEntity entity, float partialTick) {
        float side = entity.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float pitch = entity.getViewXRot(partialTick) * Mth.DEG_TO_RAD;
        Vector3f p = third(side, 1.0F, pitch, AIM_SWING).transformPosition(new Vector3f(TIP_X, TIP_Y, TIP_Z));
        // the body is turned so that the neck (neckYaw to the left of the body's front) lies along the look
        float yaw = entity.getViewYRot(partialTick) * Mth.DEG_TO_RAD + neckYaw(side, AIM_SWING);
        float sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        // body space (blocks): x to the left, y down from the neck, -z ahead
        double left = p.x * MODEL_SCALE, up = (1.5F - p.y) * MODEL_SCALE, ahead = -p.z * MODEL_SCALE;
        return entity.getPosition(partialTick).add(cos * left - sin * ahead, up, sin * left + cos * ahead);
    }
}
