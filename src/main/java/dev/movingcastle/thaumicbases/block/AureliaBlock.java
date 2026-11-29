package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.registry.TBBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Aurelia (BlockAureliaPlant.java:126-192): opens under a full moon with the sky above, closes otherwise; while open it scatters Aurelia Petals
 * on the ground within 7 blocks. The original re-checked on a 10-tick schedule; here on random ticks, neighbour changes and placement (no per-tick work).
 */
public class AureliaBlock extends BushBlock {
    public static final MapCodec<AureliaBlock> CODEC = simpleCodec(AureliaBlock::new);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 14.0, 12.0);
    public static final int PETAL_RANGE = 7;

    public AureliaBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, false));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT);
    }

    /** Night (by the day time, so it holds in a level whose daylight cycle is off), moon phase 0 and the sky in view of the space above. */
    public static boolean shouldBeOpen(Level level, BlockPos pos) {
        long t = level.getDayTime() % 24000L;
        boolean night = t >= 13000L && t < 23000L;
        return night && level.getMoonPhase() == 0 && level.canSeeSky(pos.above()) && !level.getBlockState(pos.above()).canOcclude();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(OPEN, shouldBeOpen(context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, block, from, moved);
        refresh(state, level, pos);
    }

    private static BlockState refresh(BlockState state, Level level, BlockPos pos) {
        boolean open = shouldBeOpen(level, pos);
        if (state.getValue(OPEN) != open) {
            state = state.setValue(OPEN, open);
            level.setBlock(pos, state, 2);
        }
        return state;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        state = refresh(state, level, pos);
        if (state.getValue(OPEN)) {
            scatterPetal(level, pos, random);
        }
    }

    /** One petal on the ground at a random spot within 7 blocks (found from two blocks above down to the first solid top). */
    public static boolean scatterPetal(ServerLevel level, BlockPos pos, RandomSource random) {
        int x = pos.getX() + random.nextInt(2 * PETAL_RANGE + 1) - PETAL_RANGE;
        int z = pos.getZ() + random.nextInt(2 * PETAL_RANGE + 1) - PETAL_RANGE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(x, pos.getY() + 2, z);
        while (cursor.getY() > level.getMinBuildHeight() && !level.getBlockState(cursor).isFaceSturdy(level, cursor, Direction.UP)) {
            cursor.move(Direction.DOWN);
        }
        BlockPos above = cursor.above();
        if (level.getBlockState(above).isAir() && level.getBlockState(cursor).isFaceSturdy(level, cursor, Direction.UP)) {
            level.setBlock(above, TBBlocks.AURELIA_PETAL.get().defaultBlockState(), 3);
            return true;
        }
        return false;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }
}
