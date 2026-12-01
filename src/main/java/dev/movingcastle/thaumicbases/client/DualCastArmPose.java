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

    /** Index into a row of {@link #STANCES}. */
    private static final int MODE = 0, TURN = 1, LEAD_IN = 2, REACH = 3, STRIDE = 4;
    /** {@link #MODE}: the caster drawn back and levelled at the leading hand; turned on the caster itself. */
    private static final float DRAWN = 0.0F, SELF = 2.0F;
    /**
     * The two stances (the user, 2026-12-01: first every delivery but those centred on the caster and those on the caster itself
     * in the base stance; then the raised-wand stance for those centred on the caster removed, so they use the base stance too): the mode; how far the body turns side-on (radians); how far the leading hand is brought in from the line
     * towards the body's front (radians); how far the caster's tip passes the leading hand (pixels); the stride (radians at the hip).
     * <ul>
     * <li>base (line, lob, touch, fan, ground, around): bladed, the bracelet side and its leg leading, the caster levelled from behind so
     *     its tip meets the leading hand.</li>
     * <li>inward: the caster itself: the caster upright before the face, its tip turned back, the bracelet hand on the chest.</li>
     * </ul>
     */
    static final float[][] STANCES = {
            {DRAWN, 1.05F, 0.12F, 1.0F, 0.36F},
            {SELF, 0.0F, 0.0F, 0.0F, 0.0F}};

    /** Pixels: an arm from the shoulder to the middle of the hand; the caster from the hand to its tip; the gem behind the hand. */
    private static final float ARM = 10.0F, GEM = 3.0F;
    static final float WAND = 11.0F;
    /**
     * The caster's hand, drawn back: this far out in front of the chest from the line, this far below it, and its shoulder
     * brought forward this far (pixels).
     */
    private static final float FRONT = 5.5F, DROP = 0.5F, SHOULDER = 2.0F;
    /** The tip rides this far over the leading hand (pixels). */
    private static final float OVER = 1.5F;
    /** A released charge kicks both arms up this far and jabs the caster forward (pixels); a refusal throws the bracelet arm out and down. */
    static final float KICK = 0.22F, JAB = 3.0F, FLINCH_OUT = 0.75F, FLINCH_DOWN = 0.65F, FLINCH_SHAKE = 0.12F;
    /** The host's bow hold: the caster's arm 0.1 in, the other 0.5 in (vanilla's own numbers). */
    private static final float HOLD_MAIN_IN = 0.1F, HOLD_OFF_IN = 0.5F;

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
        float[] row = STANCES[DualCast.stance(DualCast.delivery(entity))];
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
        return WAND;
    }

    private static boolean tilts() {
        return itemHook && !"off".equals(System.getProperty(TILT_PROPERTY));
    }

    private static void apply(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        float join = DualCast.join(entity, partial);
        float kick = DualCast.thrust(entity, partial);
        float flinch = DualCast.flinch(entity, partial);
        // side: 1 when the caster is in the right hand
        float side = entity.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        ModelPart main = side > 0.0F ? model.rightArm : model.leftArm;
        ModelPart off = side > 0.0F ? model.leftArm : model.rightArm;
        ModelPart leadLeg = side > 0.0F ? model.leftLeg : model.rightLeg;
        ModelPart rearLeg = side > 0.0F ? model.rightLeg : model.leftLeg;
        float[] k = kind(entity);
        boolean using = entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.MAIN_HAND;
        // where the arms are without the join: the host's hold while the caster is used (this pose stands in for it), else as posed
        float holdPitch = model.head.xRot - Mth.HALF_PI, holdYaw = model.head.yRot;
        float mainX = using ? holdPitch : main.xRot, mainY = using ? holdYaw - side * HOLD_MAIN_IN : main.yRot, mainZ = using ? 0.0F : main.zRot;
        float offX = using ? holdPitch : off.xRot, offY = using ? holdYaw + side * HOLD_OFF_IN : off.yRot, offZ = using ? 0.0F : off.zRot;
        // the body is turned side-on under the head (beforePlayer): the head stays on the real look
        float head = Mth.wrapDegrees(model.head.yRot * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD - side * k[TURN] * join;
        model.head.yRot = head;
        DualCast.State state = DualCast.STATES.get(entity);
        float tx, ty, tz, ox, oy, oz;
        float ax = 0.0F, ay = -1.0F, az = 0.0F;
        boolean tilt = tilts();
        if (k[MODE] == DRAWN) {
            float pitch = model.head.xRot;
            float lead = head + side * k[LEAD_IN];
            float dx = -Mth.sin(lead) * Mth.cos(pitch), dy = Mth.sin(pitch), dz = -Mth.cos(lead) * Mth.cos(pitch);
            // the leading hand, out along the line from its shoulder
            float lx = side * 5.0F + ARM * dx, ly = 2.0F + ARM * dy, lz = ARM * dz;
            ox = pitch - Mth.HALF_PI;
            oy = lead;
            oz = 0.0F;
            if (tilt) {
                // the caster's hand: back along the line by the caster's length, and out in front of the chest
                float length = wand() - k[REACH];
                float flat = Mth.sqrt(dx * dx + dz * dz);
                float nx = flat < 1.0E-3F ? 0.0F : side * dz / flat, nz = flat < 1.0E-3F ? -1.0F : -side * dx / flat;
                if (nz > 0.0F) {
                    nx = -nx;
                    nz = -nz;
                }
                float jab = JAB * kick;
                float hx = lx - (length - jab) * dx + FRONT * nx, hy = ly - (length - jab) * dy + DROP, hz = lz - (length - jab) * dz + FRONT * nz;
                float sx = -side * 5.0F, sy = 2.0F, sz = -SHOULDER * join;
                float vx = hx - sx, vy = hy - sy, vz = hz - sz;
                float len = Mth.sqrt(vx * vx + vy * vy + vz * vz);
                vx /= len;
                vy /= len;
                vz /= len;
                float sin = -Mth.sqrt(Math.max(1.0E-6F, 1.0F - vy * vy));
                tx = -((float) Math.acos(Mth.clamp(vy, -1.0F, 1.0F)));
                ty = (float) Mth.atan2(vx / sin, vz / sin);
                tz = 0.0F;
                main.z = sz;
                // the caster runs from where that hand really is to just over the leading hand
                float px = sx + ARM * vx, py = sy + ARM * vy, pz = sz + ARM * vz;
                ax = lx - px;
                ay = ly - OVER - py;
                az = lz - pz;
            } else {
                // no say over the caster's angle: both arms out along the line, as the host holds it
                tx = pitch - Mth.HALF_PI;
                ty = head - side * HOLD_MAIN_IN;
                tz = 0.0F;
                ax = dx;
                ay = dy;
                az = dz;
            }
            if (state != null) {
                state.gemX = lx - GEM * dx;
                state.gemY = ly - GEM * dy;
                state.gemZ = lz - GEM * dz;
                state.tipX = lx + k[REACH] * dx;
                state.tipY = ly - OVER + k[REACH] * dy;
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
            state.turned = side * k[TURN] * join;
            state.drawn = true;
        }
        float up = KICK * kick;
        main.xRot = Mth.lerp(join, mainX, tx) - up;
        main.yRot = Mth.lerp(join, mainY, ty);
        main.zRot = Mth.lerp(join, mainZ, tz);
        off.xRot = Mth.lerp(join, offX, ox) - up + FLINCH_DOWN * flinch;
        off.yRot = Mth.lerp(join, offY, oy) - side * (FLINCH_OUT * flinch + FLINCH_SHAKE * DualCast.shake(entity, partial));
        off.zRot = Mth.lerp(join, offZ, oz);
        if (tilt && join > 0.0F) {
            float len = Mth.sqrt(ax * ax + ay * ay + az * az);
            AXIS.set(ax / len, ay / len, az / len);
            tilted = entity;
            tiltedArm = entity.getMainArm();
            tiltedPart = main;
            tiltAmount = join;
        }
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
        float join = DualCast.join(player, event.getPartialTick());
        if (join > 0.0F) {
            turnedBy = (player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F) * kind(player)[TURN] * join;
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
