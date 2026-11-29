package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumicbases.tree.TBTree;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Planks of one of the four trees (1.8.9 {@code BlockTBPlanks}: hardness 2, resistance 45, wood; fire 5/20). Decision E4: the nether planks
 * are a fire source that never burns (as the nether log), the ender planks burn as wood and are dragon-immune (tag); the 1.8.9 code had the
 * flags on the wrong metas.
 */
public class TBPlanksBlock extends Block {
    public static final MapCodec<TBPlanksBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            TBTree.CODEC.fieldOf("tree").forGetter(b -> b.tree), propertiesCodec()).apply(i, TBPlanksBlock::new));

    private final TBTree tree;

    public TBPlanksBlock(TBTree tree, Properties properties) {
        super(properties);
        this.tree = tree;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return tree.planksBurn();
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return tree.planksIgnite();
    }

    @Override
    public boolean isFireSource(BlockState state, LevelReader level, BlockPos pos, Direction direction) {
        return tree.fireSource || super.isFireSource(state, level, pos, direction);
    }
}
