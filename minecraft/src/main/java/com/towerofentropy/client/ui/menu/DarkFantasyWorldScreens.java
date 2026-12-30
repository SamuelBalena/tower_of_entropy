package com.towerofentropy.client.ui.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.BelowOrAboveWidgetTooltipPositioner;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.Component;

/**
 * Cohesive minimalist Dark Fantasy presentation for {@link SelectWorldScreen} and
 * {@link CreateWorldScreen} without touching any vanilla interaction, click, keyboard, scroll,
 * tab, datapack, or gamerule callback:
 * - Atmospheric {@code menu_bg_static.png} in aspect-ratio cover (ZERO brown dirt / solid black)
 * - Unified {@code Palatino Linotype} GL_LINEAR typography via {@link MenuTextCache}
 * - Translucent obsidian inputs with thin aged-bronze borders (ZERO thick white vanilla boxes)
 * - Refined translucent obsidian world list with amber-bronze selected row & thin golden edge
 * - Sleek obsidian/bronze buttons & tabs with native tooltip support.
 */
public final class DarkFantasyWorldScreens {
    private static final int ITEM_HEIGHT = 36;

    private DarkFantasyWorldScreens() {}

    public static void onInitPost(Screen screen) {
        if (screen instanceof SelectWorldScreen) {
            for (var child : screen.children()) {
                if (child instanceof WorldSelectionList list) {
                    list.setRenderBackground(false);
                    list.setRenderTopAndBottom(false);
                    list.setRenderSelection(false);
                } else if (child instanceof EditBox box) {
                    styleEditBoxColors(box, true);
                }
            }
        } else if (screen instanceof CreateWorldScreen) {
            for (var child : screen.children()) {
                if (child instanceof EditBox box) {
                    styleEditBoxColors(box, false);
                }
            }
        }
    }

    private static void styleEditBoxColors(EditBox box, boolean searchHint) {
        box.setTextColor(0xFFEFE6D5);
        box.setTextColorUneditable(0xFF9B8F80);
        if (searchHint) {
            box.setHint(Component.translatable("selectWorld.search")
                    .withStyle(s -> s.withColor(0x888F8578)));
        }
    }

    public static void renderSelectWorld(SelectWorldScreen screen, GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        int w = screen.width;
        int h = screen.height;

        // 1. Atmospheric cover backdrop + gentle vertical vignette
        MenuBackgroundRenderer.renderStatic(gui, w, h, 0x8A0B0806);
        gui.fillGradient(0, 0, w, 54, 0x99070504, 0x00070504);
        gui.fillGradient(0, h - 68, w, h, 0x00070504, 0xB8070504);

        // 2. Unified Dark Fantasy header ("Select World" / "Selecionar Mundo")
        renderUnifiedCenteredText(gui, screen.getTitle().getString(), w / 2, 3, 16, 0xFFEFE6D5, 2.0f, w - 32);

        // 3. Locate vanilla searchBox & WorldSelectionList from screen.children() (zero reflection!)
        EditBox searchBox = null;
        WorldSelectionList worldList = null;
        for (var child : screen.children()) {
            if (child instanceof EditBox box && searchBox == null) searchBox = box;
            else if (child instanceof WorldSelectionList list && worldList == null) worldList = list;
        }

        if (searchBox != null) {
            renderRefinedEditBox(gui, searchBox, mouseX, mouseY, partialTick);
        }

        if (worldList != null) {
            worldList.setRenderBackground(false);
            worldList.setRenderTopAndBottom(false);
            worldList.setRenderSelection(false);
            renderWorldListChrome(gui, worldList, w, mouseX, mouseY);
            worldList.render(gui, mouseX, mouseY, partialTick);
        }

        // Subtle aged-bronze separator above footer buttons
        int sepW = Math.min(340, w - 40);
        gui.fill((w - sepW) / 2, h - 58, (w + sepW) / 2, h - 57, 0x55857052);

        // 4. Footer action buttons (Play, Create, Edit, Delete, Re-Create, Cancel)
        for (Renderable r : screen.renderables) {
            if (r instanceof AbstractButton btn) {
                renderRefinedButton(screen, gui, btn, mouseX, mouseY);
            } else {
                r.render(gui, mouseX, mouseY, partialTick);
            }
        }
    }

    public static void renderCreateWorld(CreateWorldScreen screen, GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        int w = screen.width;
        int h = screen.height;

        // 1. Atmospheric cover backdrop (completely replaces vanilla light_dirt_background.png)
        MenuBackgroundRenderer.renderStatic(gui, w, h, 0x8E0B0806);
        gui.fillGradient(0, 0, w, 44, 0x99070504, 0x00070504);
        gui.fillGradient(0, h - 46, w, h, 0x00070504, 0xB8070504);

        // Header bar & footer bar obsidian bands with thin bronze hairlines
        gui.fill(0, 0, w, 24, 0xBA0C0907);
        gui.fill(0, 24, w, 25, 0x88857052);

        int footerTop = h - 38;
        gui.fill(0, footerTop, w, h, 0xBE0B0806);
        gui.fill(0, footerTop, w, footerTop + 1, 0x77857052);

        // Subtle translucent obsidian frame behind active tab form controls
        int panelW = Math.min(w - 24, 348);
        int panelX = (w - panelW) / 2;
        int panelTop = 32;
        int panelBot = footerTop - 8;
        if (panelBot > panelTop + 20) {
            gui.fill(panelX, panelTop, panelX + panelW, panelBot, 0x700B0907);
            drawHairlineRect(gui, panelX, panelTop, panelW, panelBot - panelTop, 0x55857052);
        }

        // 2. Render tabs, inputs, buttons, and labels cleanly
        for (Renderable r : screen.renderables) {
            if (r instanceof TabNavigationBar bar) {
                renderRefinedTabs(screen, gui, bar, mouseX, mouseY);
            } else if (r instanceof EditBox box) {
                styleEditBoxColors(box, false);
                renderRefinedEditBox(gui, box, mouseX, mouseY, partialTick);
            } else if (r instanceof AbstractButton btn) {
                renderRefinedButton(screen, gui, btn, mouseX, mouseY);
            } else {
                r.render(gui, mouseX, mouseY, partialTick);
            }
        }
    }

    private static void renderWorldListChrome(GuiGraphics gui, WorldSelectionList list, int screenW, int mouseX, int mouseY) {
        int listTop = list.getTop();
        int listBot = list.getBottom();
        if (listBot <= listTop) return;

        int panelLeft = Math.max(12, list.getRowLeft() - 10);
        int panelRight = Math.min(screenW - 12, list.getRowRight() + 16);

        // Translucent dark obsidian container + thin bronze border
        gui.fill(panelLeft, listTop, panelRight, listBot, 0x800B0907);
        drawHairlineRect(gui, panelLeft, listTop, panelRight - panelLeft, listBot - listTop, 0x66857052);

        // Scissored row highlights (selected amber-bronze + thin golden edge; subtle hover; subtle divider)
        gui.enableScissor(panelLeft + 1, listTop + 1, panelRight - 1, listBot - 1);
        var entries = list.children();
        var selected = list.getSelected();
        int scroll = (int) list.getScrollAmount();
        int rx0 = list.getRowLeft() - 4;
        int rx1 = list.getRowRight() + 4;

        for (int i = 0; i < entries.size(); i++) {
            int rowTop = listTop + 4 - scroll + i * ITEM_HEIGHT;
            int rowBot = rowTop + ITEM_HEIGHT - 4;
            if (rowBot < listTop || rowTop > listBot) continue;

            boolean isSelected = entries.get(i) == selected;
            boolean isHovered = mouseX >= rx0 && mouseX <= rx1
                    && mouseY >= Math.max(listTop, rowTop) && mouseY <= Math.min(listBot, rowBot);

            if (isSelected) {
                gui.fillGradient(rx0, rowTop - 1, rx1, rowBot + 1, 0x5A7E562C, 0x36362312);
                gui.fill(rx0, rowTop - 1, rx0 + 2, rowBot + 1, 0xFFD4B684);
                gui.fill(rx0, rowTop - 1, rx1, rowTop, 0x66C2A578);
                gui.fill(rx0, rowBot, rx1, rowBot + 1, 0x66C2A578);
            } else if (isHovered) {
                gui.fill(rx0, rowTop - 1, rx1, rowBot + 1, 0x26C2A578);
            }
            gui.fill(rx0 + 4, rowBot + 2, rx1 - 4, rowBot + 3, 0x28857052);
        }
        gui.disableScissor();
    }

    private static void renderRefinedTabs(Screen screen, GuiGraphics gui, TabNavigationBar bar, int mouseX, int mouseY) {
        for (var listener : bar.children()) {
            if (!(listener instanceof TabButton tab) || !tab.visible) continue;
            int x = tab.getX(), y = tab.getY(), tw = tab.getWidth(), th = tab.getHeight();
            boolean selected = tab.isSelected();
            boolean hovered = mouseX >= x && mouseY >= y && mouseX < x + tw && mouseY < y + th;

            if (selected) {
                gui.fillGradient(x, y, x + tw, y + th, 0x99261D15, 0xB818120D);
                gui.fill(x, y, x + tw, y + 1, 0x66C2A578);
                gui.fill(x + 2, y + th - 2, x + tw - 2, y + th, 0xFFD4B684);
            } else if (hovered || tab.isFocused()) {
                gui.fill(x, y, x + tw, y + th, 0x4D211912);
                gui.fill(x + 6, y + th - 1, x + tw - 6, y + th, 0x88C2A578);
            }

            int textColor = selected ? 0xFFF5EBDC : ((hovered || tab.isFocused()) ? 0xFFE6D5B8 : 0xFFA4998A);
            renderUnifiedCenteredText(gui, tab.getMessage().getString(), x + tw / 2, y + (th - 13) / 2, 13, textColor, 1.4f, tw - 10);

            if ((hovered || tab.isFocused()) && tab.getTooltip() != null) {
                screen.setTooltipForNextRenderPass(tab.getTooltip(), new BelowOrAboveWidgetTooltipPositioner(tab), tab.isFocused());
            }
        }
    }

    private static void renderRefinedEditBox(GuiGraphics gui, EditBox box, int mouseX, int mouseY, float partialTick) {
        if (!box.visible) return;
        int x = box.getX(), y = box.getY(), bw = box.getWidth(), bh = box.getHeight();
        boolean focused = box.isFocused();

        // Semi-translucent obsidian interior + thin bronze border (brightens gently on focus)
        gui.fill(x, y, x + bw, y + bh, focused ? 0xC2100C09 : 0xA40E0B09);
        gui.fill(x + 1, y + 1, x + bw - 1, y + 2, 0x44000000);
        drawHairlineRect(gui, x, y, bw, bh, focused ? 0xFFD4BA8E : 0xAA857052);
        if (focused) {
            gui.fill(x + 1, y + bh - 1, x + bw - 1, y + bh, 0xAAE0BA7A);
        }

        // Render vanilla EditBox text/cursor/selection/hint cleanly without its white border or opaque black fill
        int offsetY = Math.max(0, (bh - 8) / 2);
        gui.enableScissor(x + 3, y + 1, x + bw - 3, y + bh - 1);
        gui.pose().pushPose();
        gui.pose().translate(4.0f, offsetY, 0.0f);
        box.setBordered(false);
        box.render(gui, mouseX - 4, mouseY - offsetY, partialTick);
        box.setBordered(true);
        gui.pose().popPose();
        gui.disableScissor();
    }

    private static void renderRefinedButton(Screen screen, GuiGraphics gui, AbstractButton btn, int mouseX, int mouseY) {
        if (!btn.visible) return;
        int x = btn.getX(), y = btn.getY(), bw = btn.getWidth(), bh = btn.getHeight();
        boolean active = btn.active;
        boolean hovered = active && mouseX >= x && mouseY >= y && mouseX < x + bw && mouseY < y + bh;
        boolean highlight = active && (hovered || btn.isFocused());

        int bgTop = !active ? 0x760C0907 : (highlight ? 0xD6261C14 : 0xB4120E0B);
        int bgBot = !active ? 0x76090705 : (highlight ? 0xDC1B140E : 0xBC0D0A08);
        int border = !active ? 0x4A4A3F32 : (highlight ? 0xFFD4BA8E : 0x99857052);

        gui.fillGradient(x, y, x + bw, y + bh, bgTop, bgBot);
        drawHairlineRect(gui, x, y, bw, bh, border);
        if (highlight) {
            gui.fill(x + 2, y + 1, x + bw - 2, y + 2, 0x44F0C882);
        }

        int textColor = !active ? 0xFF706558 : (highlight ? 0xFFF5EBDC : 0xFFE2D4BC);
        int textH = Math.min(13, Math.max(10, bh - 6));
        renderUnifiedCenteredText(gui, btn.getMessage().getString(), x + bw / 2, y + (bh - textH) / 2, textH, textColor, 1.1f, bw - 10);

        if ((hovered || btn.isFocused()) && btn.getTooltip() != null) {
            screen.setTooltipForNextRenderPass(btn.getTooltip(), new BelowOrAboveWidgetTooltipPositioner(btn), btn.isFocused());
        }
    }

    private static void renderUnifiedCenteredText(GuiGraphics gui, String text, int centerX, int y, int targetH,
                                                  int colorArgb, float tracking, int maxWidth) {
        if (text == null || text.isEmpty()) return;
        var sp = MenuTextCache.getOrCreateStyled(text, colorArgb, targetH, tracking, false);
        int drawW = sp.drawW();
        int drawH = sp.drawH();
        if (maxWidth > 12 && drawW > maxWidth) {
            float scale = (float) maxWidth / drawW;
            drawW = maxWidth;
            drawH = Math.max(8, Math.round(drawH * scale));
            y += (sp.drawH() - drawH) / 2;
        }
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        gui.blit(sp.id(), centerX - drawW / 2, y, drawW, drawH, 0, 0, sp.texW(), sp.texH(), sp.texW(), sp.texH());
    }

    private static void drawHairlineRect(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y + 1, x + 1, y + h - 1, color);
        gui.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }
}
