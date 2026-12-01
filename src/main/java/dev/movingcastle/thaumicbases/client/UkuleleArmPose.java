package dev.movingcastle.thaumicbases.client;

import com.mojang.math.Axis;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.ukulele.UkuleleFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Third person: a player playing a ukulele holds it across the chest, the body of the instrument at the hip of the strumming arm and
 * the neck out to the other side and up. The other hand is on the neck and moves with the chords; the strumming hand swings over the
 * strings ({@link UkuleleStrum}). A {@link HumanoidModel.ArmPose} added through {@code META-INF/enumextensions.json}, chosen by the
 * item's client extension ({@code TBClient}), so it holds for every player a client sees.
 * <p>
 * The MAIN arm strums and the other frets, whichever hand holds the instrument (U-2: it is played from the off hand, a casting
 * bracelet in the main hand; left-handed players mirror). The instrument is drawn by {@link UkuleleBodyLayer} in {@link #frame}, and
 * both hands aim at points of that same frame ({@link UkuleleFrame}), so the hands stay on the instrument whatever the constants are,
 * and follow it when the neck swings out for a graft cast ({@link UkuleleAimLook}).
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class UkuleleArmPose {
    public static final EnumProxy<HumanoidModel.ArmPose> PLAY = new EnumProxy<>(HumanoidModel.ArmPose.class,
            true, (IArmPoseTransformer) UkuleleArmPose::apply);

    /** The numbers of the third-person frame live in {@link UkuleleFrame} (common code: the server asks it for the headstock tip). */
    public static final float SCALE = UkuleleFrame.SCALE;
    static final float MID_X = UkuleleFrame.MID_X, MID_Y = UkuleleFrame.MID_Y, MID_Z = UkuleleFrame.MID_Z;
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
        return UkuleleFrame.turn(neckX, neckY, neckZ, faceX, faceY, faceZ);
    }

    /**
     * OBJ coordinates of the instrument to the player's body space, in blocks. {@code side} is 1 for a strumming right arm, -1 for a
     * left; {@code aim} 0 to 1 and the head's pitch (radians) swing the neck out for a graft cast.
     */
    static Matrix4f frame(float side, float aim, float pitch) {
        return UkuleleFrame.third(side, aim, pitch, UkuleleAimLook.swing());
    }

    private static void apply(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        if (suppressed) {
            return;
        }
        // the main arm strums, whichever arm the game poses (the arm of the hand that holds the instrument)
        HumanoidArm strumming = UkuleleStrum.strumArm(entity);
        if (strumming == null) {
            strumming = arm;
        }
        float time = UkuleleStrum.time(entity);
        float up = UkuleleStrum.raise(time);
        float aimed = UkuleleAimLook.aim(entity, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        float side = strumming == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        if (aimed > 0.0F) {
            // sighting down the neck: the whole model is turned (beforePlayer), the head stays on the real look
            float head = Mth.wrapDegrees(model.head.yRot * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
            model.head.yRot = head - turn(side, aimed, head);
        }
        Matrix4f frame = frame(side, aimed, model.head.xRot);
        Vector3f strum = frame.transformPosition(new Vector3f(MID_X + UkuleleStrum.strum(time) * STRUM_REACH, STRUM_Y, STRUM_Z)).mul(16.0F);
        Vector3f fret = frame.transformPosition(new Vector3f(MID_X, FRET_Y,
                FRET_Z + UkuleleStrum.fret(time) * (1.0F - aimed) + UkuleleFrame.AIM_FRET_SLIDE * aimed)).mul(16.0F);
        ModelPart strumArm = strumming == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        ModelPart fretArm = strumming == HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
        aim(strumArm, -side, strum, model.crouching, up);
        aim(fretArm, side, fret, model.crouching, up);
    }

    /**
     * How far (radians, to the player's right) the drawn model turns away from the body's real yaw while a graft is aimed, so that
     * the neck lies along the look: the neck's own angle to the side, and the head's turn from the body ({@code head}, to the right).
     * Render only; the entity's yaw and the cast do not change.
     */
    private static float turn(float side, float aimed, float head) {
        return aimed * (UkuleleFrame.neckYaw(side, UkuleleAimLook.swing()) + head);
    }

    /** The turn put on the pose stack for the player being drawn, taken off again after it. */
    private static LivingEntity turned;
    private static float turnedBy;

    /**
     * While the ukulele is played its pose holds both arms: a bracelet cast made meanwhile (the graft, from either wrist) must not
     * put the casting pose over it ({@link BraceletArmPose} sets that on the casting arm in this same event, at normal priority).
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforePlayer(RenderPlayerEvent.Pre event) {
        LivingEntity player = event.getEntity();
        if (UkuleleStrum.strumArm(player) == null) {
            return;
        }
        PlayerModel<?> model = event.getRenderer().getModel();
        boolean right = (player.getUsedItemHand() == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
        if (right) {
            model.rightArmPose = PLAY.getValue();
        } else {
            model.leftArmPose = PLAY.getValue();
        }
        turned = null;
        float aimed = UkuleleAimLook.aim(player, event.getPartialTick());
        if (aimed > 0.0F) {
            // "the player model should also turn their head and body to look down the direction of the headstock" (user, 2026-12-01)
            float partial = event.getPartialTick();
            float head = Mth.wrapDegrees(Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot)
                    - Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot)) * Mth.DEG_TO_RAD;
            turnedBy = turn(player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F, aimed, head);
            turned = player;
            // no push: the dispatcher's own push around the renderer drops this if the Post event never comes
            event.getPoseStack().mulPose(Axis.YP.rotation(-turnedBy));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void afterPlayer(RenderPlayerEvent.Post event) {
        if (turned == event.getEntity()) {
            event.getPoseStack().mulPose(Axis.YP.rotation(turnedBy));
        }
        turned = null;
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
