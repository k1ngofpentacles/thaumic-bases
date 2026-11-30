package dev.movingcastle.thaumicbases.registry;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.block.entity.BrazierBlockEntity;
import dev.movingcastle.thaumicbases.block.entity.CampfireBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Block entity types (B7: the campfire and the brazier). */
public final class TBBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ThaumicBases.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CampfireBlockEntity>> CAMPFIRE = TYPES.register("campfire",
            () -> BlockEntityType.Builder.of(CampfireBlockEntity::new, TBBlocks.CAMPFIRE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BrazierBlockEntity>> BRAZIER = TYPES.register("brazier",
            () -> BlockEntityType.Builder.of(BrazierBlockEntity::new, TBBlocks.BRAZIER.get()).build(null));

    /** B10: both relocator variants share one type. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumicbases.block.entity.RelocatorBlockEntity>> RELOCATOR =
            TYPES.register("relocator", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumicbases.block.entity.RelocatorBlockEntity::new,
                    TBBlocks.RELOCATOR_PUSH.get(), TBBlocks.RELOCATOR_PULL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumicbases.block.entity.OverchanterBlockEntity>> OVERCHANTER =
            TYPES.register("overchanter", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumicbases.block.entity.OverchanterBlockEntity::new,
                    TBBlocks.OVERCHANTER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumicbases.block.entity.DeconstructorBlockEntity>> DECONSTRUCTOR =
            TYPES.register("entity_deconstructor", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumicbases.block.entity.DeconstructorBlockEntity::new,
                    TBBlocks.ENTITY_DECONSTRUCTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumicbases.block.entity.NodeManipulatorBlockEntity>> NODE_MANIPULATOR =
            TYPES.register("node_manipulator", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumicbases.block.entity.NodeManipulatorBlockEntity::new,
                    TBBlocks.NODE_MANIPULATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumicbases.block.entity.NodeLinkerBlockEntity>> NODE_LINKER =
            TYPES.register("node_linker", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumicbases.block.entity.NodeLinkerBlockEntity::new,
                    TBBlocks.NODE_LINKER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumicbases.block.entity.AuraLinkerBlockEntity>> AURA_LINKER =
            TYPES.register("aura_linker", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumicbases.block.entity.AuraLinkerBlockEntity::new,
                    TBBlocks.AURA_LINKER.get()).build(null));

    /** B12b: the Alumentum Alchemical Furnace (a host smelter block entity under our own type). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumicbases.block.entity.AlumentumFurnaceBlockEntity>> ALUMENTUM_FURNACE =
            TYPES.register("alumentum_alchemical_furnace", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumicbases.block.entity.AlumentumFurnaceBlockEntity::new,
                    TBBlocks.ALUMENTUM_FURNACE.get()).build(null));

    private TBBlockEntities() {
    }
}
