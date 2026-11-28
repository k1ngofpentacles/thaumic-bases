package dev.movingcastle.thaumicbases.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.item.UkuleleItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * First person while a ukulele is played: what you see looking down at an instrument held across your own chest (user, 2026-11-28).
 * The strings face away from you; you see the rim of the body that is uppermost and some of the back. The base of the instrument is
 * close, low at the strumming side, nestled in the crook of that arm: the forearm comes round the base from outside the view and lies
 * along the far side of the body, and its hand makes small strokes down and up over the sound hole ({@link UkuleleStrum}). The neck
 * runs off to the other side and away, and the other arm reaches out to it and closes on it, moving with the chords. Forearms are drawn
 * smaller than the game's own so they do not cover the instrument. The idea of two arms around the model is 1.8.9's
 * {@code UkuleleRenderer.renderItem} (lines 32-87); the frame is ours.
 * <p>
 * The instrument and both hands share one frame: the hands go to points of the model, so they stay on it whatever the constants are.
 * Held but not played, the ukulele takes its model's first-person display transform (tools/gen_b4.py, the same {@code HELD_*}
 * numbers) and no arm; the playing pose comes up from there. Nothing runs unless a ukulele is being played.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class UkuleleFirstPerson {
    /** Blocks per model unit in first person. */
    public static final float SCALE = 0.2F;
    /**
     * View space in blocks (x right, y up, -z ahead), for a right arm that strums; mirrored in x for the left. Where the middle of the
     * instrument's body is, which way the neck runs and which way the strings face: held at rest, and played. tools/gen_b4.py turns
     * the HELD numbers into the item model's first-person display transform (FP_HELD_* there must equal these).
     */
    public static final float[] HELD = {0.58F, -0.55F, -0.75F, /* neck */ -0.55F, 0.35F, -0.75F, /* face */ -0.20F, 0.60F, 0.77F};
    private static final float[] PLAY = {0.24F, -0.36F, -0.52F, /* neck */ -1.00F, 0.20F, -0.42F, /* face */ 0.00F, 0.50F, -1.00F};
    /**
     * The hands. Model points they hold (y across the thickness, z along the instrument): the fretboard, partway along the neck (the headstock starts at z -2.3; with the chord slides of UkuleleStrum.fret, -0.55 to 0.35, and the width of the hand it stays short of it), and in front of the
     * strings over the sound hole. Where the fretting forearm comes from (view space: below the view, near the player, so the arm
     * reaches out). Where the strumming forearm comes from (a MODEL point: beyond the base and just above the rim that is uppermost,
     * so the forearm lies along that rim, the base in its crook, and never passes through the body). The turn of each arm about its own length, the size of the arms
     * against the game's own, and the middle of the strum across the width (model x: the rim that is uppermost is at -0.42, the
     * strings at 0.5).
     */
    private static final float[] HANDS = {/* fret y, z */ 1.05F, -1.3F, /* strum y, z */ 1.55F, 1.5F,
            /* fret elbow */ -0.45F, -0.75F, -0.25F, /* strum elbow, model */ -0.8F, 0.6F, 4.6F, /* rolls */ 0.0F, 0.0F,
            /* arm size */ 0.7F, /* strum middle */ 0.0F};
    /** How far the strumming hand travels across the strings each way (model units; +x of the model is down when it is played). */
    private static final float STRUM_REACH = 0.3F;
    /** The arm model: its hand's middle is 6 pixels out from the body's middle and 11 down from the top of the arm's box. */
    private static final float ARM_OUT = 6.0F / 16.0F, ARM_DOWN = 11.0F / 16.0F;

    private UkuleleFirstPerson() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        HumanoidArm strumArm = UkuleleStrum.strumArm(player);
        if (strumArm == null) {
            return;
        }
        // both hands are on the instrument: the other hand's item is not drawn
        event.setCanceled(true);
        if (event.getHand() != player.getUsedItemHand() || player.isInvisible()
                || !(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        float side = strumArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float time = UkuleleStrum.time(player);
        float up = UkuleleStrum.raise(time);
        float[] play = dev("thaumicbases.ukulele.play", PLAY);
        float[] hands = dev("thaumicbases.ukulele.hands", HANDS);
        float[] at = new float[9];
        for (int i = 0; i < 9; i++) {
            at[i] = Mth.lerp(up, HELD[i], play[i]);
        }
        Matrix4f frame = new Matrix4f()
                .translate(side * at[0], at[1], at[2])
                .rotate(UkuleleArmPose.turn(side * at[3], at[4], at[5], side * at[6], at[7], at[8]))
                .scale(SCALE)
                .translate(-UkuleleArmPose.MID_X, -UkuleleArmPose.MID_Y, -UkuleleArmPose.MID_Z);
        Vector3f fret = frame.transformPosition(new Vector3f(UkuleleArmPose.MID_X, hands[0], hands[1] + UkuleleStrum.fret(time)));
        Vector3f strum = frame.transformPosition(
                new Vector3f(hands[13] - UkuleleStrum.strum(time) * STRUM_REACH, hands[2], hands[3]));
        // the arms come up from below the view as the pose rises
        float low = (1.0F - up) * 0.6F;
        fret.y -= low;
        strum.y -= low;
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        pose.pushPose();
        pose.translate(0.0F, event.getEquipProgress() * -0.6F, 0.0F);
        arm(pose, buffers, light, player, renderer, strumArm.getOpposite(), fret,
                new Vector3f(side * hands[4], hands[5] - low, hands[6]), -side * hands[10], hands[12]);
        Vector3f crook = frame.transformPosition(new Vector3f(hands[7], hands[8], hands[9]));
        crook.y -= low;
        arm(pose, buffers, light, player, renderer, strumArm, strum, crook, side * hands[11], hands[12]);
        pose.pushPose();
        pose.mulPose(frame);
        // the item renderer centres the model on (0.5, 0.5, 0.5); the frame is in the model's own coordinates
        pose.translate(0.5F, 0.5F, 0.5F);
        mc.getItemRenderer().renderStatic(null, event.getItemStack(), ItemDisplayContext.NONE, false, pose, buffers, player.level(), light,
                OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        pose.popPose();
    }

    /** One of the player's arms as a forearm from {@code elbow} with the middle of its hand on {@code hand} (view space). */
    private static void arm(PoseStack pose, MultiBufferSource buffers, int light, LocalPlayer player, PlayerRenderer renderer,
                            HumanoidArm arm, Vector3f hand, Vector3f elbow, float roll, float size) {
        boolean right = arm == HumanoidArm.RIGHT;
        Vector3f along = new Vector3f(hand).sub(elbow).normalize();
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, along.x, along.y, along.z));
        pose.mulPose(Axis.YP.rotationDegrees(roll));
        pose.scale(size, size, size);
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

    /** {@code base}, or a development override from a system property of comma-separated numbers (the render harness compares candidates in one run). */
    private static float[] dev(String key, float[] base) {
        String value = System.getProperty(key);
        if (value == null || value.isEmpty()) {
            return base;
        }
        try {
            String[] parts = value.split(",");
            float[] out = base.clone();
            for (int i = 0; i < out.length && i < parts.length; i++) {
                out[i] = Float.parseFloat(parts[i].trim());
            }
            return out;
        } catch (RuntimeException ignored) {
            return base;
        }
    }
}
