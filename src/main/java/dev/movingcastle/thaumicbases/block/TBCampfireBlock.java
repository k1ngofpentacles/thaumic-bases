package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.block.entity.CampfireBlockEntity;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import dev.movingcastle.thaumicbases.registry.TBSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Thaumaturge's Campfire ({@code BlockCampfire}, Thaumic Bases 1.3.1710.4): use a log to lay it, then any fuel to light it; enemy mobs near it flee
 * ({@link dev.movingcastle.thaumicbases.fire.FireScare}). Light 15 at every stage (the original lit it even unlit). State {@link #STAGE}: 0 empty,
 * 1 log, 2 burning; {@link #BURNING} is the fuel timer running (the ticker's switch, see {@link CampfireBlockEntity}).
 */
public class TBCampfireBlock extends BaseEntityBlock {
    public static final MapCodec<TBCampfireBlock> CODEC = simpleCodec(TBCampfireBlock::new);
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);
    public static final BooleanProperty BURNING = BooleanProperty.create("burning");

    public TBCampfireBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0).setValue(BURNING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(STAGE, BURNING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CampfireBlockEntity(pos, state);
    }

    /** The ticker exists only while the fuel burns (server side). */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !state.getValue(BURNING)) {
            return null;
        }
        return createTickerHelper(type, TBBlockEntities.CAMPFIRE.get(), CampfireBlockEntity::serverTick);
    }

    /** Whether the item could be a log or a fuel (the client answers the click the same way the server will). */
    private static boolean mayUse(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(ItemTags.LOGS) || stack.getBurnTime(RecipeType.SMELTING) > 0);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!mayUse(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof CampfireBlockEntity fire && (fire.addLog(stack) || fire.addFuel(stack))) {
            stack.shrink(1);   // the original takes the item in every mode
            return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** {@code randomDisplayTick}: while burning, a flame, ten smoke puffs and the fire loop (volume 0.1, pitch 0.1; the engine clamps the pitch). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) > 1) {
            level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.5D + spread(random) / 4.0D, pos.getY(), pos.getZ() + 0.5D + spread(random) / 4.0D,
                    0.0D, 0.04D, 0.0D);
            for (int i = 0; i < 10; i++) {
                level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5D + spread(random) / 4.0D, pos.getY() + 0.1D,
                        pos.getZ() + 0.5D + spread(random) / 4.0D, 0.0D, random.nextDouble() / 20.0D, 0.0D);
            }
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, TBSounds.FIRE_LOOP.get(), SoundSource.BLOCKS, 0.1F, 0.1F, false);
        }
    }

    /** DummyCore's {@code MathUtils.randomDouble}: the difference of two random doubles, in (-1, 1). */
    static double spread(RandomSource random) {
        return random.nextDouble() - random.nextDouble();
    }
}
