package com.towerofentropy.client.ui;

import net.minecraft.resources.ResourceLocation;

final class ArcaneTheme {
    static final ResourceLocation ATLAS = new ResourceLocation("towerofentropy", "textures/gui/arcane_hud.png");

    // Dark Fantasy slate, charcoal & forged-iron palette
    static final int DEEP = 0xFF0D0D0F, BACKGROUND = 0xFF1D1D20, PANEL = 0xFF222226, SLATE_DARK = 0xFF1A1A1C;
    static final int SLOT_FILL = 0xFF141416, EQUIP_SLOT_FILL = 0xFF121214;
    static final int IRON_DARK = 0xFF2D2C30, IRON_MID = 0xFF38373D, IRON_LIGHT = 0xFF4A4850;
    static final int BRONZE_RIVET = 0xFF635849, BRONZE_HOVER = 0xFF8C7F6E, SILVER_ACCENT = 0xFFB8AE9C;

    static final int INNER_EDGE = IRON_DARK, OUTER_EDGE = IRON_LIGHT, ACCENT = BRONZE_HOVER;
    static final int BEVEL_LIGHT = IRON_LIGHT, BEVEL_DARK = DEEP, BUTTON_HOVER = 0xFF2A2A2F;
    static final int SLOT_LIGHT = 0xFF3E3E44, SLOT_OUTER = 0xFF2A2A2E, SLOT_DARK = 0xFF0D0D0F;
    static final int MINIMAP_FRAME = DEEP, MINIMAP_RIM = IRON_LIGHT;
    static final int SELECTION = SILVER_ACCENT, IVORY = 0xFFD8D0C5, MUTED = 0xFF8E8880;
    static final int DISABLED = 0xFF5A5652, SEPARATOR = IRON_MID, GOLD = BRONZE_HOVER, SHADOW = 0xE90D0D0F;

    // HUD status bar fills (dark crimson, aged amber, dark moss green, arcane blue)
    static final int HEALTH_DARK = 0xFF8C1C24, HEALTH_BRIGHT = 0xFFB2222E;
    static final int HUNGER_DARK = 0xFF8A5A1E, HUNGER_BRIGHT = 0xFFB07527;
    static final int STAMINA_DARK = 0xFF1F5C2E, STAMINA_BRIGHT = 0xFF2E8A44;
    static final int MANA_DARK = 0xFF1F4478, MANA_BRIGHT = 0xFF3167B0;
    static final int VIGOR_DARK = 0xFF7D4416, VIGOR_BRIGHT = 0xFFA85E22;

    static final int RUBY = 0xB2222E, POISON = 0x6F8C3D, WITHER = 0x7A6884, FROST = 0x689BB8;
    static final int AMBER = 0xB07527, VIOLET = 0x7D67B0, AIR = 0x5A99B8, SILVER = 0xFFBAC4D3;
    static final int ABSORPTION = 0xC9AC6B, CRITICAL = 0xFFFFB0AD;
    static final int MARGIN = 7, SLOT = 22, HOTBAR = 116;
    static final int ATLAS_WIDTH = 128, ATLAS_HEIGHT = 128;
    static final float CRITICAL_THRESHOLD = 0.25f;

    static int alpha(int color, float opacity) {
        return color & 0xFFFFFF | Math.round((color >>> 24) * opacity) << 24;
    }

    private ArcaneTheme() {}
}
