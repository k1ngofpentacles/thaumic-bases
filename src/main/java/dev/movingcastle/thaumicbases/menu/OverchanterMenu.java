package dev.movingcastle.thaumicbases.menu;

import dev.movingcastle.thaumicbases.machine.Overchanting;
import dev.movingcastle.thaumicbases.registry.TBBlocks;
import dev.movingcastle.thaumicbases.registry.TBMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Overchanting Table's menu ({@code ContainerOverchanter}): one slot at (80, 18) that takes one item carrying enchantments, then the player's inventory.
 * The original's shift-click did nothing; here it moves the item between the slot and the inventory (design section 1).
 */
public class OverchanterMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerLevelAccess access;

    public OverchanterMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, new SimpleContainer(1), buf.readBlockPos());
    }

    public OverchanterMenu(int id, Inventory inventory, Container container, BlockPos pos) {
        super(TBMenus.OVERCHANTER.get(), id);
        this.container = container;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        addSlot(new Slot(container, 0, 80, 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !Overchanting.enchantments(stack).isEmpty();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 49 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 107));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, TBBlocks.OVERCHANTER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack in = slot.getItem();
        ItemStack copy = in.copy();
        boolean moved = index == 0 ? moveItemStackTo(in, 1, slots.size(), true)
                : !Overchanting.enchantments(in).isEmpty() && moveItemStackTo(in, 0, 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (in.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }
}
