package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.block.TBAnvilBlock;
import dev.movingcastle.thaumicbases.menu.TBAnvilMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;

/**
 * The anvil screen of the Thaumium and Void Anvils (D6): vanilla's {@link AnvilScreen} (its texture and name field), whose cost line is redrawn
 * because vanilla's shows "Too Expensive" from level 40 on. This one uses the anvil kind's own cutoff (60 for the thaumium anvil, none for the void).
 */
public class TBAnvilScreen extends AnvilScreen {
    private static final Component TOO_EXPENSIVE = Component.translatable("container.repair.expensive");
    private final TBAnvilBlock.Kind kind;

    public TBAnvilScreen(AnvilMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.kind = ((TBAnvilMenu) menu).kind();
    }

    /** The title, the inventory label and the cost line (vanilla's {@code AnvilScreen.renderLabels} with the kind's cutoff in place of 40). */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 4210752, false);
        int cost = this.menu.getCost();
        if (cost > 0) {
            int colour = 8453920;
            Component text;
            if (kind.cap > 0 && cost >= kind.cap && !this.minecraft.player.getAbilities().instabuild) {
                text = TOO_EXPENSIVE;
                colour = 16736352;
            } else if (!this.menu.getSlot(2).hasItem()) {
                text = null;
            } else {
                text = Component.translatable("container.repair.cost", cost);
                if (!this.menu.getSlot(2).mayPickup(this.minecraft.player)) {
                    colour = 16736352;
                }
            }
            if (text != null) {
                int x = this.imageWidth - 8 - this.font.width(text) - 2;
                graphics.fill(x - 2, 67, this.imageWidth - 8, 79, 1325400064);
                graphics.drawString(this.font, text, x, 69, colour);
            }
        }
    }
}
