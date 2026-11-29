package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A sapling of one of the four trees. Vanilla sapling behaviour (1.8.9's growth: light 9, one random tick in seven, then the tree), with the same
 * bonemeal chance as the pack's other saplings (the host's {@code BlockSaplingTT}: 25 %). The grower places the Dynamic Trees species when
 * that mod is loaded, else the vanilla tree ({@code tree/OptionalTreeFeature}).
 */
public class TBSaplingBlock extends SaplingBlock {
    public static final MapCodec<TBSaplingBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            TreeGrower.CODEC.fieldOf("tree").forGetter(b -> b.treeGrower), propertiesCodec()).apply(i, TBSaplingBlock::new));
    private static final float BONEMEAL_SUCCESS_CHANCE = 0.25F;

    public TBSaplingBlock(TreeGrower grower, Properties properties) {
        super(grower, properties);
    }

    @Override
    public MapCodec<? extends SaplingBlock> codec() {
        return CODEC;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return random.nextFloat() < BONEMEAL_SUCCESS_CHANCE;
    }
}
