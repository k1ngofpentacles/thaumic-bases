package dev.movingcastle.thaumicbases.api;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Anything a smoking pipe can burn (public API, B1). The original's interface passed the item's damage value; here the
 * stack itself is passed. Called on the server only; the pipe consumes one item of the stack afterwards.
 */
public interface ITobacco {
    void performTobaccoEffect(Player smoker, ItemStack tobacco, boolean silverwood);
}
