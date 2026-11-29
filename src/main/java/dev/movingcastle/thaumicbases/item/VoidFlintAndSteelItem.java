package dev.movingcastle.thaumicbases.item;

import net.minecraft.world.entity.Entity;
import com.leclowndu93150.thaumaturge.api.items.IWarpingGear;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Void Flint and Steel ({@code ItemVoidFlintAndSteel}, Thaumic Bases 1.3.1710.4): 184 uses that mend themselves, one use per 20 ticks in any slot
 * of a living holder (the host's {@code VoidGearItem} pattern). Warp 1 ({@link IWarpingGear}).
 */
public final class VoidFlintAndSteelItem extends FlintAndSteelItem implements IWarpingGear {
    public static final int REPAIR_INTERVAL = 20;

    public VoidFlintAndSteelItem(Properties properties) {
        super(properties);
    }

    @Override
    public int warp(ItemStack stack, LivingEntity wearer) {
        return 1;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        selfRepair(stack, level, entity);
    }

    /** One use back every {@link #REPAIR_INTERVAL} ticks while damaged (server side), for any living holder. */
    static void selfRepair(ItemStack stack, Level level, Entity entity) {
        if (!level.isClientSide && stack.isDamaged() && entity instanceof LivingEntity && entity.tickCount % REPAIR_INTERVAL == 0) {
            stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }
}
