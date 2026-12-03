package dev.movingcastle.thaumicbases.client;

import net.minecraft.util.Mth;

/**
 * The rebuilt dual cast's one clock (U-5 part D): the continuous weights of {@link OffhandCastKeys#dual} for a player from the times the
 * graft recorded, and the carry that keeps them continuous when a graft restarts during a parting. Pure (the game's maths helper only).
 * <p>
 * Every drawn value of the dual look is a blend on these weights, first person and third: the bracelet hand's rise (the weight of the
 * bracelet arm and of the view), the caster's swing from the host's hold (the weight of the caster arm and its forearm), their mean (the
 * body: turn, lean, legs, the view's roll and sweep). At weight 0 a hand is where it already was (the host's hold, or what parts B/C
 * drew), so nothing is set outright at the first dual frame, at contact, at a charge or at the parting.
 */
public final class DualBlend {
    /** Ticks over which a restarted graft's difference to what was drawn fades (a smooth ease). */
    static final float CARRY_TICKS = 4.0F;
    /** The charged release's own length (ticks): the weights of {@link OffhandCastKeys.Dual} past it are 0. */
    static final float CHARGED_TICKS = 10.0F;

    /** The forward peak of {@link OffhandCastKeys.Dual#along} (blocks): the push is -0.05 to +0.05, the 0.10 of 4.4. */
    static final float FORWARD_PEAK = 0.05F;

    private DualBlend() {
    }

    /** The weights at one time. {@code body} is the mean of the two hands'. */
    public static final class Weights {
        public float bracelet, caster, body, light = 1.0F, dip, breath, along, back3, camKick;
    }

    /** What a restart during a parting owes: the difference of the two weights, faded out from {@code at}. */
    public static final class Carry {
        float bracelet, caster, at = -1000.0F;
    }

    private static final OffhandCastKeys.Dual TMP = new OffhandCastKeys.Dual();

    /**
     * @param now       the entity's tick count plus the partial tick
     * @param joinedAt  tick of the cast's first fx
     * @param thrustAt  tick of the charged release, or far in the past
     * @param partedAt  tick the parting begins (may be in the future, or {@link Float#MAX_VALUE})
     * @param carry     may be null
     */
    public static void eval(Weights o, float now, float joinedAt, float thrustAt, float partedAt, Carry carry) {
        float charged = now - thrustAt;
        float parting = now - partedAt;
        OffhandCastKeys.dual(TMP, now - joinedAt, charged >= 0.0F && charged < CHARGED_TICKS ? charged : Float.NaN,
                parting >= 0.0F ? parting : Float.NaN);
        float b = TMP.bracelet, c = TMP.caster;
        if (carry != null && now - carry.at < CARRY_TICKS) {
            float fade = 1.0F - OffhandCastKeys.smooth(Mth.clamp((now - carry.at) / CARRY_TICKS, 0.0F, 1.0F));
            b += carry.bracelet * fade;
            c += carry.caster * fade;
        }
        o.bracelet = Mth.clamp(b, 0.0F, 1.0F);
        o.caster = Mth.clamp(c, 0.0F, 1.0F);
        o.body = 0.5F * (o.bracelet + o.caster);
        o.light = TMP.light;
        o.dip = TMP.dip;
        o.breath = TMP.breath;
        o.along = TMP.along;
        o.back3 = TMP.back3;
        o.camKick = TMP.camKick;
    }

    /** A graft restarts at {@code now}: what was drawn ({@code before}) minus what the new times give ({@code after}), faded out from now. */
    public static void capture(Carry carry, Weights before, Weights after, float now) {
        carry.bracelet = before.bracelet - after.bracelet;
        carry.caster = before.caster - after.caster;
        carry.at = now;
    }
}
