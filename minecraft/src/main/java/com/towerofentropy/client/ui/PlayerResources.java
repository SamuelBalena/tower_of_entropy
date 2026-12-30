package com.towerofentropy.client.ui;

import static com.towerofentropy.client.ui.ArcaneGraphics.*;
import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class PlayerResources {
    static final int WIDTH = 122;
    private static final int PRIMARY_HEIGHT = 15;
    private static final int BAR_X = 14, BAR_WIDTH = WIDTH - BAR_X;

    int contentHeight(HudData data) {
        int height = PRIMARY_HEIGHT + (data.absorption > 0 ? 2 : 0);
        if (data.showFood) height = 2 * PRIMARY_HEIGHT + 4;
        if (data.classResource != null || data.showAir) {
            height = (data.showFood ? 2 : 1) * (PRIMARY_HEIGHT + 4);
            if (data.classResource != null) height += ClassResource.height();
            if (data.showAir) height += 8;
        }
        return height;
    }

    void render(ArcaneGraphics art, HudData data, HudMotion motion, float health, float food) {
        if(health>0) {
        var healthArt=art.faded(health);
        art.gui.setColor(1,1,1,health);
        boolean critical = data.health > 0 && data.healthFraction() <= CRITICAL_THRESHOLD;
        ArcaneSkin.Sprite.STAT_HEALTH.draw(art.gui, 0, 2, 12, 12);
        healthArt.bar(BAR_X, 0, BAR_WIDTH, PRIMARY_HEIGHT, data.healthFraction(), motion.trail(), data.healthColor);
        if (ClientRpg.amount("shield") > 0) {
            healthArt.fillMeter(BAR_X + 2, 2, BAR_WIDTH - 4, 2,
                    HudData.fraction(ClientRpg.amount("shield"), ClientRpg.amount("shieldMax")), 0xCEDBF6);
        }
        if (data.absorption > 0) {
            healthArt.fillMeter(BAR_X + 2, PRIMARY_HEIGHT, BAR_WIDTH - 4, 2,
                    HudData.fraction(data.absorption, data.maxHealth), ABSORPTION);
        } else {
            int glow = critical ? motion.criticalGlow() : Math.round(motion.recovery() * 115);
            if (glow > 0) art.gui.fill(BAR_X + 2, PRIMARY_HEIGHT - 1, WIDTH - 2, PRIMARY_HEIGHT, Math.round(glow*health) << 24 | (GOLD & 0xFFFFFF));
        }
        if (HudConfig.NUMBERS.get()) {
            String hp = AttributeDisplay.integer(data.health);
            String maxHp = AttributeDisplay.integer(Math.max(1f, data.maxHealth));
            drawBarValue(art, hp + " / " + maxHp, BAR_X + BAR_WIDTH / 2f, 4.5f, 0.8f, IVORY, health);
        }

        art.gui.setColor(1,1,1,1);
        }
        int next = PRIMARY_HEIGHT + 4;
        if (data.showFood) {
            if (food>0) {
            art.gui.setColor(1,1,1,food);
            ArcaneSkin.Sprite.HUNGER.draw(art.gui, 0, next + 2, 12, 12);
            art.faded(food).bar(BAR_X, next, BAR_WIDTH, PRIMARY_HEIGHT, HudData.fraction(data.food, 20), 0, AMBER);
            if (HudConfig.NUMBERS.get()) {
                drawBarValue(art, data.food + " / 20", BAR_X + BAR_WIDTH / 2f, next + 4.5f, 0.8f, IVORY, food);
            }
            art.gui.setColor(1,1,1,1);
            }
            next += PRIMARY_HEIGHT + 4;
        }
        if (data.classResource != null) {
            data.classResource.draw(art, BAR_X, next, BAR_WIDTH);
            next += ClassResource.height();
        }
        if (data.showAir) {
            art.icon(BREATH, 1, next, AIR);
            art.bar(BAR_X, next, BAR_WIDTH, HudData.fraction(data.air, data.maxAir), 0, AIR);
        }
    }

    static void drawBarValue(ArcaneGraphics art, String text, float centerX, float y, float scale, int rgb, float opacity) {
        int alpha = Math.round(255 * Math.min(1f, Math.max(0f, opacity)));
        if (alpha < 8) return;
        var font = ArcaneFont.get();
        var comp = net.minecraft.network.chat.Component.literal(text);
        var pose = art.gui.pose();
        pose.pushPose();
        try {
            pose.translate(centerX, y, 0);
            pose.scale(scale, scale, 1);
            font.drawOutlined(art.gui, comp, -font.width(comp) / 2f, 0, alpha << 24 | (rgb & 0xFFFFFF), 0.6f);
        } finally {
            pose.popPose();
        }
    }
}
