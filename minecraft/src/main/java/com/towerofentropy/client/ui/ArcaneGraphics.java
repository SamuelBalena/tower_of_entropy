package com.towerofentropy.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class ArcaneGraphics {
    static final int VITAL = 0, DEFENSE = 1, FOOD = 2, BREATH = 3, GAIN = 4, ALERT = 5, OFFHAND = 6;
    final GuiGraphics gui;
    final Font font;
    private final float opacity;

    ArcaneGraphics(GuiGraphics gui, float opacity) {
        this.gui = gui;
        this.font = ArcaneFont.get();
        this.opacity = opacity;
    }

    ArcaneGraphics faded(float alpha) { return new ArcaneGraphics(gui,opacity*alpha); }

    void sprite(int x, int y, int u, int v, int width, int height) {
        sprite(x, y, width, height, u, v, width, height, 0xFFFFFF, opacity);
    }

    private void sprite(int x, int y, int width, int height, int u, int v, int sourceW, int sourceH,
                        int tint, float alpha) {
        gui.setColor((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, alpha);
        gui.blit(ATLAS, x, y, width, height, u, v, sourceW, sourceH, ATLAS_WIDTH, ATLAS_HEIGHT);
        gui.setColor(1, 1, 1, 1);
    }

    void panel(int x, int y, int width, int height) {
        panel(gui, x, y, width, height, opacity);
    }

    static void surface(GuiGraphics gui, int x, int y, int w, int h, int fill, int edge, float opacity) {
        gui.fill(x, y, x + w, y + h, alpha(edge, opacity));
        gui.fill(x + 1, y + 1, x + w - 1, y + h - 1, alpha(fill, opacity));
    }

    /** Pixel-sharp Minecraft-style panel: 1px dark outer border, 1px light top/left bevel, 1px dark bottom/right bevel. */
    static void panel(GuiGraphics gui, int x, int y, int w, int h, float opacity) {
        if (w < 4 || h < 4) {
            surface(gui, x, y, w, h, BACKGROUND, DEEP, opacity);
            return;
        }
        int x2 = x + w, y2 = y + h;
        // Outer 1px dark border
        gui.fill(x, y, x2, y2, alpha(DEEP, opacity));
        // Inner top/left highlight bevel
        gui.fill(x + 1, y + 1, x2 - 1, y + 2, alpha(BEVEL_LIGHT, opacity));
        gui.fill(x + 1, y + 1, x + 2, y2 - 1, alpha(BEVEL_LIGHT, opacity));
        // Inner bottom/right shadow bevel
        gui.fill(x + 1, y2 - 2, x2 - 1, y2 - 1, alpha(BEVEL_DARK, opacity));
        gui.fill(x2 - 2, y + 1, x2 - 1, y2 - 1, alpha(BEVEL_DARK, opacity));
        // Solid / slightly translucent brown fill
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, alpha(BACKGROUND, opacity));
    }

    /** Sunken Minecraft-style slot: dark top/left, light bottom/right. */
    static void sunkenSlot(GuiGraphics gui, int x, int y, int w, int h, boolean selected, float opacity) {
        if (w < 2 || h < 2) {
            surface(gui, x, y, w, h, SLOT_FILL, selected ? SELECTION : SLOT_DARK, opacity);
            return;
        }
        int x2 = x + w, y2 = y + h;
        int topLeft = selected ? SELECTION : SLOT_DARK;
        int bottomRight = selected ? SELECTION : SLOT_LIGHT;
        int fill = selected ? PANEL : SLOT_FILL;
        gui.fill(x, y, x2, y2, alpha(fill, opacity));
        gui.fill(x, y, x2 - 1, y + 1, alpha(topLeft, opacity));
        gui.fill(x, y, x + 1, y2 - 1, alpha(topLeft, opacity));
        gui.fill(x + 1, y2 - 1, x2, y2, alpha(bottomRight, opacity));
        gui.fill(x2 - 1, y + 1, x2, y2, alpha(bottomRight, opacity));
    }

    /** Raised/hover/sunken Minecraft-style button or tab. */
    static void button(GuiGraphics gui, int x, int y, int w, int h, boolean hovered, boolean active, float opacity) {
        if (w < 4 || h < 4) {
            surface(gui, x, y, w, h, hovered ? BUTTON_HOVER : PANEL, hovered ? SELECTION : INNER_EDGE, opacity);
            return;
        }
        int x2 = x + w, y2 = y + h;
        int outer = hovered ? SELECTION : DEEP;
        int topLeft = active ? BEVEL_DARK : BEVEL_LIGHT;
        int bottomRight = active ? BEVEL_LIGHT : BEVEL_DARK;
        int fill = active ? SLOT_FILL : hovered ? BUTTON_HOVER : PANEL;
        gui.fill(x, y, x2, y2, alpha(outer, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y + 2, alpha(topLeft, opacity));
        gui.fill(x + 1, y + 1, x + 2, y2 - 1, alpha(topLeft, opacity));
        gui.fill(x + 1, y2 - 2, x2 - 1, y2 - 1, alpha(bottomRight, opacity));
        gui.fill(x2 - 2, y + 1, x2 - 1, y2 - 1, alpha(bottomRight, opacity));
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, alpha(fill, opacity));
    }

    /** Clean 2px Xaero-style minimap border (1px dark outer + 1px bronze inner). */
    static void minimapFrame(GuiGraphics gui, int x, int y, int size, float opacity) {
        int x2 = x + size, y2 = y + size;
        // 1px outer dark frame
        gui.fill(x - 2, y - 2, x2 + 2, y - 1, alpha(MINIMAP_FRAME, opacity));
        gui.fill(x - 2, y2 + 1, x2 + 2, y2 + 2, alpha(MINIMAP_FRAME, opacity));
        gui.fill(x - 2, y - 1, x - 1, y2 + 1, alpha(MINIMAP_FRAME, opacity));
        gui.fill(x2 + 1, y - 1, x2 + 2, y2 + 1, alpha(MINIMAP_FRAME, opacity));
        // 1px inner bronze rim
        gui.fill(x - 1, y - 1, x2 + 1, y, alpha(MINIMAP_RIM, opacity));
        gui.fill(x - 1, y2, x2 + 1, y2 + 1, alpha(MINIMAP_RIM, opacity));
        gui.fill(x - 1, y, x, y2, alpha(MINIMAP_RIM, opacity));
        gui.fill(x2, y, x2 + 1, y2, alpha(MINIMAP_RIM, opacity));
    }

    void slotSymbol(int symbol, int x, int y) {
        sprite(x + 2, y + 2, 12, 12, symbol * 16, 80, 12, 12, MUTED, .68f);
    }

    void icon(int icon, int x, int y, int color) {
        sprite(x, y, 10, 10, icon * 12, 64, 10, 10, color, 1);
    }

    void bar(int x, int y, int width, float fraction, float trail, int color) {
        bar(x, y, width, 10, fraction, trail, color);
    }

    void bar(int x, int y, int width, int height, float fraction, float trail, int color) {
        panel(x, y, width, height);
        fillMeter(x + 2, y + 2, width - 4, height - 4, trail, GOLD);
        fillMeter(x + 2, y + 2, width - 4, height - 4, fraction, color);
    }

    void fillMeter(int x, int y, int width, float fraction, int color) {
        fillMeter(x, y, width, 6, fraction, color);
    }

    void fillMeter(int x, int y, int width, int height, float fraction, int color) {
        int filled = Math.round(width * Math.min(1, Math.max(0, fraction)));
        if (filled > 0) sprite(x, y, filled, height, 16, 0, 8, 6, color, opacity);
    }

    void slot(int x, int y, boolean selected, boolean disabled) {
        sunkenSlot(gui, x, y, 22, 22, selected, disabled ? opacity * .45f : opacity);
    }

    void compactSlot(int x, int y, boolean selected) {
        sunkenSlot(gui, x, y, 18, 18, selected, opacity);
    }

    void label(String value, int x, int y, int color) {
        gui.drawString(font, net.minecraft.network.chat.Component.literal(value), x, y, color, false);
    }

    void centered(String value, int x, int y, int color) {
        ArcaneSkin.centerText(gui,font,net.minecraft.network.chat.Component.literal(value),x,y,color);
    }
}
