package com.example.ysmbody.client;

import com.example.ysmbody.data.YsmModelScanner;
import com.example.ysmbody.network.PurchaseBodyPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Map;

public class YsmShopScreen extends Screen {
    private final int currentPrice;
    private final Map<String, String> purchasedOwners;
    private final List<YsmModelScanner.ModelEntry> models;
    private int scrollOffset = 0;

    public YsmShopScreen(int currentPrice, Map<String, String> purchasedOwners) {
        super(Component.translatable("gui.ysmbody.shop_title"));
        this.currentPrice = currentPrice;
        this.purchasedOwners = purchasedOwners;
        this.models = YsmModelScanner.scanAvailableModels();
    }

    @Override
    protected void init() {
        super.init();
        rebuildButtons();
    }

    private void rebuildButtons() {
        this.clearWidgets();
        int panelWidth = 300;
        int left = (this.width - panelWidth) / 2;
        int startY = 48;
        int rowHeight = 26;
        int maxRows = Math.max(1, (this.height - 90) / rowHeight);

        for (int i = 0; i < maxRows && (i + scrollOffset) < models.size(); i++) {
            YsmModelScanner.ModelEntry entry = models.get(i + scrollOffset);
            int y = startY + i * rowHeight;
            boolean bought = purchasedOwners.containsKey(entry.id());
            String owner = purchasedOwners.getOrDefault(entry.id(), "");

            Component btnLabel = bought
                    ? Component.literal("§c" + owner + " 已购买此身体")
                    : Component.literal("§a购买 (" + currentPrice + " 绿宝石)");

            Button btn = Button.builder(btnLabel, b -> {
                if (!bought) {
                    PacketDistributor.sendToServer(new PurchaseBodyPayload(entry.id(), entry.displayName()));
                }
            }).bounds(left + panelWidth - 135, y, 130, 20).build();
            btn.active = !bought;
            this.addRenderableWidget(btn);
        }

        if (scrollOffset > 0) {
            this.addRenderableWidget(Button.builder(Component.literal("▲ 上一页"), b -> {
                scrollOffset = Math.max(0, scrollOffset - 1);
                rebuildButtons();
            }).bounds(left, this.height - 32, 80, 20).build());
        }

        if (scrollOffset + maxRows < models.size()) {
            this.addRenderableWidget(Button.builder(Component.literal("▼ 下一页"), b -> {
                scrollOffset++;
                rebuildButtons();
            }).bounds(left + panelWidth - 80, this.height - 32, 80, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelWidth = 300;
        int left = (this.width - panelWidth) / 2;

        graphics.fill(left - 8, 14, left + panelWidth + 8, this.height - 8, 0xCC141824);
        graphics.drawCenteredString(this.font, "§d§lYSM 灵魂躯壳商店 §7(全局唯一买断制)", this.width / 2, 20, 0xFFFFFF);
        graphics.drawCenteredString(this.font, "§e当前身体价格: §a" + currentPrice + " 绿宝石 §7| 已售出: " + purchasedOwners.size() + " 具", this.width / 2, 33, 0xFFFF55);

        int startY = 48;
        int rowHeight = 26;
        int maxRows = Math.max(1, (this.height - 90) / rowHeight);

        for (int i = 0; i < maxRows && (i + scrollOffset) < models.size(); i++) {
            YsmModelScanner.ModelEntry entry = models.get(i + scrollOffset);
            int y = startY + i * rowHeight;
            graphics.fill(left, y - 2, left + panelWidth, y + 22, 0x662A3042);
            graphics.drawString(this.font, "§f" + entry.displayName(), left + 6, y + 6, 0xFFFFFF);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
