package com.towerofentropy.client.ui;

import com.towerofentropy.inventory.QuickCraftMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;
import static com.towerofentropy.client.ui.ArcaneTheme.*;

/** Tab 3: Craft screen backed by {@link QuickCraftMenu} (2x2 away from table, 3x3 near Crafting Table) + JEI-style QuickCraftPanel. */
public final class QuickCraftScreen extends AbstractContainerScreen<QuickCraftMenu> {
    private final QuickCraftPanel panel = new QuickCraftPanel();
    private int sideWidth;

    public QuickCraftScreen(QuickCraftMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 186;
        this.imageHeight = 186;
    }

    @Override
    protected void init() {
        font = ArcaneFont.get();
        this.sideWidth = Math.min(168, Math.max(120, width / 3));
        int totalW = this.imageWidth + 6 + this.sideWidth;
        this.leftPos = Math.max(8, (this.width - totalW) / 2);
        this.topPos = Math.max(CharacterTabs.BAR_HEIGHT + 8, (this.height - this.imageHeight) / 2 + 8);
        var search = panel.init(this.leftPos + this.imageWidth + 6, this.topPos, this.sideWidth, this.imageHeight, menu.gridSize, font);
        addRenderableWidget(search);
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        ArcaneGraphics.panel(gui, leftPos, topPos, imageWidth, imageHeight, 1);
        for (var slot : menu.slots) {
            ArcaneGraphics.sunkenSlot(gui, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18, false, 1);
        }
        Component modeLabel = Component.translatable(menu.gridSize == 3 ? "toe.craft.mode_3x3" : "toe.craft.mode_2x2");
        gui.drawString(font, modeLabel, leftPos + 12, topPos + 10, GOLD, false);
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        // Rendered cleanly in renderBg
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        int totalW = this.imageWidth + 6 + this.sideWidth;
        CharacterTabs.renderBar(gui, this, CharacterTabs.Tab.CRAFT, leftPos, topPos, totalW, mouseX, mouseY);
        super.render(gui, mouseX, mouseY, partialTick);
        panel.render(gui, font, mouseX, mouseY);
        renderTooltip(gui, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int totalW = this.imageWidth + 6 + this.sideWidth;
        if (CharacterTabs.handleClick(this, CharacterTabs.Tab.CRAFT, leftPos, topPos, totalW, mx, my, button)) return true;
        if (panel.mouseClicked(mx, my, button)) return true;
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (panel.mouseScrolled(mx, my, delta)) return true;
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mod) {
        if (key == GLFW.GLFW_KEY_ESCAPE && panel.clearSearchFocus()) return true;
        return super.keyPressed(key, scan, mod);
    }
}
