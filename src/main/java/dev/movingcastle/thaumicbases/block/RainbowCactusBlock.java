package dev.movingcastle.thaumicbases.block;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Rainbow Cacti (BlockRainbowCactus.java:23-37, 361): a cactus that does not hurt on contact. The lowest block drops itself; every higher block
 * drops 3-10 dyes drawn from the original's weighted list (green five of sixteen).
 */
public class RainbowCactusBlock extends CactusBlock {
    public static final MapCodec<RainbowCactusBlock> CODEC = simpleCodec(RainbowCactusBlock::new);
    /** The original's allowedDyes (1.7.10 dye metas 1, 2, 5, 2, 6, 7, 2, 8, 9, 10, 2, 11, 12, 13, 14, 2) as 1.21 dyes. */
    public static final List<Item> DYES = List.of(Items.RED_DYE, Items.GREEN_DYE, Items.PURPLE_DYE, Items.GREEN_DYE, Items.CYAN_DYE, Items.LIGHT_GRAY_DYE,
            Items.GREEN_DYE, Items.GRAY_DYE, Items.PINK_DYE, Items.LIME_DYE, Items.GREEN_DYE, Items.YELLOW_DYE, Items.LIGHT_BLUE_DYE, Items.MAGENTA_DYE,
            Items.ORANGE_DYE, Items.GREEN_DYE);

    public RainbowCactusBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<CactusBlock> codec() {
        return (MapCodec<CactusBlock>) (MapCodec<?>) CODEC;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        // no contact damage (BlockRainbowCactus.java:361: the original's handler is empty)
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState side = level.getBlockState(pos.relative(d));
            if (side.isSolid() || level.getFluidState(pos.relative(d)).is(net.minecraft.tags.FluidTags.LAVA)) {
                return false;
            }
        }
        BlockState below = level.getBlockState(pos.below());
        return (below.is(this) || below.is(BlockTags.SAND)) && !level.getBlockState(pos.above()).liquid();
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        var origin = builder.getOptionalParameter(LootContextParams.ORIGIN);
        List<ItemStack> drops = new ArrayList<>();
        if (origin == null) {
            return drops;
        }
        BlockPos pos = BlockPos.containing(origin);
        var random = builder.getLevel().random;
        if (!builder.getLevel().getBlockState(pos.below()).is(this)) {
            drops.add(new ItemStack(this));
        } else {
            int n = 3 + random.nextInt(8);
            for (int i = 0; i < n; i++) {
                drops.add(new ItemStack(DYES.get(random.nextInt(DYES.size()))));
            }
        }
        return drops;
    }

    /** The registry id, for tests. */
    public static ResourceLocation id() {
        return ResourceLocation.fromNamespaceAndPath("thaumicbases", "rainbow_cactus");
    }

    @SuppressWarnings("unused")
    private static Object unused() {
        return BuiltInRegistries.BLOCK;
    }
}
