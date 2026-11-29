package dev.movingcastle.thaumicbases.item;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.entity.WispEntity;
import com.leclowndu93150.thaumaturge.content.research.pool.AspectPools;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import dev.movingcastle.thaumicbases.api.ITobacco;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The nine tobacco powders (adapted from Thaumic Bases' {@code TBTobacco}, CC BY-SA 4.0, Modbder). One class, one flavour each.
 * Durations, amplifiers and chances are the original's; every potion effect is ambient with visible particles.
 * "Temporary warp" is TC4's temporary warp ({@link WarpType#TEMPORARY}), "sticky" is {@link WarpType#NORMAL}.
 */
public final class TobaccoItem extends Item implements ITobacco {
    public enum Flavour {
        PILE("tobacco_pile"), ELDRITCH("tobacco_eldritch"), FIGHTING("tobacco_fighting"), HUNGER("tobacco_hunger"),
        KNOWLEDGE("tobacco_knowledge"), MINING("tobacco_mining"), SANITY("tobacco_sanity"), TAINTED("tobacco_tainted"),
        WISPY("tobacco_wispy");

        public final String id;

        Flavour(String id) {
            this.id = id;
        }
    }

    private static final ResourceLocation VITIUM = ResourceLocation.fromNamespaceAndPath("thaumaturge", "vitium");

    private final Flavour flavour;

    public TobaccoItem(Flavour flavour, Properties properties) {
        super(properties);
        this.flavour = flavour;
    }

    public Flavour flavour() {
        return this.flavour;
    }

    @Override
    public void performTobaccoEffect(Player smoker, ItemStack tobacco, boolean silverwood) {
        perform(smoker, silverwood, smoker.getRandom());
    }

    /** The effect with an explicit random source (tests force the rolls). Server side only. */
    public void perform(Player smoker, boolean silverwood, RandomSource rnd) {
        if (smoker.level().isClientSide()) {
            return;
        }
        switch (this.flavour) {
            case PILE -> {
                if (rnd.nextFloat() <= (silverwood ? 0.3F : 0.1F)) {
                    warp(smoker, -1, WarpType.TEMPORARY);
                }
            }
            case ELDRITCH -> {
                smoker.addEffect(effect(TTMobEffects.DEATH_GAZE, 2000, 0));
                if (!silverwood) {
                    warp(smoker, 3, WarpType.TEMPORARY);
                }
            }
            case FIGHTING -> {
                smoker.addEffect(effect(MobEffects.DAMAGE_BOOST, 8000, 1));
                if (silverwood && rnd.nextFloat() <= 0.1F) {
                    smoker.addEffect(effect(MobEffects.DAMAGE_RESISTANCE, 8000, 0));
                }
            }
            case HUNGER -> {
                FoodData food = smoker.getFoodData();
                // TC4-era FoodStats.addStats(3, 3.0F): food +3 (cap 20), saturation + 3 * 3.0 * 2 (cap: the food level).
                food.setFoodLevel(Math.min(food.getFoodLevel() + 3, 20));
                food.setSaturation(Math.min(food.getSaturationLevel() + 3 * 3.0F * 2.0F, (float) food.getFoodLevel()));
                if (!silverwood && rnd.nextFloat() <= 0.4F) {
                    smoker.addEffect(effect(MobEffects.HUNGER, 200, 0));
                }
            }
            case KNOWLEDGE -> wisdom(smoker, silverwood, rnd);
            case MINING -> {
                smoker.addEffect(effect(MobEffects.DIG_SPEED, 8000, 1));
                if (silverwood && rnd.nextFloat() <= 0.3F) {
                    smoker.addEffect(effect(MobEffects.NIGHT_VISION, 8000, 0));
                }
            }
            case SANITY -> {
                if (rnd.nextFloat() <= (silverwood ? 0.6F : 0.4F)) {
                    warp(smoker, -1, WarpType.TEMPORARY);
                }
                if (silverwood && rnd.nextFloat() <= 0.1F) {
                    warp(smoker, -1, WarpType.NORMAL);
                }
            }
            case TAINTED -> {
                if (silverwood) {
                    // The original destroys the stack in the smoker's hand (renderBrokenItemStack: break sound and particles, then an
                    // empty slot) and does nothing else (lane answer, 2026-11-28).
                    InteractionHand hand = smoker.isUsingItem() ? smoker.getUsedItemHand() : InteractionHand.MAIN_HAND;
                    ItemStack held = smoker.getItemInHand(hand);
                    if (!held.isEmpty()) {
                        // broadcast first: the client plays the break from the stack still in the slot
                        smoker.onEquippedItemBroken(held.getItem(), hand == InteractionHand.MAIN_HAND
                                ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                        smoker.setItemInHand(hand, ItemStack.EMPTY);
                    }
                    return;
                }
                warp(smoker, 1 + rnd.nextInt(3), WarpType.TEMPORARY);
                if (rnd.nextFloat() <= 0.4F) {
                    warp(smoker, 1, WarpType.NORMAL);
                }
            }
            case WISPY -> wisp(smoker, silverwood, rnd);
        }
    }

    private static MobEffectInstance effect(Holder<MobEffect> effect, int duration, int amplifier) {
        return new MobEffectInstance(effect, duration, amplifier, true, true);
    }

    private static void warp(Player smoker, int amount, WarpType type) {
        if (smoker instanceof ServerPlayer sp) {
            WarpHelper.addWarp(sp, amount, type);
        }
    }

    /**
     * Wisdom: 10 draws of 1 point (greatwood) or 20 draws of 2 points (silverwood) into the research pool. The aspect of a draw is
     * random among those whose components the smoker has discovered (the host's own rule in {@code AspectPools.grantAll}); a
     * vitium draw on the greatwood pipe adds temporary warp +1.
     */
    private static void wisdom(Player smoker, boolean silverwood, RandomSource rnd) {
        if (!(smoker instanceof ServerPlayer sp)) {
            return;
        }
        Registry<IAspect> registry = sp.level().registryAccess().registryOrThrow(IAspect.REGISTRY_KEY);
        int draws = silverwood ? 20 : 10;
        int points = silverwood ? 2 : 1;
        for (int i = 0; i < draws; i++) {
            List<Holder.Reference<IAspect>> pool = registry.holders()
                    .filter(h -> AspectPools.hasDiscoveredComponents(sp, h))
                    .sorted(Comparator.comparing(h -> h.key().location()))
                    .toList();
            if (pool.isEmpty()) {
                return;
            }
            Holder.Reference<IAspect> pick = pool.get(rnd.nextInt(pool.size()));
            AspectPools.grant(sp, pick, points);
            if (!silverwood && pick.key().location().equals(VITIUM)) {
                warp(sp, 1, WarpType.TEMPORARY);
            }
        }
    }

    /** Wispy: a wisp of a random aspect (any aspect; never vitium on the silverwood pipe) at the smoker. */
    private static void wisp(Player smoker, boolean silverwood, RandomSource rnd) {
        Registry<IAspect> registry = smoker.level().registryAccess().registryOrThrow(IAspect.REGISTRY_KEY);
        List<ResourceLocation> ids = registry.keySet().stream()
                .filter(id -> !(silverwood && id.equals(VITIUM)))
                .sorted()
                .toList();
        if (ids.isEmpty()) {
            return;
        }
        WispEntity wisp = TTEntities.WISP.get().create(smoker.level());
        if (wisp == null) {
            return;
        }
        wisp.moveTo(smoker.getX(), smoker.getY(), smoker.getZ(), 0.0F, 0.0F);
        wisp.setAspect(ids.get(rnd.nextInt(ids.size())));
        smoker.level().addFreshEntity(wisp);
    }
}
