package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellSummary;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.wands.render.WandRenderers;
import com.leclowndu93150.thaumaturge.client.casters.WandTipTracker;
import com.leclowndu93150.thaumaturge.client.model.WandItemSpecialRenderer;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.api.bracelet.client.BraceletBandRenderer;
import dev.movingcastle.thaumicbases.bracelet.BraceletCasting;
import dev.movingcastle.thaumicbases.client.OffhandCastKeys.Out;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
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

/**
 * The off-hand wand cast (0.16.0) in the own view: the bracelet's own off-arm cast ({@link BraceletFirstPerson}), with the wand
 * in its hand (the user, 2026-12-01: "take the bracelet offhand cast and put the wand at the end of it"). The arm is the
 * bracelet's, unchanged; the wand leaves the place where Thaumaturge carries it and comes into the raised hand, a wand pointing
 * ahead, a staff raised and leaning forward. The ring turns round its upper shaft and its focus carries the light.
 * <p>
 * The wand is drawn here while the cast runs (Thaumaturge's own draw of it is cancelled for those frames), through Thaumaturge's
 * own public draw call. Thaumaturge is shown the drawn tip ({@code WandTipTracker.capture}), so an effect it starts at this wand
 * starts at the wand's tip, at a staff's head.
 * <p>
 * Nothing is done while no such cast runs.
 * <p>
 * U-5 part B: unless {@link OffhandCastKeys#legacy()}, the cast is one frame per cast ({@link OffhandCastKeys}: the lance, the brace,
 * the strike), drawn by {@link #drawFrame}; the forearm is drawn here from the elbow point to the grip, and the camera's kick, roll
 * and zoom come from the same frame. The legacy path is the 0.16.2 look.
 * <p>
 * Look round 5 (the council's ruling FPO-1): the own view is a picture of the third-person cast on the game's own corner frame,
 * never the player's model seen from the eye. Shared with the third person: the clock and the order of the phases, the side, the
 * inward turn, the wand. The own view's alone: where the wand and the arm are, one set of constants in view space
 * ({@link OffhandCastKeys}'s keys), and the arm as a stub (hand, band, sleeve; no upper arm, no joint). The third person's elbow
 * is read once as a cast starts and may tilt the stub ({@link #STUB}); nothing is read from the model while the cast is drawn.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID, value = Dist.CLIENT)
public final class OffhandWandFirstPerson {
    /** Where the wand is held, in the arm's own space (pixels: across the arm from its middle, down the arm, front to back). */
    static final float[] HAND = {0.0F, 9.0F, 0.0F};
    /**
     * The line a wand lies along from the hand to its tip, then the same for a staff: view space for a right-handed player (x to
     * the main hand's side, y up, -z ahead).
     */
    static final float[] LINE = {0.10F, 0.45F, -0.89F, 0.05F, 0.85F, -0.52F};
    /** The wand's size while the cast runs (it grows to it from the size Thaumaturge carries it at as it comes up): a wand, a staff. */
    static final float[] VIEW = {0.6F, 0.4F};
    /** Where the hand holds it while the cast runs, in the wand's model space (more is nearer its foot): a wand, a staff. */
    static final float[] GRIP = {1.25F, 1.50F};
    /**
     * How much sooner the wand is in the hand than the arm is up (1: it arrives as the arm does; 2.5: the hand has it after the
     * first two fifths of the raise and carries it the rest of the way): a wand, a staff.
     */
    static final float[] TAKE = {2.5F, 1.0F};
    /** Where Thaumaturge carries a wand in the off hand: x, the height of its model's zero, z; its size there. */
    private static final float CARRY_X = -0.56F, CARRY_Y = -0.52F, CARRY_Z = -0.72F, WAND_SIZE = 0.4F, WAND_LONG = 1.1F;
    /** Where Thaumaturge's hand holds a wand and a staff, in the wand's model space. */
    private static final float WAND_GRIP = 0.9F, STAFF_GRIP = 1.36F;
    /** Where the hand holds a staff while the cast runs. */
    private static final float STAFF_CAST_GRIP = 1.50F;
    /** The arm model: its hand's middle is 6 pixels out from the body's middle and 11 down from the top of the arm's box. */
    private static final float ARM_OUT = 6.0F / 16.0F, ARM_DOWN = 11.0F / 16.0F;
    /** How far below the grip the hand is while the wand is still at the carry key (blocks): it is under the view's edge there. */
    static final float ARM_DROP = 0.30F;

    /**
     * For the render harness's motion check, which sets the first number to 1 while it records a scene (nothing is filled
     * otherwise): draws so far, how far up the cast is, then where on the screen (0 to 1 from the left, 0 to 1 from the top) the
     * hand, the wand's grip and its tip were drawn.
     */
    static final float[] PROBE = new float[9];

    private static final Matrix4f BACK = new Matrix4f();

    private OffhandWandFirstPerson() {
    }

    /** Whether this draws the player's off hand now (the arm is known to be up): the cast goes through the wand held there. */
    static boolean takes(LocalPlayer player, ItemStack offhand) {
        return offhand.getItem() instanceof ItemWand && !(offhand.getItem() instanceof CastingBracelet)
                && OffhandWandLook.through(player);
    }

    /**
     * The wand in the raised off hand. {@code hand} is where {@link BraceletFirstPerson} drew the hand (in the space of the pose
     * stack's root); {@code pose} is the stack as the hand event gave it.
     */
    static void draw(RenderHandEvent event, LocalPlayer player, Vector3f hand, float up) {
        ItemStack stack = event.getItemStack();
        // side: 1 when the main hand is the right one (the wand is then on the left of the view)
        float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float time = player.tickCount + event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        WandItemSpecialRenderer.WandArg parts = WandItemSpecialRenderer.extract(stack);
        boolean staff = parts.rod().staff();
        int l = staff ? 3 : 0;
        float tipY = WandItemSpecialRenderer.tipModelY(parts);
        // a staff slides a little forward through the hand as it comes up
        float gripY = staff ? Mth.lerp(up, STAFF_GRIP, GRIP[1]) : Mth.lerp(up, WAND_GRIP, GRIP[0]);
        // the hand, in this stack's own space
        Vector3f at = pose.last().pose().invert(BACK).transformPosition(new Vector3f(hand));
        boolean probe = PROBE[0] != 0.0F;
        if (probe) {
            PROBE[1]++;
            PROBE[2] = up;
            probe(3, null, hand.x, hand.y, hand.z);
        }

        // from where the host carries the wand (upright beside the view's lower corner) into the hand
        float carryGrip = CARRY_Y + WAND_SIZE * ((staff ? 1.5F : 1.0F) - WAND_LONG * gripY);
        float size = Mth.lerp(up, WAND_SIZE, VIEW[staff ? 1 : 0]);
        float taken = OffhandWandLook.smooth(Math.min(1.0F, up * TAKE[staff ? 1 : 0]));
        Vector3f grip = new Vector3f(Mth.lerp(taken, side * CARRY_X, at.x), Mth.lerp(taken, carryGrip, at.y), Mth.lerp(taken, CARRY_Z, at.z));
        Vector3f line = new Vector3f(Mth.lerp(up, 0.0F, side * LINE[l]), Mth.lerp(up, 1.0F, LINE[l + 1]), Mth.lerp(up, 0.0F, LINE[l + 2]))
                .normalize();

        pose.pushPose();
        pose.translate(grip.x, grip.y, grip.z);
        if (probe) {
            probe(5, pose.last().pose(), 0.0F, 0.0F, 0.0F);
        }
        pose.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, line.x, line.y, line.z));
        pose.mulPose(Axis.YP.rotationDegrees(-side * 45.0F));
        pose.scale(size, size * WAND_LONG, size);
        pose.mulPose(Axis.XP.rotationDegrees(180.0F));
        pose.translate(0.0F, -gripY, 0.0F);
        if (probe) {
            probe(7, pose.last().pose(), 0.0F, tipY, 0.0F);
        }
        // the host is shown the drawn tip: what it starts at this wand starts there
        WandTipTracker.capture(player, InteractionHand.OFF_HAND, stack, pose, tipY);
        WandRenderers.render(WandItemSpecialRenderer.context(stack, parts, pose, buffers, light, OverlayTexture.NO_OVERLAY, null, true));
        OffhandWandLook.onWand(pose, buffers, parts, tipY, time, up, BraceletCastState.color(player), null);
        pose.popPose();
    }

    // ------------------------------------------------------------------ U-5 part B: one frame per cast

    /**
     * One off-hand wand cast as a clock over {@link OffhandCastKeys}: pure (no game classes), so a test can drive it. {@code id} is the
     * game time of the cast's first fx (PREPARE; or the burst when no PREPARE was seen: R7, the anticipation is then skipped).
     * A cast that starts while the last one is still drawn ({@code restart}) never snaps: an instant cast thrusts from the frame
     * that was drawn (K1 skipped, the consult's rule for a second cast), a held cast cross-fades from it over the anticipation, and
     * the camera blends from its last values over one tick (the kick's own ramp).
     */
    public static final class Cast {
        public static final int INSTANT = 0, CHANNEL = 1, CHARGE = 2;
        public float id;
        public boolean hasPrep = true, staff, restart;
        public int kind;
        /** The host's pulse interval of the channel's spell (ticks), 0 when not a channel or not known. */
        public int pulse;
        /** The host's charge time of a charged spell (ticks). */
        public float chargeTicks = 40.0F;
        /** The third person's elbow at the full raise (degrees), read once as the cast starts; it only tilts the stub ({@link #STUB}). */
        public float elbow = Float.NaN;
        /** The frame drawn when this cast began, used when {@link #restart}. */
        public final Out start = new Out();
        private final Out held = new Out();
        private float relFallback = Float.NaN;

        /**
         * Fills {@code out} with the frame at {@code time}; false once the cast is over (the frame is then the carry key).
         *
         * @param holding whether the server's hold is on (from HOLD until RELEASE)
         * @param rel     the game time of the last RELEASE, NaN when none
         * @param burst   the game time of the last burst, NaN when none
         */
        public boolean eval(Out out, float time, boolean holding, float rel, float burst) {
            float t = Math.max(time - id, 0.0F);
            if (kind == INSTANT) {
                int k = staff ? OffhandCastKeys.STAFF_INSTANT : OffhandCastKeys.WAND_INSTANT;
                float last = staff ? OffhandCastKeys.STAFF_REL[3] : OffhandCastKeys.WAND_REL[4];
                float tau;
                if (hasPrep && !restart) {
                    OffhandCastKeys.firstPerson(out, k, t, Float.NaN, Float.NaN, false);
                    tau = t - (staff ? OffhandCastKeys.STAFF_ANTICIPATION : OffhandCastKeys.WAND_ANTICIPATION);
                } else {
                    OffhandCastKeys.releaseFrom(out, k, restart ? start.key : (staff ? OffhandCastKeys.S0 : OffhandCastKeys.K0), t, 1.0F);
                    tau = t;
                }
                if (restart) {
                    camBlend(out, t);
                }
                return tau < last;
            }
            boolean released = !holding;
            float relT = Float.NaN;
            if (released) {
                if (rel == rel && rel >= id - 0.01F) {
                    relT = rel;
                } else {
                    if (relFallback != relFallback) {
                        relFallback = time;
                    }
                    relT = relFallback;
                }
            }
            boolean ok;
            if (!released) {
                heldFrame(out, t);
                ok = true;
            } else {
                float tau = Math.max(time - relT, 0.0F);
                boolean fired = kind == CHARGE && burst == burst && burst >= relT - 0.01F && burst - relT <= 2.0F;
                if (fired) {
                    // the charged release: the frame at the release, then the instant cast's release, recoil and settle with the kick doubled
                    heldFrame(held, relT - id);
                    float tauB = Math.max(time - burst, 0.0F);
                    OffhandCastKeys.releaseFrom(out, staff ? OffhandCastKeys.STAFF_INSTANT : OffhandCastKeys.WAND_INSTANT, held.key, tauB, 2.0F);
                    // the channel's roll and zoom go out over the channel's own recovery time
                    float fade = 1.0F - OffhandCastKeys.smooth(ramp(tauB, 0.0F, OffhandCastKeys.CHANNEL_RECOVERY));
                    out.camRoll = held.camRoll * fade;
                    out.camZoom = held.camZoom * fade;
                    ok = tauB < (staff ? OffhandCastKeys.STAFF_REL[3] : OffhandCastKeys.WAND_REL[4]);
                } else if (kind == CHARGE) {
                    // a charge let go below the host's minimum: from the frame it was at, back to the carry key
                    heldFrame(held, relT - id);
                    float dur = staff ? OffhandCastKeys.STAFF_REL[3] - OffhandCastKeys.STAFF_REL[2] : OffhandCastKeys.CHANNEL_RECOVERY;
                    float lead = staff ? OffhandCastKeys.STAFF_AXIS_LEAD : OffhandCastKeys.WAND_AXIS_LEAD;
                    float[] rest = staff ? OffhandCastKeys.S0 : OffhandCastKeys.K0;
                    lerpKey(out.key, held.key, rest, OffhandCastKeys.smooth(ramp(tau, 0.0F, dur)),
                            OffhandCastKeys.smooth(ramp(tau, 0.0F, dur * lead)));
                    float fade = 1.0F - OffhandCastKeys.smooth(ramp(tau, 0.0F, dur));
                    out.camPitch = 0.0F;
                    out.camRoll = held.camRoll * fade;
                    out.camZoom = held.camZoom * fade;
                    ok = tau < dur;
                } else {
                    OffhandCastKeys.firstPerson(out, staff ? OffhandCastKeys.STAFF_CHANNEL : OffhandCastKeys.WAND_CHANNEL, t, tau,
                            Float.NaN, false);
                    ok = tau < (staff ? OffhandCastKeys.STAFF_REL[3] - OffhandCastKeys.STAFF_REL[2]
                            : OffhandCastKeys.CHANNEL_FLICK_TICKS + OffhandCastKeys.CHANNEL_RECOVERY);
                }
            }
            if (restart && t < OffhandCastKeys.WAND_ANTICIPATION) {
                float u = OffhandCastKeys.smooth(t / OffhandCastKeys.WAND_ANTICIPATION);
                lerpKey(out.key, start.key, out.key, u, u);
                camBlend(out, t / OffhandCastKeys.WAND_ANTICIPATION);
            }
            return ok;
        }

        /**
         * The game time of the cast the client is on: the last PREPARE, unless a later burst has none of its own (a PREPARE older than
         * the burst by more than the lead, and not the charged cast's own release), then that burst. NaN when neither is known.
         */
        public static float castId(float prep, float burst, float rel) {
            if (prep == prep && (burst != burst || burst < prep || burst - prep <= 8.0F
                    || (rel == rel && rel >= prep && burst >= rel - 0.01F && burst - rel <= 2.0F))) {
                return prep;
            }
            return burst;
        }

        /** The held frame of a channel or charge at {@code t} ticks from the first fx. */
        private void heldFrame(Out o, float t) {
            OffhandCastKeys.firstPerson(o, staff ? OffhandCastKeys.STAFF_CHANNEL : OffhandCastKeys.WAND_CHANNEL, t, Float.NaN, pulseSince(t), true);
            if (kind == CHARGE && !staff && t > OffhandCastKeys.CHANNEL_K3) {
                // K3 to K1 as the charge fills; the channel's roll and zoom stay (no step where the charge begins)
                float roll = o.camRoll, zoom = o.camZoom;
                OffhandCastKeys.charge(o, (t - OffhandCastKeys.CHANNEL_K3) / Math.max(1.0F, chargeTicks));
                o.camRoll = roll;
                o.camZoom = zoom;
            }
        }

        /** Ticks since the host's last channel pulse (the server pulses when the hold's age is a multiple of the interval), NaN before the first. */
        private float pulseSince(float t) {
            if (kind != CHANNEL || pulse <= 0) {
                return Float.NaN;
            }
            int n = (int) (t / pulse);
            return n < 1 ? Float.NaN : t - n * pulse;
        }

        private static float ramp(float t, float a, float b) {
            return Mth.clamp((t - a) / (b - a), 0.0F, 1.0F);
        }

        /**
         * Blends two key rows into {@code dst} (which may be {@code b}): grip, elbow, size and roll by {@code u}, the axis by nlerp on
         * {@code uAxis} (as the keys' own blend does).
         */
        static void lerpKey(float[] dst, float[] a, float[] b, float u, float uAxis) {
            float ax = Mth.lerp(uAxis, a[OffhandCastKeys.AX], b[OffhandCastKeys.AX]);
            float ay = Mth.lerp(uAxis, a[OffhandCastKeys.AY], b[OffhandCastKeys.AY]);
            float az = Mth.lerp(uAxis, a[OffhandCastKeys.AZ], b[OffhandCastKeys.AZ]);
            for (int i = 0; i < OffhandCastKeys.KEY; i++) {
                if (i < OffhandCastKeys.AX || i > OffhandCastKeys.AZ) {
                    dst[i] = Mth.lerp(u, a[i], b[i]);
                }
            }
            float l = Mth.sqrt(ax * ax + ay * ay + az * az);
            if (l > 1.0E-6F) {
                dst[OffhandCastKeys.AX] = ax / l;
                dst[OffhandCastKeys.AY] = ay / l;
                dst[OffhandCastKeys.AZ] = az / l;
            }
        }

        /** The camera values blend from the frame drawn when this cast began, over {@code u} (0 to 1) of one ramp. */
        private void camBlend(Out out, float u) {
            float w = OffhandCastKeys.smooth(Mth.clamp(u, 0.0F, 1.0F));
            out.camPitch = Mth.lerp(w, start.camPitch, out.camPitch);
            out.camRoll = Mth.lerp(w, start.camRoll, out.camRoll);
            out.camZoom = Mth.lerp(w, start.camZoom, out.camZoom);
        }
    }

    /** The cast being drawn (null: none), the frame it gave, and the last frame that was drawn (the start of the next cast). */
    private static Cast run;
    private static final Out OUT = new Out(), LAST = new Out();
    private static float lastTime = -1.0E9F, doneId = Float.NaN, cachedTime = Float.NaN;
    private static boolean cachedRunning;
    private static int camTick = Integer.MIN_VALUE;

    /**
     * Whether the new own view draws the off-hand wand this frame; if so {@link #OUT} is the frame. Evaluated once per frame (the camera
     * subscribers and the hand draw share it). Idle cost: the off-hand item's class and one test of the cast state; nothing else.
     */
    static boolean running(LocalPlayer player, float partial) {
        if (OffhandCastKeys.legacy()) {
            return false;
        }
        ItemStack off = player.getOffhandItem();
        if (run == null && (!(off.getItem() instanceof ItemWand) || off.getItem() instanceof CastingBracelet
                || !BraceletCastState.casting(player))) {
            return false;
        }
        float time = BraceletCastState.clock(player.level().getGameTime(), partial);
        if (time == cachedTime) {
            return cachedRunning;
        }
        boolean result = evaluate(player, off, time, partial);
        cachedTime = time;
        cachedRunning = result;
        return result;
    }

    private static boolean end() {
        if (run != null) {
            doneId = run.id;
            run = null;
        }
        return false;
    }

    private static boolean evaluate(LocalPlayer player, ItemStack off, float time, float partial) {
        if (!(off.getItem() instanceof ItemWand) || off.getItem() instanceof CastingBracelet || BraceletCasting.worn(player).isEmpty()) { // slot-walk: memo
            return end();
        }
        if (DualCast.active(player, partial)) {
            return false;
        }
        float prep = BraceletCastState.prepareAt(player), burst = BraceletCastState.burstAt(player), rel = BraceletCastState.releasedAt(player);
        float id = Cast.castId(prep, burst, rel);
        Cast c = run;
        if (id == id && (c == null || Float.compare(id, c.id) != 0) && Float.compare(id, doneId) != 0 && OffhandWandLook.through(player)) {
            c = begin(player, off, id, prep, rel, time);
            run = c;
        }
        if (c == null) {
            return false;
        }
        boolean ok = c.eval(OUT, time, BraceletCastState.holding(player), rel, burst);
        LAST.copyFrom(OUT);
        lastTime = time;
        camTick = player.tickCount;
        return ok || end();
    }


    private static Cast begin(LocalPlayer player, ItemStack off, float id, float prep, float rel, float time) {
        Cast c = new Cast();
        c.id = id;
        c.hasPrep = Float.compare(id, prep) == 0;
        c.staff = WandItemSpecialRenderer.extract(off).rod().staff();
        // the one value taken from the third person's rig table, once per cast
        c.elbow = OffhandWandLook.RIG[c.staff ? 2 : 0];
        boolean heldNow = BraceletCastState.holding(player) || (rel == rel && rel >= id);
        CastStyle style = CastStyle.INSTANT;
        try {
            ItemStack focus = ((ItemWand) off.getItem()).socketedFocus(off);
            Spell spell = Spells.spellOf(focus);
            if (spell != null) {
                style = spell.style();
                if (heldNow && style != CastStyle.INSTANT) {
                    // analysed once when the hold starts, kept for the hold: the host's own interval and charge time
                    SpellSummary summary = Spells.analyze(spell, Spells.tierOf(focus).orElse(null), player.level().registryAccess(), player);
                    c.pulse = Math.max(1, summary.pulseInterval());
                    c.chargeTicks = Math.max(1, summary.chargeTicks());
                }
            }
        } catch (RuntimeException | LinkageError unknown) {
            // no analysis on this side: no pulses, the charge at its default time
        }
        c.kind = !heldNow ? Cast.INSTANT : style == CastStyle.CHARGED ? Cast.CHARGE : Cast.CHANNEL;
        if (time - lastTime < 2.5F) {
            c.restart = true;
            c.start.copyFrom(LAST);
        }
        return c;
    }

    /** The camera's share of the frame: the kick, the roll and the zoom (a held channel). */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || OffhandCastKeys.legacy() || event.getCamera().getEntity() != player || !mc.options.getCameraType().isFirstPerson()
                || !running(player, (float) event.getPartialTick())) {
            return;
        }
        float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        // positive pitch looks down; the keys give degrees up. Positive roll tips the head to the left: towards the off hand of a right hand.
        event.setPitch(event.getPitch() - OUT.camPitch);
        // the view tips towards the off hand with the stance on every cast (a channel had 1.5 degrees of it already); STANCE[0] = 0 drops it
        event.setRoll(event.getRoll() + side * Math.max(OUT.camRoll, STANCE[0] * stance()));
    }

    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        if (run == null || OffhandCastKeys.legacy() || event.getPlayer().tickCount - camTick > 2) {
            return;
        }
        float zoom = Math.max(OUT.camZoom, STANCE[1] * stance());
        if (zoom == 0.0F) {
            return;
        }
        event.setNewFovModifier(event.getNewFovModifier() * (1.0F - zoom));
    }

    // ---- the stance in the own view (look round 4, kept), and the arm as a stub on the corner frame (look round 5) ----

    /**
     * The stance as the own view tells it (the user on round 3: "the first person view should do more to telegraph the stance change"):
     * [0] the view's roll towards the off hand (degrees), [1] the step in (a zoom, as a fraction), then how the main hand gives way as
     * the body turns the off side forward: [2] out to its side, [3] down, [4] back towards the eye (blocks), [5] its turn outwards (degrees).
     */
    public static final float[] STANCE = {2.5F, 0.03F, 0.05F, 0.11F, 0.06F, 10.0F};
    /**
     * The stub and the third person's elbow: [0] and [1] the elbow (degrees) the wand's and the staff's keys were composed for
     * ({@code OffhandWandLook.RIG} when round 5 was shot), [2] how many degrees the stub's forearm tips up about the grip for each
     * degree the third person's elbow is bent further than that (so a later change of the approved bend shows in the own view
     * too, by this one constant), [3] the most it may tip either way (degrees). The elbow is read once as a cast starts.
     */
    public static final float[] STUB = {50.0F, 32.0F, 0.35F, 12.0F};
    /** What {@link #onMainHand} left on the hand pass's pose stack; the off hand's draw takes it off again. */
    private static final Vector3f GAVE = new Vector3f();
    private static float gaveTurn;

    /** How far the stance is in, 0 to 1: the arm's presence in the frame (it comes with the first key and goes with the recovery). */
    static float stance() {
        return OffhandWandLook.smooth(Mth.clamp(OUT.key[OffhandCastKeys.ARM] / OffhandCastKeys.K1[OffhandCastKeys.ARM], 0.0F, 1.0F));
    }

    /**
     * The main hand gives way while the off-hand cast runs: down, out and back, as the body turns the off side forward. The game draws
     * the main hand first and the off hand next on the same pose stack with nothing between, so what is put on it here is taken off
     * again by {@link #drawFrame}.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMainHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        GAVE.zero();
        gaveTurn = 0.0F;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || OffhandCastKeys.legacy() || !running(player, event.getPartialTick())) {
            return;
        }
        float s = stance();
        if (s <= 0.0F) {
            return;
        }
        float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        GAVE.set(side * STANCE[2] * s, -STANCE[3] * s, STANCE[4] * s);
        gaveTurn = -side * STANCE[5] * s;
        event.getPoseStack().translate(GAVE.x, GAVE.y, GAVE.z);
        event.getPoseStack().mulPose(Axis.YP.rotationDegrees(gaveTurn));
    }

    /**
     * The new own view: the wand on {@code G + t A}, the forearm from the elbow point to the grip, the band on its wrist, the camera
     * from the same frame ({@link #running} has filled it).
     */
    static void drawFrame(RenderHandEvent event, LocalPlayer player) {
        float[] k = OUT.key;
        ItemStack stack = event.getItemStack();
        HumanoidArm offArm = player.getMainArm().getOpposite();
        float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float time = player.tickCount + event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        WandItemSpecialRenderer.WandArg parts = WandItemSpecialRenderer.extract(stack);
        boolean staff = parts.rod().staff();
        float tipY = WandItemSpecialRenderer.tipModelY(parts);
        if (gaveTurn != 0.0F || GAVE.lengthSquared() != 0.0F) {
            // what the main hand's giving way left on the stack
            pose.mulPose(Axis.YP.rotationDegrees(-gaveTurn));
            pose.translate(-GAVE.x, -GAVE.y, -GAVE.z);
            GAVE.zero();
            gaveTurn = 0.0F;
        }
        // the carry key has no arm: the wand there is the host's own (its size and where its hand holds a staff); the arm brings the cast's
        float e = Mth.clamp(k[OffhandCastKeys.ARM] / OffhandCastKeys.K1[OffhandCastKeys.ARM], 0.0F, 1.0F);
        float size = Mth.lerp(e, WAND_SIZE, k[OffhandCastKeys.ITEM]);
        float gripY = staff ? Mth.lerp(e, STAFF_GRIP, STAFF_CAST_GRIP) : WAND_GRIP;
        Vector3f grip = new Vector3f(side * k[OffhandCastKeys.GX], k[OffhandCastKeys.GY], k[OffhandCastKeys.GZ]);
        Vector3f axis = new Vector3f(side * k[OffhandCastKeys.AX], k[OffhandCastKeys.AY], k[OffhandCastKeys.AZ]).normalize();
        Vector3f elbow = new Vector3f(side * k[OffhandCastKeys.EX], k[OffhandCastKeys.EY], k[OffhandCastKeys.EZ]);
        boolean probe = PROBE[0] != 0.0F;
        if (probe) {
            PROBE[1]++;
            PROBE[2] = e;
            probe(3, null, grip.x, grip.y, grip.z);
        }
        Minecraft mc = Minecraft.getInstance();
        if (e > 0.001F && mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            // look round 2: the arm keeps its size and comes up from below the view onto the grip (it grew out of the grip before)
            float armSize = (staff ? OffhandCastKeys.S1 : OffhandCastKeys.K1)[OffhandCastKeys.ARM];
            float drop = ARM_DROP * (1.0F - e) * (1.0F - e);
            Vector3f hand = new Vector3f(grip.x, grip.y - drop, grip.z);
            Vector3f from = new Vector3f(elbow.x, elbow.y - drop, elbow.z);
            // look round 5: the third person's elbow, read as the cast started, tips the stub about the grip (nothing at the composed bend)
            Cast c = run;
            float tip = c == null || c.elbow != c.elbow ? 0.0F
                    : Mth.clamp(STUB[2] * (c.elbow - STUB[staff ? 1 : 0]), -STUB[3], STUB[3]) * e;
            if (tip != 0.0F) {
                tipUp(from, hand, tip);
            }
            // a stub: the arm's own box from the elbow point to the grip (stretched only where a key puts the point further off)
            float reach = hand.distance(from) / (ARM_DOWN * armSize);
            arm(pose, buffers, light, player, renderer, offArm, hand, from, side * k[OffhandCastKeys.ROLL], armSize, Math.max(1.0F, reach),
                    BraceletCasting.worn(player)); // slot-walk: memo
        }
        pose.pushPose();
        pose.translate(grip.x, grip.y, grip.z);
        if (probe) {
            probe(5, pose.last().pose(), 0.0F, 0.0F, 0.0F);
        }
        pose.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, axis.x, axis.y, axis.z));
        pose.mulPose(Axis.YP.rotationDegrees(-side * 45.0F));
        pose.scale(size, size * WAND_LONG, size);
        pose.mulPose(Axis.XP.rotationDegrees(180.0F));
        pose.translate(0.0F, -gripY, 0.0F);
        if (probe) {
            probe(7, pose.last().pose(), 0.0F, tipY, 0.0F);
        }
        // the host is shown the drawn tip: the burst's motes (BraceletCastState) and what the host starts at this wand start there
        WandTipTracker.capture(player, InteractionHand.OFF_HAND, stack, pose, tipY);
        WandRenderers.render(WandItemSpecialRenderer.context(stack, parts, pose, buffers, light, OverlayTexture.NO_OVERLAY, null, true));
        OffhandWandLook.onWand(pose, buffers, parts, tipY, time, e, BraceletCastState.color(player), null);
        pose.popPose();
    }

    /** Moves {@code elbow} about {@code hand} so that the line from it to the hand tips {@code deg} degrees upwards (in its own upright plane). */
    private static void tipUp(Vector3f elbow, Vector3f hand, float deg) {
        Vector3f d = new Vector3f(hand).sub(elbow);
        float len = d.length();
        if (len < 1.0E-5F) {
            return;
        }
        d.div(len);
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).fma(-d.y, d);
        if (up.lengthSquared() < 1.0E-8F) {
            return;
        }
        up.normalize();
        float rad = deg * Mth.DEG_TO_RAD;
        d.mul(Mth.cos(rad)).fma(Mth.sin(rad), up);
        elbow.set(hand).fma(-len, d);
    }

    /**
     * One of the player's arms as a stub: the arm's own straight box with the middle of its hand on {@code hand} (view space), lying
     * on the line from {@code elbow}; {@code stretch} lengthens it back from the hand (1: its own length); the band on its wrist. No
     * joint is bent and no pose event is asked for: it is the game's own first-person arm, placed by constants.
     */
    private static void arm(PoseStack pose, MultiBufferSource buffers, int light, LocalPlayer player, PlayerRenderer renderer,
                            HumanoidArm arm, Vector3f hand, Vector3f elbow, float roll, float size, float stretch, ItemStack bracelet) {
        boolean right = arm == HumanoidArm.RIGHT;
        Vector3f along = new Vector3f(hand).sub(elbow).normalize();
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, along.x, along.y, along.z));
        pose.mulPose(Axis.YP.rotationDegrees(roll));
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
        pose.scale(size, size, size);
        pose.translate(right ? ARM_OUT : -ARM_OUT, -ARM_DOWN, 0.0F);
        if (bracelet.getItem() instanceof CastingBracelet item) {
            pose.pushPose();
            (right ? renderer.getModel().rightArm : renderer.getModel().leftArm).translateAndRotate(pose);
            BraceletBandRenderer.draw(pose, buffers, item.kind(), arm, player.getSkin().model() == PlayerSkin.Model.SLIM, light,
                    BraceletBandRenderer.gemColor(bracelet));
            pose.popPose();
        }
        pose.popPose();
    }

    /** Writes where that point is on the screen into {@link #PROBE} at {@code i}. */
    private static void probe(int i, Matrix4f local, float x, float y, float z) {
        Matrix4f m = new Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix())
                .mul(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix());
        if (local != null) {
            m.mul(local);
        }
        Vector3f p = m.transformProject(new Vector3f(x, y, z));
        PROBE[i] = (p.x + 1.0F) / 2.0F;
        PROBE[i + 1] = (1.0F - p.y) / 2.0F;
    }
}
