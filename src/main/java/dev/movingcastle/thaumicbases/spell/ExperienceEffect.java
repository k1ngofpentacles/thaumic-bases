package dev.movingcastle.thaumicbases.spell;

import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumicbases.enchantment.TBEnchantmentEffects;
import dev.movingcastle.thaumicbases.registry.TBSpellBehaviors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Wand Focus: Experience (Thaumic Bases 1.3.1710.4 {@code FociExperience}). Instant, under a touch. On a block of hardness above zero: a
 * {@link BlockEvent.BreakEvent} is posted first (a claim that cancels it stops everything), the cost {@code 6 * hardness} vis is drawn from the wand, the block
 * goes without drops and an orb of twice the experience the block would drop (or twice {@code potency + 1} when it drops none) appears. {@code mode}: 1 blocks
 * only, 2 and 3 Decomposing I and II (a touched creature that is no player and no boss is killed for {@code floor(health * 3)} experience, cost
 * {@code 6 * health / level}), 4 and 5 Vaporizing I and II (the block's aspects as essentia crystals, 50% or always). Potency is {@link TBFocusCosts#potency}.
 */
public final class ExperienceEffect extends AbstractEffectBehavior {
    public static final MapCodec<ExperienceEffect> CODEC = MapCodec.unit(ExperienceEffect::new);
    public static final int BLOCKS = 1;
    public static final int DECOMPOSING_I = 2;
    public static final int DECOMPOSING_II = 3;
    public static final int VAPORIZING_I = 4;
    public static final int VAPORIZING_II = 5;
    /** The original charged each primal 100 centivis per point of hardness: six primals, hardness vis each. */
    public static final float VIS_PER_HARDNESS = 6.0F;
    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"));

    @Override
    public SpellBehaviorType<?> type() {
        return TBSpellBehaviors.EXPERIENCE.get();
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
        int mode = ctx.setting("mode");
        int potency = TBFocusCosts.potency(power);
        if (mode == DECOMPOSING_I || mode == DECOMPOSING_II) {
            if (target.entity().isPresent() && target.entity().get() instanceof LivingEntity living) {
                decompose(ctx.level(), player, living, mode == DECOMPOSING_II ? 2 : 1);
                return;
            }
        }
        if (target.block().isPresent()) {
            consume(ctx.level(), player, target.block().get().getBlockPos(), potency, mode, ctx.random());
        }
    }

    /** Kills a living creature (no player, no boss) for {@code floor(health * 3)} experience; {@code level} 1 or 2 divides the cost. Returns whether it worked. */
    public static boolean decompose(ServerLevel level, Player player, LivingEntity victim, int decomposingLevel) {
        if (victim instanceof Player || victim.getType().is(BOSSES) || !victim.isAlive()) {
            return false;
        }
        float hp = victim.getHealth();
        if (!TBFocusCosts.drawExtra(player, VIS_PER_HARDNESS * hp / decomposingLevel)) {
            return false;
        }
        victim.hurt(level.damageSources().magic(), Float.MAX_VALUE);
        level.addFreshEntity(new ExperienceOrb(level, victim.getX(), victim.getY(), victim.getZ(), (int) Math.floor(hp * 3.0F)));
        return true;
    }

    /** Consumes the block at {@code pos} as described above. Returns whether it was removed. */
    public static boolean consume(ServerLevel level, Player player, BlockPos pos, int potency, int mode, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        if (state.isAir() || hardness <= 0.0F) {
            return false;
        }
        if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled()) {
            return false;
        }
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        if (potency > 0) {
            tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), potency);
        }
        int xp = state.getExpDrop(level, pos, level.getBlockEntity(pos), player, tool);
        if (xp <= 0) {
            xp = potency + 1;
        }
        if (!TBFocusCosts.drawExtra(player, VIS_PER_HARDNESS * hardness)) {
            return false;
        }
        if ((mode == VAPORIZING_I && random.nextBoolean()) || mode == VAPORIZING_II) {
            ItemStack clone = state.getBlock().getCloneItemStack(level, pos, state);
            if (clone.isEmpty()) {
                clone = new ItemStack(state.getBlock());
            }
            for (AspectInstance instance : AspectIndexAccess.of(clone).entries()) {
                ItemStack crystal = new ItemStack(TTItems.ESSENTIA_CRYSTAL.get());
                crystal.set(TTDataComponents.CRYSTAL_ASPECT.get(),
                        new AspectInstance(instance.aspect(), TBEnchantmentEffects.scaled(instance.amount())));
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, crystal));
            }
        }
        level.destroyBlock(pos, false, player);
        level.addFreshEntity(new ExperienceOrb(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, xp * 2));
        return true;
    }
}
