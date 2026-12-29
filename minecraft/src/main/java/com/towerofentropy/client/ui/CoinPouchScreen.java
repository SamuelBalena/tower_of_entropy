package com.towerofentropy.client.ui;

import com.towerofentropy.inventory.CoinPouchItem;
import com.towerofentropy.inventory.CoinPouchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

public final class CoinPouchScreen extends AbstractContainerScreen<CoinPouchMenu> {
    public CoinPouchScreen(CoinPouchMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 212;
        this.imageHeight = 18 + menu.rows * 18 + 14 + 76 + 8;
        this.inventoryLabelY = 18 + menu.rows * 18 + 4;
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        ArcaneGraphics art = new ArcaneGraphics(gui, 1.0f);
        art.panel(leftPos, topPos, imageWidth, imageHeight);
        // Storage slots
        for (int r = 0; r < menu.rows; r++) {
            for (int c = 0; c < 9; c++) {
                ArcaneGraphics.sunkenSlot(gui, leftPos + 7 + c * 18, topPos + 17 + r * 18, 18, 18, false, 1.0f);
            }
        }
        // Dedicated upgrade slot
        ArcaneGraphics.sunkenSlot(gui, leftPos + 179, topPos + 17, 18, 18, true, 1.0f);
        Item next = CoinPouchItem.upgradeMaterial(menu.tier);
        String label = next != null ? "Up" : "Max";
        art.centered(label, leftPos + 188, topPos + 40, next != null ? GOLD : MUTED);
        // Player inventory slots
        int invY = topPos + 18 + menu.rows * 18 + 14;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                ArcaneGraphics.sunkenSlot(gui, leftPos + 7 + c * 18, invY - 1 + r * 18, 18, 18, false, 1.0f);
            }
        }
        int hotbarY = invY + 58;
        for (int c = 0; c < 9; c++) {
            ArcaneGraphics.sunkenSlot(gui, leftPos + 7 + c * 18, hotbarY - 1, 18, 18, false, 1.0f);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        gui.drawString(this.font, this.title, 8, 6, IVORY, false);
        gui.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, MUTED, false);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gui);
        super.render(gui, mouseX, mouseY, partialTick);
        this.renderTooltip(gui, mouseX, mouseY);
    }
}
