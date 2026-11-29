package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Crying Obelisk ({@code BlockCryingObelisk}, Thaumic Bases 1.3.1710.4, shown as "Crying Obelisk" under D11): two of these stacked (exactly two)
 * make an obelisk; using either half sets the player's spawn point to it, and the player respawns beside it as beside a bed. State {@link #PART}
 * is kept in step with the column by {@link #onPlace} and {@link #onRemove}.
 *
 * <p>Respawn hook (verified in NeoForge 21.1.265): {@code ServerPlayer.findRespawnAndUseSpawnBlock} falls back to
 * {@code BlockState.getRespawnPosition} (the {@code IBlockExtension} hook), which {@link #getRespawnPosition} overrides; a broken or partial
 * obelisk (or no free spot) gives an empty result and the player goes to the world spawn, as for a broken bed.
 */
public class CryingObeliskBlock extends Block {
    public enum Part implements StringRepresentable {
        SINGLE("single"), BOTTOM("bottom"), TOP("top");

        private final String id;

        Part(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    public static final MapCodec<CryingObeliskBlock> CODEC = simpleCodec(CryingObeliskBlock::new);
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    /** The ground search of {@code getBedSpawnPosition}: x and z within 2, y from 0 down to -2. */
    private static final int REACH = 2;

    public CryingObeliskBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.SINGLE));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    /** The part {@code pos} plays in its column, read from the world: the original's bottom, top and generic tests. */
    public static Part partAt(BlockGetter level, BlockPos pos, Block self) {
        boolean up1 = level.getBlockState(pos.above()).is(self);
        boolean up2 = level.getBlockState(pos.above(2)).is(self);
        boolean down1 = level.getBlockState(pos.below()).is(self);
        boolean down2 = level.getBlockState(pos.below(2)).is(self);
        if (up1 && !up2 && !down1) {
            return Part.BOTTOM;
        }
        if (down1 && !down2 && !up1) {
            return Part.TOP;
        }
        return Part.SINGLE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState();   // onPlace sets the part once the block is in the world
    }

    /** Sets the part of every obelisk block within two blocks above and below {@code centre} (flag 2: no neighbour updates, so no recursion). */
    private void refreshColumn(Level level, BlockPos centre) {
        for (int dy = -REACH; dy <= REACH; dy++) {
            BlockPos p = centre.above(dy);
            BlockState s = level.getBlockState(p);
            if (s.is(this)) {
                Part part = partAt(level, p, this);
                if (s.getValue(PART) != part) {
                    level.setBlock(p, s.setValue(PART, part), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide && !oldState.is(this)) {
            refreshColumn(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!level.isClientSide && !newState.is(this)) {
            refreshColumn(level, pos);
        }
    }

    /** Using either half of a full obelisk sets the spawn point (forced false: a bed or an anchor replaces it) and says so. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (partAt(level, pos, this) == Part.SINGLE) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.setRespawnPosition(level.dimension(), pos, 0.0F, false, false);
            level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 2.0F);
            serverPlayer.displayClientMessage(Component.translatable("message.thaumicbases.spawn_set").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean free(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock().isPossibleToRespawnInThis(state);
    }

    /** {@code getBedSpawnPosition}: a spot with solid ground and two clear blocks above, y 0 to -2 and x, z within 2 of the clicked half. */
    @Override
    public Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState state, EntityType<?> type, LevelReader level, BlockPos pos, float orientation) {
        if (partAt(level, pos, this) == Part.SINGLE) {
            return Optional.empty();
        }
        for (int dy = 0; dy >= -REACH; dy--) {
            for (int dx = -REACH; dx <= REACH; dx++) {
                for (int dz = -REACH; dz <= REACH; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;   // the obelisk's own column
                    }
                    BlockPos ground = pos.offset(dx, dy, dz);
                    if (level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                            && free(level, ground.above())
                            && free(level, ground.above(2))) {
                        return Optional.of(ServerPlayer.RespawnPosAngle.of(Vec3.atBottomCenterOf(ground.above()), pos));
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** Ten {@code portal} particles per display tick on each half, spread three blocks high ({@code randomDisplayTick}). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(PART) != Part.SINGLE) {
            for (int i = 0; i < 10; i++) {
                double rise = random.nextDouble() * 3.0D;
                level.addParticle(ParticleTypes.PORTAL, pos.getX() + 0.5D + TBCampfireBlock.spread(random), pos.getY() - 3 + rise,
                        pos.getZ() + 0.5D + TBCampfireBlock.spread(random), 0.0D, rise, 0.0D);
            }
        }
    }
}
