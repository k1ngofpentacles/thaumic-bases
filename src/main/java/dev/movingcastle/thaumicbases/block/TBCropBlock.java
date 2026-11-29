package dev.movingcastle.thaumicbases.block;

import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.wands.EntityAspectOrb;
import dev.movingcastle.thaumicbases.registry.TBBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * The generalised crop of Thaumic Bases' {@code BlockTBPlant} (1.3.1710.4, CC BY-SA 4.0, Modbder): a vanilla {@link CropBlock} (so golems, Farmer's
 * Delight rich soil and season mods see it) with the plant's own growth delay, soil rule and bonemeal step; drops are loot tables, except where a
 * {@link Plant} needs the world (knose's fragment, the primal shroom's orbs). Eight ages by default, {@link Short} has four.
 * Growth is the original's: light 9 above, {@code nextInt((int) (delay / speed) + 1) == 0} per random tick.
 */
public class TBCropBlock extends CropBlock {
    /** The plants. {@code delay}: the original's growth delay (vanilla wheat is 25); {@code crop}: needs light on survival and a flat box. */
    public enum Plant {
        PLAX("plax", 4, Soil.FARMLAND, true), METALLEAT("metalleat", 8, Soil.FARMLAND, true), LAZULLIA("lazullia", 16, Soil.FARMLAND, true),
        LUCRITE("lucrite", 16, Soil.LUCRITE, true), VOID("void_crop", 32, Soil.FARMLAND, true), SWEED("sweed", 4, Soil.GRASS, false),
        GLIEONIA("glieonia", 12, Soil.GRASS, false), SHROOM("primal_shroom", 8, Soil.ANY, false), KNOSE("knose", 16, Soil.CRYSTAL, false);

        public final String id;
        public final int delay;
        public final Soil soil;
        public final boolean crop;

        Plant(String id, int delay, Soil soil, boolean crop) {
            this.id = id;
            this.delay = delay;
            this.soil = soil;
            this.crop = crop;
        }

        /** The item id that plants and picks this crop (the shroom is its own item). */
        public String seedId() {
            return switch (this) {
                case SHROOM -> "primal_shroom";
                case KNOSE -> "knose_sprout";
                case VOID -> "void_seeds";
                default -> id + "_seeds";
            };
        }
    }

    public enum Soil { FARMLAND, GRASS, ANY, CRYSTAL, LUCRITE }

    private static final VoxelShape CROP_SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0);
    private static final VoxelShape BUSH_SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 12.0, 12.0);
    /** Primal shroom: how many aspect orbs a mature one gives, 8 + nextInt(32) (the original's loop re-rolled the bound each pass; D3, one roll). */
    public static final int SHROOM_ORBS_MIN = 8, SHROOM_ORBS_SPREAD = 32;

    public final Plant plant;

    public TBCropBlock(Properties properties, Plant plant) {
        super(properties);
        this.plant = plant;
    }

    /** The four-age crops (sweed, glieonia, void crop, primal shroom, knose). */
    public static class Short extends TBCropBlock {
        public static final IntegerProperty AGE4 = IntegerProperty.create("age", 0, 3);

        public Short(Properties properties, Plant plant) {
            super(properties, plant);
        }

        @Override
        public IntegerProperty getAgeProperty() {
            return AGE4;
        }

        @Override
        public int getMaxAge() {
            return 3;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AGE4);
        }
    }

    // ---------------------------------------------------------------- soil and shape

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return switch (plant.soil) {
            case FARMLAND -> state.is(Blocks.FARMLAND);
            case GRASS -> state.is(BlockTags.DIRT);
            case ANY -> state.is(BlockTags.DIRT) || state.is(Blocks.FARMLAND);
            case CRYSTAL -> isCrystalBlock(state);
            // BlockLucritePlant.java:323-325: farmland, and the block under the farmland is a Salis Mundus Block
            case LUCRITE -> state.is(Blocks.FARMLAND) && level.getBlockState(pos.below()).is(TBBlocks.SALIS_MUNDUS_BLOCK.get());
        };
    }

    public static boolean isCrystalBlock(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("thaumicbases") && id.getPath().endsWith("_crystal_block");
    }

    /** The crystal kind under a knose ("air" ... "tainted"), or null. */
    public static String crystalKind(BlockState state) {
        if (!isCrystalBlock(state)) {
            return null;
        }
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return path.substring(0, path.length() - "_crystal_block".length());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (plant.crop) {
            return super.canSurvive(state, level, pos);   // light 8 and the soil
        }
        BlockPos below = pos.below();
        return mayPlaceOn(level.getBlockState(below), level, below);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return plant.crop ? CROP_SHAPE : BUSH_SHAPE;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("thaumicbases", seedId()));
    }

    /** The item id that plants and picks this crop. */
    public String seedId() {
        return plant.seedId();
    }

    // ---------------------------------------------------------------- growth

    /** Vanilla's CropBlock stops ticking at max age; a mature sweed keeps spreading (BlockSweed.func_149674_a runs on every tick). No other plant acts once mature. */
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return plant == Plant.SWEED || !isMaxAge(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean soilOk = plant != Plant.LUCRITE || mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
        if (soilOk && level.getRawBrightness(pos.above(), 0) >= 9) {
            int age = getAge(state);
            if (age < getMaxAge()) {
                float speed = getGrowthSpeed(state, level, pos);
                if (CommonHooks.canCropGrow(level, pos, state, random.nextInt((int) (plant.delay / speed) + 1) == 0)) {
                    level.setBlock(pos, getStateForAge(age + 1), 2);
                    CommonHooks.fireCropGrowPost(level, pos, state);
                }
            }
        }
        if (plant == Plant.SWEED && isMaxAge(level.getBlockState(pos))) {
            spreadSweed(level, pos, random);
        }
    }

    /** BlockSweed.java:25-45: at maturity a random side neighbour, on the first suitable soil among y+1, y, y-1, takes a new sweed. */
    private void spreadSweed(ServerLevel level, BlockPos pos, RandomSource random) {
        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos side = pos.relative(dir);
        int y = pos.getY() + 1;
        while (!level.getBlockState(new BlockPos(side.getX(), y, side.getZ())).is(BlockTags.DIRT) && y > pos.getY() - 1) {
            y--;
        }
        BlockPos target = new BlockPos(side.getX(), y + 1, side.getZ());
        if (level.getBlockState(target.below()).is(BlockTags.DIRT) && level.getBlockState(target).isAir()) {
            level.setBlock(target, defaultBlockState(), 3);
        }
    }

    @Override
    protected int getBonemealAgeIncrease(Level level) {
        // lucrite ("7 bonemeal") and the primal shroom grow one stage per bonemeal; the rest 1-3 as BlockTBPlant
        return plant == Plant.LUCRITE || plant == Plant.SHROOM ? 1 : level.random.nextInt(3) + 1;
    }

    // ---------------------------------------------------------------- drops that need the world

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, builder));
        var origin = builder.getOptionalParameter(LootContextParams.ORIGIN);
        ServerLevel level = builder.getLevel();
        if (origin == null || !isMaxAge(state)) {
            return drops;
        }
        BlockPos pos = BlockPos.containing(origin);
        if (plant == Plant.KNOSE) {
            // BlockKnose: the fragment's kind is the crystal block's
            String kind = crystalKind(level.getBlockState(pos.below()));
            if (kind != null) {
                drops.add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("thaumicbases", kind + "_fragment"))));
            }
        } else if (plant == Plant.SHROOM) {
            // BlockAshroom.java:35-47: a rain of aspect orbs of value 1, each a random primal
            int n = SHROOM_ORBS_MIN + level.random.nextInt(SHROOM_ORBS_SPREAD);
            for (int i = 0; i < n; i++) {
                ResourceKey<IAspect> primal = TTAspects.PRIMALS.get(level.random.nextInt(TTAspects.PRIMALS.size()));
                level.addFreshEntity(new EntityAspectOrb(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, primal, 1));
            }
        }
        return drops;
    }
}
