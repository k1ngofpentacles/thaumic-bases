package dev.movingcastle.thaumicbases.block.entity;

import com.leclowndu93150.thaumaturge.content.essentia.smeltery.BlockEntitySmelter;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** B12b: the Alumentum Alchemical Furnace's block entity: the host smelter's, under our own type (the speed rule is a mixin on the host's hand-off interval). */
public class AlumentumFurnaceBlockEntity extends BlockEntitySmelter {
    public AlumentumFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(TBBlockEntities.ALUMENTUM_FURNACE.get(), pos, state);
    }
}
