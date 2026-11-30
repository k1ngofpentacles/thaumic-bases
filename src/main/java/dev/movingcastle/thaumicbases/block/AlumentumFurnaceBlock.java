package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.content.essentia.smeltery.BlockEntitySmelter;
import com.leclowndu93150.thaumaturge.content.essentia.smeltery.BlockSmelter;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.block.entity.AlumentumFurnaceBlockEntity;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * B12b: the Alumentum Alchemical Furnace (the original's {@code BlockAdvAlchemicalFurnace}, Q2 A and Q3 A). A host essentia smelter in every respect (menu,
 * bellows, aux blocks, vents, comparator, fuel and lit state) with its own block entity type; the ticker is the host's but keyed to our type, because the host's
 * {@code getTicker} is keyed to {@code TTBlockEntities.SMELTER}. The rate lives in the data map {@code thaumaturge:smelter_stats} and in
 * {@link dev.movingcastle.thaumicbases.mixin.SmelterHandOverMixin}.
 */
public class AlumentumFurnaceBlock extends BlockSmelter {
    public static final MapCodec<AlumentumFurnaceBlock> CODEC = simpleCodec(AlumentumFurnaceBlock::new);

    public AlumentumFurnaceBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlumentumFurnaceBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, TBBlockEntities.ALUMENTUM_FURNACE.get(), BlockEntitySmelter::staticTick);
    }
}
