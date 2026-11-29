package dev.movingcastle.thaumicbases.enchantment;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraits;
import com.leclowndu93150.thaumaturge.content.aspect.EntityAspects;
import com.leclowndu93150.thaumaturge.content.research.pool.AspectPools;
import com.leclowndu93150.thaumaturge.content.wands.EntityAspectOrb;
import com.leclowndu93150.thaumaturge.content.wands.WandChargingEvents;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import dev.movingcastle.thaumicbases.ThaumicBases;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * What the enchantments of Thaumic Bases (B8, Thaumic Bases 1.3.1710.4 {@code EnchantmentHandler}) do. The kill effects run on
 * {@link LivingDeathEvent} for a player's melee kill with the enchanted weapon in the main hand, server side only; Tainted runs on
 * {@link LivingDamageEvent.Pre}. Eldritch Bane's damage is data (the {@code minecraft:damage} effect in its enchantment JSON). Every effect is a
 * pure static method taking a {@link RandomSource}, so the tests can seed it.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class TBEnchantmentEffects {
    /**
     * G2 (user, 2026-11-29): host aspect amounts are about 2.5 times TC4's, so every amount read from host data for Magic Touched and
     * Vaporising is divided by this, rounded, at least 1, before the original's rolls.
     */
    public static final float HOST_SCALE = 2.5f;

    /** Taint Poison lasts 10 seconds (the original: 200 ticks). */
    public static final int TAINT_POISON_TICKS = 200;

    private TBEnchantmentEffects() {
    }

    /** {@code max(1, round(amount / HOST_SCALE))}. */
    public static int scaled(int amount) {
        return Math.max(1, Math.round(amount / HOST_SCALE));
    }

    /** The aspect list with every amount scaled by {@link #scaled}. */
    public static AspectList scaled(AspectList list) {
        List<AspectInstance> out = new ArrayList<>();
        for (AspectInstance instance : list.entries()) {
            out.add(new AspectInstance(instance.aspect(), scaled(instance.amount())));
        }
        return AspectList.ofEntries(out);
    }

    // ---------------------------------------------------------------- events

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || !(event.getSource().getDirectEntity() instanceof Player player)) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (weapon.isEmpty() || !weapon.isEnchanted()) {
            return;
        }
        RandomSource random = level.getRandom();
        int elder = TBEnchantments.level(weapon, TBEnchantments.ELDER_KNOWLEDGE);
        int touch = TBEnchantments.level(weapon, TBEnchantments.MAGIC_TOUCH);
        int vapor = TBEnchantments.level(weapon, TBEnchantments.VAPORISING);
        if (elder <= 0 && touch <= 0 && vapor <= 0) {
            return;
        }
        AspectList aspects = EntityAspects.of(victim);
        if (elder > 0 && player instanceof ServerPlayer serverPlayer) {
            elderKnowledge(serverPlayer, aspects, elder, random);
        }
        if (touch > 0) {
            magicTouch(level, victim, aspects, touch, random);
        }
        if (vapor > 0) {
            vaporising(level, victim, aspects, vapor, random);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(event.getSource().getDirectEntity() instanceof Player player)) {
            return;
        }
        int lvl = TBEnchantments.level(player.getMainHandItem(), TBEnchantments.TAINTED);
        if (lvl > 0) {
            event.setNewDamage(event.getNewDamage() + tainted(victim, lvl, victim.level().getRandom()));
        }
    }

    // ---------------------------------------------------------------- the effects

    /**
     * Elder Wisdom: with chance {@code 1 / max(1, 7 - lvl)}, grant one point to the killer's pool for each of the mob's aspects, stopping with
     * 50% after each. Returns the number of points granted. (The mob's aspects: the host's entity data map; the original read TC4's scan table.)
     */
    public static int elderKnowledge(ServerPlayer player, AspectList aspects, int lvl, RandomSource random) {
        if (random.nextInt(Math.max(1, 7 - lvl)) != 0) {
            return 0;
        }
        int granted = 0;
        for (AspectInstance instance : aspects.entries()) {
            AspectPools.grant(player, instance.aspect(), 1);
            granted++;
            if (random.nextBoolean()) {
                break;
            }
        }
        return granted;
    }

    /**
     * Magic Touched: the mob's aspects (amounts scaled by G2), reduced to primals; {@code lvl} rounds, each round every primal with 50% an aspect
     * orb of {@code 1 + rand(amount)}, the round loop stopping with 50% after each round. Returns the orbs spawned.
     */
    public static List<EntityAspectOrb> magicTouch(ServerLevel level, LivingEntity victim, AspectList aspects, int lvl, RandomSource random) {
        List<EntityAspectOrb> orbs = new ArrayList<>();
        if (aspects.isEmpty()) {
            return orbs;
        }
        Map<ResourceKey<IAspect>, Integer> primals = WandChargingEvents.reduceToPrimals(scaled(aspects));
        for (int round = 0; round < lvl; round++) {
            for (Map.Entry<ResourceKey<IAspect>, Integer> entry : primals.entrySet()) {
                if (random.nextBoolean()) {
                    EntityAspectOrb orb = new EntityAspectOrb(level, victim.getX(), victim.getY(), victim.getZ(), entry.getKey(),
                            1 + random.nextInt(entry.getValue()));
                    level.addFreshEntity(orb);
                    orbs.add(orb);
                }
            }
            if (random.nextBoolean()) {
                break;
            }
        }
        return orbs;
    }

    /**
     * Vaporising: with chance {@code 1 / max(1, 5 - lvl)}, for each of the mob's aspects (amounts scaled by G2) 50% an essentia crystal stack of
     * {@code max(1, (1 + rand(amount)) / 2)} (at most a full stack) at head height, stopping with chance {@code 1 / (2 + lvl)} after each aspect.
     * Returns the items spawned.
     */
    public static List<ItemEntity> vaporising(ServerLevel level, LivingEntity victim, AspectList aspects, int lvl, RandomSource random) {
        List<ItemEntity> out = new ArrayList<>();
        if (random.nextInt(Math.max(1, 5 - lvl)) != 0 || aspects.isEmpty()) {
            return out;
        }
        for (AspectInstance instance : scaled(aspects).entries()) {
            if (!random.nextBoolean()) {
                int size = Math.max(1, (1 + random.nextInt(instance.amount())) / 2);
                ItemStack stack = new ItemStack(TTItems.ESSENTIA_CRYSTAL.get(), Math.min(size, 64));
                stack.set(TTDataComponents.CRYSTAL_ASPECT.get(), new AspectInstance(instance.aspect(), 1));
                ItemEntity drop = new ItemEntity(level, victim.getX(), victim.getY() + victim.getEyeHeight(), victim.getZ(), stack);
                level.addFreshEntity(drop);
                out.add(drop);
            }
            if (random.nextInt(2 + lvl) == 0) {
                break;
            }
        }
        return out;
    }

    /**
     * Tainted: against a mob that is not tainted (the host tag and trait), {@code 3 * lvl} extra damage, and with chance {@code 1 / max(1, 4 - lvl)}
     * Taint Poison (the host's Flux Taint) of amplifier {@code lvl - 1} for 200 ticks. Returns the extra damage; the poison is applied here.
     */
    public static float tainted(LivingEntity victim, int lvl, RandomSource random) {
        if (MobTraits.isTainted(victim)) {
            return 0.0f;
        }
        if (random.nextInt(Math.max(1, 4 - lvl)) == 0) {
            victim.addEffect(new MobEffectInstance(TTMobEffects.FLUX_TAINT, TAINT_POISON_TICKS, lvl - 1, true, true));
        }
        return 3.0f * lvl;
    }
}
