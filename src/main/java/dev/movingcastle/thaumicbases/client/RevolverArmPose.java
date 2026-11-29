package dev.movingcastle.thaumicbases.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/**
 * Third person with the revolver in hand (the real-world notes are in {@link RevolverPose}). Standing, a one-hand low ready: the arm
 * down and forward, the wrist cocked so the muzzle is ahead. Sneaking is aiming: the arm comes up to where the head looks (as vanilla's
 * bow does), eased over four ticks, the wrist straightens so the gun runs along the line of sight, and when the other hand is empty it
 * comes up and cups the firing hand, both arms turned in so the gun is in front of the face. A shot flips the muzzle up at the wrist and
 * shoves the arm up a moment later. The gun is drawn in the hand layer's frame, where the forearm runs along item -z, so it follows the
 * arm whatever the angle ({@link RevolverPose#THIRD_ALIGNED}), turned by the wrist angles left here. Render time only; the numbers are
 * {@link RevolverPose}'s.
 */
public final class RevolverArmPose {
    public static final EnumProxy<HumanoidModel.ArmPose> HOLD = new EnumProxy<>(HumanoidModel.ArmPose.class,
            false, (IArmPoseTransformer) RevolverArmPose::apply);

    /**
     * Set by the pose for an arm (0 right, 1 left) and taken by the item renderer when it draws that hand's gun ({@link #takeWrist}):
     * the gun belongs to a player posed here, so it is drawn along the forearm, turned at the wrist by these degrees (muzzle up, muzzle
     * out). Every other holder (a zombie) gets the plain display transform.
     */
    private static final float[][] WRIST = new float[2][];

    private RevolverArmPose() {
    }

    /** The wrist angles the pose left for the hand being drawn ({@code left} or right), or null when no pose ran for it. Clears them. */
    static float[] takeWrist(boolean left) {
        int i = left ? 1 : 0;
        float[] wrist = WRIST[i];
        WRIST[i] = null;
        return wrist;
    }

    private static void apply(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        if (UkuleleArmPose.suppressed) {
            return;
        }
        boolean mainArm = arm == entity.getMainArm();
        ItemStack stack = entity.getItemInHand(mainArm ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float aim = RevolverMotion.aimEased(entity);
        float since = RevolverMotion.sinceShot(entity, stack);
        // the other hand, when it is free, comes up to the gun with the aim and takes some of the recoil
        float two = entity.getItemInHand(mainArm ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND).isEmpty() ? aim : 0.0F;
        float damp = 1.0F - RevolverPose.TWO_HAND_DAMP * two;
        float flip = RevolverPose.flip(since) * damp, shove = RevolverPose.shove(since) * damp;
        if (since < RevolverPose.RECOIL_TICKS && ScytheSwing.swingArm(entity) == arm) {
            model.attackTime = 0.0F;   // a shot is not a melee chop
        }
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        ModelPart other = arm == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
        float turnIn = Mth.lerp(two, 0.08F, RevolverPose.THIRD_TWO_HAND_YAW);
        float pitch = Mth.lerp(aim, RevolverPose.THIRD_STANDING_PITCH, -Mth.HALF_PI - RevolverPose.THIRD_AIM_RAISE + model.head.xRot)
                + RevolverPose.THIRD_KICK_PITCH * shove;
        float yaw = aim * (model.head.yRot - side * turnIn);
        // the model adds 0.4 to a crouching arm's pitch after the pose
        float crouch = model.crouching ? 0.4F : 0.0F;
        part.xRot = pitch - crouch;
        part.yRot = yaw;
        part.zRot = 0.0F;
        WRIST[arm == HumanoidArm.RIGHT ? 0 : 1] = new float[]{
                Mth.lerp(aim, RevolverPose.THIRD_WRIST_STANDING, (float) -Math.toDegrees(RevolverPose.THIRD_AIM_RAISE))
                        + RevolverPose.THIRD_WRIST_KICK * flip,
                (float) -Math.toDegrees(aim * turnIn)};
        if (two > 0.0F) {
            // the firing hand, ten pixels down the arm from its shoulder; the other arm is turned so its hand comes to just under it
            float sin = Mth.sin(pitch);
            float hx = part.x + 10.0F * sin * Mth.sin(yaw), hy = 10.0F * Mth.cos(pitch) + 1.0F, hz = part.z + 10.0F * sin * Mth.cos(yaw);
            float dx = hx - other.x, dy = hy, dz = hz - other.z;
            float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= length;
            dy /= length;
            dz /= length;
            float s = -Mth.sqrt(Math.max(1.0E-6F, 1.0F - dy * dy));
            float otherPitch = -((float) Math.acos(Mth.clamp(dy, -1.0F, 1.0F))) - crouch;
            float otherYaw = (float) Mth.atan2(dx / s, dz / s);
            other.xRot = Mth.lerp(two, other.xRot, otherPitch);
            other.yRot = Mth.lerp(two, other.yRot, otherYaw);
            other.zRot = Mth.lerp(two, other.zRot, 0.0F);
        }
    }
}
