package dev.movingcastle.thaumicbases.api.bracelet;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * A stance's own cast ({@link BraceletStance#override}): replaces the channel, stance, volley and instant branches of
 * {@code BraceletCasting} after the caster, focus, {@link BraceletStance#allow}, gate and cooldown checks have passed. Each method returns
 * whether it handled the call; a handled call skips the default branches. Server only.
 */
public interface BraceletStanceCast {
    /** The cast key went down. Return true when handled (even if the cast was refused and nothing was spent). */
    boolean press(ServerPlayer player, ItemStack bracelet, ItemStack focus);

    /**
     * Every server tick while the cast key is held and {@link #holding} was true after the press. Return false to end the hold (the
     * default hold bookkeeping is cleared); true to keep it.
     */
    boolean tick(ServerPlayer player, ItemStack bracelet, ItemStack focus, int usedTicks);

    /** The cast key came up after a held press. Return true when handled. */
    boolean release(ServerPlayer player, ItemStack bracelet, ItemStack focus, int usedTicks);

    /** Whether this press started something that needs {@link #tick} and {@link #release} (a channel). */
    default boolean holding(ServerPlayer player) {
        return false;
    }
}
