package dev.movingcastle.thaumicbases.item;

import net.minecraft.world.entity.Entity;
import com.leclowndu93150.thaumaturge.api.items.IWarpingGear;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;

/**
 * Void Shears ({@code ItemVoidShears}, Thaumic Bases 1.3.1710.4): shears of 184 uses that mend themselves, one use per 20 ticks in any slot of a
 * living holder (the host's {@code VoidGearItem} pattern). Warp 1 ({@link IWarpingGear}).
 */
public final class VoidShearsItem extends ShearsItem implements IWarpingGear {
    public VoidShearsItem(Properties properties) {
        super(properties);
    }

    @Override
    public int warp(ItemStack stack, LivingEntity wearer) {
        return 1;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        VoidFlintAndSteelItem.selfRepair(stack, level, entity);
    }
}
