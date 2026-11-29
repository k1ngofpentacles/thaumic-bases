package dev.movingcastle.thaumicbases.menu;

import dev.movingcastle.thaumicbases.item.RevolverItem;
import dev.movingcastle.thaumicbases.registry.TBMenus;
import dev.movingcastle.thaumicbases.revolver.Revolvers;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The revolver's jar menu ({@code ContainerRevolver}): one slot at (80, 32) that takes a host jar holding aversio, the player's inventory below it
 * (menu slots 1 to 27, hotbar 28 to 36), and the slot of the revolver itself locked. The jar goes back into the revolver's component when the menu
 * closes; the menu stays valid only while the revolver is still in that hotbar slot (the original closed its screen when the held slot emptied).
 */
public class RevolverMenu extends AbstractContainerMenu {
    public static final int JAR_SLOT = 0;
    /** Menu slot of the first hotbar slot. */
    public static final int HOTBAR_START = 28;
    private static final int PLAYER_END = 37;

    private final Container jar = new SimpleContainer(1);
    private final Inventory inventory;
    private final int selected;

    /** {@code selected} is the hotbar slot (0 to 8) the revolver is in. */
    public RevolverMenu(int id, Inventory inventory, int selected) {
        super(TBMenus.REVOLVER.get(), id);
        this.inventory = inventory;
        this.selected = selected;
        this.addSlot(new Slot(this.jar, 0, 80, 32) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return RevolverItem.isAmmoJar(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(col == selected ? new LockedSlot(inventory, col, 8 + col * 18, 142) : new Slot(inventory, col, 8 + col * 18, 142));
        }
        ItemStack revolver = inventory.getItem(selected);
        if (revolver.getItem() instanceof RevolverItem) {
            this.jar.setItem(0, Revolvers.jar(revolver).copy());
        }
    }

    public static MenuType<RevolverMenu> type() {
        return TBMenus.REVOLVER.get();
    }

    /** The hotbar slot the revolver is in. */
    public int selected() {
        return this.selected;
    }

    /** The menu index of the locked slot. */
    public int blockedSlot() {
        return HOTBAR_START + this.selected;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getInventory().getItem(this.selected).getItem() instanceof RevolverItem;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index == this.blockedSlot() || index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack in = slot.getItem();
        ItemStack copy = in.copy();
        if (index == JAR_SLOT) {
            if (!this.moveItemStackTo(in, 1, PLAYER_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!RevolverItem.isAmmoJar(in) || !this.moveItemStackTo(in, JAR_SLOT, JAR_SLOT + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (in.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    /** Writes the jar back into the revolver (the original: the {@code jar} tag); a revolver that has left its slot gives the jar to the player. */
    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide) {
            return;
        }
        ItemStack jar = this.jar.removeItemNoUpdate(0);
        ItemStack revolver = player.getInventory().getItem(this.selected);
        if (revolver.getItem() instanceof RevolverItem) {
            Revolvers.setJar(revolver, jar);
            player.getInventory().setChanged();
        } else if (!jar.isEmpty()) {
            player.getInventory().placeItemBackInInventory(jar);
        }
    }

    /** The revolver's own hotbar slot: nothing is taken from it or put into it while the menu is open. */
    private static final class LockedSlot extends Slot {
        private LockedSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }
}
