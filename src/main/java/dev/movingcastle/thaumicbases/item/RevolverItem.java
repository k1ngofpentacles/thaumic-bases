package dev.movingcastle.thaumicbases.item;

import com.leclowndu93150.thaumaturge.api.aspect.AspectComponents;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaList;
import com.leclowndu93150.thaumaturge.api.items.IWarpingGear;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.entity.RevolverBullet;
import dev.movingcastle.thaumicbases.registry.TBSounds;
import dev.movingcastle.thaumicbases.revolver.BulletTrace;
import dev.movingcastle.thaumicbases.revolver.RevolverAmmo;
import dev.movingcastle.thaumicbases.revolver.RevolverUpgrade;
import dev.movingcastle.thaumicbases.revolver.Revolvers;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/**
 * Thaumaturge's Revolver ({@code ItemRevolver}, Thaumic Bases 1.3.1710.4; design {@code tb-b9-design.md} sections 1 to 3). 1561 uses, rare, melee
 * 5 + 2 per Heavy level (2 uses a hit). Right-click shoots (a bullet, or the Primal ray), or, with no shots left, reloads from the jar inside it
 * (one point of aversio: {@link RevolverAmmo}), or clicks. The state lives in data components ({@link Revolvers}). Void upgrades repair it and warp
 * the holder. Sneaking and attacking opens the jar menu (client key hook, {@code OpenRevolverPayload}).
 */
@EventBusSubscriber(modid = ThaumicBases.MODID)
public final class RevolverItem extends Item implements IWarpingGear {
    public static final int DURABILITY = 1561;
    /** The melee attack-damage modifier before Heavy (the original's 5, added to the player's own 1). */
    public static final double MELEE_DAMAGE = 5.0D;
    public static final double MELEE_PER_HEAVY = 2.0D;
    /** The sounds' loudness and pitches (the original's: shot 3.0 and 1.0, click and reload 3.0 and 2.0). */
    public static final float VOLUME = 3.0F;
    public static final float SHOT_PITCH = 1.0F;
    public static final float CLICK_PITCH = 2.0F;
    public static final float RELOAD_PITCH = 2.0F;

    public static ItemAttributeModifiers attributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, MELEE_DAMAGE, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    public RevolverItem(Properties properties) {
        super(properties.durability(DURABILITY).rarity(net.minecraft.world.item.Rarity.RARE).attributes(attributes()));
    }

    /** Heavy: melee damage {@code 5 + 2 per level}. */
    @SubscribeEvent
    public static void heavy(ItemAttributeModifierEvent event) {
        if (event.getItemStack().getItem() instanceof RevolverItem) {
            int level = Revolvers.level(event.getItemStack(), RevolverUpgrade.HEAVY);
            if (level > 0) {
                event.replaceModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                        MELEE_DAMAGE + MELEE_PER_HEAVY * level, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            }
        }
    }

    /** A jar the revolver takes: a host jar (normal or void) holding aversio. */
    public static boolean isAmmoJar(ItemStack jar) {
        if (!jar.is(TTItems.JAR_NORMAL.get()) && !jar.is(TTItems.JAR_VOID.get())) {
            return false;
        }
        EssentiaList contents = jar.get(TTDataComponents.ESSENTIA_CONTENTS.get());
        if (contents == null) {
            return false;
        }
        for (AspectInstance instance : contents.contents().entries()) {
            if (instance.amount() > 0 && instance.aspect().is(TTAspects.AVERSIO)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(2, attacker, EquipmentSlot.MAINHAND);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            if (Revolvers.shots(stack) > 0) {
                fire(server, player, hand, stack);
            } else if (!reload(server, player, stack)) {
                sound(server, player, TBSounds.REVOLVER_CLICK.get(), CLICK_PITCH);
            }
        }
        // consume, not success: a shot must not play the arm swing, which reads as a melee chop (the recoil is drawn by the client instead)
        return InteractionResultHolder.consume(stack);
    }

    private static void sound(ServerLevel level, Player player, SoundEvent event, float pitch) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS, VOLUME, pitch);
    }

    /** One shot: the bullet (or the Primal ray), a use of durability, the shot sound, the barrel a step round, one shot fewer. */
    public static void fire(ServerLevel level, Player player, InteractionHand hand, ItemStack stack) {
        Map<RevolverUpgrade, Integer> upgrades = Revolvers.upgrades(stack);
        if (upgrades.containsKey(RevolverUpgrade.PRIMAL)) {
            BulletTrace.primal(level, player, upgrades, player.getEyePosition(), player.getLookAngle());
        } else {
            level.addFreshEntity(new RevolverBullet(level, player, upgrades));
        }
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        if (stack.isEmpty()) {
            return;
        }
        sound(level, player, TBSounds.REVOLVER_SHOT.get(), SHOT_PITCH);
        Revolvers.turnBarrel(stack);
        Revolvers.setShots(stack, Revolvers.shots(stack) - 1);
    }

    /**
     * Loads the revolver from its jar when the jar holds enough aversio ({@link RevolverAmmo#reload}); a jar drained to nothing becomes an empty
     * jar of the same kind. Returns whether it reloaded.
     */
    public static boolean reload(ServerLevel level, Player player, ItemStack stack) {
        ItemStack jar = Revolvers.jar(stack);
        if (jar.isEmpty()) {
            return false;
        }
        EssentiaList contents = jar.get(TTDataComponents.ESSENTIA_CONTENTS.get());
        Holder<IAspect> aversio = Aspects.resolve(level, TTAspects.AVERSIO);
        RevolverAmmo.Reload cost = RevolverAmmo.reload(Revolvers.upgrades(stack));
        if (contents == null || aversio == null || contents.contents().amountOf(aversio) < cost.points()) {
            return false;
        }
        AspectList left = contents.contents().remove(aversio, cost.points());
        ItemStack next = jar.copy();
        if (left.isEmpty()) {
            next.remove(TTDataComponents.ESSENTIA_CONTENTS.get());
        } else {
            next.set(TTDataComponents.ESSENTIA_CONTENTS.get(), new EssentiaList(left));
        }
        Revolvers.setJar(stack, next);
        Revolvers.setShots(stack, cost.shots());
        sound(level, player, TBSounds.REVOLVER_RELOAD.get(), RELOAD_PITCH);
        return true;
    }

    /** Void: one use back for each tick of the first {@code level} of every 100 (the original's {@code ticksExisted % 100 / level == 0}). */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!level.isClientSide && entity.tickCount % 100 < 3 && stack.isDamaged() && entity instanceof LivingEntity) {
            int void_ = Revolvers.level(stack, RevolverUpgrade.VOID);
            if (void_ > 0 && entity.tickCount % 100 / void_ == 0) {
                stack.setDamageValue(stack.getDamageValue() - 1);
            }
        }
    }

    @Override
    public int warp(ItemStack stack, LivingEntity wearer) {
        return Revolvers.level(stack, RevolverUpgrade.VOID);
    }

    /** A shot, a reload or a new upgrade must not make the hand dip: only a different item does. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        EssentiaList contents = Revolvers.jar(stack).get(TTDataComponents.ESSENTIA_CONTENTS.get());
        if (contents != null) {
            for (AspectInstance instance : contents.contents().entries()) {
                lines.add(Component.empty().append(AspectComponents.name(instance.aspect())).append(" x " + instance.amount()));
            }
        }
        int shots = Revolvers.shots(stack);
        if (shots > 0) {
            lines.add(Component.translatable("item.thaumicbases.revolver.shots", shots).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        for (Map.Entry<RevolverUpgrade, Integer> e : Revolvers.upgrades(stack).entrySet()) {
            lines.add(Component.translatable(e.getKey().nameKey()).append(" ").append(Component.translatable("enchantment.level." + e.getValue())));
        }
    }
}
