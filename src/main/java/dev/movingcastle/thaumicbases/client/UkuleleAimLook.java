package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.client.effect.rendertype.BeamRenderType;
import com.leclowndu93150.thaumaturge.content.spell.delivery.RayDelivery;
import com.leclowndu93150.thaumaturge.content.spell.delivery.SpellLook;
import com.leclowndu93150.thaumaturge.content.spell.item.FocusItems;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.movingcastle.thaumicbases.api.bracelet.CastingBracelet;
import dev.movingcastle.thaumicbases.ukulele.UkuleleFrame;
import dev.movingcastle.thaumicbases.ukulele.UkuleleGraft;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The headstock aim's look (U-2, look request L2). A player who plays the ukulele with a bracelet worn on the fretting wrist (the
 * headstock caster) casts a graft from the end of the headstock. While a graft is cast the neck swings towards the look
 * ({@link UkuleleFrame}). Nothing sits on the headstock itself, playing or casting (user, 2026-11-30): the cast's own beam, bolt
 * or projectile leaving it is the cue.
 * <p>
 * A graft whose spell is delivered by a beam is drawn by the host as a beam with a swirling source at the headstock of the body. The
 * own body is not in the first-person view, so there the swirl is drawn again at the headstock of the instrument in the hands
 * ({@link #swirl}), with the host's own beam textures by reference and in the colour the host gives that beam.
 * <p>
 * State is written only when a graft is cast ({@link #graft}, from the server's message) and read only where a playing player is
 * drawn; nothing ticks. Everything drawn is a function of the playing time.
 */
public final class UkuleleAimLook {
    /** The phases of {@code UkuleleGraftPayload}. */
    public static final int INSTANT = 0, CHANNEL_START = 1, CHANNEL_END = 2;
    /** Ticks for the neck to swing out and back, and how long one instant cast keeps it out. */
    private static final float RAISE_TICKS = 3.0F, LOWER_TICKS = 6.0F;
    private static final int INSTANT_HOLD = 9;
    /**
     * The first-person swirl, sized as the host draws its beam beside the instrument of the body: the source's half size and the
     * ribbons' half width in model units (the host: 0.33 and 0.15 blocks; a model unit of the body's instrument is 0.16 blocks), the
     * ribbons' length in model units (12 blocks, the host beam's default range), their turn per tick and their scroll per tick.
     */
    private static final float SWIRL_NODE = 2.07F, SWIRL_WIDTH = 0.94F, SWIRL_LENGTH = 75.0F, SWIRL_TURN = 5.0F, SWIRL_SCROLL = 0.2F;
    private static final float SWIRL_ALPHA = 0.4F;
    private static final int SWIRL_STRIPS = 3, SWIRL_STEPS = 8;
    /** Development: "off" hides the first-person swirl, a hex colour forces it. */
    public static final String SWIRL_PROPERTY = "thaumicbases.ukulele.swirl";
    /** Development (render harness): "hold" keeps a channel up, "cast" plays one instant cast, anything else ends it. */
    public static final String DEV_PROPERTY = "thaumicbases.ukulele.aim";
    /** Development: a swing to try in place of {@link UkuleleFrame#AIM_SWING}. */
    public static final String SWING_PROPERTY = "thaumicbases.ukulele.swing";

    private static final class State {
        float raisedAt;
        float lowerAt = Float.MAX_VALUE;
        boolean holding;
        int useStart;
        String dev;
        /** The colour of the beam the host draws for this graft, or -1 when its spell has no beam. */
        int beam = -1;
    }

    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

    private UkuleleAimLook() {
    }

    /** A graft cast by {@code entity}: the call {@code UkuleleClient.onGraft} makes ({@code phase} as in the payload). */
    public static void graft(LivingEntity entity, int phase) {
        float now = entity.level().getGameTime();
        State state = STATES.get(entity);
        if (phase == CHANNEL_END) {
            if (state != null) {
                state.holding = false;
                state.lowerAt = Math.min(state.lowerAt, now + 2.0F);
            }
            return;
        }
        if (state == null || amount(state, now) <= 0.0F) {
            String dev = state == null ? null : state.dev;
            state = new State();
            state.dev = dev;
            state.raisedAt = now;
            STATES.put(entity, state);
        }
        state.useStart = entity.tickCount - entity.getTicksUsingItem();
        state.beam = beamColor(entity);
        if (phase == CHANNEL_START) {
            state.holding = true;
            state.lowerAt = Float.MAX_VALUE;
        } else if (!state.holding) {
            state.lowerAt = now + INSTANT_HOLD;
        }
    }

    private static float amount(State state, float time) {
        float up = Mth.clamp((time - state.raisedAt) / RAISE_TICKS, 0.0F, 1.0F);
        if (state.holding || time < state.lowerAt) {
            return up;
        }
        return Math.min(up, 1.0F - Mth.clamp((time - state.lowerAt) / LOWER_TICKS, 0.0F, 1.0F));
    }

    /** 0 (playing) to 1 (the neck swung out, a graft going). Only asked for a player who is playing. */
    public static float aim(LivingEntity entity, float partialTick) {
        State state = STATES.get(entity);
        String dev = System.getProperty(DEV_PROPERTY);
        if (dev != null && !dev.equals(state == null ? "" : state.dev == null ? "" : state.dev)) {
            graft(entity, "hold".equals(dev) ? CHANNEL_START : "cast".equals(dev) ? INSTANT : CHANNEL_END);
            state = STATES.get(entity);
            if (state == null) {
                state = new State();
                state.lowerAt = 0.0F;
                STATES.put(entity, state);
            }
            state.dev = dev;
        }
        if (state == null) {
            return 0.0F;
        }
        if (Math.abs(entity.tickCount - entity.getTicksUsingItem() - state.useStart) > 2 && (state.holding || state.lowerAt != 0.0F)) {
            // the playing stopped and started again since: that cast is over
            state.holding = false;
            state.lowerAt = 0.0F;
            return 0.0F;
        }
        float a = amount(state, entity.level().getGameTime() + partialTick);
        return a * a * (3.0F - 2.0F * a);
    }

    /** {@link UkuleleFrame#AIM_SWING}, or the development override. */
    public static float swing() {
        String dev = System.getProperty(SWING_PROPERTY);
        if (dev != null && !dev.isEmpty()) {
            try {
                return Float.parseFloat(dev);
            } catch (NumberFormatException ignored) {
                // the tuned swing
            }
        }
        return UkuleleFrame.AIM_SWING;
    }

    /**
     * The colour of the beam the host draws for the graft this entity would cast now, or -1 when the graft spell has no beam delivery.
     * Read once per cast (from {@link #graft}), from the two worn foci: the host's own rule for a beam's colour ({@code SpellLook}).
     */
    private static int beamColor(LivingEntity entity) {
        Spell head = spell(UkuleleStrum.headstockBracelet(entity));
        Spell strum = spell(UkuleleStrum.strummingBracelet(entity));
        if (head == null || strum == null) {
            return -1;
        }
        var registries = entity.level().registryAccess();
        Spell graft = UkuleleGraft.build(head, strum, registries);
        if (graft == null) {
            return -1;
        }
        for (SpellNode node : graft.nodes()) {
            Optional<SpellPart> part = Spells.part(registries, node.part());
            if (part.isPresent() && part.get().behavior() instanceof RayDelivery ray && ray.visual() == RayDelivery.Visual.BEAM) {
                return SpellLook.downstream(registries, node.children(), new SpellLook(part.get().fx(), Spells.color(registries, node)))
                        .color() & 0xFFFFFF;
            }
        }
        return -1;
    }

    private static Spell spell(ItemStack bracelet) {
        if (!(bracelet.getItem() instanceof CastingBracelet item)) {
            return null;
        }
        ItemStack focus = item.socketedFocus(bracelet);
        return FocusItems.isFocus(focus) ? Spells.spellOf(focus) : null;
    }

    /** The colour of the first-person swirl for this entity's running graft, or -1 for none. */
    private static int swirlColor(LivingEntity entity) {
        String dev = System.getProperty(SWIRL_PROPERTY);
        if (dev != null && !dev.isEmpty()) {
            if ("off".equals(dev)) {
                return -1;
            }
            try {
                return Integer.parseInt(dev, 16) & 0xFFFFFF;
            } catch (NumberFormatException ignored) {
                // the graft's own colour
            }
        }
        State state = STATES.get(entity);
        return state == null ? -1 : state.beam;
    }

    /**
     * The first-person swirl of a beam graft, for a pose stack that already holds the instrument's frame (OBJ coordinates). Draws
     * nothing while no graft is cast, and nothing for a graft without a beam.
     */
    public static void draw(PoseStack pose, MultiBufferSource buffers, LivingEntity entity, float time, float aim) {
        if (aim <= 0.0F) {
            return;
        }
        int beam = swirlColor(entity);
        if (beam < 0) {
            return;
        }
        Matrix4f m = pose.last().pose();
        // the hand pass keeps the camera's rotation in the model-view matrix and its inverse in the pose stack: the view is both
        Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix());
        Matrix4f back = view.invert(new Matrix4f());
        // model units to view units, and the end of the headstock in the view
        float unit = m.transformDirection(new Vector3f(0.0F, 0.0F, 1.0F)).length();
        Vector3f tip = view.transformPosition(m.transformPosition(new Vector3f(UkuleleFrame.TIP_X, UkuleleFrame.TIP_Y, UkuleleFrame.TIP_Z)));
        swirl(buffers, back, tip, unit, beam, aim, entity.level().getGameTime() % 7200L + (time - Mth.floor(time)), (int) time);
    }

    /**
     * The first-person picture of the host's beam at the headstock: its swirling source, and its three turning ribbons running from
     * the headstock to the point looked at, fading out on the way (the host's beam itself starts at the body, below the view). View
     * space: {@code tip} is the headstock's end, the look is straight down -z; {@code back} takes a view point to the buffer's space.
     */
    private static void swirl(MultiBufferSource buffers, Matrix4f back, Vector3f tip, float unit, int rgb, float amount, float ticks, int age) {
        VertexConsumer node = buffers.getBuffer(BeamRenderType.NODE_TYPE);
        int nodeColor = (int) (Mth.clamp(2.0F * SWIRL_ALPHA * amount, 0.0F, 1.0F) * 255.0F) << 24 | rgb;
        float h = SWIRL_NODE * unit * amount;
        // the host's source sprite: 32 frames along the fourth row of its node sheet
        float u0 = (age % 32) / 32.0F, u1 = u0 + 1.0F / 32.0F, v0 = 3.0F / 32.0F, v1 = v0 + 1.0F / 32.0F;
        node.addVertex(back, tip.x - h, tip.y - h, tip.z).setUv(u1, v1).setColor(nodeColor);
        node.addVertex(back, tip.x - h, tip.y + h, tip.z).setUv(u1, v0).setColor(nodeColor);
        node.addVertex(back, tip.x + h, tip.y + h, tip.z).setUv(u0, v0).setColor(nodeColor);
        node.addVertex(back, tip.x + h, tip.y - h, tip.z).setUv(u0, v1).setColor(nodeColor);

        VertexConsumer trunk = buffers.getBuffer(BeamRenderType.TRUNK_BEAM);
        Vector3f span = new Vector3f(0.0F, 0.0F, -SWIRL_LENGTH * unit).sub(tip);
        float length = span.length();
        Vector3f axis = new Vector3f(span).div(length);
        Vector3f side = new Vector3f(axis).cross(0.0F, 1.0F, 0.0F).normalize();
        Vector3f around = new Vector3f(axis).cross(side).normalize();
        float width = SWIRL_WIDTH * unit * amount;
        float block = unit / 0.16F;
        float scroll = -ticks * SWIRL_SCROLL;
        for (int strip = 0; strip < SWIRL_STRIPS; strip++) {
            float angle = (ticks * SWIRL_TURN + 180.0F / SWIRL_STRIPS * strip) * Mth.DEG_TO_RAD;
            Vector3f across = new Vector3f(side).mul(Mth.cos(angle) * width).fma(Mth.sin(angle) * width, around);
            for (int step = 0; step < SWIRL_STEPS; step++) {
                // steps grow with the distance: the near part, beside the headstock, is the part that is seen
                float t0 = sq((float) step / SWIRL_STEPS), t1 = sq((float) (step + 1) / SWIRL_STEPS);
                Vector3f near = new Vector3f(tip).fma(t0 * length, axis), far = new Vector3f(tip).fma(t1 * length, axis);
                int c0 = (int) (SWIRL_ALPHA * amount * (1.0F - t0) * 255.0F) << 24 | rgb;
                int c1 = (int) (SWIRL_ALPHA * amount * (1.0F - t1) * 255.0F) << 24 | rgb;
                float w0 = scroll + (float) strip / SWIRL_STRIPS + t0 * length / block;
                float w1 = scroll + (float) strip / SWIRL_STRIPS + t1 * length / block;
                trunk.addVertex(back, far.x - across.x, far.y - across.y, far.z - across.z).setUv(1.0F, w1).setColor(c1);
                trunk.addVertex(back, near.x - across.x, near.y - across.y, near.z - across.z).setUv(1.0F, w0).setColor(c0);
                trunk.addVertex(back, near.x + across.x, near.y + across.y, near.z + across.z).setUv(0.0F, w0).setColor(c0);
                trunk.addVertex(back, far.x + across.x, far.y + across.y, far.z + across.z).setUv(0.0F, w1).setColor(c1);
            }
        }
    }

    private static float sq(float x) {
        return x * x;
    }
}
