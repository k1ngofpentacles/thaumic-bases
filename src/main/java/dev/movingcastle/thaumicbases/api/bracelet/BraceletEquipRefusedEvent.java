package dev.movingcastle.thaumicbases.api.bracelet;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

/**
 * Posted on {@code NeoForge.EVENT_BUS} (server) after a bracelet put in the off hand was sent back to the inventory because one is
 * already worn in the Curios bracelet slot. A bare hook: a look or sound cue can hang on it.
 */
public class BraceletEquipRefusedEvent extends Event {
    private final Player player;
    private final ItemStack bracelet;

    public BraceletEquipRefusedEvent(Player player, ItemStack bracelet) {
        this.player = player;
        this.bracelet = bracelet;
    }

    public Player player() {
        return this.player;
    }

    /** The bracelet that was refused (it is in the inventory or on the ground by now). */
    public ItemStack bracelet() {
        return this.bracelet;
    }
}
