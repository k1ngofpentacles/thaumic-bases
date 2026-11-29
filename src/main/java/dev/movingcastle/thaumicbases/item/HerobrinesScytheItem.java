package dev.movingcastle.thaumicbases.item;

import com.leclowndu93150.thaumaturge.api.items.IWarpingGear;
import com.leclowndu93150.thaumaturge.content.effect.Effects;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumicbases.ThaumicBases;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Scythe Of The White-Eyed One ({@code ItemHerobrinesScythe}, Thaumic Bases 1.3.1710.4; 1.8.9 for the held look): a sword on a diamond-like tier, 1561
 * uses, attack damage +14.5 (15.5 with the player's own 1), movement speed x1.5 in the main hand, warp 3, one use back every 20 ticks in any slot.
 * A hit on an {@link Enemy} sends a pulse that jumps to a random living non-player {@link Enemy} within 7 blocks of the last one struck, not yet struck,
 * and on until none is left (the original recursed; here it is a loop). F7 (user): each pulse deals the main hit's damage, and is applied as the
 * player's attack, with fire aspect and the player's knockback.
 *
 * <p>The main hit's damage is read from {@link LivingDamageEvent.Post#getOriginalDamage} (the amount the player's attack passed to {@code hurt}:
 * cooldown, critical hit and enchantment bonus included, armour not yet applied); the first such event of the attacker in a tick is the main hit, because
 * a sweep hits its other victims after it. {@link #hurtEnemy} (called for the main target only) then starts the chain.
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class HerobrinesScytheItem extends SwordItem implements IWarpingGear {
    /** Attack damage added to the player's base 1: 14.5 (the original's modifier, operation 0). */
    public static final double ATTACK_DAMAGE = 14.5D;
    /**
     * 1.21 attack speed: 4 - 3.2 = 0.8 swings a second (a full charge every 1.25 s), an axe-like heavy weapon (user, 2026-11-29: "an
     * appropriate 1.21.1 style weapon cooldown"; 1.7.10 had none).
     */
    public static final double ATTACK_SPEED = -3.2D;
    /** Movement speed multiplier 1 + 0.5 (the original's operation 2, which 1.21 calls ADD_MULTIPLIED_TOTAL). */
    public static final double MOVEMENT_SPEED = 0.5D;
    /** The half-extent of the search box around the last mob struck (the original: 1 + 6 blocks each way). */
    public static final double REACH = 7.0D;
    /** The colour of the arc bolt (pale blue; the original passed no colour). PROVISIONAL(look): the chief may change it. */
    public static final int BOLT_COLOUR = 0xB8E0FF;
    /** The bolt's width, as the host's node arcs. */
    public static final float BOLT_WIDTH = 0.3F;

    public static ItemAttributeModifiers attributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, ATTACK_DAMAGE, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, ATTACK_SPEED, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(ThaumicBases.id("herobrines_scythe_speed"), MOVEMENT_SPEED,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    public HerobrinesScytheItem(Properties properties) {
        super(Tiers.DIAMOND, properties.attributes(attributes()));
    }

    @Override
    public int warp(ItemStack stack, LivingEntity wearer) {
        return 3;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        VoidFlintAndSteelItem.selfRepair(stack, level, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("tooltip." + ThaumicBases.MODID + ".herobrines_scythe").withStyle(ChatFormatting.ITALIC));
    }

    // ---- the main hit's damage

    private record MainHit(Player attacker, LivingEntity target, float damage, long tick) {
    }

    @Nullable
    private static MainHit recent;

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof Player player && source.getDirectEntity() == player && source.is(DamageTypes.PLAYER_ATTACK)
                && player.getMainHandItem().getItem() instanceof HerobrinesScytheItem && !player.level().isClientSide) {
            long tick = player.level().getGameTime();
            if (recent == null || recent.attacker != player || recent.tick != tick) {
                recent = new MainHit(player, event.getEntity(), event.getOriginalDamage(), tick);
            }
        }
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (attacker instanceof Player player && target instanceof Enemy && target.level() instanceof ServerLevel && recent != null
                && recent.attacker == player && recent.target == target && recent.tick == player.level().getGameTime()) {
            float damage = recent.damage;
            recent = null;
            chain(player, target, damage);
        }
        return result;
    }

    /**
     * The pulse chain: from {@code first} (already struck by the main hit), repeatedly to a random living non-player {@link Enemy} within
     * {@link #REACH} blocks of the last one that has not been struck, until none is left. Each pulse is a player attack of {@code damage}, with the
     * host's arc bolt and zap. Returns how many pulses landed on a mob.
     */
    public static int chain(Player player, LivingEntity first, float damage) {
        if (!(player.level() instanceof ServerLevel level)) {
            return 0;
        }
        Set<LivingEntity> struck = new HashSet<>();
        LivingEntity last = first;
        int pulses = 0;
        DamageSource source = player.damageSources().playerAttack(player);
        ItemStack weapon = player.getMainHandItem();
        while (true) {
            AABB box = new AABB(last.getX() - 1.0D, last.getY() - 1.0D, last.getZ() - 1.0D, last.getX() + 1.0D, last.getY() + 1.0D, last.getZ() + 1.0D)
                    .inflate(REACH - 1.0D);
            List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e instanceof Enemy && !(e instanceof Player) && e.isAlive() && !struck.contains(e));
            if (candidates.isEmpty()) {
                return pulses;
            }
            LivingEntity next = candidates.get(player.getRandom().nextInt(candidates.size()));
            struck.add(next);
            if (next.hurt(source, damage)) {
                float knockback = (float) player.getAttributeValue(Attributes.ATTACK_KNOCKBACK) + EnchantmentHelper.modifyKnockback(level, weapon, next, source, 0.0F);
                if (knockback > 0.0F) {
                    next.knockback(knockback * 0.5F, Mth.sin(player.getYRot() * Mth.DEG_TO_RAD), -Mth.cos(player.getYRot() * Mth.DEG_TO_RAD));
                }
                EnchantmentHelper.doPostAttackEffects(level, next, source);
            }
            Vec3 from = new Vec3(last.getX(), last.getY() + player.getRandom().nextDouble() * last.getEyeHeight(), last.getZ());
            Vec3 to = new Vec3(next.getX(), next.getY() + player.getRandom().nextDouble() * next.getEyeHeight(), next.getZ());
            Effects.arcBolt(level, from).to(to).color(BOLT_COLOUR).width(BOLT_WIDTH).send();
            level.playSound(null, next.getX(), next.getY(), next.getZ(), TTSounds.ZAP.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
            pulses++;
            last = next;
        }
    }
}
