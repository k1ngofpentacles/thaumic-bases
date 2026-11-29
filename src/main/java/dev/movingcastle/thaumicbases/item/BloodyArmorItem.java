package dev.movingcastle.thaumicbases.item;

import com.leclowndu93150.thaumaturge.api.items.IVisDiscountGear;
import dev.movingcastle.thaumicbases.ThaumicBases;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Bloody Thaumaturge's Robe, Leggings and Boots ({@code ItemBloodyArmor}, Thaumic Bases 1.3.1710.4; no helmet). Vis discount 4/3/2 percent
 * ({@code {5,4,3,2}[type]}), and one attribute each: the robe +20 percent maximum health, the leggings +0.5 knockback resistance (the original's
 * multiplier on a base of zero did nothing; fixed under D3), the boots +10 percent movement speed.
 */
public final class BloodyArmorItem extends ArmorItem implements IVisDiscountGear {
    private ItemAttributeModifiers modifiers;

    public BloodyArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    /** Vis discount in percent: robe 4, leggings 3, boots 2. */
    public static int visDiscount(Type type) {
        return switch (type) {
            case CHESTPLATE -> 4;
            case LEGGINGS -> 3;
            case BOOTS -> 2;
            default -> 0;
        };
    }

    @Override
    public int getVisDiscount(ItemStack stack) {
        return visDiscount(getType());
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        if (modifiers == null) {
            ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
            for (ItemAttributeModifiers.Entry e : super.getDefaultAttributeModifiers().modifiers()) {
                builder.add(e.attribute(), e.modifier(), e.slot());
            }
            EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(getType().getSlot());
            switch (getType()) {
                case CHESTPLATE -> extra(builder, Attributes.MAX_HEALTH, "max_health", 0.2D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, slot);
                case LEGGINGS -> extra(builder, Attributes.KNOCKBACK_RESISTANCE, "knockback", 0.5D, AttributeModifier.Operation.ADD_VALUE, slot);
                case BOOTS -> extra(builder, Attributes.MOVEMENT_SPEED, "move_speed", 0.1D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, slot);
                default -> {
                }
            }
            modifiers = builder.build();
        }
        return modifiers;
    }

    private static void extra(ItemAttributeModifiers.Builder builder, Holder<Attribute> attribute, String name, double amount,
            AttributeModifier.Operation operation, EquipmentSlotGroup slot) {
        builder.add(attribute, new AttributeModifier(ThaumicBases.id("bloody_" + name), amount, operation), slot);
    }
}
