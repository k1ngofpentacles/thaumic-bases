package dev.movingcastle.thaumicbases.client;

import com.leclowndu93150.thaumaturge.api.casters.FocusCaster;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.content.spell.item.FocusItems;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The look of dual casting (U-3): what is known about each player who joins a bracelet to the caster in the main hand, and every
 * number of the motion. Look request {@code docs/consults/thaumic-bases-dual-casting.md}.
 * <p>
 * What a real person does: the caster is held out in the main hand, the stream running or the charge building. To feed the
 * bracelet in, the other hand leaves its place, swings out and round, and comes down over the hand that holds the caster, the
 * bracelet's wrist laid across it so the gem sits on the caster's grip. Both hands close in to the middle of the chest: the
 * caster is now sighted down the body's centre line. It stays there while the spell is held. When a charged cast is let go both
 * hands kick up with it and settle; then the bracelet hand goes back. When the caster will not take the bracelet (a refusal) the
 * hand is thrown off: it jerks out and down with a shake and comes back to where it was.
 * <p>
 * State is written only by {@link #graft} (the lane's client hook calls it from its payload; the render harness drives it with
 * {@link #DEV_PROPERTY}) and read where a player is drawn. Nothing here ticks; {@link DualCastFx} ticks only while a player is
 * in the map with a join running.
 */
public final class DualCast {
    /**
     * Phases of the dual graft, as the lane's payload should carry them. 0 (an instant cast) is left free: an instant focus never
     * combines (decision Q1).
     */
    public static final int CHANNEL_START = 1, CHANNEL_END = 2, CHARGE_MARK = 3, CHARGE_RELEASE = 4, CHARGE_CANCEL = 5, REFUSED = 6;

    /**
     * How the main-hand caster's spell is delivered: it picks the stance ({@link DualCastArmPose}). {@link #LINE} is a cast aimed
     * along the look from the eyes (the host's beam, bolt, chain, projectile, spellbat, plan); {@link #LOB} the same thrown in an
     * arc (lob); {@link #TOUCH} the three-block reach (touch); {@link #FAN} the cone ahead (spray); {@link #GROUND} a thing
     * raised or set on the ground ahead (wall, mine); {@link #AROUND} a thing centred on the caster (aura, cloud, sprite);
     * {@link #INWARD} the caster itself (self). {@link #AUTO}: read from the focus of the caster held in the main hand.
     */
    public static final int AUTO = -1, LINE = 0, LOB = 1, TOUCH = 2, FAN = 3, GROUND = 4, AROUND = 5, INWARD = 6;
    private static final String[] DELIVERY_NAMES = {"line", "lob", "touch", "fan", "ground", "around", "inward"};
    /** The host's delivery parts (ids under {@code thaumaturge:}) and the stance each takes. */
    private static final Map<String, Integer> DELIVERIES = Map.ofEntries(Map.entry("beam", LINE), Map.entry("bolt", LINE),
            Map.entry("chain", LINE), Map.entry("projectile", LINE), Map.entry("spellbat", LINE), Map.entry("plan", LINE),
            Map.entry("lob", LOB), Map.entry("touch", TOUCH), Map.entry("spray", FAN), Map.entry("wall", GROUND),
            Map.entry("mine", GROUND), Map.entry("aura", AROUND), Map.entry("cloud", AROUND), Map.entry("sprite", AROUND),
            Map.entry("self", INWARD));
    /** Development: a delivery to show whatever the held focus is ("line", "lob", "touch", "fan", "ground", "around", "inward"). */
    public static final String DEV_DELIVERY = "thaumicbases.dual.type";

    /** Ticks: the bracelet hand's way to the caster, its way back, the kick of a released charge, the thrown-off hand. */
    static final float THRUST_TICKS = 10.0F, FLINCH_TICKS = 10.0F;
    /** How long the hands take to join and to part (ticks); a table, so the render harness can try others. */
    static final float[] TIME = {10.0F, 9.0F};
    /** The kick peaks after this share of {@link #THRUST_TICKS}; the rest is the slower settling. */
    static final float THRUST_PEAK = 0.3F;

    /** Development (render harness): "channel", "mark", "release", "cancel", "refuse", or empty to end whatever runs. */
    public static final String DEV_PROPERTY = "thaumicbases.dual.cue";
    /** Development: the bracelet's colour for cues started by {@link #DEV_PROPERTY} (hex). */
    public static final String DEV_COLOR = "thaumicbases.dual.color";

    static final class State {
        float joinedAt;
        float partedAt = Float.MAX_VALUE;
        boolean joined;
        boolean marked;
        float thrustAt = -1000.0F;
        float flinchAt = -1000.0F;
        int color = 0x60C0FF;
        String dev = "";
        int delivery = LINE;
        /** The main-hand spell is a channelled beam: the host aims its caster straight down the view for that. */
        boolean beam;
        /** Where the bracelet's gem and the caster's tip were last drawn (model space, pixels), and the cast's line; set by the pose. */
        float gemX, gemY, gemZ, tipX, tipY, tipZ, lineX, lineY, lineZ, turned;
        boolean drawn;
        /** The rebuilt path: what a graft restarted during a parting owes (see {@link DualBlend}), and the third person's latched hold. */
        final DualBlend.Carry carry = new DualBlend.Carry();
        boolean holdLatched, holdUsing;
    }

    private static final DualBlend.Weights OLD = new DualBlend.Weights(), SHARED = new DualBlend.Weights();

    /**
     * The rebuilt path's weights for an entity now ({@link DualBlend}); a shared instance, valid until the next call (render thread
     * only). All zero when no graft state exists.
     */
    static DualBlend.Weights weights(LivingEntity entity, float partialTick) {
        State state = state(entity);
        DualBlend.Weights o = SHARED;
        if (state == null) {
            o.bracelet = o.caster = o.body = o.dip = o.breath = o.along = o.back3 = o.camKick = 0.0F;
            o.light = 1.0F;
            return o;
        }
        float now = entity.tickCount + partialTick;
        if (raw(state, now) <= 0.0F && now - state.thrustAt >= DualBlend.CHARGED_TICKS) {
            o.bracelet = o.caster = o.body = o.dip = o.breath = o.along = o.back3 = o.camKick = 0.0F;
            o.light = 1.0F;
            return o;
        }
        DualBlend.eval(o, now, state.joinedAt, state.thrustAt, state.partedAt, state.carry);
        return o;
    }

    static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

    private DualCast() {
    }

    /**
     * A phase of {@code entity}'s dual graft: the one call the lane's client payload handler makes.
     *
     * @param phase     {@link #CHANNEL_START} (V joined a running channel), {@link #CHANNEL_END} (the graft or the channel ended),
     *                  {@link #CHARGE_MARK} (V marked a charging cast), {@link #CHARGE_RELEASE} (the marked cast was fired),
     *                  {@link #CHARGE_CANCEL} (a marked charge ended without a cast), {@link #REFUSED} (the graft was refused)
     * @param toneColor the colour of the bracelet's spell (RGB); ignored for the ending phases
     */
    public static void graft(LivingEntity entity, int phase, int toneColor) {
        graft(entity, phase, toneColor, AUTO);
    }

    /**
     * {@link #graft(LivingEntity, int, int)} with the main-hand spell's delivery given ({@link #LINE} and the others), for a caller
     * that knows it better than the held focus does; {@link #AUTO} reads it from the caster in the main hand.
     */
    public static void graft(LivingEntity entity, int phase, int toneColor, int delivery) {
        // the entity's own tick count, not the level's game time: the server corrects that once a second, and a correction
        // of a tick in either direction would show as a hop in a motion six ticks long
        float now = entity.tickCount;
        State state = STATES.get(entity);
        if (state == null) {
            if (phase == CHANNEL_END || phase == CHARGE_CANCEL || phase == CHARGE_RELEASE) {
                return;
            }
            state = new State();
            STATES.put(entity, state);
        }
        switch (phase) {
            case CHANNEL_START, CHARGE_MARK -> {
                boolean restart = !OffhandCastKeys.legacy() && !state.joined && raw(state, now) > 0.0F;
                if (restart) {
                    // joined again while parting: what was drawn is carried over and fades out, not jumped to the held pose
                    DualBlend.eval(OLD, now, state.joinedAt, state.thrustAt, state.partedAt, state.carry);
                }
                if (raw(state, now) <= 0.0F) {
                    state.joinedAt = now;
                    state.holdLatched = false;
                }
                state.joined = true;
                if (restart) {
                    DualBlend.Weights fresh = new DualBlend.Weights();
                    DualBlend.eval(fresh, now, state.joinedAt, state.thrustAt, Float.MAX_VALUE, null);
                    DualBlend.capture(state.carry, OLD, fresh, now);
                }
                state.marked = phase == CHARGE_MARK;
                state.partedAt = Float.MAX_VALUE;
                state.color = toneColor & 0xFFFFFF;
                state.delivery = delivery >= LINE && delivery <= INWARD ? delivery : deliveryOf(entity);
                state.beam = channelsBeam(entity);
            }
            case CHARGE_RELEASE -> {
                state.thrustAt = now;
                // the hands stay together through the kick, then part
                part(state, now + THRUST_TICKS - 3.0F);
            }
            case REFUSED -> {
                state.flinchAt = now;
                if (toneColor >= 0) {
                    state.color = toneColor & 0xFFFFFF;
                }
            }
            default -> part(state, now);
        }
        DualCastFx.phase(entity, phase, state.color);
    }

    /** {@link #graft} with {@link #REFUSED}: V was pressed for a graft and nothing was cast or spent. */
    public static void refused(LivingEntity entity) {
        graft(entity, REFUSED, -1);
    }

    /**
     * The delivery of the spell in the caster {@code entity} holds in its main hand: the first delivery part of its focus, read
     * once when a graft starts. {@link #LINE} when there is no focus or the part is not one of the host's.
     */
    public static int deliveryOf(LivingEntity entity) {
        String dev = System.getProperty(DEV_DELIVERY);
        if (dev != null && !dev.isEmpty()) {
            for (int i = 0; i < DELIVERY_NAMES.length; i++) {
                if (DELIVERY_NAMES[i].equals(dev)) {
                    return i;
                }
            }
        }
        ItemStack held = entity.getMainHandItem();
        if (!(held.getItem() instanceof FocusCaster caster)) {
            return LINE;
        }
        Spell spell = FocusItems.spell(caster.socketedFocus(held));
        if (spell == null) {
            return LINE;
        }
        for (SpellNode node : spell.nodes()) {
            if ("thaumaturge".equals(node.part().location().getNamespace())) {
                Integer found = DELIVERIES.get(node.part().location().getPath());
                if (found != null) {
                    return found;
                }
            }
        }
        return LINE;
    }

    /** Whether the caster in the main hand channels the host's beam (the host then aims the caster itself in the own view). */
    static boolean channelsBeam(LivingEntity entity) {
        ItemStack held = entity.getMainHandItem();
        if (!(held.getItem() instanceof FocusCaster caster)) {
            return false;
        }
        Spell spell = FocusItems.spell(caster.socketedFocus(held));
        if (spell == null || spell.style() != com.leclowndu93150.thaumaturge.api.spell.CastStyle.CHANNELED) {
            return false;
        }
        for (SpellNode node : spell.nodes()) {
            if ("thaumaturge".equals(node.part().location().getNamespace()) && "beam".equals(node.part().location().getPath())) {
                return true;
            }
        }
        return false;
    }

    /**
     * The stance a delivery is shown with: 0 the base stance (every delivery but one, those centred on the caster included:
     * the user had their raised-wand stance removed, 2026-12-01), 1 on the caster itself ({@link #INWARD}).
     */
    public static int stance(int delivery) {
        return delivery == INWARD ? 1 : 0;
    }

    /** The delivery of the running or last graft ({@link #LINE} and the others). */
    public static int delivery(LivingEntity entity) {
        State state = STATES.get(entity);
        return state == null ? LINE : state.delivery;
    }

    private static void part(State state, float at) {
        if (state.joined) {
            state.joined = false;
            state.marked = false;
            state.partedAt = at;
        }
    }

    static float raw(State state, float time) {
        float up = Mth.clamp((time - state.joinedAt) / TIME[0], 0.0F, 1.0F);
        if (state.joined || time < state.partedAt) {
            return up;
        }
        return Math.min(up, 1.0F - Mth.clamp((time - state.partedAt) / TIME[1], 0.0F, 1.0F));
    }

    /** The state of an entity that is drawn now, after the development property had its say. */
    static State state(LivingEntity entity) {
        State state = STATES.get(entity);
        String dev = System.getProperty(DEV_PROPERTY);
        if (dev != null && !dev.equals(state == null ? "" : state.dev)) {
            int color = 0x60C0FF;
            try {
                color = Integer.parseInt(System.getProperty(DEV_COLOR, "60C0FF"), 16);
            } catch (NumberFormatException ignored) {
                // the default colour
            }
            switch (dev) {
                case "channel" -> graft(entity, CHANNEL_START, color);
                case "mark" -> graft(entity, CHARGE_MARK, color);
                case "release" -> graft(entity, CHARGE_RELEASE, color);
                case "cancel" -> graft(entity, CHARGE_CANCEL, color);
                case "refuse" -> graft(entity, REFUSED, color);
                case "bounce" -> {
                    if (entity instanceof net.minecraft.client.player.LocalPlayer local) {
                        DualCastFx.equipRefused(local, net.minecraft.network.chat.Component.literal(
                                System.getProperty("thaumicbases.dual.bounceline", "")));
                    }
                }
                default -> graft(entity, CHANNEL_END, color);
            }
            state = STATES.get(entity);
            if (state == null) {
                state = new State();
                state.joinedAt = -1000.0F;
                state.partedAt = -1000.0F;
                STATES.put(entity, state);
            }
            state.dev = dev;
        }
        return state;
    }

    /** 0 (apart) to 1 (the bracelet hand on the caster), linear in time. */
    static float joinLinear(LivingEntity entity, float partialTick) {
        State state = state(entity);
        return state == null ? 0.0F : raw(state, entity.tickCount + partialTick);
    }

    /** {@link #joinLinear}, eased at both ends. */
    public static float join(LivingEntity entity, float partialTick) {
        float a = joinLinear(entity, partialTick);
        return a * a * (3.0F - 2.0F * a);
    }

    /** The kick of a released charge: 0, up to 1 fast, back to 0 slowly. */
    public static float thrust(LivingEntity entity, float partialTick) {
        State state = state(entity);
        if (state == null) {
            return 0.0F;
        }
        float t = (entity.tickCount + partialTick - state.thrustAt) / THRUST_TICKS;
        if (t <= 0.0F || t >= 1.0F) {
            return 0.0F;
        }
        if (t < THRUST_PEAK) {
            float u = t / THRUST_PEAK;
            return 1.0F - (1.0F - u) * (1.0F - u);
        }
        float u = (t - THRUST_PEAK) / (1.0F - THRUST_PEAK);
        return 0.5F + 0.5F * Mth.cos(u * Mth.PI);
    }

    /** The thrown-off hand of a refusal: 0, out to 1, back to 0. */
    public static float flinch(LivingEntity entity, float partialTick) {
        float t = flinchTime(entity, partialTick);
        return t <= 0.0F || t >= 1.0F ? 0.0F : Mth.sin(Mth.sqrt(t) * Mth.PI);
    }

    /** 0 to 1 through a refusal's motion, outside that range when none runs. */
    static float flinchTime(LivingEntity entity, float partialTick) {
        State state = state(entity);
        return state == null ? -1.0F : (entity.tickCount + partialTick - state.flinchAt) / FLINCH_TICKS;
    }

    /** The shake of the thrown-off hand, -1 to 1, dying away. */
    static float shake(LivingEntity entity, float partialTick) {
        float t = flinchTime(entity, partialTick);
        return t <= 0.0F || t >= 1.0F ? 0.0F : Mth.sin(t * FLINCH_TICKS * 1.3F) * (1.0F - t);
    }

    /** Whether any part of the look applies to this entity now: the cheap question every draw asks first. */
    public static boolean active(LivingEntity entity, float partialTick) {
        State state = state(entity);
        if (state == null) {
            return false;
        }
        float time = entity.tickCount + partialTick;
        return raw(state, time) > 0.0F || time - state.thrustAt < THRUST_TICKS || time - state.flinchAt < FLINCH_TICKS;
    }

    /** The bracelet's colour of the running or last cue (RGB). */
    public static int color(LivingEntity entity) {
        State state = STATES.get(entity);
        return state == null ? 0xFFFFFF : state.color;
    }
}
