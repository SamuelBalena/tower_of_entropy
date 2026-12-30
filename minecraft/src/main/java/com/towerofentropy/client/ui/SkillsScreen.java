package com.towerofentropy.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import static com.towerofentropy.client.ui.ArcaneTheme.*;

/** Tab 5: Clean arcane skeleton for the upcoming Skills system (Active + Passive reserved slots). */
public final class SkillsScreen extends Screen {
    private int left, top, panelW, panelH;

    public SkillsScreen() {
        super(Component.translatable("toe.tab.skills"));
    }

    @Override
    protected void init() {
        font = ArcaneFont.get();
        panelW = CharacterTabs.panelWidth(width);
        panelH = CharacterTabs.panelHeight(height);
        left = (width - panelW) / 2;
        top = Math.max(CharacterTabs.BAR_HEIGHT + 8, (height - panelH) / 2 + 8);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        CharacterTabs.renderBar(gui, this, CharacterTabs.Tab.SKILLS, left, top, panelW, mouseX, mouseY);
        ArcaneGraphics.panel(gui, left, top, panelW, panelH, 1);

        ArcaneSkin.centerText(gui, font, Component.translatable("toe.skills.title"), left + panelW / 2, top + 12, GOLD);
        ArcaneSkin.centerText(gui, font, Component.translatable("toe.skills.coming_soon"), left + panelW / 2, top + 28, MUTED);

        int half = (panelW - 30) / 2;
        int leftCol = left + 12;
        int rightCol = leftCol + half + 6;
        int boxY = top + 48;

        gui.drawString(font, Component.translatable("toe.skills.active"), leftCol, boxY, GOLD, false);
        for (int i = 0; i < 4; i++) {
            ArcaneGraphics.sunkenSlot(gui, leftCol + i * 26, boxY + 14, 22, 22, false, 1);
        }

        gui.drawString(font, Component.translatable("toe.skills.passive"), rightCol, boxY, GOLD, false);
        for (int i = 0; i < 4; i++) {
            ArcaneGraphics.sunkenSlot(gui, rightCol + i * 26, boxY + 14, 22, 22, false, 1);
        }

        super.render(gui, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (CharacterTabs.handleClick(this, CharacterTabs.Tab.SKILLS, left, top, panelW, mx, my, button)) return true;
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean isPauseScreen() { return false; }
}
