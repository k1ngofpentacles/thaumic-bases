package dev.movingcastle.thaumicbases.block;

import dev.movingcastle.thaumicbases.registry.TBItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * The tobacco crop (adapted from Thaumic Bases' {@code BlockTBPlant}, CC BY-SA 4.0, Modbder): vanilla's crop with eight ages, a growth
 * delay of 16 in place of 25, light 9 above, a flat 4-pixel box and bonemeal of +1 to +3. Drops are the loot table.
 */
public class TobaccoCropBlock extends CropBlock {
    public static final int GROWTH_DELAY = 16;
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0);

    public TobaccoCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return TBItems.TOBACCO_SEEDS.get();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getRawBrightness(pos.above(), 0) >= 9) {
            int age = this.getAge(state);
            if (age < this.getMaxAge()) {
                float speed = getGrowthSpeed(state, level, pos);
                if (CommonHooks.canCropGrow(level, pos, state, random.nextInt((int) (GROWTH_DELAY / speed) + 1) == 0)) {
                    level.setBlock(pos, this.getStateForAge(age + 1), 2);
                    CommonHooks.fireCropGrowPost(level, pos, state);
                }
            }
        }
    }

    @Override
    protected int getBonemealAgeIncrease(Level level) {
        return level.random.nextInt(3) + 1;
    }
}
