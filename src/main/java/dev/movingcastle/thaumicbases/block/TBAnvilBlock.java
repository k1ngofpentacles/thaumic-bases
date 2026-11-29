package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.api.infusion.AltarStabiliser;
import com.leclowndu93150.thaumaturge.content.particle.SparkleParticleOptions;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumicbases.menu.TBAnvilMenu;
import dev.movingcastle.thaumicbases.registry.TBBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Thaumium Anvil and the Void Anvil ({@code BlockThaumicAnvil}, {@code BlockVoidAnvil}, Thaumic Bases 1.3.1710.4). Vanilla {@link AnvilBlock}s
 * that are not in {@code minecraft:anvil}: they open {@link TBAnvilMenu} (60 level cap for the thaumium one, a flat 7 for the void one, no repair
 * penalty growth) and wear down through three blocks each, intact, chipped and damaged (the original's metadata {@code >> 2}). Both stabilise an
 * infusion altar ({@link AltarStabiliser}; the three damage states count as one block). The void anvil mends itself one damage state per random
 * tick (D3: the original compared the wrong block and never wore down; fixed) and sparkles in the void colour.
 */
public class TBAnvilBlock extends AnvilBlock implements AltarStabiliser {
    public enum Kind implements StringRepresentable {
        /** Cap 60 ({@code ContainerThaumicAnvil}), break chance vanilla / 3 (0.04). */
        THAUMIUM("thaumium", 60, -1, 1.0F / 3.0F),
        /** Flat 7 levels (D7), break chance 1.6 x vanilla (0.192; 1.8.9's value, D3). */
        VOID("void", -1, 7, 1.6F);

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        public final String id;
        /** The "too expensive" level (a job costing this or more is refused unless creative), or -1 for none. */
        public final int cap;
        /** Every job's cost, or -1 for the vanilla rules. */
        public final int flatCost;
        /** The vanilla break chance is multiplied by this. */
        public final float breakScale;

        Kind(String id, int cap, int flatCost, float breakScale) {
            this.id = id;
            this.cap = cap;
            this.flatCost = flatCost;
            this.breakScale = breakScale;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        /** Registry path of this kind's anvil at a damage state: {@code thaumium_anvil}, {@code chipped_thaumium_anvil}, {@code damaged_thaumium_anvil}. */
        public String blockId(int damage) {
            return (damage == 0 ? "" : damage == 1 ? "chipped_" : "damaged_") + id + "_anvil";
        }
    }

    /** The vanilla break chance per use ({@code AnvilMenu}: 12 percent). */
    public static final float VANILLA_BREAK_CHANCE = 0.12F;
    /** The void colour of the sparkle (ARGB), a violet grey. */
    public static final int VOID_SPARKLE = 0xFF9A8AC0;

    public static final MapCodec<TBAnvilBlock> TB_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Kind.CODEC.fieldOf("kind").forGetter(b -> b.kind), Codec.intRange(0, 2).fieldOf("damage").forGetter(b -> b.damage),
            propertiesCodec()).apply(i, TBAnvilBlock::new));

    public final Kind kind;
    /** 0 intact, 1 chipped, 2 damaged. */
    public final int damage;

    public TBAnvilBlock(Kind kind, int damage, Properties properties) {
        super(properties);
        this.kind = kind;
        this.damage = damage;
    }

    @SuppressWarnings("unchecked")
    @Override
    public MapCodec<AnvilBlock> codec() {
        return (MapCodec<AnvilBlock>) (MapCodec<?>) TB_CODEC;
    }

    /** The block of the same kind at a damage state, with this state's facing. */
    public BlockState atDamage(BlockState state, int newDamage) {
        return TBBlocks.ANVILS.get(kind).get(newDamage).get().defaultBlockState().setValue(FACING, state.getValue(FACING));
    }

    /** The state one use further down, or null when the anvil breaks. */
    @Nullable
    public BlockState worn(BlockState state) {
        return damage >= 2 ? null : atDamage(state, damage + 1);
    }

    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inv, player) -> new TBAnvilMenu(id, inv, ContainerLevelAccess.create(level, pos), kind),
                Component.translatable("container.repair"));
    }

    // ---- the void anvil mends itself

    /** D3: a damaged void anvil steps one damage state back on a random tick (the void blocks are registered with {@code randomTicks()}). */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (kind == Kind.VOID && damage > 0) {
            level.setBlock(pos, atDamage(state, damage - 1), 3);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (kind == Kind.VOID) {
            level.addParticle(new SparkleParticleOptions(VOID_SPARKLE, 0.6F + random.nextFloat() * 0.2F, 0, 1.0F, -0.1F, 5, false),
                    pos.getX() + random.nextFloat(), pos.getY() + random.nextFloat(), pos.getZ() + random.nextFloat(), 0.0D, 0.0D, 0.0D);
        }
    }

    // ---- AltarStabiliser: both anvils stabilise (canStabaliseInfusion true); the damage states count as the intact block

    @Override
    public boolean stabilisesNow(Level level, BlockPos pos) {
        return true;
    }

    @Override
    public Block countsAs(Level level, BlockPos pos) {
        return TBBlocks.ANVILS.get(kind).get(0).get();
    }
}
