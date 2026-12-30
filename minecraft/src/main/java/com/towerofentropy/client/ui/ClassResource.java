package com.towerofentropy.client.ui;

import net.minecraft.client.player.LocalPlayer;

record ClassResource(Kind kind, float current, float capacity) {
    enum Kind {
        MANA(0x3B70BC), STAMINA(0x568E43), VIGOR(0xD77E27);

        final int color;

        Kind(int color) {
            this.color = color;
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
        return HudConfig.NUMBERS.get() ? 13 : 8;
    }

    void draw(ArcaneGraphics art, int x, int y, int width) {
        if (HudConfig.NUMBERS.get()) {
            art.gui.fill(x, y, x + width, y + 10, ArcaneTheme.SHADOW);
            art.fillMeter(x + 1, y + 1, width - 2, 8, HudData.fraction(current, capacity), kind.color);
            int cur = Math.round(Math.max(0f, current));
            int max = Math.max(1, Math.round(capacity));
            PlayerResources.drawBarValue(art, cur + " / " + max, x + width / 2f, y + 2.2f, 0.7f, ArcaneTheme.IVORY, 1f);
        } else {
            art.gui.fill(x, y, x + width, y + 4, ArcaneTheme.SHADOW);
            art.fillMeter(x + 1, y + 1, width - 2, 2, HudData.fraction(current, capacity), kind.color);
        }
    }
}
