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
        surface(gui, x, y, width, height, PANEL, INNER_EDGE, opacity);
    }

    static void surface(GuiGraphics gui, int x, int y, int w, int h, int fill, int edge, float opacity) {
        gui.fill(x, y, x + w, y + h, alpha(edge, opacity));
        gui.fill(x + 1, y + 1, x + w - 1, y + h - 1, alpha(fill, opacity));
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
        surface(gui, x, y, 22, 22, SLOT_FILL, disabled ? DISABLED : selected ? SELECTION : INNER_EDGE,
                disabled ? opacity * .45f : opacity);
    }

    void compactSlot(int x, int y, boolean selected) {
        surface(gui, x, y, 18, 18, SLOT_FILL, selected ? SELECTION : INNER_EDGE, opacity);
    }

    void label(String value, int x, int y, int color) {
        gui.drawString(font, net.minecraft.network.chat.Component.literal(value), x, y, color, false);
    }

    void centered(String value, int x, int y, int color) {
        ArcaneSkin.centerText(gui,font,net.minecraft.network.chat.Component.literal(value),x,y,color);
    }
}
