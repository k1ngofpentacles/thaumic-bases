package dev.movingcastle.thaumicbases.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The Pestle and Mortar (adapted from Thaumic Bases' {@code ItemMortarAndPestle}, CC BY-SA 4.0, Modbder): durability 256, stack
 * size 1, comes back from a crafting grid with one more damage and is gone when that breaks it; cannot be repaired.
 */
public class MortarItem extends Item {
    public static final int DURABILITY = 256;

    public MortarItem(Properties properties) {
        super(properties.durability(DURABILITY));
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return stack.getDamageValue() + 1 < stack.getMaxDamage();
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        if (!hasCraftingRemainingItem(stack)) {
            return ItemStack.EMPTY;
        }
        ItemStack next = new ItemStack(this);
        next.set(DataComponents.DAMAGE, stack.getDamageValue() + 1);
        return next;
    }

    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }
}
