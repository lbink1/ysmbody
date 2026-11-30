package com.example.ysmbody.client;

import com.example.ysmbody.menu.BodyShellMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class BodyShellScreen extends AbstractContainerScreen<BodyShellMenu> {
    public BodyShellScreen(BodyShellMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 114;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xEE1E222D);
        graphics.renderOutline(x, y, imageWidth, imageHeight, 0xFF7B88A8);

        // Draw Body Shell Slot border
        graphics.fill(x + 79, y + 31, x + 97, y + 49, 0xFF3A4258);
        graphics.drawCenteredString(this.font, "§b放入/取出躯壳", x + 88, y + 18, 0xFFFFFF);

        // Draw 9 Hotbar Slot backgrounds
        for (int col = 0; col < 9; col++) {
            int sx = x + 7 + col * 18;
            int sy = y + 83;
            graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF2D3344);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
