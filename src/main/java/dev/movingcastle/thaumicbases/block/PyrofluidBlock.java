package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Pyrofluid (BlockPyrofluid.java:94-137): not a fluid. Stages 0-7 are the liquid (light 15, no collision, burns what stands in it, cannot be
 * broken); every random tick adds one, and the eighth makes it {@link #HARDENED}: breakable with bare hands, it drops 5 to 36 blaze powder (loot table).
 */
public class PyrofluidBlock extends Block {
    public static final MapCodec<PyrofluidBlock> CODEC = simpleCodec(PyrofluidBlock::new);
    public static final int HARDENED = 8;
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, HARDENED);
    /** Seconds of fire for what is inside the liquid (the original is Material.lava; Entity.lavaHurt adds the damage). */
    public static final int FIRE_SECONDS = 15;

    public PyrofluidBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(STAGE) >= HARDENED ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(STAGE) < HARDENED;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlock(pos, state.setValue(STAGE, state.getValue(STAGE) + 1), 3);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (state.getValue(STAGE) < HARDENED && !entity.fireImmune()) {
            entity.igniteForSeconds(FIRE_SECONDS);
            entity.lavaHurt();
        }
    }

    /** Unbreakable while liquid (BlockPyrofluid.java:123: hardness -1), hardness 5 once hardened. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(STAGE) >= HARDENED ? super.getDestroyProgress(state, player, level, pos) : 0.0F;
    }
}
