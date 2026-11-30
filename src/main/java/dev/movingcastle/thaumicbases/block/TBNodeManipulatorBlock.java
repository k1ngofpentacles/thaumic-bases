package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.block.entity.NodeManipulatorBlockEntity;
import dev.movingcastle.thaumicbases.item.NodeFocusItem;
import dev.movingcastle.thaumicbases.node.NodeFocus;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import dev.movingcastle.thaumicbases.registry.TBItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Node Focus Manipulator ({@code BlockNodeManipulator}, Thaumic Bases 1.3.1710.4; the display name is D11's). It sits directly above a host node.
 * {@link #FOCUS} is the original's metadata (0 none, 1 to 10 the focus {@code NodeFocus.values()[n - 1]}), so the model can show the focus part by state.
 * A right click with a focus swaps it in (the old one drops at the block); an empty hand ejects it; breaking the block drops it. A ticker exists only
 * with a focus.
 */
public class TBNodeManipulatorBlock extends BaseEntityBlock {
    public static final MapCodec<TBNodeManipulatorBlock> CODEC = simpleCodec(TBNodeManipulatorBlock::new);
    public static final IntegerProperty FOCUS = IntegerProperty.create("focus", 0, NodeFocus.values().length);

    public TBNodeManipulatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FOCUS, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FOCUS);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NodeManipulatorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || state.getValue(FOCUS) == 0) {
            return null;
        }
        return createTickerHelper(type, TBBlockEntities.NODE_MANIPULATOR.get(), NodeManipulatorBlockEntity::serverTick);
    }

    /** The item of a focus. */
    public static ItemStack stackOf(NodeFocus focus) {
        return new ItemStack(TBItems.NODE_FOCI.get(focus).get());
    }

    private static void drop(Level level, BlockPos pos, double yOffset, NodeFocus focus) {
        if (!level.isClientSide) {
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + yOffset, pos.getZ() + 0.5, stackOf(focus)));
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!(stack.getItem() instanceof NodeFocusItem item)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            NodeFocus old = NodeFocus.ofState(state.getValue(FOCUS));
            if (old != null) {
                drop(level, pos, 0.0, old);
            }
            level.setBlock(pos, state.setValue(FOCUS, item.focus.state()), 3);
            if (level.getBlockEntity(pos) instanceof NodeManipulatorBlockEntity be) {
                be.focusChanged();   // the work counter stays ("possible to save progress")
            }
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** An empty hand ejects the focus; any other item does nothing (the original). */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player.getMainHandItem().isEmpty()) {
            NodeFocus old = NodeFocus.ofState(state.getValue(FOCUS));
            if (old != null) {
                drop(level, pos, 0.0, old);
                level.setBlock(pos, state.setValue(FOCUS, 0), 3);
                if (level.getBlockEntity(pos) instanceof NodeManipulatorBlockEntity be) {
                    be.focusChanged();
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            NodeFocus old = NodeFocus.ofState(state.getValue(FOCUS));
            if (old != null) {
                drop(level, pos, 0.5, old);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
