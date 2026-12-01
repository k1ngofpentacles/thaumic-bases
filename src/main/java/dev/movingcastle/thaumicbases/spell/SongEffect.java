package dev.movingcastle.thaumicbases.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.registry.TBSpellBehaviors;
import dev.movingcastle.thaumicbases.ukulele.UkuleleEffects;
import dev.movingcastle.thaumicbases.ukulele.UkuleleVariant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;

/**
 * The eight song spell parts ({@code thaumicbases:song_<variant>}): one class with a variant field. Each acts on the delivery's target with the
 * matching targeted core in {@link UkuleleEffects}. Server only. The resistance part's {@code duration} setting is steps of
 * {@link UkuleleEffects#RESISTANCE_STEP_TICKS}.
 */
public final class SongEffect extends AbstractEffectBehavior {
    private final UkuleleVariant variant;

    public SongEffect(UkuleleVariant variant) {
        this.variant = variant;
    }

    /** The codec of one variant's behaviour (no fields: the variant is the registered type). */
    public static MapCodec<SongEffect> codec(UkuleleVariant variant) {
        return MapCodec.unit(() -> new SongEffect(variant));
    }

    @Override
    public SpellBehaviorType<?> type() {
        return TBSpellBehaviors.SONGS.get(this.variant).get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        ServerLevel level = ctx.level();
        Entity entity = target.hit() instanceof EntityHitResult hit ? hit.getEntity() : null;
        int ticks = this.variant == UkuleleVariant.RESISTANCE ? ctx.setting("duration") * UkuleleEffects.RESISTANCE_STEP_TICKS : 0;
        UkuleleEffects.applyAt(level, this.variant, ctx.caster(), entity, target.position(), power, ticks);
    }
}
