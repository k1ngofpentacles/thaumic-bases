package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import dev.movingcastle.thaumicbases.registry.TBBlocks;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * Redlon (BlockRedlonStem.java:236-334, a copy of the vanilla stem): grows to age 7 on farmland, then now and then puts a Block of Redstone on a free
 * side. The original's code used the melon's growth rate ({@code 25}); its text says redlon "requires much more time than melons or pumpkins", and
 * the text wins (D3): {@link #GROWTH_DELAY} is twice the melon's. PROVISIONAL(D3): the factor.
 */
public class RedlonStemBlock extends BushBlock {
    public static final MapCodec<RedlonStemBlock> CODEC = simpleCodec(RedlonStemBlock::new);
    public static final IntegerProperty AGE = BlockStateProperties.AGE_7;
    /** PROVISIONAL(D3): the melon stem's delay is 25 (original code); the text asks for slower. */
    public static final int GROWTH_DELAY = 50;
    /** The original's fruit chance on a growth tick at full age. */
    public static final int FRUIT_ONE_IN = 4;
    private static final VoxelShape SHAPE = Block.box(7.0, 0.0, 7.0, 9.0, 8.0, 9.0);

    public RedlonStemBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(Blocks.FARMLAND);
    }

    /** The vanilla farmland formula (3x3 soil, wet x3 ... , same crops in a row or column halve it). */
    private float speed(ServerLevel level, BlockPos pos) {
        float f = 1.0F;
        BlockPos soil = pos.below();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                float g = 0.0F;
                BlockState s = level.getBlockState(soil.offset(dx, 0, dz));
                if (s.is(Blocks.FARMLAND)) {
                    g = 1.0F;
                    if (s.getValue(net.minecraft.world.level.block.FarmBlock.MOISTURE) > 0) {
                        g = 3.0F;
                    }
                }
                if (dx != 0 || dz != 0) {
                    g /= 4.0F;
                }
                f += g;
            }
        }
        BlockPos n = pos.north(), s = pos.south(), w = pos.west(), e = pos.east();
        boolean row = level.getBlockState(w).is(this) || level.getBlockState(e).is(this);
        boolean col = level.getBlockState(n).is(this) || level.getBlockState(s).is(this);
        if (row && col || level.getBlockState(w.north()).is(this) || level.getBlockState(e.north()).is(this)
                || level.getBlockState(e.south()).is(this) || level.getBlockState(w.south()).is(this)) {
            f /= 2.0F;
        }
        return f;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getRawBrightness(pos, 0) < 9) {
            return;
        }
        if (!CommonHooks.canCropGrow(level, pos, state, random.nextInt((int) (GROWTH_DELAY / speed(level, pos)) + 1) == 0)) {
            return;
        }
        int age = state.getValue(AGE);
        if (age < 7) {
            level.setBlock(pos, state.setValue(AGE, age + 1), 2);
        } else {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(pos.relative(side)).is(Blocks.REDSTONE_BLOCK)) {
                    return;   // BlockRedlonStem: a stem with a block beside it grows no more
                }
            }
            if (random.nextInt(FRUIT_ONE_IN) == 0) {
                Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                BlockPos fruit = pos.relative(dir);
                if (level.getBlockState(fruit).isAir()) {
                    level.setBlockAndUpdate(fruit, Blocks.REDSTONE_BLOCK.defaultBlockState());
                    attach(level, pos, dir);
                }
            }
        }
        CommonHooks.fireCropGrowPost(level, pos, state);
    }

    /** The stem leans toward its fruit (vanilla {@code StemBlock} does the same): the connected model, {@code redlon_connected.png}. */
    public static void attach(Level level, BlockPos pos, Direction toward) {
        level.setBlockAndUpdate(pos, TBBlocks.REDLON_STEM_ATTACHED.get().defaultBlockState().setValue(AttachedStemBlock.FACING, toward));
    }

    /** Test hook: one growth step as if the random roll succeeded. */
    public static void growOnce(Level level, BlockPos pos, BlockState state, RandomSource random) {
        int age = state.getValue(AGE);
        if (age < 7) {
            level.setBlock(pos, state.setValue(AGE, age + 1), 2);
        }
    }
}
