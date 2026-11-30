package dev.movingcastle.thaumicbases.revolver;

import com.leclowndu93150.thaumaturge.content.aspect.EntityAspects;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import dev.movingcastle.thaumicbases.enchantment.TBEnchantmentEffects;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The bullet's flight, shared by the entity bullet and the Primal hit-scan (server only; the tests call it directly). One call walks a segment:
 * the first living thing or block on it decides what happens.
 * <ul>
 * <li>A living entity that is not the shooter is struck (damage {@link RevolverDamage#damage}, then every upgrade's after-hit); the bullet ends
 * there unless the revolver has Piercing, which strikes each one on the segment once.
 * <li>A block that is a full opaque cube stops the bullet. Any other block (glass, panes, plants, leaves, slabs...) shatters
 * (Thaumic Bases 1.3: break particles and sound, no drops) after a {@link BlockEvent.BreakEvent} for the shooter, and the bullet flies on;
 * an unbreakable block, or a break another mod cancels, stops it.
 * <li>Primal ignores blocks altogether.
 * </ul>
 */
public final class BulletTrace {
    /** The longest stretch of the Primal ray looked at in one go (also the unit of the loaded-chunk check). */
    public static final double PRIMAL_SEGMENT = 16.0D;
    /** The original's Primal bullet flew 200 steps in a tick (design H3 B): the ray's reach is this many times the bullet's speed. */
    public static final int PRIMAL_STEPS = 200;
    /** Guards one segment against a runaway loop of shattered blocks. */
    private static final int MAX_EVENTS = 128;
    /** How far past its box an entity is still hit (vanilla's projectile margin). */
    private static final float HIT_MARGIN = 0.3F;

    /** Where the bullet ended and whether it is spent; {@code hits} is how many creatures it struck. */
    public record Outcome(boolean died, Vec3 end, int hits) {
    }

    private BulletTrace() {
    }

    /**
     * Walks {@code from} to {@code to}. {@code bullet} is the flying entity (null for the Primal ray); {@code struck} holds the ids of the
     * creatures a piercing bullet has already hurt (kept by the caller across ticks).
     */
    public static Outcome sweep(ServerLevel level, @Nullable Entity bullet, LivingEntity shooter, Map<RevolverUpgrade, Integer> upgrades, Vec3 from,
            Vec3 to, boolean noclip, Set<Integer> struck) {
        boolean piercing = upgrades.containsKey(RevolverUpgrade.PIERCING);
        Entity exclude = bullet != null ? bullet : shooter;
        Vec3 pos = from;
        int hits = 0;
        for (int events = 0; events < MAX_EVENTS; events++) {
            if (pos.distanceToSqr(to) < 1.0E-7D) {
                return new Outcome(false, to, hits);
            }
            BlockHitResult block = null;
            Vec3 limit = to;
            if (!noclip) {
                block = level.clip(new ClipContext(pos, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, exclude));
                if (block.getType() == HitResult.Type.BLOCK) {
                    limit = block.getLocation();
                } else {
                    block = null;
                }
            }
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, exclude, pos, limit, new AABB(pos, limit).inflate(1.0D),
                    e -> e instanceof LivingEntity && e != shooter && e.isAlive() && e.isPickable() && !e.isSpectator() && !struck.contains(e.getId()), HIT_MARGIN);
            if (entityHit != null && entityHit.getEntity() instanceof LivingEntity target) {
                Vec3 at = target.getBoundingBox().inflate(HIT_MARGIN).clip(pos, limit).orElse(limit);
                strike(level, bullet, shooter, upgrades, target);
                struck.add(target.getId());
                hits++;
                if (!piercing) {
                    return new Outcome(true, at, hits);
                }
                pos = at;
                continue;
            }
            if (block != null) {
                BlockPos at = block.getBlockPos();
                BlockState state = level.getBlockState(at);
                if (isSolidCube(level, at, state) || !shatter(level, shooter, at, state)) {
                    return new Outcome(true, block.getLocation(), hits);
                }
                pos = block.getLocation();
                continue;
            }
            return new Outcome(false, to, hits);
        }
        return new Outcome(true, pos, hits);
    }

    /** A block that stops a bullet: a full, opaque cube (the original: {@code isBlockNormalCubeDefault}). */
    public static boolean isSolidCube(ServerLevel level, BlockPos pos, BlockState state) {
        return state.canOcclude() && state.isCollisionShapeFullBlock(level, pos);
    }

    /** Breaks the block for the shooter with no drops; false when it cannot be broken (unbreakable, or a claim cancelled the break). */
    private static boolean shatter(ServerLevel level, LivingEntity shooter, BlockPos pos, BlockState state) {
        if (state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        if (shooter instanceof ServerPlayer player) {
            BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player);
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) {
                return false;
            }
        }
        level.destroyBlock(pos, false, shooter);
        return true;
    }

    /** The damage source: the revolver's own type, the shooter as the cause and the bullet (or, for the ray, the shooter) as the direct entity. */
    public static DamageSource source(ServerLevel level, @Nullable Entity bullet, LivingEntity shooter) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(RevolverDamage.DAMAGE_TYPE),
                bullet != null ? bullet : shooter, shooter);
    }

    /** One creature struck: the damage, then every upgrade's after-hit. */
    public static void strike(ServerLevel level, @Nullable Entity bullet, LivingEntity shooter, Map<RevolverUpgrade, Integer> upgrades, LivingEntity target) {
        float damage = RevolverDamage.damage(upgrades, target);
        target.hurt(source(level, bullet, shooter), damage);
        afterHit(level, shooter, upgrades, target);
    }

    /** Poisoned: Poison II for 10 seconds on every hit (the original, RevolverUpgrade.afterhit:192-194). */
    public static final int POISONED_TICKS = 200;

    /**
     * After-hits: Tainted 10% Taint Poison II for 200 ticks (the host's Flux Taint); Poisoned always Poison II for 200 ticks (not scaled by level);
     * Knowledge on a kill, chance {@code 1/max(1, 7 - level)}: one pool
     * point for each of the mob's aspects, stopping with 50% after each (Elder Wisdom's core, {@link TBEnchantmentEffects#elderKnowledge}).
     */
    public static void afterHit(ServerLevel level, LivingEntity shooter, Map<RevolverUpgrade, Integer> upgrades, LivingEntity target) {
        if (upgrades.containsKey(RevolverUpgrade.TAINTED) && level.random.nextDouble() <= 0.1D) {
            target.addEffect(new MobEffectInstance(TTMobEffects.FLUX_TAINT, TBEnchantmentEffects.TAINT_POISON_TICKS, 1, true, true));
        }
        if (upgrades.containsKey(RevolverUpgrade.POISONED)) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, POISONED_TICKS, 1, true, true));   // the original: 200 ticks, amplifier 1, not scaled by level
        }
        int knowledge = upgrades.getOrDefault(RevolverUpgrade.KNOWLEDGE, 0);
        if (knowledge > 0 && target.isDeadOrDying() && shooter instanceof ServerPlayer player) {
            TBEnchantmentEffects.elderKnowledge(player, EntityAspects.of(target), knowledge, level.random);
        }
    }

    /** The Primal ray's reach: 200 steps of the bullet's speed (900 blocks with no Speed upgrade). */
    public static double primalRange(Map<RevolverUpgrade, Integer> upgrades) {
        return PRIMAL_STEPS * RevolverDamage.speed(upgrades);
    }

    /**
     * The Primal hit-scan: the look ray in one tick, through blocks, hitting the first creature on it (every one with Piercing), ending at the
     * first segment whose end lies in an unloaded chunk.
     */
    public static Outcome primal(ServerLevel level, LivingEntity shooter, Map<RevolverUpgrade, Integer> upgrades, Vec3 origin, Vec3 look) {
        double range = primalRange(upgrades);
        Set<Integer> struck = new HashSet<>();
        Vec3 pos = origin;
        double travelled = 0.0D;
        int hits = 0;
        while (travelled < range) {
            double step = Math.min(PRIMAL_SEGMENT, range - travelled);
            Vec3 end = pos.add(look.scale(step));
            if (!level.hasChunkAt(BlockPos.containing(end)) || end.y < level.getMinBuildHeight() - 64 || end.y > level.getMaxBuildHeight() + 64) {
                break;
            }
            Outcome o = sweep(level, null, shooter, upgrades, pos, end, true, struck);
            hits += o.hits();
            if (o.died()) {
                return new Outcome(true, o.end(), hits);
            }
            pos = end;
            travelled += step;
        }
        return new Outcome(false, pos, hits);
    }
}
