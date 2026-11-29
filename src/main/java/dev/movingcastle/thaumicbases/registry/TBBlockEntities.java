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

    private TBBlockEntities() {
    }
}
