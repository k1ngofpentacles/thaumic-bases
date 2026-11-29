package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.registry.TBItems;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * The three spike blocks ({@code BlockSpike}, Thaumic Bases 1.3.1710.4; the original's six metas are three kinds times {@link #BLOODY}).
 * A 16x15x16 shape; it survives only on a non-air block. Contact is {@link #entityInside} (the vanilla hurt frames limit the rate, as in 1.7.10):
 * iron 8 cactus damage to anything, so dropped items break; thaumic 14 cactus damage, skips items, off while powered; void 20 as a fake player
 * {@code [TB]Spikes} (player damage: kills drop experience and player loot), skips items and experience orbs, off while powered, server only,
 * and F3 (user): spares a player wearing the host's void boots. A kill sets {@link #BLOODY}; a bloody spike used with the host's
 * {@code fabric} gives {@code bloody_fabric} and is clean again.
 */
public class SpikeBlock extends Block {
    public enum Kind implements StringRepresentable {
        IRON("iron", 8.0F), THAUMIC("thaumic", 14.0F), VOID("void", 20.0F);

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        public final String id;
        public final float damage;

        Kind(String id, float damage) {
            this.id = id;
            this.damage = damage;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        public String blockId() {
            return id + "_spikes";
        }
    }

    public static final MapCodec<SpikeBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Kind.CODEC.fieldOf("kind").forGetter(b -> b.kind), propertiesCodec()).apply(i, SpikeBlock::new));
    public static final BooleanProperty BLOODY = BooleanProperty.create("bloody");
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 15.0D, 16.0D);
    /** The void spikes' attacker (the original's {@code [TB]Spikes} profile); {@link FakePlayerFactory} keeps one per level. */
    public static final GameProfile FAKE_PROFILE = new GameProfile(UUID.nameUUIDFromBytes((ThaumicBases.MODID + ":spikes").getBytes()), "[TB]Spikes");

    public final Kind kind;

    public SpikeBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(BLOODY, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BLOODY);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** {@code func_149695_a}: a spike over air drops itself. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !level.getBlockState(pos.below()).isAir();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (direction == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        switch (kind) {
            case IRON -> {
                entity.hurt(level.damageSources().cactus(), kind.damage);
                bloodIfKilled(state, level, pos, entity);
            }
            case THAUMIC -> {
                if (level.hasNeighborSignal(pos)) {
                    return;
                }
                if (!(entity instanceof ItemEntity)) {
                    entity.hurt(level.damageSources().cactus(), kind.damage);
                }
                bloodIfKilled(state, level, pos, entity);
            }
            case VOID -> {
                if (level.hasNeighborSignal(pos)) {
                    return;
                }
                if (spares(kind, entity)) {
                    return;
                }
                if (!(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb) && level instanceof ServerLevel server) {
                    entity.hurt(server.damageSources().playerAttack(FakePlayerFactory.get(server, FAKE_PROFILE)), kind.damage);
                }
                bloodIfKilled(state, level, pos, entity);
            }
        }
    }

    /** F3 (user): the void spikes spare a player in the host's void boots (the original's code), not everything made of void metal. */
    public static boolean spares(Kind kind, Entity entity) {
        return kind == Kind.VOID && entity instanceof Player player && player.getItemBySlot(EquipmentSlot.FEET).is(TTItems.VOID_BOOTS.get());
    }

    /** A kill (health at or below zero after the hit) leaves the spike bloody. */
    private static void bloodIfKilled(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && !state.getValue(BLOODY) && entity instanceof LivingEntity living && living.getHealth() <= 0.0F) {
            level.setBlock(pos, state.setValue(BLOODY, true), 3);
        }
    }

    /** Wash: the host's enchanted fabric on a bloody spike becomes bloody fabric (the fabric is used up in every mode, as the original). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!state.getValue(BLOODY) || !stack.is(TTItems.FABRIC.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            stack.shrink(1);
            ItemStack out = new ItemStack(TBItems.BLOODY_FABRIC.get());
            if (!player.getInventory().add(out)) {
                player.drop(out, false);
            }
            level.setBlock(pos, state.setValue(BLOODY, false), 3);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
