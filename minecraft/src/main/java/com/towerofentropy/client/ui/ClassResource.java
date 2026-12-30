package com.towerofentropy.client.ui;

import net.minecraft.client.player.LocalPlayer;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

record ClassResource(Kind kind, float current, float capacity) {
    enum Kind {
        MANA(MANA_DARK, MANA_BRIGHT),
        STAMINA(STAMINA_DARK, STAMINA_BRIGHT),
        VIGOR(VIGOR_DARK, VIGOR_BRIGHT);

        final int dark;
        final int bright;

        Kind(int dark, int bright) {
            this.dark = dark;
            this.bright = bright;
        }
    }

    static ClassResource from(LocalPlayer player) {
        var role = ClientRpg.role();
        if (role == null) return null;
        Kind kind = switch (role) {
            case WARRIOR -> Kind.VIGOR;
            case ARCHER -> Kind.STAMINA;
            case MAGE -> Kind.MANA;
        };
        return new ClassResource(kind, ClientRpg.amount("resource"), ClientRpg.capacity());
    }

    static int height() {
        return HudConfig.NUMBERS.get() ? 15 : 9;
    }

    void draw(ArcaneGraphics art, int x, int y, int width) {
        // Forged-iron icon frame on the left of the resource bar
        ArcaneGraphics.ironIconFrame(art.gui, 0, y + 1, 13, 1f);
        art.icon(ArcaneGraphics.GAIN, 2, y + 3, kind.bright & 0xFFFFFF);

        int barH = HudConfig.NUMBERS.get() ? 14 : 7;
        art.forgedBar(x, y, width, barH, HudData.fraction(current, capacity), 0f, kind.dark, kind.bright);
        if (HudConfig.NUMBERS.get()) {
            int cur = Math.round(Math.max(0f, current));
            int max = Math.max(1, Math.round(capacity));
            PlayerResources.drawBarValue(art, cur + " / " + max, x + width / 2f, y + 3.8f, 0.78f, IVORY, 1f);
        }
    }
}
