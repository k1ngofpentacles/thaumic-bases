package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A see-through full block that still dims light: the original's {@code TBBlock} with {@code isGlass} set (non-opaque, light opacity 7;
 * {@code TBBlock.java:100-107} of Thaumic Bases 1.3.1710.4). Used by the quicksilver brick.
 */
public class GlassyBlock extends TransparentBlock {
    public static final MapCodec<GlassyBlock> CODEC = simpleCodec(GlassyBlock::new);
    /** The original's light opacity for its glass blocks. */
    public static final int LIGHT_OPACITY = 7;

    public GlassyBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<GlassyBlock> codec() {
        return CODEC;
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return LIGHT_OPACITY;
    }
}
