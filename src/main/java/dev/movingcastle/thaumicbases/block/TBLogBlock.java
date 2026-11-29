package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumicbases.tree.TBTree;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A log of one of the four trees (the original's {@code BlockTBLog}, 1.3.1710.4; the golden oak's is the 1.8.9 addition). Vanilla log with the
 * original's fire rules: ignite 5, burn 5; the nether wood is a fire source and never burns ({@code BlockTBLog.java:26-40}). The ender wood is
 * dragon-immune through the block tag {@code minecraft:dragon_immune} (data).
 */
public class TBLogBlock extends RotatedPillarBlock {
    public static final MapCodec<TBLogBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            TBTree.CODEC.fieldOf("tree").forGetter(b -> b.tree), propertiesCodec()).apply(i, TBLogBlock::new));

    private final TBTree tree;

    public TBLogBlock(TBTree tree, Properties properties) {
        super(properties);
        this.tree = tree;
    }

    @Override
    public MapCodec<? extends TBLogBlock> codec() {
        return CODEC;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return tree.logBurn();
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return tree.logIgnite();
    }

    @Override
    public boolean isFireSource(BlockState state, LevelReader level, BlockPos pos, Direction direction) {
        return tree.fireSource || super.isFireSource(state, level, pos, direction);
    }
}
