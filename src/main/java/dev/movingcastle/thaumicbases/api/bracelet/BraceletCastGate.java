package dev.movingcastle.thaumicbases.api.bracelet;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Asked on the cast key's press, after the stance's {@link BraceletStance#allow} and before the cooldown check. Returning
 * false refuses the cast; the gate shows its own message.
 */
@FunctionalInterface
public interface BraceletCastGate {
    boolean allow(ServerPlayer player, ItemStack bracelet, ItemStack focus, boolean stance);
}
