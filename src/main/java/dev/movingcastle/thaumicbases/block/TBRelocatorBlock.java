package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.content.particle.SparkleParticleOptions;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.block.entity.RelocatorBlockEntity;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * The Thaumic Relocator ({@code BlockRelocator}, Thaumic Bases 1.3.1710.4): a six-way device that pushes ({@code pull == false}, made with Nitor) or
 * pulls ({@code pull == true}, made with Alumentum) every entity in a beam along its {@link #FACING}. The original kept both variants in one block and
 * the facing in the metadata; here they are two blocks of this class. {@link #POWERED} replaces the original's per-tick {@code isBlockPowered} test
 * (updated on neighbour changes, so the ticker can be dropped while it is on). The beam, the range and the vis cost live in
 * {@link RelocatorBlockEntity}.
 */
public class TBRelocatorBlock extends BaseEntityBlock {
    public static final MapCodec<TBRelocatorBlock> CODEC = simpleCodec(p -> new TBRelocatorBlock(p, false));
    public static final MapCodec<TBRelocatorBlock> PULL_CODEC = simpleCodec(p -> new TBRelocatorBlock(p, true));
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** The host Levitator's shape: the back two pixels are cut away (its model has a small nub there). */
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            SHAPES.put(facing, Block.box(facing.getStepX() > 0 ? 2.0 : 0.0, facing.getStepY() > 0 ? 2.0 : 0.0, facing.getStepZ() > 0 ? 2.0 : 0.0,
                    16 - (facing.getStepX() < 0 ? 2 : 0), 16 - (facing.getStepY() < 0 ? 2 : 0), 16 - (facing.getStepZ() < 0 ? 2 : 0)));
        }
    }

    private final boolean pull;

    public TBRelocatorBlock(Properties properties, boolean pull) {
        super(properties);
        this.pull = pull;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(POWERED, false));
    }

    public boolean isPull() {
        return pull;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return pull ? PULL_CODEC : CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    /**
     * {@code determineOrientation}: the device faces the placer. Within two blocks of the block horizontally, an eye line (feet + 1.82) more than two
     * blocks above the block gives UP and any below the block's base gives DOWN; otherwise the horizontal direction opposite the placer's.
     */
    public static Direction orientation(BlockPos pos, LivingEntity placer) {
        if (Math.abs((float) placer.getX() - (float) pos.getX()) < 2.0F && Math.abs((float) placer.getZ() - (float) pos.getZ()) < 2.0F) {
            double eye = placer.getY() + 1.82;
            if (eye - pos.getY() > 2.0) {
                return Direction.UP;
            }
            if (pos.getY() - eye > 0.0) {
                return Direction.DOWN;
            }
        }
        return placer.getDirection().getOpposite();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer != null) {
            level.setBlock(pos, state.setValue(FACING, orientation(pos, placer)), 3);
        }
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moved) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), 3);
        }
        if (level.getBlockEntity(pos) instanceof RelocatorBlockEntity relocator) {
            relocator.markStale();
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RelocatorBlockEntity(pos, state);
    }

    /** No ticker while powered: nothing moves, and the range is recomputed on the neighbour change that unpowers it. */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(POWERED)) {
            return null;
        }
        return createTickerHelper(type, TBBlockEntities.RELOCATOR.get(), RelocatorBlockEntity::tick);
    }

    /**
     * {@code randomDisplayTick}: when not powered, a sparkle streak three blocks long along the facing, colour by variant; the pull variant's runs the
     * other way (towards the block). The original's TC4 sparkle colours 1 and 2 are not in the host: light blue for push, violet for pull.
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        double spread = random.nextDouble() - random.nextDouble();
        double spread2 = random.nextDouble() - random.nextDouble();
        // the face centre plus the original's jitter (half a block across the other axes)
        double x = pos.getX() + 0.5 + (facing.getAxis() == Direction.Axis.X ? facing.getStepX() * 0.5 : spread / 2.0);
        double y = pos.getY() + 0.5 + (facing.getAxis() == Direction.Axis.Y ? facing.getStepY() * 0.5 : spread2 / 2.0);
        double z = pos.getZ() + 0.5 + (facing.getAxis() == Direction.Axis.Z ? facing.getStepZ() * 0.5 : (facing.getAxis() == Direction.Axis.X ? spread2 : spread) / 2.0);
        double speed = 0.08;
        double dir = pull ? -1.0 : 1.0;
        double sx = pull ? x + facing.getStepX() * 3.0 : x;
        double sy = pull ? y + facing.getStepY() * 3.0 : y;
        double sz = pull ? z + facing.getStepZ() * 3.0 : z;
        level.addParticle(new SparkleParticleOptions(pull ? 0xB070FF : 0x70B8FF, 1.0F, 0, 1.0F, 0.0F, 8, false), sx, sy, sz,
                facing.getStepX() * speed * dir, facing.getStepY() * speed * dir, facing.getStepZ() * speed * dir);
    }
}
