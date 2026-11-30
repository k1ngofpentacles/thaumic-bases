package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.api.infusion.AltarStabiliser;
import com.leclowndu93150.thaumaturge.content.particle.SparkleParticleOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Void Block ({@code BlockVoid}, Thaumic Bases 1.3.1710.4): a solid, blast-proof metal block that stabilises an infusion altar
 * ({@code canStabaliseInfusion} true) and sparkles above its top face ({@code sparkle(x+r, y+1.1, z+r, 2.0, 5, -0.1)}). No block entity, no random ticking
 * (the original's tick method was empty).
 */
public class VoidBlock extends Block implements AltarStabiliser {
    /** The void colour of the sparkle (ARGB), as the void anvil's. */
    public static final int SPARKLE = TBAnvilBlock.VOID_SPARKLE;

    public VoidBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(new SparkleParticleOptions(SPARKLE, 0.6F + random.nextFloat() * 0.2F, 0, 1.0F, -0.1F, 5, false),
                pos.getX() + random.nextFloat(), pos.getY() + 1.1D, pos.getZ() + random.nextFloat(), 0.0D, 0.0D, 0.0D);
    }

    @Override
    public boolean stabilisesNow(Level level, BlockPos pos) {
        return true;
    }
}
