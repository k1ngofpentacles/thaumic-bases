package dev.movingcastle.thaumicbases.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.item.RevolverItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * First person with the revolver: your own arm with the gun gripped in its hand (the game's own held-item view is cancelled for this
 * hand; the real-world notes are in {@link RevolverPose}). Standing, the arm is low and to the side, the forearm behind the gun and in
 * line with it; sneaking is aiming, the arm comes up and in and the muzzle goes to the middle of the view (the original moved the gun
 * to the screen centre when sneaking), eased over four ticks, and when the other hand is empty it comes up from below and cups the
 * firing hand. A shot flips the muzzle up about the fist at once and shoves the forearm back and up a moment later
 * ({@link RevolverPose#flip}, {@link RevolverPose#shove}). The forearm is placed from the gun's own line and turned so one of its faces
 * is under the gun, so the gun sits centred on the hand whatever the numbers are. The arm model is drawn as {@link UkuleleFirstPerson}
 * does.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class RevolverFirstPerson {
    /** The arm model: its hand's middle is 6 pixels out from the body's middle and 11 down from the top of the arm's box. */
    private static final float ARM_OUT = 6.0F / 16.0F, ARM_DOWN = 11.0F / 16.0F;
    /** Per hand (main, off): when this hand's revolver was last drawn, the hotbar slot then, and when the held item last changed. */
    private static final float[] DRAWN = {-1000.0F, -1000.0F}, CHANGED = {-1000.0F, -1000.0F};
    private static final int[] SLOT = {-1, -1};

    private RevolverFirstPerson() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !(event.getItemStack().getItem() instanceof RevolverItem)) {
            return;
        }
        event.setCanceled(true);
        if (player.isInvisible() || !(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        boolean main = event.getHand() == InteractionHand.MAIN_HAND;
        HumanoidArm arm = main ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        // the hand is lowered and raised with the game's equip progress only around an item change (RevolverPose.EQUIP_TICKS)
        int h = event.getHand().ordinal();
        float now = player.tickCount + event.getPartialTick();
        int slot = main ? player.getInventory().selected : -1;
        if (now - DRAWN[h] > 2.0F || now < DRAWN[h] || slot != SLOT[h]) {
            CHANGED[h] = now;
        }
        DRAWN[h] = now;
        SLOT[h] = slot;
        float lowered = now - CHANGED[h] < RevolverPose.EQUIP_TICKS ? event.getEquipProgress() : 0.0F;

        float aim = RevolverMotion.aimEased(player);
        float since = RevolverMotion.sinceShot(player, event.getItemStack());
        // the other hand, when it is free, cups the firing hand as the aim comes up and takes some of the recoil
        float two = main && player.getOffhandItem().isEmpty() ? aim : 0.0F;
        float damp = 1.0F - RevolverPose.TWO_HAND_DAMP * two;
        float flip = RevolverPose.flip(since) * damp, shove = RevolverPose.shove(since) * damp;
        float swing = Mth.sin(event.getSwingProgress() * Mth.PI);
        RevolverPose.FirstView v = RevolverPose.HAND_STANDING.lerp(RevolverPose.HAND_AIMING, aim);
        // the forearm's line, and the gun's: the same but for the wrist's flip
        float armPitch = v.pitch() + RevolverPose.SHOVE_PITCH * shove + RevolverPose.JAB_PITCH * swing;
        Vector3f hand = new Vector3f(side * v.x(), v.y() + RevolverPose.KICK_LIFT * shove, v.z() + RevolverPose.KICK_BACK * shove
                - RevolverPose.JAB_FORWARD * swing);
        Quaternionf armTurn = new Quaternionf().rotationY((float) Math.toRadians(side * v.yaw())).rotateX((float) Math.toRadians(armPitch))
                .rotateZ((float) Math.toRadians(side * v.roll()));
        Quaternionf gunTurn = new Quaternionf(armTurn).rotateX((float) Math.toRadians(RevolverPose.KICK_PITCH * flip));
        Vector3f forward = armTurn.transform(new Vector3f(0.0F, 0.0F, -1.0F));
        Vector3f up = armTurn.transform(new Vector3f(0.0F, 1.0F, 0.0F));
        Vector3f elbow = new Vector3f(hand).fma(-v.elbowBack(), forward).add(side * v.elbowOut(), -v.elbowDrop(), 0.0F);

        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        pose.pushPose();
        pose.translate(0.0F, lowered * -0.6F, 0.0F);
        drawArm(pose, buffers, light, player, renderer, arm, hand, elbow, up);
        if (two > 0.01F) {
            float[] s = RevolverPose.SUPPORT_HAND;
            Vector3f cup = new Vector3f(hand).add(-side * s[0], s[1] - (1.0F - two) * 0.5F, s[2]);
            Vector3f cupElbow = new Vector3f(cup).add(-side * s[3], s[4], s[5]);
            drawArm(pose, buffers, light, player, renderer, arm.getOpposite(), cup, cupElbow, up);
        }
        Matrix4f frame = new Matrix4f().translate(hand).rotate(gunTurn).scale(v.scale())
                .translate(-RevolverPose.FIRST_GRIP[0], -RevolverPose.FIRST_GRIP[1], -RevolverPose.FIRST_GRIP[2]);
        RevolverBlast.FIRST_FRAME[h] = frame;
        pose.pushPose();
        pose.mulPose(frame);
        RevolverRenderer.get().drawModel(event.getItemStack(), pose, buffers, light, true);
        pose.popPose();
        pose.popPose();
    }

    /**
     * The player's arm as a forearm from {@code elbow} with the middle of its hand on {@code hand} (view space), turned about its own
     * length so one of its faces looks along {@code up} (the gun's top): the gun then stands on the middle of a face, not on an edge.
     */
    private static void drawArm(PoseStack pose, MultiBufferSource buffers, int light, LocalPlayer player, PlayerRenderer renderer,
                                HumanoidArm arm, Vector3f hand, Vector3f elbow, Vector3f up) {
        boolean right = arm == HumanoidArm.RIGHT;
        Vector3f along = new Vector3f(hand).sub(elbow).normalize();
        Vector3f face = new Vector3f(up).fma(-up.dot(along), along);
        if (face.lengthSquared() < 1.0E-6F) {
            face.set(1.0F, 0.0F, 0.0F);
        }
        face.normalize();
        Vector3f across = new Vector3f(along).cross(face);
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(across, along, face)));
        pose.scale(RevolverPose.FIRST_ARM_SIZE, RevolverPose.FIRST_ARM_SIZE, RevolverPose.FIRST_ARM_SIZE);
        pose.translate(right ? ARM_OUT : -ARM_OUT, -ARM_DOWN, 0.0F);
        UkuleleArmPose.suppressed = true;
        try {
            if (right) {
                renderer.renderRightHand(pose, buffers, light, player);
            } else {
                renderer.renderLeftHand(pose, buffers, light, player);
            }
        } finally {
            UkuleleArmPose.suppressed = false;
        }
        pose.popPose();
    }
}
