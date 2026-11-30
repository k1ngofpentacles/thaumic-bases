package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.menu.OverchanterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The Overchanting Table's screen. The original had no GUI art of its own (a plain DummyCore panel), so this is vanilla's: the one-row chest layout of
 * {@code generic_54.png} (header and one slot row, then the player inventory), with the eight slot frames of the row that the table does not use painted
 * over in the panel colour, so only the centre frame (the slot at x 80) remains.
 */
public class OverchanterScreen extends AbstractContainerScreen<OverchanterMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int ROWS = 1;
    private static final int PANEL = 0xFFC6C6C6;

    public OverchanterScreen(OverchanterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 114 + ROWS * 18;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        graphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, ROWS * 18 + 17);
        graphics.blit(TEXTURE, x, y + ROWS * 18 + 17, 0, 126, this.imageWidth, 96);
        for (int column = 0; column < 9; column++) {
            if (column != 4) {
                graphics.fill(x + 7 + column * 18, y + 17, x + 7 + column * 18 + 18, y + 17 + 18, PANEL);
            }
        }
    }
}
