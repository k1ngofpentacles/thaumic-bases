package dev.movingcastle.thaumicbases.spell;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.registry.TBSpellBehaviors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Wand Focus: Liquid Drain (Thaumic Bases 1.3.1710.4 {@code FociDrain}). Channelled under a beam: each pulse the fluid the caster looks at (own ray-cast
 * that stops on fluids; the host beam does not) is set to air with {@link Block#UPDATE_CLIENTS} only, so the neighbouring fluid does not flow in until
 * something updates it. Settings: {@code mode} 1 = water, 2 = Aquatic (water; 40% of drained water leaves an aqua essentia crystal, one in ten of
 * them vitium instead, the original's Venenum, which the host lacks), 3 = Netheric (water and lava, 0.03 vis a block drawn from the wand).
 * The original's two upgrades are exclusive choices of the one setting.
 */
public final class DrainEffect extends AbstractEffectBehavior {
    public static final MapCodec<DrainEffect> CODEC = MapCodec.unit(DrainEffect::new);
    /** Netheric: extra vis per lava block (the original: 3 Ignis in centivis). */
    public static final float LAVA_VIS = 0.03F;
    public static final float AQUATIC_CHANCE = 0.4F;
    public static final float AQUATIC_VITIUM_CHANCE = 0.1F;

    @Override
    public SpellBehaviorType<?> type() {
        return TBSpellBehaviors.DRAIN.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (!(ctx.caster() instanceof Player player)) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        double range = Math.min(24.0, eye.distanceTo(target.position()) + 1.0);
        BlockPos pos = target(ctx.level(), player, eye, player.getLookAngle(), range);
        if (pos != null) {
            drainAt(ctx.level(), player, pos, ctx.setting("mode") == 3, ctx.setting("mode") == 2, ctx.random());
        }
    }

    /** The liquid block the caster looks at within {@code range} (source or flowing), or null. */
    public static BlockPos target(ServerLevel level, Player player, Vec3 eye, Vec3 look, double range) {
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        return level.getBlockState(hit.getBlockPos()).getBlock() instanceof LiquidBlock ? hit.getBlockPos() : null;
    }

    /**
     * Drains the liquid block at {@code pos}: water always, lava only with {@code netheric} and when 0.03 vis can be drawn from the caster's wand.
     * Returns whether a block was removed.
     */
    public static boolean drainAt(ServerLevel level, Player player, BlockPos pos, boolean netheric, boolean aquatic, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LiquidBlock)) {
            return false;
        }
        boolean water = state.getFluidState().is(FluidTags.WATER);
        boolean lava = state.getFluidState().is(FluidTags.LAVA);
        if (!water && !(lava && netheric)) {
            return false;
        }
        if (lava && !TBFocusCosts.drawExtra(player, LAVA_VIS)) {
            return false;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.playSound(null, pos, lava ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(lava ? ParticleTypes.LAVA : ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.0);
        if (water && aquatic && random.nextFloat() < AQUATIC_CHANCE) {
            var key = random.nextFloat() < AQUATIC_VITIUM_CHANCE ? TTAspects.VITIUM : TTAspects.AQUA;
            ItemStack crystal = new ItemStack(TTItems.ESSENTIA_CRYSTAL.get());
            crystal.set(TTDataComponents.CRYSTAL_ASPECT.get(), new AspectInstance(Aspects.resolve(level, key), 1));
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, crystal));
        }
        return true;
    }
}
