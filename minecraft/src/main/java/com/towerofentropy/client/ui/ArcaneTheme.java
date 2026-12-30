package com.towerofentropy.client.ui;

import net.minecraft.resources.ResourceLocation;

final class ArcaneTheme {
    static final ResourceLocation ATLAS = new ResourceLocation("towerofentropy", "textures/gui/arcane_hud.png");
    static final int DEEP = 0xFF171310, BACKGROUND = 0xFF211B17, PANEL = 0xFF352A22, SLOT_FILL = 0xFF2A221C;
    static final int INNER_EDGE = 0xFF594535, OUTER_EDGE = 0xFF857052, ACCENT = 0xFFA78B63;
    static final int BEVEL_LIGHT = 0xFF6B5642, BEVEL_DARK = 0xFF1A1410, BUTTON_HOVER = 0xFF47382D;
    static final int SLOT_LIGHT = 0xFF4D3E31, SLOT_DARK = 0xFF120E0B;
    static final int MINIMAP_FRAME = 0xFF120E0B, MINIMAP_RIM = OUTER_EDGE;
    static final int SELECTION = 0xFFC2A578, IVORY = 0xFFE0D2B8, MUTED = 0xFFB5A58E;
    static final int DISABLED = 0xFF756B5F, SEPARATOR = 0xFF493B30, GOLD = SELECTION, SHADOW = 0xE9171310;
    static final int RUBY = 0xCD3D58, POISON = 0x98AC59, WITHER = 0xA891AE, FROST = 0x86BAD5;
    static final int AMBER = 0xD9A952, VIOLET = 0xA587E4, AIR = 0x72B9D2, SILVER = 0xFFBAC4D3;
    static final int ABSORPTION = 0xE7CA8B, CRITICAL = 0xFFFFB0AD;
    static final int MARGIN = 7, SLOT = 22, HOTBAR = 116;
    static final int ATLAS_WIDTH = 128, ATLAS_HEIGHT = 128;
    static final float CRITICAL_THRESHOLD = 0.25f;

    static int alpha(int color, float opacity) {
        return color & 0xFFFFFF | Math.round((color >>> 24) * opacity) << 24;
    }

    private ArcaneTheme() {}
}
