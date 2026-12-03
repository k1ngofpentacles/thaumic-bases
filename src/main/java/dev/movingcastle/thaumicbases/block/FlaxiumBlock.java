package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Fluxium (BlockFlaxium.java:15-25, text tb.rec.flaxium.page.0). The original put a flux gas block above it on every random tick; its text says it
 * "absorbs flux from nearby air" and releases it as Flux Gas above itself, so (D3, the text wins) each random tick takes {@link #FLUX_PER_GAS}
 * flux from the chunk's aura and, only if it got it, places the gas when the block above is air.
 */
public class FlaxiumBlock extends BushBlock {
    public static final MapCodec<FlaxiumBlock> CODEC = simpleCodec(FlaxiumBlock::new);
    /**
     * Flux drained from the aura for each gas block released (USER card, decisions 27bc917, 2026-12-03): as much as that gas gives back.
     * The gas placed is one quantum (default state, host BlockFluxGas.java:64), which the host returns to the aura at 0.25 per quantum
     * (BlockFluxGas AURA_FLOOR_PER_QUANTUM :58, PhysicalFluxAuraFloor.replenish), so the plant moves flux and never makes or destroys it.
     */
    public static final float FLUX_PER_GAS = 0.25F;
    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 12.0, 12.0);

    public FlaxiumBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        release(level, pos);
    }

    /** Takes the flux and places the gas; false when the space above is not air or the aura holds too little flux. */
    public static boolean release(ServerLevel level, BlockPos pos) {
        BlockPos above = pos.above();
        if (!level.getBlockState(above).isAir() || AuraHelper.getFlux(level, pos) < FLUX_PER_GAS) {
            return false;
        }
        if (AuraHelper.drainFlux(level, pos, FLUX_PER_GAS, false) < FLUX_PER_GAS) {
            return false;
        }
        level.setBlock(above, TTBlocks.FLUX_GAS.get().defaultBlockState(), 3);
        return true;
    }
}
