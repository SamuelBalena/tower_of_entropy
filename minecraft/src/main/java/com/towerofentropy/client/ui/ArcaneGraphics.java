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

    ArcaneGraphics faded(float alpha) { return new ArcaneGraphics(gui, opacity * alpha); }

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

    /** Forged dark-slate iron panel: dark outer border, brushed iron highlight, charcoal slate body. */
    static void panel(GuiGraphics gui, int x, int y, int w, int h, float opacity) {
        if (w < 4 || h < 4) {
            surface(gui, x, y, w, h, BACKGROUND, DEEP, opacity);
            return;
        }
        int x2 = x + w, y2 = y + h;
        gui.fill(x, y, x2, y2, alpha(DEEP, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y2 - 1, alpha(IRON_DARK, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y + 2, alpha(IRON_LIGHT, opacity));
        gui.fill(x + 1, y + 1, x + 2, y2 - 1, alpha(IRON_MID, opacity));
        gui.fill(x + 1, y2 - 2, x2 - 1, y2 - 1, alpha(DEEP, opacity));
        gui.fill(x2 - 2, y + 1, x2 - 1, y2 - 1, alpha(DEEP, opacity));
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, alpha(BACKGROUND, opacity));
    }

    /**
     * Gothic dark-slate inventory panel with double forged-iron frame, 4 riveted angular corner
     * brackets, subtle carved stone slate fill, and discreet top-center runic heraldry.
     */
    static void gothicPanel(GuiGraphics gui, int x, int y, int w, int h, float opacity) {
        int x2 = x + w, y2 = y + h;
        // Double forged-iron outer border
        gui.fill(x, y, x2, y2, alpha(DEEP, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y2 - 1, alpha(IRON_MID, opacity));
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, alpha(DEEP, opacity));
        gui.fill(x + 3, y + 3, x2 - 3, y2 - 3, alpha(IRON_DARK, opacity));
        // Subtle top/left forged sheen
        gui.fill(x + 1, y + 1, x2 - 1, y + 2, alpha(IRON_LIGHT, opacity));
        gui.fill(x + 1, y + 1, x + 2, y2 - 1, alpha(IRON_LIGHT, opacity));
        // Carved dark-slate interior
        gui.fill(x + 4, y + 4, x2 - 4, y2 - 4, alpha(BACKGROUND, opacity));
        // Subtle horizontal slate seam lines
        gui.fill(x + 6, y + 5, x2 - 6, y + 6, alpha(0x330D0D0F, opacity));
        gui.fill(x + 6, y2 - 6, x2 - 6, y2 - 5, alpha(0x330D0D0F, opacity));

        // 4 gothic riveted angular corner brackets
        drawCornerBracket(gui, x, y, 1, 1, opacity);
        drawCornerBracket(gui, x2 - 1, y, -1, 1, opacity);
        drawCornerBracket(gui, x, y2 - 1, 1, -1, opacity);
        drawCornerBracket(gui, x2 - 1, y2 - 1, -1, -1, opacity);

        // Discreet carved runic heraldry detail at top-center
        int cx = x + w / 2;
        int ry = y + 3;
        gui.fill(cx - 18, ry, cx + 18, ry + 1, alpha(BRONZE_RIVET, opacity));
        gui.fill(cx - 8, ry - 1, cx + 8, ry + 2, alpha(IRON_DARK, opacity));
        gui.fill(cx - 6, ry, cx + 6, ry + 1, alpha(BRONZE_HOVER, opacity));
        gui.fill(cx - 1, ry - 1, cx + 2, ry + 2, alpha(SILVER_ACCENT, opacity));
    }

    private static void drawCornerBracket(GuiGraphics gui, int cx, int cy, int dx, int dy, float opacity) {
        int iron = alpha(IRON_LIGHT, opacity);
        int rivet = alpha(BRONZE_RIVET, opacity);
        int shine = alpha(BRONZE_HOVER, opacity);
        for (int i = 0; i < 8; i++) {
            gui.fill(cx + dx * i, cy, cx + dx * i + 1, cy + 1, iron);
            gui.fill(cx, cy + dy * i, cx + 1, cy + dy * i + 1, iron);
        }
        // Inner L-brace + bronze rivet
        for (int i = 1; i < 6; i++) {
            gui.fill(cx + dx * i, cy + dy, cx + dx * i + 1, cy + dy + 1, rivet);
            gui.fill(cx + dx, cy + dy * i, cx + dx + 1, cy + dy * i + 1, rivet);
        }
        gui.fill(cx + dx * 2, cy + dy * 2, cx + dx * 2 + 1, cy + dy * 2 + 1, shine);
    }

    /** Arched dark gothic stone & iron niche for the 3D player preview. */
    static void gothicNiche(GuiGraphics gui, int x, int y, int w, int h, float opacity) {
        int x2 = x + w, y2 = y + h;
        // Outer iron frame
        gui.fill(x, y, x2, y2, alpha(DEEP, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y2 - 1, alpha(IRON_MID, opacity));
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, alpha(DEEP, opacity));
        // Dark stone interior
        gui.fill(x + 3, y + 3, x2 - 3, y2 - 3, alpha(0xFF131316, opacity));

        // Subtle stone brick courses inside niche
        int mortar = alpha(0xFF0E0E10, opacity);
        for (int by = y + 14; by < y2 - 6; by += 12) {
            gui.fill(x + 3, by, x2 - 3, by + 1, mortar);
            int offset = ((by - y) / 12) % 2 == 0 ? 14 : 26;
            for (int bx = x + offset; bx < x2 - 5; bx += 22) {
                gui.fill(bx, by, bx + 1, Math.min(y2 - 3, by + 12), mortar);
            }
        }

        // Arched gothic top corners (stepped pixel-art arch)
        int archFill = alpha(IRON_DARK, opacity);
        int archRim = alpha(IRON_LIGHT, opacity);
        int[][] steps = {{3, 12}, {4, 8}, {5, 6}, {6, 4}, {8, 3}, {10, 2}};
        for (int[] s : steps) {
            int dx = s[0], dy = s[1];
            gui.fill(x + 2, y + 2, x + 2 + dx, y + 2 + dy, archFill);
            gui.fill(x2 - 2 - dx, y + 2, x2 - 2, y + 2 + dy, archFill);
            gui.fill(x + 2 + dx, y + 2 + dy - 1, x + 3 + dx, y + 2 + dy, archRim);
            gui.fill(x2 - 3 - dx, y + 2 + dy - 1, x2 - 2 - dx, y + 2 + dy, archRim);
        }
        // Subtle bronze corner rivets
        gui.fill(x + 2, y + 2, x + 3, y + 3, alpha(BRONZE_HOVER, opacity));
        gui.fill(x2 - 3, y + 2, x2 - 2, y + 3, alpha(BRONZE_HOVER, opacity));
        gui.fill(x + 2, y2 - 3, x + 3, y2 - 2, alpha(BRONZE_HOVER, opacity));
        gui.fill(x2 - 3, y2 - 3, x2 - 2, y2 - 2, alpha(BRONZE_HOVER, opacity));
    }

    /** Chamfered sunken dark-charcoal slot (#141416 fill, #0D0D0F inner shadow, #2A2A2E/#3E3E44 iron edge). */
    static void sunkenSlot(GuiGraphics gui, int x, int y, int w, int h, boolean selected, float opacity) {
        if (w < 4 || h < 4) {
            surface(gui, x, y, w, h, SLOT_FILL, selected ? SELECTION : SLOT_DARK, opacity);
            return;
        }
        int x2 = x + w, y2 = y + h;
        int outer = selected ? SILVER_ACCENT : SLOT_OUTER;
        int innerDark = selected ? BRONZE_HOVER : SLOT_DARK;
        int innerLight = selected ? SILVER_ACCENT : SLOT_LIGHT;
        int fill = selected ? 0xFF1F1E22 : SLOT_FILL;

        // Outer iron rim (chamfered 1px corners)
        gui.fill(x + 1, y, x2 - 1, y2, alpha(outer, opacity));
        gui.fill(x, y + 1, x2, y2 - 1, alpha(outer, opacity));
        // Inner recessed shadow & subtle bottom-right bevel
        gui.fill(x + 1, y + 1, x2 - 1, y2 - 1, alpha(fill, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y + 2, alpha(innerDark, opacity));
        gui.fill(x + 1, y + 1, x + 2, y2 - 1, alpha(innerDark, opacity));
        gui.fill(x + 2, y2 - 2, x2 - 1, y2 - 1, alpha(innerLight, opacity));
        gui.fill(x2 - 2, y + 2, x2 - 1, y2 - 1, alpha(innerLight, opacity));
    }

    /** Forged-iron gothic HUD hotbar rail with riveted corner brackets and subtle metallic grooves. */
    static void gothicHotbar(GuiGraphics gui, int x, int y, int w, int h, float opacity) {
        int x2 = x + w, y2 = y + h;
        gui.fill(x, y, x2, y2, alpha(DEEP, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y2 - 1, alpha(IRON_MID, opacity));
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, alpha(DEEP, opacity));
        gui.fill(x + 3, y + 3, x2 - 3, y2 - 3, alpha(SLATE_DARK, opacity));
        // Top brushed steel sheen
        gui.fill(x + 2, y + 1, x2 - 2, y + 2, alpha(IRON_LIGHT, opacity));
        // Gothic corner brackets & bronze rivets
        drawCornerBracket(gui, x, y, 1, 1, opacity);
        drawCornerBracket(gui, x2 - 1, y, -1, 1, opacity);
        drawCornerBracket(gui, x, y2 - 1, 1, -1, opacity);
        drawCornerBracket(gui, x2 - 1, y2 - 1, -1, -1, opacity);
    }

    /** Forged-iron HUD bar frame with chamfered end-cap rivets and vertical gradient fill. */
    void forgedBar(int x, int y, int width, int height, float fraction, float trail, int colorDark, int colorBright) {
        int x2 = x + width, y2 = y + height;
        // Chamfered forged-iron casing
        gui.fill(x + 1, y, x2 - 1, y2, alpha(DEEP, opacity));
        gui.fill(x, y + 1, x2, y2 - 1, alpha(DEEP, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y2 - 1, alpha(IRON_MID, opacity));
        gui.fill(x + 2, y + 1, x2 - 2, y + 2, alpha(IRON_LIGHT, opacity));
        // Dark interior track
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, alpha(0xFF101012, opacity));

        // Gothic end-cap rivets
        int rivet = alpha(BRONZE_HOVER, opacity);
        gui.fill(x + 1, y + 2, x + 2, y2 - 2, rivet);
        gui.fill(x2 - 2, y + 2, x2 - 1, y2 - 2, rivet);

        int innerW = Math.max(0, width - 4);
        int innerH = Math.max(0, height - 4);
        if (trail > fraction && innerW > 0 && innerH > 0) {
            int trailW = Math.round(innerW * Math.min(1f, Math.max(0f, trail)));
            if (trailW > 0) {
                gui.fill(x + 2, y + 2, x + 2 + trailW, y + 2 + innerH, alpha(SILVER_ACCENT, opacity * 0.7f));
            }
        }
        int filled = Math.round(innerW * Math.min(1f, Math.max(0f, fraction)));
        if (filled > 0 && innerH > 0) {
            gui.fillGradient(x + 2, y + 2, x + 2 + filled, y + 2 + innerH,
                    alpha(colorBright, opacity), alpha(colorDark, opacity));
            // Subtle top specular highlight along filled bar
            gui.fill(x + 2, y + 2, x + 2 + filled, y + 3, alpha(0x38FFFFFF, opacity));
        }
    }

    /** Small forged-iron icon casing for HUD status icons (heart, food, stamina/mana). */
    static void ironIconFrame(GuiGraphics gui, int x, int y, int size, float opacity) {
        int x2 = x + size, y2 = y + size;
        gui.fill(x + 1, y, x2 - 1, y2, alpha(DEEP, opacity));
        gui.fill(x, y + 1, x2, y2 - 1, alpha(DEEP, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y2 - 1, alpha(IRON_MID, opacity));
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, alpha(0xFF141416, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y + 2, alpha(IRON_LIGHT, opacity));
    }

    /** Raised/hover/sunken forged-iron button or tab. */
    static void button(GuiGraphics gui, int x, int y, int w, int h, boolean hovered, boolean active, float opacity) {
        if (w < 4 || h < 4) {
            surface(gui, x, y, w, h, hovered ? BUTTON_HOVER : PANEL, hovered ? SELECTION : INNER_EDGE, opacity);
            return;
        }
        int x2 = x + w, y2 = y + h;
        int outer = hovered ? BRONZE_HOVER : DEEP;
        int topLeft = active ? DEEP : IRON_LIGHT;
        int bottomRight = active ? IRON_LIGHT : DEEP;
        int fill = active ? SLATE_DARK : hovered ? BUTTON_HOVER : PANEL;
        gui.fill(x, y, x2, y2, alpha(outer, opacity));
        gui.fill(x + 1, y + 1, x2 - 1, y + 2, alpha(topLeft, opacity));
        gui.fill(x + 1, y + 1, x + 2, y2 - 1, alpha(topLeft, opacity));
        gui.fill(x + 1, y2 - 2, x2 - 1, y2 - 1, alpha(bottomRight, opacity));
        gui.fill(x2 - 2, y + 1, x2 - 1, y2 - 1, alpha(bottomRight, opacity));
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, alpha(fill, opacity));
    }

    /** Clean 2px minimap border (1px dark outer + 1px iron rim). */
    static void minimapFrame(GuiGraphics gui, int x, int y, int size, float opacity) {
        int x2 = x + size, y2 = y + size;
        gui.fill(x - 2, y - 2, x2 + 2, y - 1, alpha(MINIMAP_FRAME, opacity));
        gui.fill(x - 2, y2 + 1, x2 + 2, y2 + 2, alpha(MINIMAP_FRAME, opacity));
        gui.fill(x - 2, y - 1, x - 1, y2 + 1, alpha(MINIMAP_FRAME, opacity));
        gui.fill(x2 + 1, y - 1, x2 + 2, y2 + 1, alpha(MINIMAP_FRAME, opacity));
        gui.fill(x - 1, y - 1, x2 + 1, y, alpha(MINIMAP_RIM, opacity));
        gui.fill(x - 1, y2, x2 + 1, y2 + 1, alpha(MINIMAP_RIM, opacity));
        gui.fill(x - 1, y, x, y2, alpha(MINIMAP_RIM, opacity));
        gui.fill(x2, y, x2 + 1, y2, alpha(MINIMAP_RIM, opacity));
    }

    void slotSymbol(int symbol, int x, int y) {
        sprite(x + 2, y + 2, 12, 12, symbol * 16, 80, 12, 12, MUTED, .52f);
    }

    void icon(int icon, int x, int y, int color) {
        sprite(x, y, 10, 10, icon * 12, 64, 10, 10, color, 1);
    }

    void bar(int x, int y, int width, float fraction, float trail, int color) {
        bar(x, y, width, 10, fraction, trail, color);
    }

    void bar(int x, int y, int width, int height, float fraction, float trail, int color) {
        int dark = (0xFF << 24) | (((color >> 16 & 255) * 3 / 4) << 16) | (((color >> 8 & 255) * 3 / 4) << 8) | ((color & 255) * 3 / 4);
        int bright = (0xFF << 24) | (color & 0xFFFFFF);
        forgedBar(x, y, width, height, fraction, trail, dark, bright);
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
        ArcaneSkin.centerText(gui, font, net.minecraft.network.chat.Component.literal(value), x, y, color);
    }
}
