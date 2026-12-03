package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.api.wands.render.WandRenderers;
import com.leclowndu93150.thaumaturge.client.casters.WandTipTracker;
import com.leclowndu93150.thaumaturge.client.model.WandItemSpecialRenderer;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.BraceletApi;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.api.bracelet.client.BraceletBandRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * First person, dual casting (U-3): the stance of {@link DualCastArmPose} seen from its own eyes. The bracelet arm leads into the
 * middle of the view, hand just under the crosshair; the caster comes in from behind on the other side, drawn back near the eye,
 * and lies along the line so that its tip meets that hand. A short thread of motes runs from the bracelet's gem to the meeting
 * point and a small light sits there, in the bracelet's colour. The view rolls a little with the turned body, as the ukulele's
 * aim does.
 * <p>
 * Both hands and the caster are placed from points in one frame (view space, as {@link UkuleleFirstPerson} does), so the tip stays
 * on the hand whatever the numbers are, and nothing in it moves unless a number says so: the picture is steady. For that the
 * caster is drawn here while a bracelet is joined (the host's own first-person draw of it, which sways and cannot be told where
 * its tip is to go, is cancelled for those frames, and the host is told the tip's place so that its beam still leaves from it).
 * The motion starts from where the host holds a used caster, so the caster does not jump when this takes over.
 * <p>
 * Nothing is done while no dual cast runs.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class DualCastFirstPerson {
    /**
     * View space in blocks (x to the caster's side, y up, -z ahead), one row per stance ({@link DualCast#stance}: base,
     * inward): the middle of the bracelet hand, the point its forearm comes from, the caster's tip, the point the caster comes
     * from (its grip lies on the line from the tip towards that point), the size of the arm against the game's own, the arm's
     * turn about its own length (degrees). The base row is the view "along" (the user, 2026-12-01): both run away from under
     * the chin, as one sights down the leading arm.
     */
    static final float[][] STANCES = {
            {-0.06F, -0.24F, -0.90F, -0.30F, -0.62F, -0.25F, 0.00F, -0.16F, -0.92F, 0.20F, -0.42F, -0.30F, 0.80F, 40.00F},
            {-0.08F, -0.34F, -0.52F, -0.72F, -0.50F, -0.44F, 0.05F, 0.00F, -0.52F, 0.14F, -0.60F, -0.64F, 0.70F, 0.00F}};
    /**
     * The rebuilt rows (U-5 part D, consult 4.4's "Rebuild" column; the inward stance keeps its row): hand H, its elbow point, caster tip T,
     * the point the caster comes from, arm size 0.70, roll 40.
     */
    // Look round 5 (2026-12-01, the council's rule 5 and its crosshair keep-out): each arm stays in its own lower corner and the two
    // meet low in the middle, under the crosshair, not on it. The row was hand (-0.13, -0.20, -0.86), tip (-0.03, -0.11, -0.98): the
    // tip 5% of the picture's width from the crosshair and the hand under it. Now the tip is 12% from it (straight under, a little to
    // the bracelet's side), the bracelet hand low on its own side with its forearm leaving by the bottom edge, and the caster comes
    // from its own corner (its point is further out and nearer, so the grip and the main hand stay on the caster's side).
    static final float[][] STANCES_R9 = {
            {-0.21F, -0.35F, -0.90F, -0.65F, -0.71F, -0.45F, -0.06F, -0.31F, -1.02F, 0.50F, -0.48F, -0.50F, 0.70F, 40.00F},
            STANCES[1]};
    /** Card D1 (the user): the main forearm on the caster's grip: elbow point (right-handed), size, roll (degrees). The host's own arm size at its hold. */
    private static final float[] MAIN_ELBOW = {0.58F, -0.83F, -0.30F};
    private static final float MAIN_SIZE = 0.70F, MAIN_ROLL = -20.0F;
    /** PROVISIONAL(d-forearm-start): the size the forearm blends in from at the caster's hold (the host's own arm, unmeasured). */
    private static final float HOST_ARM_SIZE = 1.0F;
    /** How far under the caster's grip the main forearm starts (blocks): out of the view at the host's hold. */
    private static final float MAIN_DROP = 0.45F;
    /** Contact dip (blocks, 4.4) and held breathing amplitude (4.2, blocks), both in y. */
    private static final float DIP = 0.01F;
    /** The elbow's offset from the grip at the settled rebuilt pose (right-handed x), so the forearm keeps its shape while the grip moves. */
    private static final float[] MAIN_OFFSET = mainOffset();

    private static float[] mainOffset() {
        float[] c = STANCES_R9[0];
        Vector3f tip = new Vector3f(c[6], c[7], c[8]);
        Vector3f line = new Vector3f(tip).sub(c[9], c[10], c[11]).normalize();
        Vector3f grip = new Vector3f(tip).fma(-CASTER_REACH * CASTER_SIZE, line);
        return new float[] {MAIN_ELBOW[0] - grip.x, MAIN_ELBOW[1] - grip.y, MAIN_ELBOW[2] - grip.z};
    }

    /**
     * Where the host holds a caster that is used, settled (measured: grip, then tip; the second pair for a channelled beam, which
     * the host aims straight down the view). The caster starts from here and goes back to it.
     */
    private static final float[] HOLD = {0.305F, -0.325F, -0.533F, 0.233F, -0.004F, -0.914F},
            HOLD_BEAM = {0.305F, -0.325F, -0.533F, 0.305F, -0.325F, -1.04F};
    /**
     * The same for a staff (look round 2; worked out from the host's first-person placement at its settled hold, the wand's row comes
     * out of the same sum to the third decimal): the grip is the same point, the head is 0.65 from it, not 0.50.
     */
    private static final float[] HOLD_STAFF = {0.305F, -0.327F, -0.532F, 0.212F, 0.090F, -1.026F},
            HOLD_STAFF_BEAM = {0.305F, -0.327F, -0.532F, 0.305F, -0.327F, -1.168F};
    /** How far a staff's head is from the hand that holds it, in the units of {@link #CASTER_REACH} (a little above its grip, so the hand stays in the view). */
    private static final float STAFF_REACH = 0.58F;
    /**
     * The caster drawn here: its size against the third-person one (so that it is as long as the host's own first-person caster),
     * and how far its tip is from the hand that holds it at that size 1 (blocks).
     */
    private static final float CASTER_SIZE = 0.95F, CASTER_REACH = 0.485F;
    /** The view while a stance with a turned body is held: a roll towards the caster (degrees) and a sweep as the body turns. */
    static final float VIEW_ROLL = 2.5F, VIEW_SWEEP = 3.0F;
    /** The bracelet arm is not in the view at rest: it comes up from this far below. */
    static final float RISE = 0.55F;
    /** The size at which the host draws its wand in the own view (measured against its draw: the two are laid over each other). */
    private static final float WAND_SIZE = 0.4F;
    /** A released charge: the push forward of hand and tip (blocks), the view's kick (degrees). A refusal: how far up the arm comes. */
    static final float PUSH = 0.10F, VIEW_KICK = 1.6F, FLINCH_UP = 0.8F, FLINCH_SHAKE = 0.02F;
    /** The arm model: its hand's middle is 6 pixels out from the body's middle and 11 down from the top of the arm's box. */
    private static final float ARM_OUT = 6.0F / 16.0F, ARM_DOWN = 11.0F / 16.0F;
    /** The gem on the wrist, from the middle of the hand: back along the arm and out from it, in arm lengths of size 1. */
    private static final float GEM_BACK = 0.22F, GEM_OUT = 0.13F;
    /** The thread: motes on the way at once, their size and the light's at the meeting point (blocks), a mote's way in ticks. */
    private static final int MOTES = 5;
    private static final float MOTE = 0.022F, LIGHT = 0.075F, MOTE_TICKS = 12.0F;
    /** The game's own soft round particle, tinted: nothing shipped. */
    private static final ResourceLocation DOT = ResourceLocation.withDefaultNamespace("textures/particle/flash.png");

    /** Development: fourteen numbers in place of the stance's row. */
    public static final String POSE_PROPERTY = "thaumicbases.dual.fppose";
    /** Development: "both" also lets the host draw its caster (to lay one over the other), "host" leaves the caster to the host. */
    public static final String CASTER_PROPERTY = "thaumicbases.dual.fpcaster";
    /** Development: the caster's size in place of {@link #CASTER_SIZE}. */
    public static final String SIZE_PROPERTY = "thaumicbases.dual.fpsize";
    /** Development: "off" switches the view's kick off. */
    public static final String KICK_PROPERTY = "thaumicbases.dual.fpkick";

    private DualCastFirstPerson() {
    }

    /** The tip the host drew last (view space of the hand), when the caster was taken over, and the fields of view of world and hand. */
    private static final float[] TAKEN = new float[3];
    private static boolean taken;
    private static float takenAt = -1.0E9F, fovWorld = 70.0F, fovHand = 70.0F;

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (event.usedConfiguredFov()) {
            fovWorld = (float) event.getFOV();
        } else {
            fovHand = (float) event.getFOV();
        }
    }

    /**
     * Where the host drew the tip of the main hand's wand in its last frame, in the hand's view space: its tracker gives the point in
     * the world (through the world's projection), which is brought back behind the camera and onto the hand's field of view. False
     * when the host has no fresh point (the settled row is then used).
     */
    private static boolean hostTip(LocalPlayer player, float[] out) {
        WandTipTracker.WandSource source = WandTipTracker.heldWand(player, InteractionHand.MAIN_HAND);
        net.minecraft.world.phys.Vec3 world = source == null ? null : source.tip();
        if (world == null) {
            return false;
        }
        net.minecraft.client.Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f v = new Vector3f((float) (world.x - camera.getPosition().x), (float) (world.y - camera.getPosition().y),
                (float) (world.z - camera.getPosition().z)).rotate(new Quaternionf(camera.rotation()).conjugate());
        float ratio = (float) (Math.tan(Math.toRadians(fovHand * 0.5)) / Math.tan(Math.toRadians(fovWorld * 0.5)));
        if (!v.isFinite() || v.z > -0.2F || v.z < -3.0F) {
            return false;
        }
        out[0] = v.x * ratio;
        out[1] = v.y * ratio;
        out[2] = v.z;
        return true;
    }

    private static float[] row(LocalPlayer player) {
        String dev = System.getProperty(POSE_PROPERTY);
        if (dev != null && !dev.isEmpty()) {
            try {
                String[] parts = dev.split(",");
                float[] out = new float[14];
                for (int i = 0; i < 14; i++) {
                    out[i] = Float.parseFloat(parts[i].trim());
                }
                return out;
            } catch (RuntimeException ignored) {
                // the tuned row
            }
        }
        return (OffhandCastKeys.legacy() ? STANCES : STANCES_R9)[DualCast.stance(DualCast.delivery(player))];
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isInvisible() || !DualCast.active(player, event.getPartialTick())) {
            return;
        }
        ItemStack worn = BraceletApi.worn(player); // slot-walk: memo
        if (!(worn.getItem() instanceof CastingBracelet)) {
            return;
        }
        boolean offBracelet = player.getOffhandItem().getItem() instanceof CastingBracelet;
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            draw(event, player, worn, !offBracelet);
        } else if (offBracelet) {
            // the bracelet is held in the off hand: its resting arm is the arm drawn from the main hand's event
            event.setCanceled(true);
        }
    }

    private static float ease(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    /** Both hands, the caster and the thread, in view space. */
    private static void draw(RenderHandEvent event, LocalPlayer player, ItemStack bracelet, boolean fromBelow) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        float partial = event.getPartialTick();
        // the rebuilt path (U-5 part D): one set of continuous weights drives every drawn value; none is set outright
        boolean r9 = !OffhandCastKeys.legacy();
        DualBlend.Weights w = r9 ? DualCast.weights(player, partial) : null;
        float join = r9 ? w.caster : DualCast.join(player, partial);
        float kick = r9 ? 0.0F : DualCast.thrust(player, partial);
        float push = r9 ? w.along : 0.0F;
        float bob = r9 ? -DIP * w.dip + OffhandCastKeys.TUNE[OffhandCastKeys.T_BREATH_W] * w.breath : 0.0F;
        float flinch = DualCast.flinch(player, partial);
        float time = player.tickCount + partial;
        HumanoidArm arm = player.getMainArm().getOpposite();
        float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float[] c = row(player);
        DualCast.State state = DualCast.STATES.get(player);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();

        // the bracelet hand: up from below the view to its place; a refusal brings it most of the way and shakes it off
        // the arm is in the view from the first frame and settles softly: fast at first, slow at the end
        float lin = DualCast.joinLinear(player, partial);
        float armUp = r9 ? w.bracelet : 1.0F - (1.0F - lin) * (1.0F - lin) * (1.0F - lin);
        float up = Math.max(armUp, FLINCH_UP * flinch);
        Vector3f hand = new Vector3f(side * c[0], c[1], c[2]);
        Vector3f elbow = new Vector3f(side * c[3], c[4], c[5]);
        float low = (fromBelow ? RISE : 0.25F) * (1.0F - up);
        hand.add(side * FLINCH_SHAKE * DualCast.shake(player, partial), -low + bob, -PUSH * 0.5F * kick);
        elbow.add(0.0F, -low, 0.0F);

        // the caster: from the host's hold to its place on the line; a released charge jabs it forward
        ItemStack held = player.getMainHandItem();
        boolean caster = held.getItem() instanceof FocusCaster && !(held.getItem() instanceof CastingBracelet);
        String dev = System.getProperty(CASTER_PROPERTY, "");
        Vector3f tip = null;
        pose.pushPose();
        pose.translate(0.0F, event.getEquipProgress() * -0.6F, 0.0F);
        if (caster && join > 0.0F && !"host".equals(dev)) {
            // look round 2: a staff is held further down and reaches further than a wand; starting it from the wand's hold was a snap
            boolean staffHeld = held.getItem() instanceof ItemWand && WandItemSpecialRenderer.extract(held).rod().staff();
            boolean beamHeld = state != null && state.beam;
            float[] hold = staffHeld ? (beamHeld ? HOLD_STAFF_BEAM : HOLD_STAFF) : beamHeld ? HOLD_BEAM : HOLD;
            float reach = staffHeld ? STAFF_REACH : CASTER_REACH;
            // the host sways its caster slowly about the grip, so the settled row is a few degrees off what it drew last: the caster
            // starts from the tip the host showed in its last frame (measured once, as this takes the caster over)
            if (time - takenAt > 2.0F) {
                taken = held.getItem() instanceof ItemWand && hostTip(player, TAKEN);
            }
            takenAt = time;
            float holdX = taken ? TAKEN[0] : side * hold[3], holdY = taken ? TAKEN[1] : hold[4], holdZ = taken ? TAKEN[2] : hold[5];
            Vector3f grip = new Vector3f(Mth.lerp(join, side * hold[0], side * c[9]), Mth.lerp(join, hold[1], c[10]), Mth.lerp(join, hold[2], c[11]));
            tip = new Vector3f(Mth.lerp(join, holdX, side * c[6]), Mth.lerp(join, holdY, c[7]),
                    Mth.lerp(join, holdZ, c[8] - PUSH * kick));
            tip.y += bob;
            float size = CASTER_SIZE;
            try {
                size = Float.parseFloat(System.getProperty(SIZE_PROPERTY, ""));
            } catch (NumberFormatException ignored) {
                // the measured size
            }
            Vector3f line = new Vector3f(tip).sub(grip).normalize();
            if (r9 && push != 0.0F) {
                // a charged release: both hands and the caster draw back, then go forward, along the line
                tip.fma(push, line);
                hand.fma(push, line);
            }
            if (!"both".equals(dev)) {
                event.setCanceled(true);
            }
            if (held.getItem() instanceof ItemWand) {
                // the host's wand, drawn by the host's own public draw call in its own model space (length along y, the end
                // that casts at tipModelY, as its first-person hand draws it): the end that casts is put on the tip asked for,
                // and the host is shown that same point, so its beam and swirl leave from the drawn tip whatever the wand's
                // length (wand, sceptre, staff)
                WandItemSpecialRenderer.WandArg parts = WandItemSpecialRenderer.extract(held);
                float tipY = WandItemSpecialRenderer.tipModelY(parts);
                pose.pushPose();
                pose.translate(tip.x, tip.y, tip.z);
                pose.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, line.x, line.y, line.z));
                // an edge of the rod towards the eye, as the host holds it (a flat face there read as another wand at the take-over)
                pose.mulPose(Axis.YP.rotationDegrees(45.0F));
                pose.scale(WAND_SIZE, WAND_SIZE * 1.1F, WAND_SIZE);
                pose.mulPose(Axis.XP.rotationDegrees(180.0F));
                pose.translate(0.0F, -tipY, 0.0F);
                WandTipTracker.capture(player, InteractionHand.MAIN_HAND, held, pose, tipY);
                WandRenderers.render(WandItemSpecialRenderer.context(held, parts, pose, buffers, light, OverlayTexture.NO_OVERLAY, null, true));
                pose.popPose();
            } else {
                // another caster: the game's third-person item, its length along the line (its tip near the point asked for)
                grip.set(tip).fma(-CASTER_REACH * size, line);
                boolean left = player.getMainArm() == HumanoidArm.LEFT;
                pose.pushPose();
                pose.translate(grip.x, grip.y, grip.z);
                pose.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, line.x, line.y, line.z));
                pose.scale(size, size, size);
                mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, held,
                        left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, pose, buffers, light);
                pose.popPose();
            }
            if (r9) {
                // card D1: the main forearm on the caster's grip, its elbow keeping the offset of the settled pose; its size comes in
                // from the host's arm on the caster's own weight, so the host's arm (cancelled with the caster) is not replaced by a jump
                // look round 2: the host draws no arm at its hold, so a forearm there at the first dual frame was the visible snap;
                // it now comes up from under the view onto the grip while the caster starts to move, at one size
                float under = MAIN_DROP * (1.0F - join) * (1.0F - join);
                Vector3f mainHand = new Vector3f(tip).fma(-reach * size, line).add(0.0F, -under, 0.0F);
                Vector3f mainElbow = new Vector3f(mainHand).add(side * MAIN_OFFSET[0], MAIN_OFFSET[1], MAIN_OFFSET[2]);
                arm(pose, buffers, light, player, renderer, player.getMainArm(), mainHand, mainElbow, -side * MAIN_ROLL,
                        MAIN_SIZE, ItemStack.EMPTY);
            }
        }
        if (up > 0.0F) {
            arm(pose, buffers, light, player, renderer, arm, hand, elbow, -side * c[13], c[12], bracelet);
        }
        if (tip != null && join > 0.0F && !"off".equals(System.getProperty(DualCastFx.FX_PROPERTY))) {
            Vector3f along = new Vector3f(hand).sub(elbow).normalize();
            Vector3f out = new Vector3f(0.0F, 1.0F, 0.0F).fma(-along.y, along).normalize();
            Vector3f gem = new Vector3f(hand).fma(-GEM_BACK * c[12], along).fma(GEM_OUT * c[12], out);
            thread(pose, buffers, gem, tip, state == null ? 0xFFFFFF : state.color, time, join, kick, r9 ? w.light : 1.0F, state != null && state.marked);
        }
        pose.popPose();
    }

    /**
     * One of the player's arms as a forearm from {@code elbow} with the middle of its hand on {@code hand} (view space), and the
     * band on its wrist.
     */
    private static void arm(PoseStack pose, MultiBufferSource buffers, int light, LocalPlayer player, PlayerRenderer renderer,
                            HumanoidArm arm, Vector3f hand, Vector3f elbow, float roll, float size, ItemStack bracelet) {
        boolean right = arm == HumanoidArm.RIGHT;
        Vector3f along = new Vector3f(hand).sub(elbow).normalize();
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, along.x, along.y, along.z));
        pose.mulPose(Axis.YP.rotationDegrees(roll));
        pose.scale(size, size, size);
        pose.translate(right ? ARM_OUT : -ARM_OUT, -ARM_DOWN, 0.0F);
        if (right) {
            renderer.renderRightHand(pose, buffers, light, player);
        } else {
            renderer.renderLeftHand(pose, buffers, light, player);
        }
        if (bracelet.getItem() instanceof CastingBracelet item) {
            pose.pushPose();
            (right ? renderer.getModel().rightArm : renderer.getModel().leftArm).translateAndRotate(pose);
            BraceletBandRenderer.draw(pose, buffers, item.kind(), arm, player.getSkin().model() == PlayerSkin.Model.SLIM, light,
                    BraceletBandRenderer.gemColor(bracelet));
            pose.popPose();
        }
        pose.popPose();
    }

    /**
     * The thread from the gem to the meeting point and the light there: soft dots facing the eye, placed from the time alone
     * (no spawning, so nothing pulses), each fading in from the gem and out into the light.
     */
    private static void thread(PoseStack pose, MultiBufferSource buffers, Vector3f gem, Vector3f tip, int color, float time, float join,
                               float kick, float swell, boolean marked) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(DOT));
        int r = color >> 16 & 0xFF, g = color >> 8 & 0xFF, b = color & 0xFF;
        float speed = marked ? 1.6F : 1.0F;
        for (int i = 0; i < MOTES; i++) {
            float u = (time * speed / MOTE_TICKS + (float) i / MOTES) % 1.0F;
            float show = Mth.sin(u * Mth.PI);
            float x = Mth.lerp(u, gem.x, tip.x), y = Mth.lerp(u, gem.y, tip.y) + 0.012F * show, z = Mth.lerp(u, gem.z, tip.z);
            dot(pose, vc, x, y, z, MOTE * (0.7F + 0.3F * show), r, g, b, (int) (230.0F * show * join));
        }
        float glow = LIGHT * (marked ? 1.25F : 1.0F) * (1.0F + 0.06F * Mth.sin(time * 0.3F) + 1.2F * kick) * swell;
        dot(pose, vc, tip.x, tip.y, tip.z + 0.001F, glow, r, g, b, (int) (150.0F * join));
        dot(pose, vc, tip.x, tip.y, tip.z + 0.002F, glow * 0.45F, 255, 255, 255, (int) (200.0F * join));
    }

    private static void dot(PoseStack pose, VertexConsumer vc, float x, float y, float z, float half, int r, int g, int b, int a) {
        if (a <= 0) {
            return;
        }
        PoseStack.Pose last = pose.last();
        vc.addVertex(last.pose(), x - half, y - half, z).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0.0F, 0.0F, 1.0F);
        vc.addVertex(last.pose(), x + half, y - half, z).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0.0F, 0.0F, 1.0F);
        vc.addVertex(last.pose(), x + half, y + half, z).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0.0F, 0.0F, 1.0F);
        vc.addVertex(last.pose(), x - half, y + half, z).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0.0F, 0.0F, 1.0F);
    }

    /**
     * The view: the kick when a marked charge is let go (up and back down, nought before and after, so the aim is not moved: the
     * cast has left by then), and the body's turn seen from the eyes. Only the own player, only in first person.
     */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || DualCast.STATES.isEmpty() || !mc.options.getCameraType().isFirstPerson()
                || event.getCamera().getEntity() != player) {
            return;
        }
        float partial = (float) event.getPartialTick();
        boolean r9 = !OffhandCastKeys.legacy();
        DualBlend.Weights w = r9 ? DualCast.weights(player, partial) : null;
        // the new path: the keys' own camera kick (degrees, up and back down on the charged release's clock)
        float kick = r9 ? 0.0F : DualCast.thrust(player, partial);
        if (r9 && w.camKick > 0.0F && !"off".equals(System.getProperty(KICK_PROPERTY))) {
            event.setPitch(event.getPitch() - w.camKick);
        }
        if (kick > 0.0F && !"off".equals(System.getProperty(KICK_PROPERTY))) {
            event.setPitch(event.getPitch() - VIEW_KICK * kick);
        }
        // the head tips towards the caster while the stance is held, and the view sweeps a little with the turning body as it
        // comes up or goes down: back on the real look once settled (the cast goes along the real look); on the new path on the
        // body's weight (the mean of the two hands'), so it moves with them
        float join = r9 ? w.body : DualCast.join(player, partial);
        float turn = DualCastArmPose.STANCES[DualCast.stance(DualCast.delivery(player))][1];
        if (join > 0.0F && turn > 0.0F) {
            float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            event.setRoll(event.getRoll() + side * VIEW_ROLL * turn * join);
            event.setYaw(event.getYaw() + side * VIEW_SWEEP * turn * 4.0F * join * (1.0F - join));
        }
    }
}
