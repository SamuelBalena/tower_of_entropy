package com.towerofentropy.client.ui;

import net.minecraft.client.player.LocalPlayer;

record ClassResource(Kind kind, float current, float capacity) {
    enum Kind {
        MANA(0x72B9D2), STAMINA(0x52C095), VIGOR(0xD7B66B);

        final int color;

        Kind(int color) {
            this.color = color;
        }
    }

    static ClassResource from(LocalPlayer player) {
        // Connect the player's synchronized class resource here when a gameplay system supplies one.
        return null;
    }

    void draw(ArcaneGraphics art, int x, int y, int width) {
        art.gui.fill(x, y, x + width, y + 4, ArcaneTheme.SHADOW);
        art.fillMeter(x + 1, y + 1, width - 2, 2, HudData.fraction(current, capacity), kind.color);
    }
}
