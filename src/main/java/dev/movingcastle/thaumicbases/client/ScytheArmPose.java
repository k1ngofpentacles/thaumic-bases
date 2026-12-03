package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.item.ScytheReap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import org.joml.Vector3f;

/**
 * Third person with Herobrine's Scythe: the carry and the reaping stroke of {@link ScytheReap}. The scythe is drawn by
 * {@link ScytheBodyLayer} in the body's own space, and the hands here aim at points of that same frame, so they stay on the shaft
 * whatever the numbers are (the ukulele's way, {@link UkuleleArmPose}). The body's twist is set here too, and the game's own swing
 * is switched off for this frame ({@code attackTime} 0: the pose runs before the model's attack animation). Render time only.
 */
@EventBusSubscriber(modid = dev.movingcastle.thaumicbases.ThaumicBases.MODID, value = Dist.CLIENT)
public final class ScytheArmPose {
    public static final EnumProxy<HumanoidModel.ArmPose> HOLD = new EnumProxy<>(HumanoidModel.ArmPose.class,
            true, (IArmPoseTransformer) ScytheArmPose::apply);

    /**
     * The entity whose scythe {@link ScytheBodyLayer} is about to draw: set by the pose, cleared by the layer. The item property
     * {@code thaumicbases:carried} reads it, so the copy the game would put in the hand is the model with no size.
     */
    static LivingEntity carried;

    /** The entity is never kept past a logout (lq-144); the layer and the first-person view null it as soon as the scythe is drawn. */
    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        carried = null;
    }

    private ScytheArmPose() {
    }

    /** The pose of the scythe {@code entity} holds in {@code arm}, now. */
    static ScytheReap.Pose pose(LivingEntity entity, HumanoidArm arm) {
        float time = ScytheSwing.time(entity, arm);
        return time < 0.0F ? ScytheReap.third(-1.0F) : ScytheReap.third(time, ScytheSwing.from(entity));
    }

    private static void apply(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        if (UkuleleArmPose.suppressed) {
            return;
        }
        carried = entity;
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        if (ScytheSwing.swingArm(entity) == arm) {
            model.attackTime = 0.0F;
        }
        ScytheReap.Pose pose = pose(entity, arm);
        float twist = side * pose.twist;
        model.body.yRot = twist;
        model.rightArm.z = Mth.sin(twist) * 5.0F;
        model.rightArm.x = -Mth.cos(twist) * 5.0F;
        model.leftArm.z = -Mth.sin(twist) * 5.0F;
        model.leftArm.x = Mth.cos(twist) * 5.0F;
        ModelPart holding = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        ModelPart other = arm == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
        // the body's space has y up and x to the holding side; the model's has y down and x to the player's left
        Vector3f hand = new Vector3f(-side * pose.hand.x, -pose.hand.y, pose.hand.z);
        aim(holding, hand, twist, model.crouching, 1.0F);
        if (pose.two > 0.0F) {
            Vector3f shaft = pose.shaft(side);
            aim(other, hand.add(shaft.x * ScytheReap.OTHER_HAND, shaft.y * ScytheReap.OTHER_HAND, -shaft.z * ScytheReap.OTHER_HAND),
                    twist, model.crouching, pose.two);
        }
    }

    /**
     * Turns an arm so its hand is on {@code target} (the body's space, model pixels), {@code amount} of the way from where it is.
     * The body is turned by {@code twist}; when the player sneaks it also leans, and the model lowers the arms and adds 0.4 to
     * their pitch after the pose, which is taken off here.
     */
    private static void aim(ModelPart part, Vector3f target, float twist, boolean crouching, float amount) {
        Vector3f at = new Vector3f(target);
        float pivotY = 2.0F;
        if (crouching) {
            at.rotateX(0.5F).add(0.0F, 3.2F, 0.0F);
            pivotY = 5.2F;
        }
        at.rotateY(twist);
        // the hand's middle is one pixel outside the line through the shoulder joint
        float dx = at.x - part.x * 1.2F, dy = at.y - pivotY, dz = at.z - part.z * 1.2F;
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
        part.xRot = Mth.lerp(amount, part.xRot, pitch);
        part.yRot = Mth.lerp(amount, part.yRot, yaw);
        part.zRot = Mth.lerp(amount, part.zRot, 0.0F);
    }
}
