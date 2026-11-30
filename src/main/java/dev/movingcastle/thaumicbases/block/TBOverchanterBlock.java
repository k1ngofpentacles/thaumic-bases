package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.block.entity.OverchanterBlockEntity;
import dev.movingcastle.thaumicbases.menu.OverchanterMenu;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The Overchanting Table ({@code BlockOverchanter}, Thaumic Bases 1.3.1710.4): 0.75 blocks high; a right click (not sneaking) opens the one-slot menu, a wand
 * click starts the work ({@link #onWand}, J1: one click). {@link #WORKING} is the work in progress and the only time a ticker exists.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public class TBOverchanterBlock extends BaseEntityBlock {
    public static final MapCodec<TBOverchanterBlock> CODEC = simpleCodec(TBOverchanterBlock::new);
    public static final BooleanProperty WORKING = BooleanProperty.create("working");
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 12.0, 16.0);

    public TBOverchanterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WORKING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WORKING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OverchanterBlockEntity(pos, state);
    }

    /** A ticker only while working (both sides are served by the same method; the client one does nothing). */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !state.getValue(WORKING)) {
            return null;
        }
        return createTickerHelper(type, TBBlockEntities.OVERCHANTER.get(), OverchanterBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof OverchanterBlockEntity table) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new OverchanterMenu(id, inventory, table.container, pos), getName()),
                    buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof OverchanterBlockEntity table) {
            table.dropContents();
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    /** {@code onWandRightClick}: a wand on the table starts the work when it can (the click is then used up); otherwise the click opens the menu as usual. */
    @SubscribeEvent
    public static void onWand(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof ItemWand)) {
            return;
        }
        Level level = event.getLevel();
        if (!(level.getBlockState(event.getPos()).getBlock() instanceof TBOverchanterBlock)
                || !(level.getBlockEntity(event.getPos()) instanceof OverchanterBlockEntity table) || !table.canStart()) {
            return;
        }
        if (!level.isClientSide()) {
            table.start();
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
    }
}
