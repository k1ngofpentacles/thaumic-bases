package dev.movingcastle.thaumicbases.spell;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.taint.flux.PhysicalFlux;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.registry.TBSpellBehaviors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Wand Focus: Flux Scrubber (Thaumic Bases 1.3.1710.4 {@code FociFlux}). Channelled under a beam: each pulse the first scrubbable flux block (the host's
 * goo and gas) along the look line is removed (clients only updated, as the original's flag 2), with the {@code mode} setting: 1 scrub, 2 Warping
 * (+1 temporary warp, 10% +1 normal), 3 Calming (-1 temporary, 40% -1 normal; it implies Warping's opposite), 4 Crystallization I (one potentia crystal),
 * 5 Crystallization II (one crystal of a random aspect).
 */
public final class FluxScrubEffect extends AbstractEffectBehavior {
    public static final MapCodec<FluxScrubEffect> CODEC = MapCodec.unit(FluxScrubEffect::new);
    public static final int SCRUB = 1;
    public static final int WARPING = 2;
    public static final int CALMING = 3;
    public static final int CRYSTAL_I = 4;
    public static final int CRYSTAL_II = 5;

    @Override
    public SpellBehaviorType<?> type() {
        return TBSpellBehaviors.FLUX_SCRUB.get();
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
        scrub(ctx.level(), player, eye, player.getLookAngle(), range, ctx.setting("mode"), ctx.random());
    }

    /** Removes the first flux block within {@code range} blocks along {@code look} from {@code eye} and applies the mode; returns its position or null. */
    public static BlockPos scrub(ServerLevel level, Player player, Vec3 eye, Vec3 look, double range, int mode, RandomSource random) {
        for (int i = 0; i < range; i++) {
            Vec3 at = eye.add(look.scale(i));
            BlockPos pos = new BlockPos(Mth.floor(at.x), Mth.floor(at.y), Mth.floor(at.z));
            if (!PhysicalFlux.isScrubbable(level.getBlockState(pos))) {
                continue;
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 0.8F);
            level.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.0);
            if (player instanceof ServerPlayer sp) {
                if (mode == WARPING) {
                    WarpHelper.addWarp(sp, 1, WarpType.TEMPORARY);
                    if (random.nextDouble() <= 0.1) {
                        WarpHelper.addWarp(sp, 1, WarpType.NORMAL);
                    }
                } else if (mode == CALMING) {
                    WarpHelper.addWarp(sp, -1, WarpType.TEMPORARY);
                    if (random.nextDouble() <= 0.4) {
                        WarpHelper.addWarp(sp, -1, WarpType.NORMAL);
                    }
                }
            }
            if (mode == CRYSTAL_I) {
                drop(level, pos, Aspects.resolve(level, TTAspects.POTENTIA));
            } else if (mode == CRYSTAL_II) {
                List<Holder<IAspect>> all = new ArrayList<>();
                level.registryAccess().registryOrThrow(IAspect.REGISTRY_KEY).holders()
                        .filter(h -> h.key().location().getNamespace().equals("thaumaturge")).forEach(all::add);
                drop(level, pos, all.get(random.nextInt(all.size())));
            }
            return pos;
        }
        return null;
    }

    private static void drop(ServerLevel level, BlockPos pos, Holder<IAspect> aspect) {
        ItemStack crystal = new ItemStack(TTItems.ESSENTIA_CRYSTAL.get());
        crystal.set(TTDataComponents.CRYSTAL_ASPECT.get(), new AspectInstance(aspect, 1));
        level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, crystal));
    }
}
