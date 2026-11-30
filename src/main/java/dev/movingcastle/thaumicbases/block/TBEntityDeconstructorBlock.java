package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.block.entity.DeconstructorBlockEntity;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Entity Deconstructor ({@code BlockEntityDeconstructor}, Thaumic Bases 1.3.1710.4): a flat plate (0.1 blocks high). A right click makes the clicker the
 * owner; with {@code thaumicbases:entity_deconstructor_adv} researched, a right click with one of the six primal crystal blocks installs it (one each,
 * consumed; the original's order air, fire, water, earth, order, entropy). The six installed crystals are the block state; the stability is their count.
 * Breaking the block drops the installed crystals (J3). {@link #OWNED} is the ticker's switch.
 */
public class TBEntityDeconstructorBlock extends BaseEntityBlock {
    public static final MapCodec<TBEntityDeconstructorBlock> CODEC = simpleCodec(TBEntityDeconstructorBlock::new);
    /** The crystal kinds in the original's order (metadata 0 to 5). */
    public static final List<String> KINDS = List.of("air", "fire", "water", "earth", "order", "entropy");
    public static final List<BooleanProperty> CRYSTALS = KINDS.stream().map(k -> BooleanProperty.create(k)).toList();
    public static final BooleanProperty OWNED = BooleanProperty.create("owned");
    public static final net.minecraft.resources.ResourceLocation ADVANCED = ThaumicBases.id("entity_deconstructor_adv");
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.6, 16.0);

    public TBEntityDeconstructorBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(OWNED, false);
        for (BooleanProperty crystal : CRYSTALS) {
            state = state.setValue(crystal, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OWNED);
        CRYSTALS.forEach(builder::add);
    }

    /** The number of installed crystals, 0 to 6. */
    public static int stability(BlockState state) {
        int n = 0;
        for (BooleanProperty crystal : CRYSTALS) {
            if (state.getValue(crystal)) {
                n++;
            }
        }
        return n;
    }

    /** The crystal kind (index into {@link #KINDS}) of a crystal block item, or -1. */
    public static int kindOf(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals(ThaumicBases.MODID)) {
            return -1;
        }
        for (int i = 0; i < KINDS.size(); i++) {
            if (id.getPath().equals(KINDS.get(i) + "_crystal_block")) {
                return i;
            }
        }
        return -1;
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
        return new DeconstructorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !state.getValue(OWNED)) {
            return null;
        }
        return createTickerHelper(type, TBBlockEntities.DECONSTRUCTOR.get(), DeconstructorBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        int kind = kindOf(stack);
        if (kind < 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        BlockState next = state;
        if (!state.getValue(CRYSTALS.get(kind)) && PlayerResearchAccess.of(player).hasCompleted(ADVANCED)) {
            next = state.setValue(CRYSTALS.get(kind), true);
            stack.consume(1, player);
            if (level.getBlockEntity(pos) instanceof DeconstructorBlockEntity be) {
                be.progress = 0;
            }
        }
        claim(level, pos, next, player);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            claim(level, pos, state, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Every right click makes the clicker the owner (the original stored the name on any click). */
    private static void claim(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.getBlockEntity(pos) instanceof DeconstructorBlockEntity be) {
            be.owner = player.getUUID();
            be.setChanged();
        }
        level.setBlock(pos, state.setValue(OWNED, true), 3);
    }

    /** J3: the installed crystals come back as crystal blocks when the device is broken or replaced. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            for (int i = 0; i < KINDS.size(); i++) {
                if (state.getValue(CRYSTALS.get(i))) {
                    popResource(level, pos, new ItemStack(BuiltInRegistries.ITEM.get(ThaumicBases.id(KINDS.get(i) + "_crystal_block"))));
                }
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
