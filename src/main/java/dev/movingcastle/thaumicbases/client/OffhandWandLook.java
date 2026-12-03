package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellSummary;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.client.model.WandItemSpecialRenderer;
import com.leclowndu93150.thaumaturge.client.render.TTRenderTypes;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.castlelib.client.rig.RigPose;
import dev.movingcastle.castlelib.client.rig.RigPoseEvent;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.client.OffhandCastKeys.Third;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The look of the off-hand wand cast (0.16.0): the cast key fires the worn bracelet through the wand in the off hand. The user,
 * 2026-12-01: "wands in offhand should cast through the wand with your bracelet rendered and glowing"; "Render it so the wand is
 * pointed straight and arm rendered raised with hand and bracelet visible and foci glowing. an appropriate pose with the offhand
 * leg taking the forward position. Reuse the ring animation [...] to indicate the wand is being "empowered" by the bracelet." The
 * ring they chose is Thaumaturge's sceptre rune ring.
 * <p>
 * Third person, all here: the off arm comes up a little under the line of sight ({@link #pose}, called from the bracelet's arm
 * pose), the wand in it is turned to lie straight along the look ({@link #heldItem}, called from the item-in-hand injection), the
 * off-hand side's leg steps forward and the body turns a little side-on under the head. Round the wand's upper shaft spins a ring
 * of glyphs drawn from Thaumaturge's own script texture, by reference (nothing shipped, no host code copied: the ring is laid out
 * and drawn here); the wand's focus and the bracelet's gem each carry a soft light in their own colour. The own view is
 * {@link OffhandWandFirstPerson}.
 * <p>
 * Everything is read from {@link BraceletCastState} (the server's fx); nothing is written there. Nothing ticks. A player with no
 * off-hand wand cast costs the bracelet arm's own "is it raised" look-up and, once per drawn player, one empty-map check; a held
 * item that is drawn costs one comparison. The stance's own ease is kept per player only while it runs.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class OffhandWandLook {
    /**
     * Development: "off" switches the whole look off (the "today" of a shot pair); "force" is a STAND-IN for the cast that does not
     * exist yet (P2): the own player's cast-key cast counts as going through the off-hand wand whenever one is held there.
     */
    public static final String PROPERTY = "thaumicbases.offwand";
    /** Development: "hand" puts the ring round the hand and the cuff (the alternative still); "tone" tints it with the bracelet's colour. */
    public static final String RING_PROPERTY = "thaumicbases.offwand.ring";

    /** The arm's, the stance's and the ring's numbers and the stance's geometry live in {@link OffhandWandStance} (pure, so tools can run and tune them). */
    private static final OffhandWandStance.Out OUT = new OffhandWandStance.Out();
    /** The ring's glyphs, and the glyphs in Thaumaturge's strip. */
    private static final int GLYPHS = 10, SCRIPT_GLYPHS = 16;
    /** Thaumaturge's glyph strip, by reference. */
    private static final ResourceLocation SCRIPT = ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/misc/script.png");
    /** The game's own soft round particle, tinted: nothing shipped. */
    private static final ResourceLocation DOT = ResourceLocation.withDefaultNamespace("textures/particle/flash.png");
    /** The ring's own colour: the amber of Thaumaturge's rune script. */
    private static final int AMBER = 0xFFA82E;

    /** Per player: the stance's value (0 to 1, linear) and the time it was last moved. Only players whose stance is not at rest. */
    private static final Map<LivingEntity, float[]> STANCE = new WeakHashMap<>();
    /** The player being drawn whose look is on, its casting arm, how far the arm is up (eased) and the stance (eased). */
    private static LivingEntity shown;
    private static HumanoidArm shownArm;
    private static float shownUp, shownStance;
    /** Whether the arm, the wand and the legs are posed here (not while lying flat: the bracelet's plain raise then). */
    private static boolean shownPose;
    /** Set by {@link #pose} for the draw that follows: the wand is to be turned onto {@link #AXIS} (model space). */
    private static ModelPart tiltPart;
    private static final Vector3f AXIS = new Vector3f(), LOCAL = new Vector3f(), GRIP = new Vector3f(), TIP = new Vector3f();
    private static final Quaternionf FRAME = new Quaternionf(), TURNED = new Quaternionf(), EASED = new Quaternionf();
    private static final PoseStack SCRATCH = new PoseStack();
    private static LivingEntity turned;
    private static float turnedBy;
    private static boolean hostChanged;

    // ---- U-5 part C: the rebuilt third person (everything below is read only when not OffhandCastKeys.legacy()) ----

    /** One drawn player's cast: its clock, the last frame drawn (the start of a next cast's blend) and the id of the last cast that ended. */
    private static final class Run {
        OffhandWandStance.Clock clock = new OffhandWandStance.Clock();
        boolean on;
        float doneId = Float.NaN, lastTime = -1.0E9F;
        final Third last = new Third(), start = new Third();
    }

    private static final Map<LivingEntity, Run> RUNS = new WeakHashMap<>();
    /** How many runs are on: while 0 and no off-hand cast is notified, a drawn player costs the off-hand item test and one state test. */
    private static int active;
    /** All zero: the frame a cast with no PREPARE blends in from. */
    private static final Third REST = new Third();
    /** The frame of the player being drawn. */
    private static final Third FRAME3 = new Third();
    private static boolean shownStaff, shownFree, leaned;
    /** The staff's lift (blocks) for the draw that follows. */
    private static float shownLift, leanBy, leanX, leanZ;
    private static final Quaternionf LEAN = new Quaternionf();
    /** Height of the hips above the feet (blocks), the lean's pivot. */
    private static final float HIPS = 0.75F;

    // ---- look round 4: the casting arm on Castle Lib's joint rig (elbow) ----

    /**
     * The elbow's flexion at the full raise (degrees): a wand at its hold, the extra while it is drawn back, a staff; and how much of
     * the bend the shoulder gives back by lowering the upper arm (1: the hand stays on the old straight arm's line; less: the forearm
     * stays under the wand's line, so the wand's foot does not run into it): a wand, a staff.
     */
    public static final float[] RIG = {50.0F, 30.0F, 32.0F, 1.0F, 0.70F};
    /** The elbow's flexion of the player being drawn (degrees; 0: none), and its model, for the held wand's frame. */
    private static float rigElbow;
    private static HumanoidModel<?> shownModel;
    private static final Matrix4f HAND = new Matrix4f();
    private static final Quaternionf HAND_TURN = new Quaternionf();
    private static final Object RIG_SOURCE = new Object();

    private OffhandWandLook() {
    }

    /** The casting arm's elbow, on the rig: fires only between this look's Pre and Post of a player whose cast is drawn. */
    @SubscribeEvent
    public static void onRigPose(RigPoseEvent event) {
        if (event.firstPerson() || rigElbow <= 0.0F || shown == null || event.entity() != shown) {
            return;
        }
        event.set("elbow", "flexion", shownArm == HumanoidArm.RIGHT ? "right" : "left", rigElbow);
    }

    /** Whether that entity's cast-key cast goes through the wand in its off hand, as far as the client is told. */
    public static boolean through(LivingEntity entity) {
        String dev = System.getProperty(PROPERTY);
        if (dev != null) {
            if ("off".equals(dev)) {
                return false;
            }
            // STAND-IN until the lane's cast (P2) flags its own fx: see PROPERTY
            if ("force".equals(dev) && entity == Minecraft.getInstance().player && entity.getOffhandItem().getItem() instanceof ItemWand
                    && BraceletCastState.casting(entity)) {
                return true;
            }
        }
        return BraceletCastState.offhandWand(entity);
    }

    static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    /** Whether the look is drawn on that entity now: the cast goes through its off-hand wand, the arm is up, a wand is there. */
    static boolean on(LivingEntity entity, float partialTick) {
        return BraceletCastState.raise(entity, partialTick) > 0.0F && through(entity)
                && entity.getOffhandItem().getItem() instanceof ItemWand;
    }

    /**
     * Called by {@link BraceletArmPose} before a player is drawn. Returns whether the bracelet's arm pose has to be set although the
     * arm is down again: the stance is still easing out.
     */
    static boolean beforePlayer(RenderPlayerEvent.Pre event, LivingEntity player, float raise) {
        if (!OffhandCastKeys.legacy()) {
            return beforePlayerR9(event, player);
        }
        shown = null;
        tiltPart = null;
        turned = null;
        boolean on = raise > 0.0F && through(player) && player.getOffhandItem().getItem() instanceof ItemWand
                && !DualCast.active(player, event.getPartialTick());
        if (!on && STANCE.isEmpty()) {
            return false;
        }
        // lying flat (swimming, crawling, gliding, asleep) the body does not take a stance and the wand keeps the game's angle
        boolean upright = !player.isVisuallySwimming() && !player.isFallFlying() && !player.isSleeping();
        float now = player.tickCount + event.getPartialTick();
        float[] stance = STANCE.get(player);
        if (stance == null) {
            if (!on || !upright) {
                if (on) {
                    shown = player;
                    shownArm = BraceletCastState.castingArm(player);
                    shownUp = smooth(raise);
                    shownStance = 0.0F;
                    shownPose = false;
                }
                return false;
            }
            stance = new float[] {0.0F, now};
            STANCE.put(player, stance);
        }
        float passed = Mth.clamp(now - stance[1], 0.0F, 5.0F);
        stance[1] = now;
        stance[0] = on && upright ? Math.min(1.0F, stance[0] + passed / OffhandWandStance.TUNE[OffhandWandStance.IN_TICKS])
                : Math.max(0.0F, stance[0] - passed / OffhandWandStance.TUNE[OffhandWandStance.OUT_TICKS]);
        if (stance[0] <= 0.0F && !(on && upright)) {
            STANCE.remove(player);
            if (!on) {
                return false;
            }
        }
        shown = player;
        shownArm = player.getMainArm().getOpposite();
        shownUp = on ? smooth(raise) : 0.0F;
        shownStance = smooth(stance[0]);
        shownPose = upright || shownStance > 0.0F;
        if (shownStance > 0.0F && !player.isPassenger()) {
            // the body turns side-on under the head, the off-hand side leading; no push: the dispatcher's own push around the
            // renderer drops this if the Post event never comes
            turnedBy = (shownArm == HumanoidArm.RIGHT ? -1.0F : 1.0F) * OffhandWandStance.TUNE[OffhandWandStance.TURN] * shownStance;
            turned = player;
            event.getPoseStack().mulPose(Axis.YP.rotation(-turnedBy));
        }
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void afterPlayer(RenderPlayerEvent.Post event) {
        if (leaned) {
            // the lean is undone first: it was pushed after the turn
            event.getPoseStack().translate(0.0F, HIPS, 0.0F);
            event.getPoseStack().mulPose(LEAN.rotationAxis(-leanBy, leanX, 0.0F, leanZ));
            event.getPoseStack().translate(0.0F, -HIPS, 0.0F);
            leaned = false;
        }
        if (turned == event.getEntity()) {
            event.getPoseStack().mulPose(Axis.YP.rotation(turnedBy));
        }
        turned = null;
        shown = null;
        tiltPart = null;
        shownModel = null;
        rigElbow = 0.0F;
        RigPose.deactivate(RIG_SOURCE);
    }

    /** Whether {@link #pose} takes that arm of the entity being drawn. */
    static boolean poses(LivingEntity entity, HumanoidArm arm) {
        return entity == shown && shownPose && (arm == shownArm || (shownFree && arm == shownArm.getOpposite()));
    }

    /**
     * The rebuilt third person's per-player step, in {@code RenderPlayerEvent.Pre}: finds or starts the player's cast (read as the own
     * view reads it: {@link OffhandWandFirstPerson.Cast#castId}), evaluates the clock once, then sets the body's turn and lean in the
     * pose stack and what {@link #pose} reads. Returns whether the bracelet's arm pose is to be set.
     * Idle cost: one test of the run count, the off-hand item, and {@link BraceletCastState#casting}.
     */
    private static boolean beforePlayerR9(RenderPlayerEvent.Pre event, LivingEntity player) {
        shown = null;
        tiltPart = null;
        turned = null;
        leaned = false;
        shownFree = false;
        shownLift = 0.0F;
        rigElbow = 0.0F;
        shownModel = null;
        ItemStack off = player.getOffhandItem();
        Run run = active > 0 ? RUNS.get(player) : null;
        boolean live = run != null && run.on;
        boolean wand = off.getItem() instanceof ItemWand && !(off.getItem() instanceof CastingBracelet);
        if (!live && (!wand || !BraceletCastState.casting(player))) {
            return false;
        }
        float partial = event.getPartialTick();
        if (live && !wand) {
            stop(run);
            return false;
        }
        if (DualCast.active(player, partial)) {
            return false;
        }
        float time = BraceletCastState.clock(player.level().getGameTime(), partial);
        float prep = BraceletCastState.prepareAt(player), burst = BraceletCastState.burstAt(player), rel = BraceletCastState.releasedAt(player);
        float id = OffhandWandFirstPerson.Cast.castId(prep, burst, rel);
        if (id == id && (!live || Float.compare(id, run.clock.id) != 0) && (run == null || Float.compare(id, run.doneId) != 0)
                && through(player)) {
            run = begin(player, off, run, id, prep, rel, time);
            live = true;
        }
        if (!live) {
            return false;
        }
        boolean ok = run.clock.eval(FRAME3, time, BraceletCastState.holding(player), rel);
        OffhandWandStance.copy(run.last, FRAME3);
        run.lastTime = time;
        if (!ok) {
            // the frame at the end is all zero: the arm down, no turn, no lean, nothing is left to jump
            stop(run);
            return false;
        }
        Third f = FRAME3;
        boolean upright = !player.isVisuallySwimming() && !player.isFallFlying() && !player.isSleeping();
        shown = player;
        shownArm = player.getMainArm().getOpposite();
        shownStaff = run.clock.staff;
        shownUp = f.arm;
        shownStance = Math.min(1.0F, f.turn);
        shownPose = upright;
        if (!upright) {
            return true;
        }
        // the rig's pose event fires for this player's draw only (Post switches it off again)
        RigPose.activate(RIG_SOURCE);
        ItemStack main = player.getMainHandItem();
        // the free arm is left alone while the main hand uses an item, or holds a bracelet that is casting (or a charged crossbow)
        shownFree = !(player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND)
                && !(main.getItem() instanceof CastingBracelet && BraceletCastState.casting(player))
                && !(main.getItem() instanceof CrossbowItem) && (f.freeX != 0.0F || f.freeZ != 0.0F || f.freeSway != 0.0F);
        shownLift = shownStaff ? f.staffLift / 16.0F : 0.0F;
        PoseStack stack = event.getPoseStack();
        if (!player.isPassenger()) {
            // the body turns side-on under the head, the off-hand side leading; the sway is part of the turn
            float sign = shownArm == HumanoidArm.RIGHT ? -1.0F : 1.0F;
            turnedBy = sign * (OffhandWandStance.TUNE_R9[OffhandWandStance.TURN] * f.turn + f.sway);
            turned = player;
            stack.mulPose(Axis.YP.rotation(-turnedBy));
            if (f.lean != 0.0F) {
                // the whole drawn body tips towards the target about the hips (recipe 1.10); undone in the Post event
                pushLean(stack, player, partial, turnedBy, f.lean);
            }
        }
        if (shownFree) {
            var model = event.getRenderer().getModel();
            if (shownArm == HumanoidArm.RIGHT) {
                model.leftArmPose = BraceletArmPose.CAST.getValue();
            } else {
                model.rightArmPose = BraceletArmPose.CAST.getValue();
            }
        }
        return true;
    }

    /**
     * The whole drawn body tips {@code deg} degrees towards the target about the hips (recipe 1.10), after the body's turn
     * {@code turnedBy} was pushed; undone by {@link #popLean} (also called by the dual cast, U-5 part D: one lean for both).
     */
    static void pushLean(PoseStack stack, LivingEntity player, float partial, float turnedBy, float deg) {
        float yaw = Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot) * Mth.DEG_TO_RAD - turnedBy;
        leanBy = deg * Mth.DEG_TO_RAD;
        leanX = Mth.cos(yaw);
        leanZ = Mth.sin(yaw);
        stack.translate(0.0F, HIPS, 0.0F);
        stack.mulPose(LEAN.rotationAxis(leanBy, leanX, 0.0F, leanZ));
        stack.translate(0.0F, -HIPS, 0.0F);
        leaned = true;
    }

    /** Undoes {@link #pushLean} if it was done for the player being drawn; a no-op otherwise. */
    static void popLean(PoseStack stack) {
        if (leaned) {
            stack.translate(0.0F, HIPS, 0.0F);
            stack.mulPose(LEAN.rotationAxis(-leanBy, leanX, 0.0F, leanZ));
            stack.translate(0.0F, -HIPS, 0.0F);
            leaned = false;
        }
    }

    private static void stop(Run run) {
        if (run.on) {
            run.on = false;
            run.doneId = run.clock.id;
            active--;
        }
    }

    /**
     * Starts a cast: the same reading as the own view's {@code begin}. A cast that starts within 2.5 ticks of the last frame drawn
     * (a second cast), or with no PREPARE (the anticipation is skipped), blends in from that frame (or from rest) over two ticks.
     */
    private static Run begin(LivingEntity player, ItemStack off, Run old, float id, float prep, float rel, float time) {
        Run run = old != null ? old : new Run();
        if (old == null) {
            RUNS.put(player, run);
        }
        OffhandWandStance.Clock c = new OffhandWandStance.Clock();
        c.id = id;
        c.hasPrep = Float.compare(id, prep) == 0;
        c.staff = WandItemSpecialRenderer.extract(off).rod().staff();
        boolean heldNow = BraceletCastState.holding(player) || (rel == rel && rel >= id);
        c.channel = heldNow;
        if (heldNow && !c.staff) {
            try {
                ItemStack focus = ((ItemWand) off.getItem()).socketedFocus(off);
                Spell spell = Spells.spellOf(focus);
                if (spell != null && spell.style() != CastStyle.INSTANT) {
                    SpellSummary summary = Spells.analyze(spell, Spells.tierOf(focus).orElse(null), player.level().registryAccess(),
                            player instanceof Player p ? p : null);
                    c.pulse = Math.max(1, summary.pulseInterval());
                }
            } catch (RuntimeException | LinkageError unknown) {
                // no analysis here: no pulses
            }
        }
        if (time - run.lastTime < 2.5F) {
            OffhandWandStance.copy(run.start, run.last);
            c.from = run.start;
        } else if (!c.hasPrep) {
            c.from = REST;
        }
        run.clock = c;
        if (!run.on) {
            run.on = true;
            active++;
        }
        return run;
    }

    /** The rebuilt look's arm, wand or staff, legs and head, from {@link #FRAME3}. */
    private static void poseR9(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        boolean right = arm == HumanoidArm.RIGHT;
        float out = right ? 1.0F : -1.0F;
        ModelPart part = right ? model.rightArm : model.leftArm;
        Third f = FRAME3;
        if (arm != shownArm) {
            // the free arm as the counterweight: back and out, on top of whatever the game has it doing (so it never jumps)
            if (!entity.getMainHandItem().isEmpty()) {
                part.xRot = part.xRot * 0.5F - Mth.PI / 10.0F;
                part.yRot = 0.0F;
            }
            part.xRot += f.freeX + f.freeSway;
            part.zRot += out * f.freeZ;
            return;
        }
        float[] t = OffhandWandStance.TUNE_R9;
        float up = shownUp;
        // the game's hold of an item in that hand, which this pose replaces
        part.xRot = part.xRot * 0.5F - Mth.PI / 10.0F;
        part.yRot = 0.0F;
        float head = Mth.wrapDegrees(model.head.yRot * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD - (turned == entity ? turnedBy : 0.0F);
        model.head.yRot = head;
        float sneak = model.crouching ? 0.4F : 0.0F;
        float pitch = model.head.xRot;
        OffhandWandStance.Out o = OUT;
        OffhandWandStance.aimR9(o, out, head, pitch, sneak, shownStaff ? 0.0F : f.wandAbove);
        // the legs, from the look's line (before a staff's own axis replaces it)
        float w = model.riding ? 0.0F : Mth.clamp(f.turn, 0.0F, 1.0F);
        if (w > 0.0F || f.rear != 0.0F) {
            ModelPart lead = right ? model.rightLeg : model.leftLeg;
            ModelPart rear = right ? model.leftLeg : model.rightLeg;
            OffhandWandStance.legs(o, head, t[OffhandWandStance.STRIDE] * f.stride, t[OffhandWandStance.REAR]);
            lead.xRot = Mth.lerp(w, lead.xRot, o.leadX + 0.3F * lead.xRot);
            lead.zRot = Mth.lerp(w, lead.zRot, o.leadZ);
            lead.yRot = Mth.lerp(w, lead.yRot, o.leadY);
            rear.xRot = Mth.lerp(w, rear.xRot, o.rearX + 0.3F * rear.xRot) + (model.riding ? 0.0F : f.rear);
            rear.zRot = Mth.lerp(w, rear.zRot, o.rearZ);
        }
        float tx, ty, tz = o.armZ;
        if (shownStaff) {
            tx = pitch * 0.5F - sneak + f.staffHandX;
            ty = head - out * 0.14F;
            OffhandWandStance.staffAxis(o, head, f.staffTilt);
        } else {
            tx = Mth.lerp(f.draw, o.armX, pitch - Mth.HALF_PI + OffhandCastKeys.DRAW_X - sneak) - f.overshoot + f.kick - f.flick + f.shudder;
            ty = Mth.lerp(f.draw, o.armY, head + out * OffhandCastKeys.DRAW_YAW);
        }
        if (up > 0.0F) {
            // look round 4: a real elbow. The upper arm drops, the forearm comes up from it towards the line
            float bend = shownStaff ? RIG[2] : RIG[0] + RIG[1] * f.draw;
            tx += bend * Mth.DEG_TO_RAD * (shownStaff ? RIG[4] : RIG[3]);
            rigElbow = bend * up;
            shownModel = model;
            part.xRot = Mth.lerp(up, part.xRot, tx);
            part.yRot = Mth.lerp(up, part.yRot, ty);
            part.zRot = Mth.lerp(up, part.zRot, tz);
            AXIS.set(o.dx, o.dy, o.dz);
            tiltPart = part;
        }
    }

    /**
     * The casting arm, the legs and the head's counter-turn, from inside the model's own pose pass ({@link BraceletArmPose}).
     * The arm starts from the game's own hold of an item and goes back to it, so nothing jumps at either end.
     */
    static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        if (!OffhandCastKeys.legacy()) {
            poseR9(model, entity, arm);
            return;
        }
        boolean right = arm == HumanoidArm.RIGHT;
        // out: 1 when the casting arm is the right arm (model space: x to the body's left, so that shoulder is at -5)
        float out = right ? 1.0F : -1.0F;
        ModelPart part = right ? model.rightArm : model.leftArm;
        float up = shownUp, stance = model.riding ? 0.0F : shownStance;
        boolean turns = turned == entity;
        // the game's hold of an item in that hand, which this pose replaces
        part.xRot = part.xRot * 0.5F - Mth.PI / 10.0F;
        part.yRot = 0.0F;
        float head = Mth.wrapDegrees(model.head.yRot * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD - (turns ? turnedBy : 0.0F);
        model.head.yRot = head;
        // the game lowers both arms by 0.4 after this when sneaking
        OffhandWandStance.Out o = OUT;
        OffhandWandStance.aim(o, out, head, model.head.xRot, model.crouching ? 0.4F : 0.0F);
        if (up > 0.0F) {
            part.xRot = Mth.lerp(up, part.xRot, o.armX);
            part.yRot = Mth.lerp(up, part.yRot, o.armY);
            part.zRot = Mth.lerp(up, part.zRot, o.armZ);
            AXIS.set(o.dx, o.dy, o.dz);
            tiltPart = part;
        }
        if (stance > 0.0F) {
            // the off-hand side's leg steps towards the target, toes on it; the other leg braces behind
            ModelPart lead = right ? model.rightLeg : model.leftLeg;
            ModelPart rear = right ? model.leftLeg : model.rightLeg;
            OffhandWandStance.legs(o, head);
            lead.xRot = Mth.lerp(stance, lead.xRot, o.leadX + 0.3F * lead.xRot);
            lead.zRot = Mth.lerp(stance, lead.zRot, o.leadZ);
            lead.yRot = Mth.lerp(stance, lead.yRot, o.leadY);
            rear.xRot = Mth.lerp(stance, rear.xRot, o.rearX + 0.3F * rear.xRot);
            rear.zRot = Mth.lerp(stance, rear.zRot, o.rearZ);
        }
    }

    /**
     * Called by the injection into the game's item-in-hand layer just before a held item is drawn in third person, the pose stack
     * in the hand's frame: turns the wand of the player being drawn onto the line of sight, then draws the ring and the focus'
     * light on it. One comparison for every other item and entity.
     */
    public static void heldItem(LivingEntity entity, ItemStack stack, HumanoidArm arm, PoseStack pose, MultiBufferSource buffers) {
        if (entity != shown || arm != shownArm || shownUp <= 0.0F || hostChanged || !(stack.getItem() instanceof ItemWand)) {
            return;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            boolean left = arm == HumanoidArm.LEFT;
            WandItemSpecialRenderer.WandArg parts = WandItemSpecialRenderer.extract(stack);
            boolean staff = parts.rod().staff();
            float tipY = WandItemSpecialRenderer.tipModelY(parts);
            BakedModel model = mc.getItemRenderer().getModel(stack, entity.level(), entity, 0);
            ItemDisplayContext context = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            if (tiltPart != null) {
                // the wand's own line in the hand's frame, from its model's display transform (the host draws its wand turned half
                // round x about the item's middle: its point (0, y, 0) is (0, -y, 0) here)
                SCRATCH.pushPose();
                SCRATCH.setIdentity();
                model.applyTransform(context, SCRATCH, left);
                Matrix4f display = SCRATCH.last().pose();
                display.transformPosition(TIP.set(0.0F, -tipY, 0.0F));
                display.transformPosition(GRIP.set(0.0F, -(tipY + 1.0F), 0.0F));
                SCRATCH.popPose();
                TIP.sub(GRIP).normalize();
                // the hand's frame as the layer builds it: the arm's own turn, then a quarter turn down and a half turn round
                FRAME.rotationZYX(tiltPart.zRot, tiltPart.yRot, tiltPart.xRot);
                if (shownModel != null && RigPose.handFrame(shownModel, arm, HAND)) {
                    // the rig has turned the hand's frame with the bent elbow (Castle Lib multiplies it in after translateToHand)
                    FRAME.mul(HAND.getNormalizedRotation(HAND_TURN));
                }
                FRAME.rotateX(-Mth.HALF_PI).rotateY(Mth.PI).conjugate();
                LOCAL.set(AXIS).rotate(FRAME);
                TURNED.rotationTo(TIP.x, TIP.y, TIP.z, LOCAL.x, LOCAL.y, LOCAL.z);
                float forward = (staff ? OffhandWandStance.TUNE[OffhandWandStance.STAFF_FORWARD] : OffhandWandStance.TUNE[OffhandWandStance.WAND_FORWARD]) * shownUp + shownLift;
                pose.translate(LOCAL.x * forward, LOCAL.y * forward, LOCAL.z * forward);
                pose.mulPose(EASED.identity().slerp(TURNED, shownUp));
            }
            float time = entity.tickCount + mc.getTimer().getGameTimeDeltaPartialTick(false);
            pose.pushPose();
            model.applyTransform(context, pose, left);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            onWand(pose, buffers, parts, tipY, time, shownUp, BraceletCastState.color(entity), mc.gameRenderer.getMainCamera().rotation());
            pose.popPose();
        } catch (LinkageError changed) {
            hostChanged = true;
        }
    }

    /**
     * The ring and the focus' light, the pose stack in the wand's model space as Thaumaturge draws it (third person and own view
     * alike). {@code facing}: the turn that faces a flat mark to the eye in that space's parent (the camera's in the level, none
     * in the own view's hand space).
     */
    static void onWand(PoseStack pose, MultiBufferSource buffers, WandItemSpecialRenderer.WandArg parts, float tipY, float time,
                       float amount, int tone, Quaternionf facing) {
        boolean staff = parts.rod().staff();
        float shift = staff ? 0.2F : 0.0F;
        String dev = System.getProperty(RING_PROPERTY, "");
        int color = dev.contains("tone") ? tone : AMBER;
        if (dev.contains("hand")) {
            ring(pose, buffers, (staff ? 1.48F : OffhandWandStance.RING[OffhandWandStance.HAND_RING_Y]), OffhandWandStance.RING[OffhandWandStance.HAND_RING_RADIUS], OffhandWandStance.RING[OffhandWandStance.HAND_RING_HALF], time, amount, color, 1.0F);
        } else {
            float ringY = OffhandWandStance.RING[OffhandWandStance.RING_Y], radius = OffhandWandStance.RING[OffhandWandStance.RING_RADIUS], half = OffhandWandStance.RING[OffhandWandStance.RING_HALF];
            ring(pose, buffers, ringY + shift, radius, half, time, amount, color, 1.0F);
            if (parts.sceptre()) {
                // a sceptre already wears the host's ring there: ours goes round it, wider, the other way
                ring(pose, buffers, ringY + shift, radius * 1.45F, half, time, amount, color, -1.0F);
            }
        }
        if (parts.hasFocus()) {
            // the focus sits just inside the emitting end
            float pulse = 1.0F + 0.08F * Mth.sin(time * 0.3F);
            glow(pose, buffers, 0.0F, tipY + 0.10F, 0.0F, 0.36F * pulse, parts.focusColor(), amount, facing, 0.12F);
        }
    }

    private static RenderType runes() {
        try {
            return TTRenderTypes.entityAdditiveEmissive(SCRIPT);
        } catch (LinkageError changed) {
            return RenderType.entityTranslucentEmissive(SCRIPT);
        }
    }

    /**
     * A ring of glyphs round the y axis, each standing upright and facing outwards, turning as one; it opens from the axis and
     * fades in with {@code amount} and closes the same way.
     */
    private static void ring(PoseStack pose, MultiBufferSource buffers, float y, float radius, float half, float time, float amount,
                             int rgb, float direction) {
        VertexConsumer vc = buffers.getBuffer(runes());
        PoseStack.Pose last = pose.last();
        float r = radius * (0.35F + 0.65F * amount);
        int red = rgb >> 16 & 0xFF, green = rgb >> 8 & 0xFF, blue = rgb & 0xFF;
        for (int i = 0; i < GLYPHS; i++) {
            float angle = (direction * OffhandWandStance.RING[OffhandWandStance.RING_SPIN] * time + i * 360.0F / GLYPHS) * Mth.DEG_TO_RAD;
            float ox = Mth.sin(angle), oz = Mth.cos(angle);
            float breath = Mth.sin(time * 0.11F + i * 2.39F);
            float h = half * (1.0F + 0.14F * Mth.sin(time * 0.073F + i * 5.71F)) * (0.5F + 0.5F * amount);
            int alpha = (int) (255.0F * Mth.clamp(0.62F + 0.3F * breath, 0.0F, 1.0F) * amount);
            float u0 = (float) (i * 7 % SCRIPT_GLYPHS) / SCRIPT_GLYPHS, u1 = u0 + 1.0F / SCRIPT_GLYPHS;
            float cx = ox * r, cz = oz * r;
            // across: at a right angle to "out", in the ring's plane
            float ax = -oz * h, az = ox * h;
            vertex(vc, last, cx - ax, y - h, cz - az, u0, 0.0F, red, green, blue, alpha, ox, oz);
            vertex(vc, last, cx + ax, y - h, cz + az, u1, 0.0F, red, green, blue, alpha, ox, oz);
            vertex(vc, last, cx + ax, y + h, cz + az, u1, 1.0F, red, green, blue, alpha, ox, oz);
            vertex(vc, last, cx - ax, y + h, cz - az, u0, 1.0F, red, green, blue, alpha, ox, oz);
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose last, float x, float y, float z, float u, float v, int r, int g, int b,
                               int a, float nx, float nz) {
        vc.addVertex(last.pose(), x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, nx, 0.0F, nz);
    }

    /**
     * A soft light at a point of the current space: two round marks facing the eye, the wide one in {@code rgb}, a small white
     * core; {@code size} in that space's units, {@code lift} towards the eye (blocks) so the lit thing does not cover it.
     */
    static void glow(PoseStack pose, MultiBufferSource buffers, float x, float y, float z, float size, int rgb, float amount,
                     Quaternionf facing, float lift) {
        if (amount <= 0.0F) {
            return;
        }
        Matrix4f m = pose.last().pose();
        Vector3f centre = m.transformPosition(new Vector3f(x, y, z));
        // the space's own scale, from the length a unit step along y has there
        float scale = m.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).length();
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F), up = new Vector3f(0.0F, 1.0F, 0.0F), toEye = new Vector3f(0.0F, 0.0F, 1.0F);
        if (facing != null) {
            right.rotate(facing);
            up.rotate(facing);
            toEye.rotate(facing);
        }
        centre.fma(lift, toEye);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(DOT));
        float half = size * scale * 0.5F;
        mark(vc, centre, right, up, toEye, half, rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, (int) (150.0F * amount));
        centre.fma(0.002F, toEye);
        mark(vc, centre, right, up, toEye, half * 0.42F, 255, 255, 255, (int) (170.0F * amount));
    }

    private static void mark(VertexConsumer vc, Vector3f c, Vector3f right, Vector3f up, Vector3f normal, float half, int r, int g, int b,
                             int a) {
        if (a <= 0) {
            return;
        }
        corner(vc, c, right, up, normal, -half, -half, 0.0F, 1.0F, r, g, b, a);
        corner(vc, c, right, up, normal, half, -half, 1.0F, 1.0F, r, g, b, a);
        corner(vc, c, right, up, normal, half, half, 1.0F, 0.0F, r, g, b, a);
        corner(vc, c, right, up, normal, -half, half, 0.0F, 0.0F, r, g, b, a);
    }

    private static void corner(VertexConsumer vc, Vector3f c, Vector3f right, Vector3f up, Vector3f normal, float sx, float sy, float u,
                               float v, int r, int g, int b, int a) {
        vc.addVertex(c.x + right.x * sx + up.x * sy, c.y + right.y * sx + up.y * sy, c.z + right.z * sx + up.z * sy).setColor(r, g, b, a)
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(normal.x, normal.y, normal.z);
    }

    /**
     * The light on the bracelet's gem, the pose stack in the arm's model space (as the band is drawn: pixels / 16, y down the arm).
     * {@code facing} as for {@link #onWand}.
     */
    static void cuffGlow(PoseStack pose, MultiBufferSource buffers, HumanoidArm arm, boolean slim, int rgb, float amount, float time,
                         Quaternionf facing, float size) {
        int width = slim ? 3 : 4;
        boolean right = arm == HumanoidArm.RIGHT;
        // the gem's place on the back of the wrist (BraceletBandRenderer: the setting stands 0.75 out from the inflated band)
        float x = right ? 1 - width - 0.95F : -1 + width + 0.95F;
        float pulse = 1.0F + 0.08F * Mth.sin(time * 0.3F + 1.3F);
        glow(pose, buffers, x / 16.0F, 6.4F / 16.0F, 0.0F, size * pulse, rgb, amount, facing, 0.04F);
    }

    /** The light the band is drawn with while the cast runs: its block light raised towards full with {@code amount}. */
    static int cuffLight(int light, float amount) {
        int block = LightTexture.block(light), sky = LightTexture.sky(light);
        return LightTexture.pack(Math.max(block, Math.round(15.0F * amount)), sky);
    }
}
