package com.towerofentropy.client.ui;

import static com.towerofentropy.client.ui.ArcaneGraphics.*;
import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class PlayerResources {
    static final int WIDTH = 90, HEIGHT = 52;
    private static final int PRIMARY_HEIGHT = 12;
    private static final int BAR_X = 14, BAR_WIDTH = WIDTH - BAR_X;

    void render(ArcaneGraphics art, HudData data, HudMotion motion) {
        boolean critical = data.health > 0 && data.healthFraction() <= CRITICAL_THRESHOLD;
        art.icon(critical ? ALERT : VITAL, 1, 0, critical ? CRITICAL : RUBY);
        art.bar(BAR_X, 0, BAR_WIDTH, PRIMARY_HEIGHT, data.healthFraction(), motion.trail(), data.healthColor);
        if (data.absorption > 0) {
            art.fillMeter(BAR_X + 2, PRIMARY_HEIGHT, BAR_WIDTH - 4, 2,
                    HudData.fraction(data.absorption, data.maxHealth), ABSORPTION);
        } else {
            int glow = critical ? motion.criticalGlow() : Math.round(motion.recovery() * 115);
            if (glow > 0) art.gui.fill(BAR_X + 2, PRIMARY_HEIGHT - 1, WIDTH - 2, PRIMARY_HEIGHT, glow << 24 | (GOLD & 0xFFFFFF));
        }

        int next = 16;
        if (data.showFood) {
            art.icon(FOOD, 1, next, AMBER);
            art.bar(BAR_X, next, BAR_WIDTH, PRIMARY_HEIGHT, HudData.fraction(data.food, 20), 0, AMBER);
            next += 15;
        }
        if (data.classResource != null) {
            data.classResource.draw(art, BAR_X, next, BAR_WIDTH);
            next += 8;
        }
        if (data.showAir) {
            art.icon(BREATH, 1, next, AIR);
            art.bar(BAR_X, next, BAR_WIDTH, HudData.fraction(data.air, data.maxAir), 0, AIR);
        }
    }
}
