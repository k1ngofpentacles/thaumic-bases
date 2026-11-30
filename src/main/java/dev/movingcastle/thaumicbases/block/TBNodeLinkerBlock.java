package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.block.entity.AbstractLinkerBlockEntity;
import dev.movingcastle.thaumicbases.block.entity.NodeLinkerBlockEntity;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The Node Linking Device (1.3): sits on a regular node; linked with a wand (see {@link LinkerWand}). */
public class TBNodeLinkerBlock extends TBLinkerBlock {
    public static final MapCodec<TBNodeLinkerBlock> CODEC = simpleCodec(TBNodeLinkerBlock::new);

    public TBNodeLinkerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NodeLinkerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !state.getValue(LINKED)) {
            return null;
        }
        return createTickerHelper(type, TBBlockEntities.NODE_LINKER.get(), AbstractLinkerBlockEntity::serverTick);
    }
}
