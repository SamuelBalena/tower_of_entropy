package com.towerofentropy.client.ui;

import com.towerofentropy.rpg.CharacterUiNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/**
 * Reusable 7-tab top navigation bar shared across all Character UI screens.
 * Exact order: Status | Inventário | Craft | Atributos | Habilidades | Missões | Títulos.
 */
public final class CharacterTabs {
    public enum Tab {
        STATUS("toe.tab.status"),
        INVENTORY("toe.tab.inventory"),
        CRAFT("toe.tab.craft"),
        ATTRIBUTES("toe.tab.attributes"),
        SKILLS("toe.tab.skills"),
        QUESTS("toe.tab.quests"),
        TITLES("toe.tab.titles");

        public final String langKey;
        Tab(String langKey) { this.langKey = langKey; }
    }

    public static final int BAR_HEIGHT = 18;
    private CharacterTabs() {}

    /** Computes a clean ~60% (max ~70%) window width safe at 1280x720 and all GUI scales. */
    public static int panelWidth(int screenWidth) {
        return Math.min(screenWidth - 24, Math.max(340, (int) (screenWidth * 0.64f)));
    }

    public static int panelHeight(int screenHeight) {
        return Math.min(screenHeight - 40, Math.max(200, (int) (screenHeight * 0.66f)));
    }

    public static void renderBar(GuiGraphics gui, Screen screen, Tab active, int left, int top, int width, int mouseX, int mouseY) {
        Font font = ArcaneFont.get();
        Tab[] tabs = Tab.values();
        int count = tabs.length;
        int gap = 2;
        int[] widths = computeTabWidths(font, width, gap);
        int totalW = gap * (count - 1);
        for (int w : widths) totalW += w;
        int startX = left + (width - totalW) / 2;
        int y = Math.max(4, top - BAR_HEIGHT - 2);

        int x = startX;
        for (int i = 0; i < count; i++) {
            Tab tab = tabs[i];
            int tabW = widths[i];
            boolean isActive = tab == active;
            boolean hovered = mouseX >= x && mouseX < x + tabW && mouseY >= y && mouseY < y + BAR_HEIGHT;
            int ty0 = isActive ? y - 1 : y;
            int th = isActive ? BAR_HEIGHT + 2 : BAR_HEIGHT;

            int bg = isActive ? ArcaneTheme.PANEL : (hovered ? ArcaneTheme.BUTTON_HOVER : ArcaneTheme.SLATE_DARK);
            int outer = isActive ? ArcaneTheme.SILVER_ACCENT : (hovered ? ArcaneTheme.BRONZE_HOVER : ArcaneTheme.IRON_MID);
            int inner = isActive ? ArcaneTheme.IRON_LIGHT : ArcaneTheme.IRON_DARK;

            // Arched forged-iron tab (stepped 1px top corners, seamless bottom on active tab)
            gui.fill(x + 2, ty0, x + tabW - 2, ty0 + th, ArcaneTheme.DEEP);
            gui.fill(x + 1, ty0 + 1, x + tabW - 1, ty0 + th, ArcaneTheme.DEEP);
            gui.fill(x, ty0 + 2, x + tabW, ty0 + th, ArcaneTheme.DEEP);

            gui.fill(x + 2, ty0 + 1, x + tabW - 2, ty0 + th, outer);
            gui.fill(x + 1, ty0 + 2, x + tabW - 1, ty0 + th, outer);
            gui.fill(x + 2, ty0 + 2, x + tabW - 2, ty0 + th - (isActive ? 0 : 1), bg);
            gui.fill(x + 2, ty0 + 2, x + tabW - 2, ty0 + 3, inner);
            if (!isActive) {
                gui.fill(x, ty0 + th - 1, x + tabW, ty0 + th, ArcaneTheme.IRON_MID);
            }

            Component label = Component.translatable(tab.langKey);
            int rawW = font.width(label);
            float scale = Math.min(1.0f, (tabW - 8f) / Math.max(1, rawW));
            scale = Math.max(0.68f, scale);
            int color = isActive ? ArcaneTheme.IVORY : (hovered ? ArcaneTheme.SILVER_ACCENT : ArcaneTheme.MUTED);
            int cx = x + tabW / 2;
            int textY = ty0 + (th - Math.round(8 * scale)) / 2;
            if (scale >= 0.999f) {
                gui.drawString(font, label, cx - rawW / 2, textY, color, false);
            } else {
                gui.pose().pushPose();
                gui.pose().translate(cx, textY, 0);
                gui.pose().scale(scale, scale, 1.0f);
                gui.drawString(font, label, -rawW / 2, 0, color, false);
                gui.pose().popPose();
            }
            x += tabW + gap;
        }
    }

    private static int[] computeTabWidths(Font font, int maxTotalWidth, int gap) {
        Tab[] tabs = Tab.values();
        int[] widths = new int[tabs.length];
        int sum = gap * (tabs.length - 1);
        for (int i = 0; i < tabs.length; i++) {
            widths[i] = font.width(Component.translatable(tabs[i].langKey)) + 12;
            sum += widths[i];
        }
        if (sum > maxTotalWidth) {
            float factor = (float) (maxTotalWidth - gap * (tabs.length - 1)) / Math.max(1, sum - gap * (tabs.length - 1));
            for (int i = 0; i < tabs.length; i++) widths[i] = Math.max(32, Math.round(widths[i] * factor));
        }
        return widths;
    }

    public static boolean handleClick(Screen screen, Tab active, int left, int top, int width, double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        Tab[] tabs = Tab.values();
        int count = tabs.length;
        int gap = 2;
        int[] widths = computeTabWidths(ArcaneFont.get(), width, gap);
        int totalW = gap * (count - 1);
        for (int w : widths) totalW += w;
        int startX = left + (width - totalW) / 2;
        int y = Math.max(4, top - BAR_HEIGHT - 2);
        if (mouseY < y || mouseY >= y + BAR_HEIGHT) return false;

        int x = startX;
        for (int i = 0; i < count; i++) {
            int tabW = widths[i];
            if (mouseX >= x && mouseX < x + tabW) {
                if (tabs[i] != active) switchTo(tabs[i]);
                return true;
            }
            x += tabW + gap;
        }
        return false;
    }

    public static void switchTo(Tab target) {
        GearOrbClient.clearArmed();
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        switch (target) {
            case STATUS -> {
                CharacterUiNetwork.requestStatus();
                mc.setScreen(new CharacterStatusScreen());
            }
            case INVENTORY -> {
                CharacterUiNetwork.requestStatus();
                mc.setScreen(new InventoryScreen(mc.player));
            }
            case CRAFT -> CharacterUiNetwork.openCraftTab();
            case ATTRIBUTES -> mc.setScreen(new BuildAttributesScreen(null));
            case SKILLS -> mc.setScreen(new SkillsScreen());
            case QUESTS -> mc.setScreen(new QuestsScreen());
            case TITLES -> mc.setScreen(new TitlesScreen(null));
        }
    }
}
