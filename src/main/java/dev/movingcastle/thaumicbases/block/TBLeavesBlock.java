package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumicbases.tree.TBTree;
import dev.movingcastle.thaumicbases.tree.TreeAura;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * Leaves of one of the four trees (the original's {@code BlockTBLeaves}, 1.3.1710.4). Vanilla leaves plus the original's particles
 * ({@code animateTick}, lines 76-107: golden yellow dust, peaceful hearts 1 %, nether lava drip, ender portal) and fire rules (30/60; the nether leaves
 * never burn and are a fire source). Ender leaves are light 11 and dragon-immune (properties and tag).
 *
 * <p>The peaceful, nether and ender leaves also carry the vanilla fallback of the tree aura: with Dynamic Trees absent, each leaf's random tick
 * rolls {@code 1/60} of the aura ({@link TreeAura#LEAF_SCALE}); with Dynamic Trees the tree's gen feature does it once per tree update and these
 * leaves only matter where a player placed them. Leaves keep random ticking for this, as the original's did.
 */
public class TBLeavesBlock extends LeavesBlock {
    public static final MapCodec<TBLeavesBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            TBTree.CODEC.fieldOf("tree").forGetter(b -> b.tree), propertiesCodec()).apply(i, TBLeavesBlock::new));
    private static final DustParticleOptions YELLOW_DUST = new DustParticleOptions(new Vector3f(1.0F, 1.0F, 0.0F), 1.0F);

    private final TBTree tree;

    public TBLeavesBlock(TBTree tree, Properties properties) {
        super(properties);
        this.tree = tree;
    }

    public TBTree tree() {
        return tree;
    }

    @Override
    public MapCodec<? extends LeavesBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return tree.aura != null || super.isRandomlyTicking(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        if (tree.aura != null && !decaying(state)) {
            TreeAura.roll(level, pos, tree.aura, random, TreeAura.LEAF_SCALE);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        double x = pos.getX() + random.nextDouble();
        double y = pos.getY() + random.nextDouble();
        double z = pos.getZ() + random.nextDouble();
        switch (tree) {
            case GOLDEN_OAK -> level.addParticle(YELLOW_DUST, x, y, z, 0.0, 0.0, 0.0);
            case PEACEFUL -> {
                if (random.nextFloat() <= 0.01F) {
                    level.addParticle(ParticleTypes.HEART, x, y, z, 0.0, 0.0, 0.0);
                }
            }
            case NETHER -> {
                if (level.isEmptyBlock(pos.below())) {
                    level.addParticle(ParticleTypes.DRIPPING_LAVA, x, pos.getY(), z, 0.0, 0.0, 0.0);
                }
            }
            case ENDER -> level.addParticle(ParticleTypes.PORTAL, x, y, z,
                    (random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.5);
        }
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return tree.leavesBurn();
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return tree.leavesIgnite();
    }

    @Override
    public boolean isFireSource(BlockState state, LevelReader level, BlockPos pos, Direction direction) {
        return tree.fireSource || super.isFireSource(state, level, pos, direction);
    }
}
