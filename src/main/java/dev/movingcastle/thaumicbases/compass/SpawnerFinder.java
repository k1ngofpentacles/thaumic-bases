package dev.movingcastle.thaumicbases.compass;

import dev.movingcastle.thaumicbases.ThaumicBases;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the nearest loaded spawner for the Thauminite Compass (1.8.9's {@code TBUtils.getClosestLoadedClientSpawner}). A plain function
 * of level, position and radius: it looks only at chunks that are already loaded ({@code getChunkNow}) and at their block entities, so
 * it never loads or generates anything. The dimension is the level's.
 */
public final class SpawnerFinder {
    /** Block tag of the block states the compass points to (mob spawner and trial spawner; decision D2 answer A). */
    public static final TagKey<Block> COMPASS_TARGETS = TagKey.create(Registries.BLOCK, ThaumicBases.id("compass_targets"));

    private SpawnerFinder() {
    }

    /**
     * @param chunkRadius chunks searched on each side of the eye's chunk (a square)
     * @return the position of the nearest block entity whose block is in {@code tag}, or null when none is loaded in range
     */
    @Nullable
    public static BlockPos nearest(Level level, Vec3 eye, int chunkRadius, TagKey<Block> tag) {
        int cx = Math.floorDiv((int) Math.floor(eye.x), 16);
        int cz = Math.floorDiv((int) Math.floor(eye.z), 16);
        BlockPos best = null;
        double bestSq = Double.MAX_VALUE;
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx + dx, cz + dz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be.isRemoved() || !be.getBlockState().is(tag)) {
                        continue;
                    }
                    BlockPos p = be.getBlockPos();
                    double dsq = p.distToCenterSqr(eye);
                    if (dsq < bestSq) {
                        bestSq = dsq;
                        best = p.immutable();
                    }
                }
            }
        }
        return best;
    }
}
