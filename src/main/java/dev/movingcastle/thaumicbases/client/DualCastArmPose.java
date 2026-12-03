package dev.movingcastle.thaumicbases.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.thaumicbases.ThaumicBases;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Third person, dual casting (U-3): the stance of a player whose bracelet is joined to the caster in the main hand
 * ({@link DualCast}), one per way the caster's spell is delivered.
 * <p>
 * The base stance (a cast along a line) is the user's: "like think of how we did the ukulele, with their off hand's corresponding
 * leg pointing forward and the wand arm from behind so the wand's length can make its tip meet up with the offhand" (2026-12-01).
 * The body turns side-on under the head (drawn only, as the ukulele's aim does it: the entity's yaw and the cast do not change),
 * the bracelet side leading: that leg steps towards the target and the bracelet arm is held out along the look. The caster's arm
 * is the rear arm: its hand is drawn back before the chest, and the caster lies levelled from that hand along the line, its tip
 * at the bracelet hand. Deliveries centred on the caster or on the caster itself have their own stance (see {@link #STANCES}).
 * <p>
 * The host's caster is used like a bow, so while it channels or charges the game poses only the using arm; this pose therefore
 * goes on the MAIN arm (two-handed) and sets both arms, the head's counter-turn and the legs. A {@link HumanoidModel.ArmPose}
 * added through {@code META-INF/enumextensions.json} ({@code THAUMICBASES_DUAL_CAST}).
 * <p>
 * The game draws a held item at a right angle to the arm and has no event for it in third person, so the caster's angle comes from
 * one injection into vanilla's item-in-hand layer ({@code mixin/client/DualCastItemAngleMixin}), which calls {@link #tiltHeldItem}.
 * Should that injection not apply (another mod changed the method), the caster's arm is held out along the line beside the
 * bracelet arm instead, the caster upright in it as the host holds it.
 * <p>
 * Costs nothing for a player with no dual cast: {@link #beforePlayer} returns on {@link DualCast#active}, {@link #tiltHeldItem}
 * on one comparison.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class DualCastArmPose {
    public static final EnumProxy<HumanoidModel.ArmPose> POSE = new EnumProxy<>(HumanoidModel.ArmPose.class,
            true, (IArmPoseTransformer) DualCastArmPose::apply);

    /** The stance rows and lengths live in {@link DualCastStance} (pure, so tools can run and tune them); the indices are its. */
    private static final int MODE = DualCastStance.MODE, TURN = DualCastStance.TURN, REACH = DualCastStance.REACH, STRIDE = DualCastStance.STRIDE;
    private static final float DRAWN = DualCastStance.DRAWN;
    static final float[][] STANCES = DualCastStance.STANCES;
    /** A refusal throws the bracelet arm out and down. */
    static final float FLINCH_OUT = 0.75F, FLINCH_DOWN = 0.65F, FLINCH_SHAKE = 0.12F;
    /** The host's bow hold: the caster's arm 0.1 in, the other 0.5 in (vanilla's own numbers). */
    private static final float HOLD_MAIN_IN = 0.1F, HOLD_OFF_IN = 0.5F;
    /** Reused every frame (the render thread only). */
    private static final DualCastStance.Out OUT = new DualCastStance.Out();

    /** Development: five numbers in place of the stance's row of {@link #STANCES}. */
    public static final String POSE_PROPERTY = "thaumicbases.dual.pose";
    /** Development: "off" leaves the held caster at the game's own angle (as when the injection does not apply). */
    public static final String TILT_PROPERTY = "thaumicbases.dual.tilt";
    /** Development: the caster's length from hand to tip, pixels, in place of {@link #WAND}. */
    public static final String WAND_PROPERTY = "thaumicbases.dual.wand";

    /** Set by the first call of the injection: the game does call {@link #tiltHeldItem}. */
    private static boolean itemHook;
    /** The player whose caster is to be turned in this draw, its arm, and the line the caster lies along (model space). */
    private static LivingEntity tilted;
    private static HumanoidArm tiltedArm;
    private static ModelPart tiltedPart;
    private static float tiltAmount;
    private static final Vector3f AXIS = new Vector3f(), LOCAL = new Vector3f();
    private static final Quaternionf FRAME = new Quaternionf(), TURNED = new Quaternionf(), EASED = new Quaternionf();
    /** The body's turn put on the pose stack for the player being drawn, taken off again after it. */
    private static LivingEntity turned;
    private static float turnedBy;

    private DualCastArmPose() {
    }

    private static float[] kind(LivingEntity entity) {
        float[] row = (OffhandCastKeys.legacy() ? STANCES : DualCastStance.STANCES_R9)[DualCast.stance(DualCast.delivery(entity))];
        String dev = System.getProperty(POSE_PROPERTY);
        if (dev == null || dev.isEmpty()) {
            return row;
        }
        try {
            String[] parts = dev.split(",");
            float[] out = new float[5];
            for (int i = 0; i < 5; i++) {
                out[i] = Float.parseFloat(parts[i].trim());
            }
            return out;
        } catch (RuntimeException ignored) {
            return row;
        }
    }

    private static float wand() {
        String dev = System.getProperty(WAND_PROPERTY);
        if (dev != null && !dev.isEmpty()) {
            try {
                return Float.parseFloat(dev);
            } catch (NumberFormatException ignored) {
                // the measured length
            }
        }
        return DualCastStance.TUNE[DualCastStance.WAND];
    }

    private static boolean tilts() {
        return itemHook && !"off".equals(System.getProperty(TILT_PROPERTY));
    }

    private static void apply(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        boolean r9 = !OffhandCastKeys.legacy();
        DualBlend.Weights w = r9 ? DualCast.weights(entity, partial) : null;
        // join: the body's (turn, legs, shoulder); jm the caster arm's, jo the bracelet arm's (the same on the 0.16.2 path)
        float join = r9 ? w.body : DualCast.join(entity, partial);
        float jm = r9 ? w.caster : join, jo = r9 ? w.bracelet : join;
        // the charged release's forward kick: the keys' push forward of the line (their peak, 0.05, is 1), after the draw-back
        float kick = r9 ? Math.max(0.0F, w.along) / DualBlend.FORWARD_PEAK : DualCast.thrust(entity, partial);
        float flinch = DualCast.flinch(entity, partial);
        // side: 1 when the caster is in the right hand
        float side = entity.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        ModelPart main = side > 0.0F ? model.rightArm : model.leftArm;
        ModelPart off = side > 0.0F ? model.leftArm : model.rightArm;
        ModelPart leadLeg = side > 0.0F ? model.leftLeg : model.rightLeg;
        ModelPart rearLeg = side > 0.0F ? model.rightLeg : model.leftLeg;
        float[] k = kind(entity);
        boolean using = entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.MAIN_HAND;
        DualCast.State state = DualCast.STATES.get(entity);
        if (r9 && state != null) {
            // the hold the hands start from is read once, at the start, and kept: the use ending in the middle of a released
            // charge's parting must not swap the hold under the blend
            if (!state.holdLatched) {
                state.holdUsing = using;
                state.holdLatched = true;
            } else if (!state.joined && join <= 0.0F) {
                state.holdLatched = false;
            }
            using = state.holdUsing;
        }
        // where the arms are without the join: the host's hold while the caster is used (this pose stands in for it), else as posed
        float holdPitch = model.head.xRot - Mth.HALF_PI, holdYaw = model.head.yRot;
        float mainX = using ? holdPitch : main.xRot, mainY = using ? holdYaw - side * HOLD_MAIN_IN : main.yRot, mainZ = using ? 0.0F : main.zRot;
        float offX = using ? holdPitch : off.xRot, offY = using ? holdYaw + side * HOLD_OFF_IN : off.yRot, offZ = using ? 0.0F : off.zRot;
        // the body is turned side-on under the head (beforePlayer): the head stays on the real look
        float turn = turnOf(k[TURN], side, join, w);
        float head = Mth.wrapDegrees(model.head.yRot * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD - turn;
        model.head.yRot = head;
        float tx, ty, tz, ox, oy, oz;
        float ax = 0.0F, ay = -1.0F, az = 0.0F;
        boolean tilt = tilts();
        if (k[MODE] == DRAWN) {
            // the geometry is DualCastStance's (pure): arms, the caster's line, the hands
            DualCastStance.Out o = OUT;
            DualCastStance.drawn(o, k, side, head, model.head.xRot, join, kick, tilt, wand());
            float dx = o.dx, dy = o.dy, dz = o.dz, lx = o.lx, ly = o.ly, lz = o.lz;
            float gem = DualCastStance.TUNE[DualCastStance.GEM], over = DualCastStance.TUNE[DualCastStance.OVER];
            tx = o.tx;
            ty = o.ty;
            tz = o.tz;
            ox = o.ox;
            oy = o.oy;
            oz = o.oz;
            ax = o.ax;
            ay = o.ay;
            az = o.az;
            if (o.drawnBack) {
                main.z = o.shoulderZ;
            }
            if (state != null) {
                state.gemX = lx - gem * dx;
                state.gemY = ly - gem * dy;
                state.gemZ = lz - gem * dz;
                state.tipX = lx + k[REACH] * dx;
                state.tipY = ly - over + k[REACH] * dy;
                state.tipZ = lz + k[REACH] * dz;
                state.lineX = dx;
                state.lineY = dy;
                state.lineZ = dz;
            }
            if (!model.riding) {
                // the leading leg steps towards the target, toes on it; the rear leg braces the other way
                float flat = Math.max(1.0E-3F, Mth.sqrt(dx * dx + dz * dz));
                float ex = dx / flat, ez = dz / flat;
                float stride = k[STRIDE];
                leadLeg.xRot = Mth.lerp(join, leadLeg.xRot, (float) Math.asin(stride * ez) + 0.3F * leadLeg.xRot);
                leadLeg.zRot = Mth.lerp(join, leadLeg.zRot, (float) -Math.asin(stride * ex));
                leadLeg.yRot = Mth.lerp(join, leadLeg.yRot, 0.8F * head);
                rearLeg.xRot = Mth.lerp(join, rearLeg.xRot, (float) Math.asin(-0.6F * stride * ez) + 0.3F * rearLeg.xRot);
                rearLeg.zRot = Mth.lerp(join, rearLeg.zRot, (float) -Math.asin(-0.6F * stride * ex));
            }
        } else {
            // on the caster itself: the caster upright before the face, tip turned back, the bracelet hand on the chest
            tx = -1.05F;
            ty = -side * 0.38F;
            tz = 0.0F;
            ox = -0.85F;
            oy = side * 1.05F;
            oz = 0.0F;
            ax = 0.0F;
            ay = -0.86F;
            az = 0.51F;
            if (state != null) {
                state.gemX = side * 1.0F;
                state.gemY = 7.0F;
                state.gemZ = -4.0F;
                state.tipX = 0.0F;
                state.tipY = -3.0F;
                state.tipZ = -5.0F;
                state.lineX = 0.0F;
                state.lineY = 0.0F;
                state.lineZ = 1.0F;
            }
        }
        if (state != null) {
            state.turned = turn;
            state.drawn = true;
        }
        float up = DualCastStance.TUNE[DualCastStance.KICK] * kick;
        // the contact dip (down, 0.04 rad) and the charged release's draw-back (0.08 rad) on both arms: new path only
        float down = r9 ? DUAL_DIP * w.dip + w.back3 : 0.0F;
        main.xRot = Mth.lerp(jm, mainX, tx) - up + down;
        main.yRot = Mth.lerp(jm, mainY, ty);
        main.zRot = Mth.lerp(jm, mainZ, tz);
        off.xRot = Mth.lerp(jo, offX, ox) - up + down + FLINCH_DOWN * flinch;
        off.yRot = Mth.lerp(jo, offY, oy) - side * (FLINCH_OUT * flinch + FLINCH_SHAKE * DualCast.shake(entity, partial));
        off.zRot = Mth.lerp(jo, offZ, oz);
        if (tilt && jm > 0.0F) {
            float len = Mth.sqrt(ax * ax + ay * ay + az * az);
            AXIS.set(ax / len, ay / len, az / len);
            tilted = entity;
            tiltedArm = entity.getMainArm();
            tiltedPart = main;
            tiltAmount = jm;
        }
    }

    /** The contact dip of the arms (radians, 5.4); the held sway of the body's turn (radians, 5.2's 40 tick sway, both arms in one shape). */
    private static final float DUAL_DIP = 0.04F, DUAL_SWAY = 0.02F, DUAL_LEAN = 5.0F;

    /** The body's turn (radians, signed for the caster's side): the stance's, plus on the new path the held sway. */
    private static float turnOf(float row, float side, float join, DualBlend.Weights w) {
        return side * (row * join + (w == null ? 0.0F : row > 0.0F ? DUAL_SWAY * w.breath : 0.0F));
    }

    /**
     * Called by the injection into the game's item-in-hand layer, just before a held item is drawn in third person, with the pose
     * stack in the hand's frame: turns the caster of the player being drawn from the game's angle (at a right angle to the arm) to
     * the line {@link #apply} chose. One comparison for every other item and entity; nothing is allocated; the stack is the
     * layer's own pushed entry.
     */
    public static void tiltHeldItem(LivingEntity entity, HumanoidArm arm, PoseStack pose) {
        itemHook = true;
        if (entity != tilted || arm != tiltedArm) {
            return;
        }
        // the hand's frame as the layer builds it: the arm's own turn, then a quarter turn down and a half turn round
        FRAME.rotationZYX(tiltedPart.zRot, tiltedPart.yRot, tiltedPart.xRot).rotateX(-Mth.HALF_PI).rotateY(Mth.PI).conjugate();
        LOCAL.set(AXIS).rotate(FRAME);
        // a held item's length runs along +y of that frame
        TURNED.rotationTo(0.0F, 1.0F, 0.0F, LOCAL.x, LOCAL.y, LOCAL.z);
        pose.mulPose(EASED.identity().slerp(TURNED, tiltAmount));
    }

    /** After the bracelet's own cast pose (normal priority), before the ukulele's (which holds both arms and returns first). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void beforePlayer(RenderPlayerEvent.Pre event) {
        LivingEntity player = event.getEntity();
        tilted = null;
        turned = null;
        if (!DualCast.active(player, event.getPartialTick())) {
            return;
        }
        PlayerModel<?> model = event.getRenderer().getModel();
        if (player.getMainArm() == HumanoidArm.RIGHT) {
            model.rightArmPose = POSE.getValue();
        } else {
            model.leftArmPose = POSE.getValue();
        }
        boolean r9 = !OffhandCastKeys.legacy();
        DualBlend.Weights w = r9 ? DualCast.weights(player, event.getPartialTick()) : null;
        float join = r9 ? w.body : DualCast.join(player, event.getPartialTick());
        if (join > 0.0F) {
            float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            turnedBy = turnOf(kind(player)[TURN], side, join, w);
            turned = player;
            // no push: the dispatcher's own push around the renderer drops this if the Post event never comes
            event.getPoseStack().mulPose(Axis.YP.rotation(-turnedBy));
            if (r9 && join > 0.0F && !player.isPassenger() && !player.isVisuallySwimming() && !player.isFallFlying() && !player.isSleeping()) {
                // the 5 degree lean of part C, in step with the stance's weight: the same push as the off-hand wand's
                OffhandWandLook.pushLean(event.getPoseStack(), player, event.getPartialTick(), turnedBy, DUAL_LEAN * join);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void afterPlayer(RenderPlayerEvent.Post event) {
        if (turned == event.getEntity()) {
            OffhandWandLook.popLean(event.getPoseStack());
            event.getPoseStack().mulPose(Axis.YP.rotation(turnedBy));
        }
        turned = null;
        tilted = null;
    }

    /**
     * A point of the drawn body (model space, pixels: x to the body's left, y down from the neck's height 0, z to its back) in the
     * world, for a body turned {@code turnedRad} to its right.
     */
    static Vec3 world(LivingEntity entity, float x, float y, float z, float turnedRad) {
        float scale = 0.9375F / 16.0F;
        float yaw = Mth.rotLerp(1.0F, entity.yBodyRotO, entity.yBodyRot) + turnedRad * Mth.RAD_TO_DEG;
        return new Vec3(-x * scale, (24.0F - y) * scale, z * scale).yRot((180.0F - yaw) * Mth.DEG_TO_RAD).add(entity.position());
    }
}
