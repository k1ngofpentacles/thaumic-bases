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

    /** The block the Activation focus is bound to (B8): written on the focus by a sneak cast, read by a plain cast. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> ACTIVATION_TARGET = COMPONENTS.registerComponentType(
            "activation_target", b -> b.persistent(net.minecraft.core.GlobalPos.CODEC).networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC));

    /** B9, Thaumaturge's Revolver: upgrade id to level (the original's {@code tb.upgrades} list). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.Map<String, Integer>>> REVOLVER_UPGRADES =
            COMPONENTS.registerComponentType("revolver_upgrades", b -> b
                    .persistent(Codec.unboundedMap(Codec.STRING, Codec.intRange(1, 16)))
                    .networkSynchronized(ByteBufCodecs.map(java.util.HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)));

    /** The shots loaded in the revolver (the original's {@code shots}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> REVOLVER_SHOTS = COMPONENTS.registerComponentType(
            "revolver_shots", b -> b.persistent(Codec.intRange(1, 1_000_000)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** The jar loaded in the revolver (host precedent: the Thaumostatic Harness's {@code HARNESS_JAR}); absent when there is none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.ItemStack>> REVOLVER_JAR =
            COMPONENTS.registerComponentType("revolver_jar", b -> b
                    .persistent(net.minecraft.world.item.ItemStack.CODEC).networkSynchronized(net.minecraft.world.item.ItemStack.STREAM_CODEC));

    /** The barrel's target rotation in degrees (the original's {@code barrelRotation}); the client eases toward it (+10 degrees a tick). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> REVOLVER_BARREL = COMPONENTS.registerComponentType(
            "revolver_barrel", b -> b.persistent(Codec.intRange(0, 3_600_000)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** B10, the Overchanting Table: the enchantments this item has already had raised (the original's {@code overchants} id array); each can be raised once. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<net.minecraft.resources.ResourceLocation>>> OVERCHANTED =
            COMPONENTS.registerComponentType("overchanted", b -> b
                    .persistent(net.minecraft.resources.ResourceLocation.CODEC.listOf())
                    .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list())));

    /** B11, the two linking devices: the receiver a wand has clicked, waiting for the transmitter click (the original's {@code linkCoordX/Y/Z} wand tags). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> LINK_PENDING = COMPONENTS.registerComponentType(
            "link_pending", b -> b.persistent(net.minecraft.core.GlobalPos.CODEC).networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC));

    private TBDataComponents() {
    }
}
