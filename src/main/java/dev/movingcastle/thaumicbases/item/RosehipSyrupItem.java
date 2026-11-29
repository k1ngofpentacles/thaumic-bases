package dev.movingcastle.thaumicbases.item;

import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Rosehip Syrup (ItemRosehipSyrup.java:63-86): drunk over 32 ticks, it removes the harmful vanilla effects and lowers six of the host's by one level
 * (removed at level one); the player keeps the empty phial.
 */
public class RosehipSyrupItem extends Item {
    public static final int DRINK_TICKS = 32;
    /** The original's isBadEffect list: blindness, nausea, mining fatigue, hunger, slowness, poison, weakness, wither. */
    public static List<Holder<MobEffect>> removed() {
        return List.of(MobEffects.BLINDNESS, MobEffects.CONFUSION, MobEffects.DIG_SLOWDOWN, MobEffects.HUNGER, MobEffects.MOVEMENT_SLOWDOWN,
                MobEffects.POISON, MobEffects.WEAKNESS, MobEffects.WITHER);
    }

    /** The original's six Thaumcraft potions, by their host twins: blurred vision, infectious vis exhaust, taint poison, thaumarhia, unnatural hunger, vis exhaust. */
    public static List<Holder<MobEffect>> lowered() {
        return List.of(TTMobEffects.BLURRED_VISION, TTMobEffects.INFECTIOUS_VIS_EXHAUST, TTMobEffects.FLUX_TAINT, TTMobEffects.THAUMARHIA,
                TTMobEffects.UNNATURAL_HUNGER, TTMobEffects.VIS_EXHAUST);
    }

    public RosehipSyrupItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return DRINK_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
        return net.minecraft.world.item.ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            cure(entity);
        }
        if (entity instanceof Player player && player.getAbilities().instabuild) {
            return stack;
        }
        stack.shrink(1);
        ItemStack phial = new ItemStack(TTItems.PHIAL.get());
        if (stack.isEmpty()) {
            return phial;
        }
        if (entity instanceof Player player && !player.getInventory().add(phial)) {
            player.drop(phial, false);
        }
        return stack;
    }

    /** Removes the bad effects and lowers the host's six by one level. */
    public static void cure(LivingEntity entity) {
        removed().forEach(entity::removeEffect);
        for (Holder<MobEffect> effect : lowered()) {
            MobEffectInstance current = entity.getEffect(effect);
            if (current == null) {
                continue;
            }
            entity.removeEffect(effect);
            if (current.getAmplifier() > 0) {
                entity.addEffect(new MobEffectInstance(effect, current.getDuration(), current.getAmplifier() - 1, current.isAmbient(), current.isVisible()));
            }
        }
    }

    @SuppressWarnings("unused")
    private static final List<Object> UNUSED = new ArrayList<>();
}
