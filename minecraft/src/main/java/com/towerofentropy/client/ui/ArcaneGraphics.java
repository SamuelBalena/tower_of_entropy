package com.towerofentropy.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class ArcaneGraphics {
    static final int VITAL = 0, DEFENSE = 1, FOOD = 2, BREATH = 3, GAIN = 4, ALERT = 5, OFFHAND = 6;
    final GuiGraphics gui;
    final Font font;
    private final float opacity;
    private final float ornament;

    ArcaneGraphics(GuiGraphics gui, Font font, float opacity, float ornament) {
        this.gui = gui;
        this.font = font;
        this.opacity = opacity;
        this.ornament = ornament;
    }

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
        int size = 4;
        int inner = width - size * 2;
        int center = height - size * 2;
        for (int col = 0; col < 3; col++) {
            int left = col == 0 ? 0 : col == 1 ? size : width - size;
            int w = col == 1 ? inner : size;
            for (int row = 0; row < 3; row++) {
                int top = row == 0 ? 0 : row == 1 ? size : height - size;
                int h = row == 1 ? center : size;
                sprite(x + left, y + top, w, h, col * 4, row * 4, 4, 4, 0xFFFFFF, opacity);
            }
        }
    }

    void crystal(int x, int y) {
        if (ornament > 0) sprite(x, y, 9, 9, 103, 0, 9, 9, 0xFFFFFF, opacity * ornament);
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
        sprite(x, y, 22, 22, selected ? 48 : 24, 16, 22, 22, 0xFFFFFF, disabled ? opacity * .45f : opacity);
    }

    void compactSlot(int x, int y, boolean selected) {
        sprite(x, y, 18, 18, selected ? 48 : 24, 16, 22, 22, 0xFFFFFF, opacity);
    }

    void medallion(int x, int y, boolean hardcore) {
        sprite(x, y, 48, 48, 80, 16, 48, 48, 0xFFFFFF, opacity);
        if (hardcore) icon(ALERT, x + 34, y + 2, CRITICAL);
        crystal(x + 19, y - 3);
    }

    void label(String value, int x, int y, int color) {
        gui.drawString(font, value, x, y, color);
    }

    void centered(String value, int x, int y, int color) {
        label(value, x - font.width(value) / 2, y, color);
    }
}
