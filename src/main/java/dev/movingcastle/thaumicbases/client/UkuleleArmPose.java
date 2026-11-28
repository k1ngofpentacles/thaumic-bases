package dev.movingcastle.thaumicbases.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Third person: a player playing a ukulele holds it across the chest, the body of the instrument at the hip of the strumming arm and
 * the neck out to the other side and up. The other hand is on the neck and moves with the chords; the strumming hand swings over the
 * strings ({@link UkuleleStrum}). A {@link HumanoidModel.ArmPose} added through {@code META-INF/enumextensions.json}, chosen by the
 * item's client extension ({@code TBClient}), so it holds for every player a client sees.
 * <p>
 * The instrument is drawn by {@link UkuleleBodyLayer} in {@link #frame}, and both hands aim at points of that same frame, so the
 * hands stay on the instrument whatever the constants are.
 */
public final class UkuleleArmPose {
    public static final EnumProxy<HumanoidModel.ArmPose> PLAY = new EnumProxy<>(HumanoidModel.ArmPose.class,
            true, (IArmPoseTransformer) UkuleleArmPose::apply);

    /** Blocks per model unit, third person (the instrument is 6.3 units long: a little over a block). */
    public static final float SCALE = 0.17F;
    /** The model point that is placed: the middle of the instrument's body (OBJ units; the neck runs to -z, the strings face +y). */
    static final float MID_X = 0.5F, MID_Y = 0.8F, MID_Z = 1.8F;
    /**
     * Body space of the player model, in pixels (x to the player's left, y down from the neck, -z ahead), for a right arm that strums;
     * mirrored in x for the left. Where the middle of the instrument's body is, which way the neck runs, which way the strings face.
     */
    private static final float AT_X = -3.2F, AT_Y = 10.0F, AT_Z = -4.2F;
    private static final float NECK_X = 0.90F, NECK_Y = -0.26F, NECK_Z = -0.20F;
    private static final float FACE_X = 0.0F, FACE_Y = -0.30F, FACE_Z = -1.0F;
    /** Model points the hands go to: under the neck, and over the strings where the neck meets the body. */
    static final float FRET_Y = 0.9F, FRET_Z = -1.9F, STRUM_Y = 1.45F, STRUM_Z = 1.1F;
    /** How far the strumming hand travels across the strings each way (model units). */
    static final float STRUM_REACH = 1.0F;

    /** Set while first person draws its own arms: the pose must not turn the arm models then. */
    static boolean suppressed;

    private UkuleleArmPose() {
    }

    /** A turn that takes the model's axes to: -z along {@code neck}, +y towards {@code face} (made square to the neck). */
    static Quaternionf turn(float neckX, float neckY, float neckZ, float faceX, float faceY, float faceZ) {
        Vector3f z = new Vector3f(-neckX, -neckY, -neckZ).normalize();
        Vector3f y = new Vector3f(faceX, faceY, faceZ);
        y.sub(new Vector3f(z).mul(y.dot(z))).normalize();
        Vector3f x = new Vector3f(y).cross(z);
        return new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
    }

    /** OBJ coordinates of the instrument to the player's body space, in blocks. {@code side} is 1 for a strumming right arm, -1 for a left. */
    static Matrix4f frame(float side) {
        return new Matrix4f()
                .translate(side * AT_X / 16.0F, AT_Y / 16.0F, AT_Z / 16.0F)
                .rotate(turn(side * NECK_X, NECK_Y, NECK_Z, side * FACE_X, FACE_Y, FACE_Z))
                .scale(SCALE)
                .translate(-MID_X, -MID_Y, -MID_Z);
    }

    private static void apply(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        if (suppressed) {
            return;
        }
        float time = UkuleleStrum.time(entity);
        float up = UkuleleStrum.raise(time);
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        Matrix4f frame = frame(side);
        Vector3f strum = frame.transformPosition(new Vector3f(MID_X + UkuleleStrum.strum(time) * STRUM_REACH, STRUM_Y, STRUM_Z)).mul(16.0F);
        Vector3f fret = frame.transformPosition(new Vector3f(MID_X, FRET_Y, FRET_Z + UkuleleStrum.fret(time))).mul(16.0F);
        ModelPart strumArm = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        ModelPart fretArm = arm == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
        aim(strumArm, -side, strum, model.crouching, up);
        aim(fretArm, side, fret, model.crouching, up);
    }

    /**
     * Turns an arm so its hand is on {@code target} (body space, pixels). {@code armSide} is -1 for the right arm (at x -5), 1 for the
     * left. When the player sneaks the body leans (the instrument with it) and the model lowers the arms and adds 0.4 to their pitch
     * after the pose, which is taken off here.
     */
    private static void aim(ModelPart part, float armSide, Vector3f target, boolean crouching, float up) {
        float x = target.x, y = target.y, z = target.z;
        float pivotY = 2.0F;
        if (crouching) {
            float cos = Mth.cos(0.5F), sin = Mth.sin(0.5F);
            float leanY = y * cos - z * sin + 3.2F;
            z = y * sin + z * cos;
            y = leanY;
            pivotY = 5.2F;
        }
        // the hand's middle is one pixel outside the line through the shoulder joint
        float dx = x - armSide * 6.0F, dy = y - pivotY, dz = z;
        float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-3F) {
            return;
        }
        dx /= length;
        dy /= length;
        dz /= length;
        float sin = -Mth.sqrt(Math.max(1.0E-6F, 1.0F - dy * dy));
        float pitch = -((float) Math.acos(Mth.clamp(dy, -1.0F, 1.0F))) - (crouching ? 0.4F : 0.0F);
        float yaw = (float) Mth.atan2(dx / sin, dz / sin);
        part.xRot = Mth.lerp(up, part.xRot, pitch);
        part.yRot = Mth.lerp(up, part.yRot, yaw);
        part.zRot = Mth.lerp(up, part.zRot, 0.0F);
    }
}
