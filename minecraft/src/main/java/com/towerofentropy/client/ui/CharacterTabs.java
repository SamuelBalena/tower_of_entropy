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
            int bg = isActive ? 0xF2241C16 : (hovered ? 0xEA1E1813 : 0xDE171310);
            int border = isActive ? 0xFFC2A578 : (hovered ? 0xFFA68B63 : 0xFF857052);
            gui.fill(x, y, x + tabW, y + BAR_HEIGHT, bg);
            gui.fill(x, y, x + tabW, y + 1, border);
            gui.fill(x, y + BAR_HEIGHT - 1, x + tabW, y + BAR_HEIGHT, isActive ? 0xFF241C16 : border);
            gui.fill(x, y, x + 1, y + BAR_HEIGHT, border);
            gui.fill(x + tabW - 1, y, x + tabW, y + BAR_HEIGHT, border);

            Component label = Component.translatable(tab.langKey);
            int rawW = font.width(label);
            float scale = Math.min(1.0f, (tabW - 8f) / Math.max(1, rawW));
            scale = Math.max(0.68f, scale);
            int color = isActive ? 0xFFF4E6C8 : (hovered ? 0xFFEAD9B7 : 0xFFB8A990);
            int cx = x + tabW / 2;
            int ty = y + (BAR_HEIGHT - Math.round(8 * scale)) / 2;
            if (scale >= 0.999f) {
                gui.drawString(font, label, cx - rawW / 2, ty, color, false);
            } else {
                gui.pose().pushPose();
                gui.pose().translate(cx, ty, 0);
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
