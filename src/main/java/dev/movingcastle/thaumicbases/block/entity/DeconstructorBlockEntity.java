package dev.movingcastle.thaumicbases.block.entity;

import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.aspect.EntityAspects;
import com.leclowndu93150.thaumaturge.content.particle.BlockRunesParticleOptions;
import com.leclowndu93150.thaumaturge.content.research.pool.AspectPools;
import com.leclowndu93150.thaumaturge.content.wands.WandChargingEvents;
import dev.movingcastle.thaumicbases.block.TBEntityDeconstructorBlock;
import dev.movingcastle.thaumicbases.registry.TBBlockEntities;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Entity Deconstructor ({@code TileEntityDeconstructor}, Thaumic Bases 1.3.1710.4). The owner is whoever clicked it last (a UUID; the original kept a
 * name); the installed crystals are block state ({@link TBEntityDeconstructorBlock}), their count is the stability. The ticker exists only while owned
 * and wakes every {@value #INTERVAL} ticks; the original's per-tick counter is scaled to that: each step adds {@code INTERVAL * (1 + stability / 2)} and the
 * work fires at {@code >= 40} (the original fired on {@code == 40}, which 4 and 5 crystals stepped past).
 *
 * <p>Living entity in the block space (any stability): one hit of 1 {@code fellOutOfWorld} damage (the original's {@code outOfWorld}), 1 temporary warp
 * if it is a player, then one random aspect of its entity aspects goes to the owner's pool if the owner is online, at any distance (J2: the code as it is).
 * With fewer than six crystals the owner also rolls {@code 1 in floor(max(1, 128 + 10 * stability - distance))} for 1 temporary warp (the aspect is
 * granted anyway; distance is the owner's coordinates against the block's, whatever the dimension). The original cast the victim, not the owner, to a
 * player for this warp, which crashed on a mob; the owner takes it.
 *
 * <p>Six crystals: a dropped item above it is eaten one per 40 ticks and, with chance (primal total / 40), one random primal of its reduced aspects goes
 * to the owner's pool. There is no warp roll at six crystals.
 */
public class DeconstructorBlockEntity extends BlockEntity {
    public static final int INTERVAL = 5;
    public static final int TARGET = 40;
    public static final int BASE = 128;
    public static final int PER_CRYSTAL = 10;

    @Nullable
    public UUID owner;
    public int progress;

    public DeconstructorBlockEntity(BlockPos pos, BlockState state) {
        super(TBBlockEntities.DECONSTRUCTOR.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }

    /** The warp roll's range: {@code floor(max(1, 128 + 10 * stability - distance))}; the roll hits when {@code nextInt(range) == 0}. */
    public static int warpRange(int stability, double distance) {
        return (int) Math.floor(Math.max(1.0, BASE + stability * PER_CRYSTAL - distance));
    }

    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, DeconstructorBlockEntity be) {
        if (!(level instanceof ServerLevel server) || (level.getGameTime() + pos.asLong()) % INTERVAL != 0 || be.owner == null) {
            return;
        }
        ServerPlayer owner = server.getServer().getPlayerList().getPlayer(be.owner);
        be.step(server, pos, TBEntityDeconstructorBlock.stability(state), owner);
    }

    /** One wake-up: finds the first fit target in the block space, advances the counter, fires at {@value #TARGET}. {@code owner} is null when offline. */
    public void step(ServerLevel level, BlockPos pos, int stability, @Nullable ServerPlayer owner) {
        Entity target = null;
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(pos), e -> e.isAlive() && !e.isSpectator())) {
            if (e instanceof LivingEntity || e instanceof ItemEntity && stability >= 6) {
                target = e;
                break;
            }
        }
        if (target instanceof ItemEntity item) {
            AspectList aspects = AspectIndexAccess.of(item.getItem());
            if (aspects != null && !aspects.isEmpty()) {
                advance(level, pos, 1);
                if (progress >= TARGET) {
                    progress = 0;
                    eatItem(level, item, aspects, owner);
                }
                return;
            }
        } else if (target instanceof LivingEntity living) {
            AspectList aspects = EntityAspects.of(living);
            if (!aspects.isEmpty()) {
                advance(level, pos, 1 + stability / 2);
                if (progress >= TARGET) {
                    progress = 0;
                    fire(level, pos, stability, living, aspects, owner);
                }
                return;
            }
        }
        progress = 0;
    }

    private void advance(ServerLevel level, BlockPos pos, int perTick) {
        progress += INTERVAL * perTick;
        level.sendParticles(new BlockRunesParticleOptions(1.0F, 0.5F, 0.5F, 8, 0.0F, false), pos.getX() + 0.5, pos.getY() + level.random.nextDouble() * 0.5,
                pos.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
    }

    private void fire(ServerLevel level, BlockPos pos, int stability, LivingEntity victim, AspectList aspects, @Nullable ServerPlayer owner) {
        victim.hurt(level.damageSources().fellOutOfWorld(), 1.0F);
        if (victim instanceof ServerPlayer player) {
            WarpHelper.addWarp(player, 1, WarpType.TEMPORARY);
        }
        List<AspectInstance> entries = aspects.entries();
        AspectInstance picked = entries.get(level.random.nextInt(entries.size()));
        if (owner == null) {
            return;
        }
        double distance = Math.sqrt(owner.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
        if (stability < 6 && level.random.nextInt(warpRange(stability, distance)) == 0) {
            WarpHelper.addWarp(owner, 1, WarpType.TEMPORARY);
        }
        AspectPools.grant(owner, picked.aspect(), 1);
    }

    private void eatItem(ServerLevel level, ItemEntity item, AspectList aspects, @Nullable ServerPlayer owner) {
        ItemStack stack = item.getItem();
        stack.shrink(1);
        if (stack.isEmpty()) {
            item.discard();
        } else {
            item.setItem(stack);
        }
        Map<net.minecraft.resources.ResourceKey<com.leclowndu93150.thaumaturge.api.aspect.IAspect>, Integer> primals = WandChargingEvents.reduceToPrimals(aspects);
        int total = primals.values().stream().mapToInt(Integer::intValue).sum();
        RandomSource random = level.random;
        if (primals.isEmpty() || random.nextInt(TARGET) >= total || owner == null) {
            return;
        }
        var keys = List.copyOf(primals.keySet());
        AspectPools.grant(owner, Aspects.resolve(level, keys.get(random.nextInt(keys.size()))), 1);
    }
}
