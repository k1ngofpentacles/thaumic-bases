package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.client.casters.WandTipTracker;
import com.leclowndu93150.thaumaturge.client.model.WandItemSpecialRenderer;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Where the tip of a Thaumaturge wand held by an entity was really drawn in third person, in the world, and the answers the
 * host's effects get from it (the user, 2026-12-01: "The swirl and particle efffects and beams and anything else coming from the
 * wand should be from the wand tip").
 * <p>
 * The host knows the tip only for the own player's own view; seen from outside, its effects start at computed points beside the
 * hip or below the eyes, whatever the arms do. {@link #capture} is called from the injection into the game's item-in-hand
 * layer just before a held item is drawn: for a host wand it applies the item model's own display transform on a pushed
 * entry, transforms the tip point the host itself names for that wand ({@code WandItemSpecialRenderer.tipModelY}), and keeps the
 * result with a time stamp. So the point follows every pose, arm swing, sneak and body turn by construction, for every player.
 * The soft injections in {@code mixin/client/WandTip*Mixin} hand that point to the host where it asks for an effect's start.
 * <p>
 * Every answer falls back to the host's own point: no sample in the last {@link #FRESH_MS} (the holder is off screen, or the
 * item-in-hand injection did not apply), the own view (the host's tracked tip is right there), or a host that changed under us.
 * Cost: one {@code instanceof} for every held item drawn that is not a host wand; for a drawn host wand one model lookup, one
 * matrix product and a map lookup per frame; nothing per tick; nothing allocated after an entity's first sample.
 */
public final class WandTip {
    /** A drawn tip older than this (ms) is not used. */
    static final long FRESH_MS = 100L;
    /** A sample further than this from its holder (blocks, squared) is dropped: a player drawn in a screen, not in the level. */
    private static final double NEAR_SQR = 16.0;

    private static final class Sample {
        double x, y, z;
        long at;
    }

    /** Per holder: the main hand's sample, the off hand's. Weak keys: an unloaded entity takes its samples with it. */
    private static final Map<LivingEntity, Sample[]> SAMPLES = new WeakHashMap<>();
    private static final Vector3f POINT = new Vector3f();
    /** Development: "off" stops the sampling, so every effect starts where the host puts it (the "before" of a shot pair). */
    public static final String OFF_PROPERTY = "thaumicbases.wandtip";
    /** Set when a host call failed to link (the host changed): everything answers with the host's own point from then on. */
    private static boolean hostChanged;
    /** The two development properties, read once (lq-144). */
    private static final boolean OFF_SET = "off".equals(System.getProperty(OFF_PROPERTY));
    private static final boolean HELD_SET = "held".equals(System.getProperty(OFF_PROPERTY));
    private static final boolean LOCAL_WAND_HOST = "host".equals(System.getProperty("thaumicbases.localwand"));

    /** A host call failed to link: log it once (the first flip) naming the member, then answer with the host's own point. */
    private static void flipHostChanged(String member, LinkageError changed) {
        if (!hostChanged) {
            hostChanged = true;
            dev.movingcastle.thaumicbases.ThaumicBases.LOG.warn(
                    "WandTip: a Thaumaturge member did not link in {} ({}); wand tips fall back to the host's own points", member, changed.toString());
        }
    }

    private WandTip() {
    }

    /**
     * Called by the injection into the item-in-hand layer with the pose stack in the hand's frame, after any turn of ours and
     * just before the item is drawn. Returns at once for anything but a host wand.
     */
    public static void capture(LivingEntity entity, ItemStack stack, HumanoidArm arm, PoseStack pose) {
        if (hostChanged || !(stack.getItem() instanceof ItemWand)) {
            return;
        }
        if (OFF_SET) {
            return;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            boolean left = arm == HumanoidArm.LEFT;
            float tipY = WandItemSpecialRenderer.tipModelY(WandItemSpecialRenderer.extract(stack));
            BakedModel model = mc.getItemRenderer().getModel(stack, entity.level(), entity, 0);
            pose.pushPose();
            model.applyTransform(left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, pose, left);
            // the host draws its wand turned half round x about the item's middle: its tip (0, tipY, 0) is (0, -tipY, 0) here
            pose.last().pose().transformPosition(POINT.set(0.0F, -tipY, 0.0F));
            pose.popPose();
            // in the level the stack is relative to the camera and aligned with the world
            Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
            double x = camera.x + POINT.x, y = camera.y + POINT.y, z = camera.z + POINT.z;
            if (!POINT.isFinite() || entity.distanceToSqr(x, y, z) > NEAR_SQR) {
                return;
            }
            Sample[] pair = SAMPLES.computeIfAbsent(entity, key -> new Sample[] {new Sample(), new Sample()});
            Sample sample = pair[arm == entity.getMainArm() ? 0 : 1];
            sample.x = x;
            sample.y = y;
            sample.z = z;
            sample.at = Util.getMillis();
        } catch (LinkageError changed) {
            flipHostChanged("capture", changed);
        }
    }

    /** The tip of the wand in that hand as drawn in the last {@link #FRESH_MS}, or null. */
    public static Vec3 of(LivingEntity entity, InteractionHand hand) {
        Sample[] pair = SAMPLES.get(entity);
        if (pair == null) {
            return null;
        }
        Sample sample = pair[hand == InteractionHand.MAIN_HAND ? 0 : 1];
        return Util.getMillis() - sample.at < FRESH_MS ? new Vec3(sample.x, sample.y, sample.z) : null;
    }

    /** Set when Castle Lib's {@code CastTip} failed to link: Bases then answers alone, as before lq-199. */
    private static boolean castleLibChanged;

    /**
     * lq-199: whether Castle Lib's shared {@code CastTip} answers the beam start of this caster (it asks the hand in use, else
     * the main hand, as its own inject on {@code BeamAnchor.castPoint} does). Idle cost: one map lookup inside Castle Lib.
     */
    public static boolean castleLibAnswers(LivingEntity caster, float partialTick) {
        if (castleLibChanged) {
            return false;
        }
        try {
            InteractionHand hand = caster.isUsingItem() ? caster.getUsedItemHand() : InteractionHand.MAIN_HAND;
            return dev.movingcastle.castlelib.client.cast.CastTip.tip(caster, hand, partialTick) != null;
        } catch (LinkageError changed) {
            castleLibChanged = true;
            return false;
        }
    }

    private static boolean ownView(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        return entity == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    /** Development: the 0.15.0 rule, where a held wand that is not in use also answers (the "before" of the round 6 pair). */
    private static boolean heldRule() {
        return HELD_SET;
    }

    /**
     * For the host's points that are computed from an entity alone (a beam's start seen from outside, the hand a node is drained
     * into): the drawn tip of the wand that entity is using, else {@code host}. A wand that is held but not in use gives nothing
     * (the user, 2026-12-01): a channelled beam of its holder is then not the wand's (a worn bracelet's from the cast key, say),
     * and the host's channelled wand casts and its node drain all hold the use.
     */
    public static Vec3 source(LivingEntity entity, Vec3 host) {
        if (ownView(entity)) {
            return ownTip(entity, host);
        }
        if (SAMPLES.isEmpty()) {
            return host;
        }
        Vec3 tip;
        if (entity.isUsingItem()) {
            tip = of(entity, entity.getUsedItemHand());
        } else if (OffhandWandLook.through(entity)) {
            // the cast key's cast through the off-hand wand (0.16.0), should the host anchor its effect to the caster alone
            tip = of(entity, InteractionHand.OFF_HAND);
        } else if (heldRule()) {
            tip = of(entity, InteractionHand.MAIN_HAND);
            if (tip == null) {
                tip = of(entity, InteractionHand.OFF_HAND);
            }
        } else {
            return host;
        }
        return tip == null ? host : tip;
    }

    /**
     * The own view: the host's tracked tip is the answer wherever the host asks its wand source. Where it anchors an effect to the
     * caster alone, the cast key's cast through the off-hand wand (0.16.0) still leaves that wand: the host's own tracked tip of it.
     */
    private static Vec3 ownTip(LivingEntity entity, Vec3 host) {
        if (hostChanged || entity.isUsingItem() || !OffhandWandLook.through(entity)) {
            return host;
        }
        try {
            if (entity instanceof net.minecraft.client.player.LocalPlayer local) {
                WandTipTracker.WandSource wand = WandTipTracker.heldWand(local, InteractionHand.OFF_HAND);
                Vec3 tip = wand == null ? null : wand.tip();
                return tip == null ? host : tip;
            }
        } catch (LinkageError changed) {
            flipHostChanged("ownTip", changed);
        }
        return host;
    }

    /**
     * Whether an effect the host tags with a hand can be that hand's wand's. While its holder uses an item: only the hand in use.
     * Otherwise (the host's instant cast and its charged release do not hold the use): yes, unless the holder's bracelet arm is up
     * for a cast of its own, which the host tags with a hand all the same (the cast key's channel: the main hand).
     */
    private static boolean wandCast(LivingEntity holder, InteractionHand hand) {
        if (hand == InteractionHand.OFF_HAND && OffhandWandLook.through(holder)) {
            // the cast key's cast through the off-hand wand (0.16.0): that wand's, whatever the other hand does
            return true;
        }
        if (holder.isUsingItem()) {
            return holder.getUsedItemHand() == hand;
        }
        return !BraceletCastState.casting(holder) || heldRule();
    }

    /**
     * For the host's own-player wand source, which answers null outside the own view: the drawn tip of that wand when the own
     * player is seen from outside (third person), else null. {@code wandSource} is the host's {@code WandTipTracker.WandSource}.
     */
    public static Vec3 own(Object wandSource) {
        if (hostChanged || SAMPLES.isEmpty()) {
            return null;
        }
        try {
            if (wandSource instanceof WandTipTracker.WandSource source && source.player() == Minecraft.getInstance().player
                    && !ownView(source.player()) && wandCast(source.player(), source.hand())) {
                return of(source.player(), source.hand());
            }
        } catch (LinkageError changed) {
            flipHostChanged("own", changed);
        }
        return null;
    }

    /** Development: "host" leaves the host's pick of the local wand alone (the "before" of the round 7 pair). */
    public static final String LOCAL_WAND_PROPERTY = "thaumicbases.localwand";

    /**
     * For the host's pick of the own player's wand for a beam or bolt it tags with a hand ({@code wandSource}, the host's
     * {@code WandTipTracker.WandSource}, never null): whether that effect is not that wand's after all. True while the own
     * player's bracelet arm is up and the picked hand is not in use: the cast key's channel of a worn bracelet, which the host
     * tags with the main hand. A wand in use in the picked hand keeps the effect (a plain cast, the joined cast), and so does a
     * bracelet held in that hand (its own casts raise the arm too). One empty-map check when no bracelet cast is running.
     */
    public static boolean notTheWands(Object wandSource) {
        if (hostChanged) {
            return false;
        }
        try {
            if (wandSource instanceof WandTipTracker.WandSource source && BraceletCastState.casting(source.player())) {
                LivingEntity player = source.player();
                if (player.isUsingItem() && player.getUsedItemHand() == source.hand()) {
                    return false;
                }
                if (source.hand() == InteractionHand.OFF_HAND && OffhandWandLook.through(player)) {
                    // the cast key's cast through the off-hand wand (0.16.0): the effect is that wand's
                    return false;
                }
                return !(player.getItemInHand(source.hand()).getItem() instanceof CastingBracelet)
                        && !LOCAL_WAND_HOST;
            }
        } catch (LinkageError changed) {
            flipHostChanged("notTheWands", changed);
        }
        return false;
    }

    /**
     * For a bolt the server says leaves a wand: the drawn tip of that caster's wand, else {@code host} (the server's point below
     * the caster's eyes). {@code hand} null: the effect does not leave a wand.
     */
    public static Vec3 ofCaster(int entityId, InteractionHand hand, Vec3 host) {
        Minecraft mc = Minecraft.getInstance();
        if (hand == null || SAMPLES.isEmpty() || mc.level == null) {
            return host;
        }
        if (mc.level.getEntity(entityId) instanceof LivingEntity caster && !ownView(caster) && wandCast(caster, hand)) {
            Vec3 tip = of(caster, hand);
            return tip == null ? host : tip;
        }
        return host;
    }
}
