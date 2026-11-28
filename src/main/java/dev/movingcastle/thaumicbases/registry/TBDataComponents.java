package dev.movingcastle.thaumicbases.registry;

import com.mojang.serialization.Codec;
import dev.movingcastle.thaumicbases.ThaumicBases;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item data components (B4). */
public final class TBDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(
            net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE, ThaumicBases.MODID);

    /** The health the Ukulele of Invincibility holds its player at (the original's {@code playerhealth} tag); cleared when playing stops. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> FROZEN_HEALTH = COMPONENTS.registerComponentType(
            "frozen_health", b -> b.persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT));

    private TBDataComponents() {
    }
}
