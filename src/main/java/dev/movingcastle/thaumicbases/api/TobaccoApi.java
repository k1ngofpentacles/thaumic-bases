package dev.movingcastle.thaumicbases.api;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Public API (B1): finding and burning tobacco. Nothing else in this mod is API. */
public final class TobaccoApi {
    private TobaccoApi() {
    }

    /** The first stack, by slot index, whose item is an {@link ITobacco}; {@link ItemStack#EMPTY} when there is none. */
    public static ItemStack findTobacco(Player player) {
        int size = player.getInventory().getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof ITobacco) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Applies the tobacco's effect to the smoker (server side only; nothing happens on the client). The stack is not consumed. */
    public static void smoke(Player smoker, ItemStack tobacco, boolean silverwood) {
        if (smoker.level().isClientSide() || !(tobacco.getItem() instanceof ITobacco t)) {
            return;
        }
        t.performTobaccoEffect(smoker, tobacco, silverwood);
    }
}
