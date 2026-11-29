package dev.movingcastle.thaumicbases.tree;

import dev.movingcastle.thaumicbases.ThaumicBases;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * What the peaceful, nether and ender trees do to the world under their canopy (Thaumic Bases 1.3.1710.4 {@code BlockTBLeaves.func_149674_a},
 * lines 269-436). Pure server logic with no Dynamic Trees types: Dynamic Trees' gen feature calls {@link #roll} once per tree update with
 * {@code scale} 1; the vanilla fallback calls it from each leaf's random tick with {@code scale} 1/60 (a typical canopy), so a tree's rate
 * matches the Dynamic Trees rate. Design {@code tb-b6-design.md} section 3, decision E2 (original mobs, capped).
 */
public final class TreeAura {
    /** One roll per tree update in Dynamic Trees; a leaf of the vanilla fallback rolls this share of it (60 = a typical canopy). */
    public static final double LEAF_SCALE = 1.0 / 60.0;
    /** E2: no spawn while this many mobs of the spawned mob's category are within {@link #CAP_RADIUS} blocks. */
    public static final int MOB_CAP = 6;
    public static final int CAP_RADIUS = 16;

    /** Ground the trees convert: dirt, grass, sand, gravel and stone, as the original's block classes and oredict "dirt/grass/sand/gravel/stone". */
    public static final TagKey<Block> CONVERTIBLE = TagKey.create(Registries.BLOCK, ThaumicBases.id("tree_aura_convertible"));
    /** Dynamic Trees' rooty soil: a tree's own root, never converted. */
    public static final TagKey<Block> ROOTY_SOIL = TagKey.create(Registries.BLOCK,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("dynamictrees", "rooty_soil"));

    public enum Kind {
        /** Spawns the biome's creatures under the leaves; scan 6 down, 3 % (original line 270-300). */
        PEACEFUL("peaceful", 6, 0.03),
        /** Nether blocks (60 netherrack / 30 soul sand / 10 nether quartz ore) and Nether Wastes mobs; scan 8 down, 5 % (lines 304-369). */
        NETHER("nether", 8, 0.05),
        /** End stone (90) and obsidian (10) and The End's mobs; scan 11 down, 2 % (lines 371-436). */
        ENDER("ender", 11, 0.02);

        public final String id;
        public final int depth;
        /** The spawn roll of one leaf tick (before the fallback's divide). */
        public final double spawnChance;

        Kind(String id, int depth, double spawnChance) {
            this.id = id;
            this.depth = depth;
            this.spawnChance = spawnChance;
        }

        public static Kind byId(String id) {
            for (Kind k : values()) {
                if (k.id.equals(id)) {
                    return k;
                }
            }
            throw new IllegalArgumentException("unknown tree aura kind: " + id);
        }
    }

    private TreeAura() {
    }

    // ---------------------------------------------------------------- pure helpers

    /** Is this block ground the tree converts (and not a block entity or a tree's own rooty soil)? */
    public static boolean isConvertible(Kind kind, BlockState state) {
        return kind != Kind.PEACEFUL && state.is(CONVERTIBLE) && !state.is(ROOTY_SOIL) && !state.hasBlockEntity();
    }

    /** Ground the tree already converted: the spawn roll happens on it. Nether: netherrack, soul sand, nether quartz ore; ender: end stone, obsidian. */
    public static boolean isConverted(Kind kind, BlockState state) {
        return switch (kind) {
            case NETHER -> state.is(Blocks.NETHERRACK) || state.is(Blocks.SOUL_SAND) || state.is(Blocks.NETHER_QUARTZ_ORE);
            case ENDER -> state.is(Blocks.END_STONE) || state.is(Blocks.OBSIDIAN);
            case PEACEFUL -> false;
        };
    }

    /** What convertible ground becomes: the original's {@code random <= 0.6 / <= 0.9} thresholds. */
    public static BlockState conversion(Kind kind, RandomSource random) {
        double r = random.nextDouble();
        return switch (kind) {
            case NETHER -> (r <= 0.6 ? Blocks.NETHERRACK : (r <= 0.9 ? Blocks.SOUL_SAND : Blocks.NETHER_QUARTZ_ORE)).defaultBlockState();
            case ENDER -> (r <= 0.9 ? Blocks.END_STONE : Blocks.OBSIDIAN).defaultBlockState();
            case PEACEFUL -> throw new IllegalArgumentException("the peaceful tree converts nothing");
        };
    }

    /** The spawn lists of the biome a tree draws from: the Nether Wastes for the nether tree, The End for the ender tree (1.7.10's {@code hell} and {@code sky}). */
    public static ResourceKey<Biome> sourceBiome(Kind kind) {
        return kind == Kind.NETHER ? Biomes.NETHER_WASTES : Biomes.THE_END;
    }

    // ---------------------------------------------------------------- the roll

    /**
     * One roll of a tree's aura from {@code from} (a branch end, or a leaf of the vanilla fallback). Scans straight down {@code kind.depth} blocks:
     * the peaceful tree rolls {@code 0.03 * scale} to spawn a biome creature in the first spot that takes one; the others stop at the first
     * non-air block that is converted ground (a {@code spawnChance * scale} roll to spawn, else the scan goes on, as the original) or convertible ground
     * (converted with probability {@code scale}).
     *
     * @return true when the roll changed the world (a block converted or a mob spawned)
     */
    public static boolean roll(ServerLevel level, BlockPos start, Kind kind, RandomSource random, double scale) {
        BlockPos from = canopyFloor(level, start);
        if (kind == Kind.PEACEFUL) {
            return rollPeaceful(level, from, random, scale);
        }
        BlockPos.MutableBlockPos pos = from.mutable();
        for (int i = 0; i < kind.depth; i++) {
            pos.move(0, -1, 0);
            if (level.isOutsideBuildHeight(pos)) {
                return false;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (isConverted(kind, state)) {
                if (random.nextDouble() <= kind.spawnChance * scale) {
                    return spawnFromBiome(level, sourceBiome(kind), pos.above(), random, false);
                }
                continue;
            }
            if (isConvertible(kind, state)) {
                if (scale >= 1.0 || random.nextDouble() < scale) {
                    level.setBlock(pos, conversion(kind, random), 3);
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    /** Lane call (2026-11-28): the original's reach (6, 8, 11) counts from the tree's lowest block in this column, not from a tall tree's branch end. Goes down
     *  from {@code start} through air, leaves and logs or branches (up to {@link #MAX_CANOPY_DROP} blocks) until something else is met, and returns the lowest
     *  tree block seen ({@code start} itself when there is none). */
    public static BlockPos canopyFloor(ServerLevel level, BlockPos start) {
        BlockPos lowest = start;
        BlockPos.MutableBlockPos p = start.mutable();
        for (int i = 0; i < MAX_CANOPY_DROP && !level.isOutsideBuildHeight(p); i++) {
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)) {
                lowest = p.immutable();
            } else if (!s.isAir()) {
                break;
            }
            p.move(0, -1, 0);
        }
        return lowest;
    }

    public static final int MAX_CANOPY_DROP = 64;

    private static boolean rollPeaceful(ServerLevel level, BlockPos from, RandomSource random, double scale) {
        if (random.nextDouble() > Kind.PEACEFUL.spawnChance * scale) {
            return false;
        }
        return spawnFromBiome(level, level.getBiome(from).unwrapKey().orElse(Biomes.PLAINS), from.below(), random, true);
    }

    /**
     * Picks a spawn entry as the original did (nether and ender: a coin flip between the creature and monster list, then a uniformly random entry;
     * peaceful: a uniformly random entry of the creature list), honours the E2 cap and the entry's spawn rules, and spawns one mob.
     *
     * @param scanDown true for the peaceful tree: try {@code from} (the block under the leaf) and the 5 below it for the first spot that takes the mob;
     *                 false: spawn on {@code from} (the first air block above converted ground)
     */
    private static boolean spawnFromBiome(ServerLevel level, ResourceKey<Biome> biomeKey, BlockPos from, RandomSource random, boolean scanDown) {
        Biome biome = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(biomeKey);
        MobSpawnSettings settings = biome.getMobSettings();
        MobCategory category = scanDown || random.nextBoolean() ? MobCategory.CREATURE : MobCategory.MONSTER;
        List<MobSpawnSettings.SpawnerData> entries = settings.getMobs(category).unwrap();
        if (entries.isEmpty()) {
            return false;
        }
        MobSpawnSettings.SpawnerData entry = entries.get(random.nextInt(entries.size()));
        return spawn(level, entry.type, from, random, scanDown ? 5 : 0);
    }

    /** Spawns one {@code type} at {@code from} (or the first of the {@code down} blocks below it that takes it), unless the E2 cap is reached. */
    public static boolean spawn(ServerLevel level, EntityType<?> type, BlockPos from, RandomSource random, int down) {
        if (type.getCategory() == MobCategory.MISC || !type.canSummon() || mobsNear(level, from, type.getCategory()) >= MOB_CAP) {
            return false;
        }
        BlockPos.MutableBlockPos pos = from.mutable();
        for (int i = 0; i <= down; i++) {
            if (i > 0) {
                pos.move(0, -1, 0);
            }
            if (level.isOutsideBuildHeight(pos)) {
                return false;
            }
            if (SpawnPlacements.isSpawnPositionOk(type, level, pos)
                    && SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, pos, random)
                    && level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
                if (!(type.create(level) instanceof Mob mob)) {
                    return false;
                }
                mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                if (!mob.checkSpawnRules(level, MobSpawnType.NATURAL) || !mob.checkSpawnObstruction(level)) {
                    return false;
                }
                DifficultyInstance difficulty = level.getCurrentDifficultyAt(mob.blockPosition());
                mob.finalizeSpawn(level, difficulty, MobSpawnType.NATURAL, null);
                level.addFreshEntityWithPassengers(mob);
                return true;
            }
        }
        return false;
    }

    /** Mobs of {@code category} within {@link #CAP_RADIUS} blocks of {@code pos}. */
    public static int mobsNear(ServerLevel level, BlockPos pos, MobCategory category) {
        AABB box = new AABB(pos).inflate(CAP_RADIUS);
        return level.getEntitiesOfClass(Mob.class, box, m -> m.getType().getCategory() == category).size();
    }
}
