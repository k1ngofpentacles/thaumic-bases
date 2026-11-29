package dev.movingcastle.thaumicbases.registry;

import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPartKind;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.spell.DrainEffect;
import dev.movingcastle.thaumicbases.spell.ExperienceEffect;
import dev.movingcastle.thaumicbases.spell.FluxScrubEffect;
import dev.movingcastle.thaumicbases.spell.RemoteUseEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The four wand foci of Thaumic Bases (B8) as Thaumaturge spell-part behaviours; the parts are {@code data/thaumicbases/thaumaturge/spell_part}. */
public final class TBSpellBehaviors {
    public static final DeferredRegister<SpellBehaviorType<?>> BEHAVIORS =
            DeferredRegister.create(SpellBehaviorType.REGISTRY_KEY, ThaumicBases.MODID);

    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<DrainEffect>> DRAIN =
            register("drain", DrainEffect.CODEC);
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<ExperienceEffect>> EXPERIENCE =
            register("experience", ExperienceEffect.CODEC);
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<FluxScrubEffect>> FLUX_SCRUB =
            register("flux_scrub", FluxScrubEffect.CODEC);
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<RemoteUseEffect>> REMOTE_USE =
            register("remote_use", RemoteUseEffect.CODEC);

    private static <B extends SpellBehavior> DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<B>> register(String name, MapCodec<B> codec) {
        return BEHAVIORS.register(name, () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, codec));
    }

    private TBSpellBehaviors() {
    }
}
