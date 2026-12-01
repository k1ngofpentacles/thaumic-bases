package dev.movingcastle.thaumicbases.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.api.bracelet.client.BraceletBandRenderer;
import dev.movingcastle.thaumicbases.ukulele.UkuleleFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.CuriosApi;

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
 * <p>
 * U-2: the MAIN arm strums whichever hand holds the instrument, so the picture is the same for a ukulele played from the off hand
 * beside a main-hand bracelet (mirrored for left-handed players). The strumming forearm wears the main-hand bracelet's band, the
 * fretting forearm the worn (Curios) one. While a graft is cast the neck swings away from you towards the crosshair
 * ({@link UkuleleAimLook}), and the swirl of a beam graft is drawn at the headstock.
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
     * The same for the aiming pose of a graft cast. In third person the body turns under the head until the neck lies along the look
     * ({@link UkuleleArmPose}); from the eyes that is the instrument swung round in front of you, its neck running straight away
     * under the crosshair and the strings turned to the strumming side: you sight down the headstock. PROVISIONAL(L2-fp-aim).
     */
    private static final float[] AIM = {0.20F, -0.42F, -0.48F, /* neck */ -0.13F, 0.12F, -1.00F, /* face */ 0.70F, 0.60F, -0.40F};
    /**
     * The camera's part of that turn (degrees): the head tips towards the instrument for as long as the aim is held (a roll, which
     * leaves the crosshair where it is), and the view sweeps a little with the turning body while the aim comes up or goes down,
     * back on the real look once it has settled: the cast goes along the real look. PROVISIONAL(L2-fp-camera).
     */
    private static final float[] CAMERA = {/* roll */ 3.0F, /* sweep */ 4.0F, /* zoom: part of the field of view taken off */ 0.10F,
            /* the arms' size when aimed (HANDS has it at 0.7 when playing): "Smaller arms" (user, 2026-12-01) */ 0.5F,
            /* how much of the way the aimed fretting arm is stretched back to its elbow point, which is outside the view:
               "Stretch the headstock arm so it doesn't read as floating" (user, 2026-12-01). 2 = instead of the stretch, an
               upper arm from that elbow point to a bent elbow behind the forearm: "If it would make more sense to give it
               "elbows" than to make it stretch, do that" (user, 2026-12-01). PROVISIONAL(L2-fp-arm) */ 2.0F,
            /* the elbow's bend: how far it sits out to the fretting side and below the straight line (blocks) */ 0.11F, 0.14F};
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
    /** The elbowed arm: the skin rows (of the arm's 12, from the shoulder) at the wrist and at the end of the hand. */
    private static final float WRIST_ROW = 8.0F, END_ROW = 12.0F, HAND_ROW = 11.0F;

    /** The arm model: its hand's middle is 6 pixels out from the body's middle and 11 down from the top of the arm's box. */
    private static final float ARM_OUT = 6.0F / 16.0F, ARM_DOWN = 11.0F / 16.0F;

    private UkuleleFirstPerson() {
    }

    // Highest, so the bracelet's own hand renderer (which would draw the main-hand bracelet's arm again) never sees these events.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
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
        float aimed = UkuleleAimLook.aim(player, event.getPartialTick());
        float turned = aimed;
        float[] aim = dev("thaumicbases.ukulele.aimpose", AIM);
        float[] at = new float[9];
        for (int i = 0; i < 9; i++) {
            at[i] = Mth.lerp(up, HELD[i], Mth.lerp(turned, play[i], aim[i]));
        }
        Matrix4f frame = new Matrix4f()
                .translate(side * at[0], at[1], at[2])
                .rotate(UkuleleArmPose.turn(side * at[3], at[4], at[5], side * at[6], at[7], at[8]))
                .scale(SCALE)
                .translate(-UkuleleArmPose.MID_X, -UkuleleArmPose.MID_Y, -UkuleleArmPose.MID_Z);
        Vector3f fret = frame.transformPosition(new Vector3f(UkuleleArmPose.MID_X, hands[0], hands[1] + UkuleleStrum.fret(time) * (1.0F - aimed)
                + UkuleleFrame.AIM_FRET_SLIDE * 0.5F * aimed));
        Vector3f strum = frame.transformPosition(
                new Vector3f(across(side, hands[13] - UkuleleStrum.strum(time) * STRUM_REACH), hands[2], hands[3]));
        // the arms come up from below the view as the pose rises
        float low = (1.0F - up) * 0.6F;
        fret.y -= low;
        strum.y -= low;
        // smaller arms as the aim comes up, so the strumming forearm does not cover the instrument (the bands are drawn in the arm's scale)
        float armSize = Mth.lerp(aimed, hands[12], dev("thaumicbases.ukulele.fpcam", CAMERA)[3]);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        pose.pushPose();
        pose.translate(0.0F, event.getEquipProgress() * -0.6F, 0.0F);
        // the small aimed arm is too short to reach from the edge of the view to the neck: lengthen it (not the band) to its elbow point
        Vector3f fretElbow = new Vector3f(side * hands[4], hands[5] - low, hands[6]);
        float[] camera = dev("thaumicbases.ukulele.fpcam", CAMERA);
        float reach = fret.distance(fretElbow) / (ARM_DOWN * armSize);
        if (camera[4] >= 2.0F && aimed > 0.0F && reach > 1.0F) {
            // an elbow: the forearm keeps its own length, bent out and down from the straight line; the upper arm runs on to the elbow point
            float forearm = ARM_DOWN * armSize;
            Vector3f back = new Vector3f(fretElbow).sub(fret).normalize();
            Vector3f joint = new Vector3f(fret).fma(forearm, back).add(-side * camera[5] * aimed, -camera[6] * aimed, 0.0F);
            joint.sub(fret).normalize().mul(forearm).add(fret);
            bentArm(pose, buffers, light, player, strumArm.getOpposite(), fretElbow, joint, fret, -side * hands[10], armSize, aimed);
            // the band only, where the straight arm would wear it
            arm(pose, buffers, light, player, renderer, strumArm.getOpposite(), fret, joint, -side * hands[10], armSize, 0.0F,
                    wornBracelet(player));
        } else {
            float stretch = Mth.lerp(aimed * Math.min(1.0F, camera[4]), 1.0F, Math.max(1.0F, reach));
            arm(pose, buffers, light, player, renderer, strumArm.getOpposite(), fret, fretElbow, -side * hands[10], armSize, stretch,
                    wornBracelet(player));
        }
        Vector3f crook = frame.transformPosition(new Vector3f(across(side, hands[7]), hands[8], hands[9]));
        crook.y -= low;
        arm(pose, buffers, light, player, renderer, strumArm, strum, crook, side * hands[11], armSize, 1.0F,
                UkuleleStrum.strummingBracelet(player));
        pose.pushPose();
        pose.mulPose(frame);
        // the item renderer centres the model on (0.5, 0.5, 0.5); the frame is in the model's own coordinates
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        mc.getItemRenderer().renderStatic(null, event.getItemStack(), ItemDisplayContext.NONE, false, pose, buffers, player.level(), light,
                OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
        // the swirl of a beam graft at the headstock (the host draws it at the body, which this view does not show)
        UkuleleAimLook.draw(pose, buffers, player, time, aimed);
        pose.popPose();
        pose.popPose();
    }

    /**
     * "The first person view should reflect the head and body rotations too" (user, 2026-12-01). Only the roll stays while the aim
     * is held; the sweep is nought at aim 0 and at aim 1, so a settled view is the real look.
     */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !player.isUsingItem() || event.getCamera().getEntity() != player || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        HumanoidArm strumArm = UkuleleStrum.strumArm(player);
        if (strumArm == null) {
            return;
        }
        float aimed = UkuleleAimLook.aim(player, (float) event.getPartialTick());
        if (aimed <= 0.0F) {
            return;
        }
        float side = strumArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float[] camera = dev("thaumicbases.ukulele.fpcam", CAMERA);
        event.setRoll(event.getRoll() + side * camera[0] * aimed);
        event.setYaw(event.getYaw() + side * camera[1] * 4.0F * aimed * (1.0F - aimed));
    }

    /**
     * "Make it zoom slightly too" (user, 2026-12-01): the field of view narrows a little while a graft is aimed, as a drawn bow's
     * does. The game eases the modifier itself and scales it by the player's "FOV Effects" setting.
     */
    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        if (!event.getPlayer().isUsingItem() || UkuleleStrum.strumArm(event.getPlayer()) == null) {
            return;
        }
        float aimed = UkuleleAimLook.aim(event.getPlayer(), 1.0F);
        if (aimed > 0.0F) {
            event.setNewFovModifier(event.getNewFovModifier() * (1.0F - dev("thaumicbases.ukulele.fpcam", CAMERA)[2] * aimed));
        }
    }

    /**
     * A model x (across the instrument) for the mirrored picture: the frame is a turn, not a reflection, so with the neck to the
     * other side the model's x runs the other way and a point keeps its place by mirroring about the middle of the instrument.
     */
    private static float across(float side, float x) {
        return side > 0.0F ? x : 2.0F * UkuleleArmPose.MID_X - x;
    }

    /**
     * One of the player's arms as a forearm from {@code elbow} with the middle of its hand on {@code hand} (view space).
     * {@code stretch} lengthens the arm back from the hand (0: no arm is drawn, only the band); the band keeps its own proportions.
     */
    private static void arm(PoseStack pose, MultiBufferSource buffers, int light, LocalPlayer player, PlayerRenderer renderer,
                            HumanoidArm arm, Vector3f hand, Vector3f elbow, float roll, float size, float stretch,
                            ItemStack bracelet) {
        boolean right = arm == HumanoidArm.RIGHT;
        Vector3f along = new Vector3f(hand).sub(elbow).normalize();
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, along.x, along.y, along.z));
        pose.mulPose(Axis.YP.rotationDegrees(roll));
        if (stretch > 0.0F) {
            pose.pushPose();
            pose.scale(size, size * stretch, size);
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
        pose.scale(size, size, size);
        pose.translate(right ? ARM_OUT : -ARM_OUT, -ARM_DOWN, 0.0F);
        if (bracelet.getItem() instanceof CastingBracelet item) {
            // the band on the wrist, placed as BraceletFirstPerson does after drawing the bare arm
            pose.pushPose();
            (right ? renderer.getModel().rightArm : renderer.getModel().leftArm).translateAndRotate(pose);
            BraceletBandRenderer.draw(pose, buffers, item.kind(), arm, player.getSkin().model() == PlayerSkin.Model.SLIM, light,
                    BraceletBandRenderer.gemColor(bracelet));
            pose.popPose();
        }
        pose.popPose();
    }

    /**
     * One of the player's arms with an elbow: one skin, bent once. A tube of the arm's own cross-section from {@code shoulder} (outside
     * the view) through {@code elbow} to the hand, whose middle is on {@code hand} (view space), drawn in the skin's texture with the
     * arm box's own layout, the sleeve layer over it. The two segments share the ring of corners at the elbow (a mitre: no end caps
     * inside, nothing overlaps), and the skin's rows run on across it without a restart: the hand keeps its own length, the rows
     * above the wrist are spread evenly from the shoulder to the wrist. {@code aimed} eases the rows from the straight arm's.
     */
    private static void bentArm(PoseStack pose, MultiBufferSource buffers, int light, LocalPlayer player, HumanoidArm arm,
                                Vector3f shoulder, Vector3f elbow, Vector3f hand, float roll, float size, float aimed) {
        boolean right = arm == HumanoidArm.RIGHT;
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        float px = size / 16.0F;
        float width = slim ? 3.0F : 4.0F;
        // the arm box is not centred on the hand's point for slim arms
        float centre = slim ? (right ? 0.5F : -0.5F) : 0.0F;
        Vector3f fore = new Vector3f(hand).sub(elbow).normalize();
        Vector3f upper = new Vector3f(elbow).sub(shoulder);
        float upperLength = upper.length();
        upper.normalize();
        Quaternionf turn = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, fore.x, fore.y, fore.z).rotateY(roll * Mth.DEG_TO_RAD);
        Vector3f foreX = turn.transform(new Vector3f(1.0F, 0.0F, 0.0F)), foreZ = turn.transform(new Vector3f(0.0F, 0.0F, 1.0F));
        Quaternionf bend = new Quaternionf().rotationTo(fore, upper);
        Vector3f upperX = bend.transform(new Vector3f(foreX)), upperZ = bend.transform(new Vector3f(foreZ));
        Vector3f mitre = new Vector3f(fore).add(upper).normalize();
        Vector3f wrist = new Vector3f(hand).fma(-(HAND_ROW - WRIST_ROW) * px, fore);
        float foreLength = wrist.distance(elbow);
        float elbowRow = aimed * WRIST_ROW * upperLength / (upperLength + foreLength);
        float[] rows = {0.0F, elbowRow, WRIST_ROW, END_ROW};
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        boolean sleeve = player.isModelPartShown(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE);
        for (int layer = 0; layer < (sleeve ? 2 : 1); layer++) {
            float grow = layer == 0 ? 0.0F : 0.25F;
            float texU = layer == 0 ? (right ? 40.0F : 32.0F) : (right ? 40.0F : 48.0F);
            float texV = layer == 0 ? (right ? 16.0F : 48.0F) : (right ? 32.0F : 48.0F);
            float x0 = (centre - width / 2.0F - grow) * px, x1 = (centre + width / 2.0F + grow) * px, z0 = (-2.0F - grow) * px, z1 = (2.0F + grow) * px;
            // the corners round the arm (west, north, east, south faces between them) and the skin's column at each, as the arm box has them
            float[] cornerX = {x0, x0, x1, x1, x0}, cornerZ = {z1, z0, z0, z1, z1};
            float[] cornerU = {texU, texU + 4.0F, texU + 4.0F + width, texU + 8.0F + width, texU + 8.0F + 2.0F * width};
            Vector3f end = new Vector3f(hand).fma((END_ROW - HAND_ROW + grow) * px, fore);
            Vector3f[] centres = {shoulder, elbow, wrist, end};
            Vector3f[][] ring = new Vector3f[4][5];
            for (int c = 0; c < 5; c++) {
                ring[0][c] = new Vector3f(shoulder).fma(cornerX[c], upperX).fma(cornerZ[c], upperZ);
                Vector3f out = new Vector3f().fma(cornerX[c], foreX).fma(cornerZ[c], foreZ);
                // the forearm's edge, cut by the plane that halves the bend: the upper arm's edge meets it there
                ring[1][c] = new Vector3f(elbow).add(out).fma(-out.dot(mitre) / fore.dot(mitre), fore);
                ring[2][c] = new Vector3f(wrist).add(out);
                ring[3][c] = new Vector3f(end).add(out);
            }
            for (int r = 0; r < 3; r++) {
                Vector3f axis = new Vector3f(centres[r]).add(centres[r + 1]).mul(0.5F);
                float vA = (texV + 4.0F + rows[r]) / 64.0F, vB = (texV + 4.0F + rows[r + 1]) / 64.0F;
                for (int c = 0; c < 4; c++) {
                    quad(pose, vc, light, axis, ring[r][c], cornerU[c] / 64.0F, vA, ring[r][c + 1], cornerU[c + 1] / 64.0F, vA,
                            ring[r + 1][c + 1], cornerU[c + 1] / 64.0F, vB, ring[r + 1][c], cornerU[c] / 64.0F, vB);
                }
            }
            // the end of the hand (the arm box's far cap)
            float capU0 = (texU + 4.0F + width) / 64.0F, capU1 = (texU + 4.0F + 2.0F * width) / 64.0F, capV0 = texV / 64.0F, capV1 = (texV + 4.0F) / 64.0F;
            quad(pose, vc, light, wrist, ring[3][2], capU1, capV1, ring[3][1], capU0, capV1, ring[3][0], capU0, capV0, ring[3][3], capU1, capV0);
        }
    }

    /** One face in the skin's render type, its normal turned away from {@code inside}. */
    private static void quad(PoseStack pose, VertexConsumer vc, int light, Vector3f inside, Vector3f a, float au, float av, Vector3f b,
                             float bu, float bv, Vector3f c, float cu, float cv, Vector3f d, float du, float dv) {
        Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a));
        if (normal.lengthSquared() < 1.0E-12F) {
            normal = new Vector3f(c).sub(b).cross(new Vector3f(d).sub(b));
        }
        normal.normalize();
        if (normal.dot(new Vector3f(a).add(c).mul(0.5F).sub(inside)) < 0.0F) {
            normal.negate();
        }
        vertex(pose, vc, light, a, au, av, normal);
        vertex(pose, vc, light, b, bu, bv, normal);
        vertex(pose, vc, light, c, cu, cv, normal);
        vertex(pose, vc, light, d, du, dv, normal);
    }

    private static void vertex(PoseStack pose, VertexConsumer vc, int light, Vector3f at, float u, float v, Vector3f normal) {
        vc.addVertex(pose.last().pose(), at.x, at.y, at.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose.last(), normal.x, normal.y, normal.z);
    }

    /** The worn (Curios) bracelet for the fretting wrist, unless it is hidden with Curios' visibility toggle (as BraceletArmLayer). */
    private static ItemStack wornBracelet(LocalPlayer player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inv -> inv.findFirstCurio(stack -> stack.getItem() instanceof CastingBracelet))
                .filter(result -> result.slotContext().visible())
                .map(result -> result.stack()).orElse(ItemStack.EMPTY);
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
