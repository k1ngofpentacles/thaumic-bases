package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.tree.TBTree;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The peaceful tree's log. User decision E10 (a deviation from the original, whose every peaceful log shows a heart): the heart is only on the block at
 * face level of a grown tree, so the placed block, the item and every other log are plain bark. {@code heart} is that state, set by the fallback tree's
 * {@code thaumicbases:heart_log} decorator; Dynamic Trees branches get it from a client model instead (compat/dynamictrees/client).
 */
public class PeacefulLogBlock extends TBLogBlock {
    public static final BooleanProperty HEART = BooleanProperty.create("heart");
    public static final MapCodec<PeacefulLogBlock> CODEC = simpleCodec(PeacefulLogBlock::new);

    public PeacefulLogBlock(Properties properties) {
        super(TBTree.PEACEFUL, properties);
        registerDefaultState(defaultBlockState().setValue(HEART, false));
    }

    @Override
    public MapCodec<PeacefulLogBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HEART);
    }
}
