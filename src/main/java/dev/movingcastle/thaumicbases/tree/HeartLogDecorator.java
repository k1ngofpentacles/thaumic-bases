package dev.movingcastle.thaumicbases.tree;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.block.PeacefulLogBlock;
import dev.movingcastle.thaumicbases.registry.TBFeatures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

/** E10, the vanilla fallback tree: the peaceful trunk's second block (face level of a player at its foot) gets {@code heart=true}. */
public final class HeartLogDecorator extends TreeDecorator {
    public static final MapCodec<HeartLogDecorator> CODEC = MapCodec.unit(HeartLogDecorator::new);

    @Override
    protected TreeDecoratorType<?> type() {
        return TBFeatures.HEART_LOG.get();
    }

    @Override
    public void place(Context context) {
        if (context.logs().size() < 2) {
            return;
        }
        BlockPos pos = context.logs().get(1);
        BlockState heart = dev.movingcastle.thaumicbases.registry.TBBlocks.LOGS.get(TBTree.PEACEFUL).get().defaultBlockState()
                .setValue(PeacefulLogBlock.HEART, true);   // the trunk is vertical: the default axis is y
        context.setBlock(pos, heart);
    }
}
