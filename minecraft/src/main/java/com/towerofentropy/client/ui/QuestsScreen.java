package com.towerofentropy.client.ui;

import com.towerofentropy.client.TowerRunClient;
import com.towerofentropy.dimensions.TowerRunRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import static com.towerofentropy.client.ui.ArcaneTheme.*;

/** Tab 6: Quests screen (separated from Titles): real Dungeon Quest tracker + Character Quests container. */
public final class QuestsScreen extends Screen {
    private int left, top, panelW, panelH;

    public QuestsScreen() {
        super(Component.translatable("toe.tab.quests"));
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
        CharacterTabs.renderBar(gui, this, CharacterTabs.Tab.QUESTS, left, top, panelW, mouseX, mouseY);
        ArcaneGraphics.panel(gui, left, top, panelW, panelH, 1);

        int x = left + 14;
        int y = top + 12;
        gui.drawString(font, Component.translatable("toe.quests.dungeon_section"), x, y, GOLD, false);
        y += 14;

        if (TowerRunClient.activeInTower()) {
            var st = TowerRunClient.state();
            var spec = TowerRunRules.specForTier(st.tier());
            gui.drawString(font, Component.translatable("toe.quests.dungeon_kills", st.kills(), st.target()), x + 6, y, IVORY, false);
            y += 12;
            gui.drawString(font, Component.literal(spec.bonusLabel()), x + 6, y, MUTED, false);
            y += 12;
            String bossStatus = st.bossDefeated()
                    ? Component.translatable("toe.quests.boss_defeated").getString()
                    : Component.translatable("toe.quests.boss_alive").getString();
            gui.drawString(font, bossStatus, x + 6, y, st.bossDefeated() ? 0xFF66FF88 : 0xFFFFD866, false);
        } else {
            gui.drawString(font, Component.translatable("toe.quests.no_dungeon"), x + 6, y, MUTED, false);
        }

        y = top + panelH / 2;
        gui.drawString(font, Component.translatable("toe.quests.character_section"), x, y, GOLD, false);
        y += 14;
        gui.drawString(font, Component.translatable("toe.quests.no_story"), x + 6, y, MUTED, false);

        super.render(gui, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (CharacterTabs.handleClick(this, CharacterTabs.Tab.QUESTS, left, top, panelW, mx, my, button)) return true;
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean isPauseScreen() { return false; }
}
