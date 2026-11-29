package dev.movingcastle.thaumicbases.client;

import dev.movingcastle.thaumicbases.ThaumicBases;
import dev.movingcastle.thaumicbases.menu.RevolverMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The revolver's jar screen ({@code GuiRevolver}) on the original's {@code textures/gui/revolver.png} (1.3.1710.4, 176 x 166 of a 256 sheet): the
 * background, the one jar slot, and over the revolver's own hotbar slot the 16 x 16 mark the sheet keeps at (240, 0).
 */
public class RevolverScreen extends AbstractContainerScreen<RevolverMenu> {
    private static final ResourceLocation TEXTURE = ThaumicBases.id("textures/gui/revolver.png");

    public RevolverScreen(RevolverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    /** No title or inventory label (the original drew none); the locked slot's mark goes on top of the items. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F);
        graphics.blit(TEXTURE, 8 + this.menu.selected() * 18, 142, 240, 0, 16, 16);
        graphics.pose().popPose();
    }
}
