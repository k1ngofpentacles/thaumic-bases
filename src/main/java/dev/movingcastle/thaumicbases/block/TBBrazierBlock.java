package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.block.entity.BrazierBlockEntity;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import dev.movingcastle.thaumicbases.registry.TBSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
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

/**
 * Thaumaturge's Brazier ({@code BlockBraizer}, Thaumic Bases 1.3.1710.4): a campfire fed by Ignis essentia from jars and mirrors within 6 blocks
 * ({@link BrazierBlockEntity}). Light 15 at all times. An unlit brazier has no ticker: it is woken by a scheduled block tick on placement and every
 * 200 ticks after a failed refill (F2, user 2026-11-28).
 */
public class TBBrazierBlock extends BaseEntityBlock {
    public static final MapCodec<TBBrazierBlock> CODEC = simpleCodec(TBBrazierBlock::new);
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public TBBrazierBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BrazierBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !state.getValue(LIT)) {
            return null;
        }
        return createTickerHelper(type, TBBlockEntities.BRAZIER.get(), BrazierBlockEntity::serverTick);
    }

    /** F2: a freshly placed brazier looks for Ignis on the next tick. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide && !oldState.is(this) && !state.getValue(LIT)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    /** The scheduled retry of an unlit brazier. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) && level.getBlockEntity(pos) instanceof BrazierBlockEntity brazier) {
            brazier.retry(level);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            level.addParticle(ParticleTypes.FLAME, pos.getX() + 0.5D + TBCampfireBlock.spread(random) / 4.0D, pos.getY() + 0.6D,
                    pos.getZ() + 0.5D + TBCampfireBlock.spread(random) / 4.0D, 0.0D, 0.04D, 0.0D);
            for (int i = 0; i < 10; i++) {
                level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5D + TBCampfireBlock.spread(random) / 4.0D, pos.getY() + 0.7D,
                        pos.getZ() + 0.5D + TBCampfireBlock.spread(random) / 4.0D, 0.0D, random.nextDouble() / 20.0D, 0.0D);
            }
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, TBSounds.FIRE_LOOP.get(), SoundSource.BLOCKS, 0.1F, 0.1F, false);
        }
    }
}
