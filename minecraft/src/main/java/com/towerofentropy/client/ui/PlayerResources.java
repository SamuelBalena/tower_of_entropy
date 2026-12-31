package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class PlayerResources {
    static final int WIDTH = 160;
    static final int HEIGHT = 80;

    private static final ResourceLocation DARK_ANGEL_TEX =
            new ResourceLocation("towerofentropy", "textures/gui/hud_dark_angel.png");
    private static final int TEX_W = 2816;
    private static final int TEX_H = 1408;

    // Bar stack positioned directly inside the dark angel wing cavity (zero spacing, zero outer borders)
    private static final int BAR_X = 35;
    private static final int BAR_Y = 34;
    private static final int BAR_WIDTH = 98;
    private static final int HEALTH_H = 13;
    private static final int FOOD_H = 13;
    private static final int RESOURCE_H = 5;
    private static final int RESOURCE_WIDTH = Math.round(BAR_WIDTH * 0.75f);

    // Matte dark-fantasy bar palette
    private static final int TRACK_BG = 0xE6111114;
    private static final int CRIMSON_TOP = 0xFF9E1F28;
    private static final int CRIMSON_BOT = 0xFF74141B;
    private static final int AMBER_TOP = 0xFFB8741E;
    private static final int AMBER_BOT = 0xFF875112;
    private static final int MOSS_TOP = 0xFF3E7A38;
    private static final int MOSS_BOT = 0xFF2B5927;
    private static final int TEXT_IVORY = 0xFFE6DFD3;

    int contentHeight(HudData data) {
        return HEIGHT;
    }

    void render(ArcaneGraphics art, HudData data, HudMotion motion, float health, float food) {
        var gui = art.gui;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.setColor(1f, 1f, 1f, 1f);

        // Draw the 4 pixel-art frame slices of hud_dark_angel.png (angel + top wing arch + right wingtip + lower robe)
        // leaving the inner bar cavity (35,34)..(133,66) clean so static mockup bars never bleed through.
        int uLeft = 616;
        int uRight = 2340;
        int vTop = 596;
        int vBot = 1164;
        // Left angel body
        gui.blit(DARK_ANGEL_TEX, 0, 0, BAR_X, HEIGHT, 0, 0, uLeft, TEX_H, TEX_W, TEX_H);
        // Top wing arch
        gui.blit(DARK_ANGEL_TEX, BAR_X, 0, BAR_WIDTH, BAR_Y, uLeft, 0, uRight - uLeft, vTop, TEX_W, TEX_H);
        // Right wingtip
        gui.blit(DARK_ANGEL_TEX, BAR_X + BAR_WIDTH, 0, WIDTH - (BAR_X + BAR_WIDTH), HEIGHT, uRight, 0, TEX_W - uRight, TEX_H, TEX_W, TEX_H);
        // Bottom robe shadow
        gui.blit(DARK_ANGEL_TEX, BAR_X, 66, BAR_WIDTH, HEIGHT - 66, uLeft, vBot, uRight - uLeft, TEX_H - vBot, TEX_W, TEX_H);

        int y = BAR_Y;

        // Bar 1: Health (matte crimson, full width, centered "20 / 20")
        if (health > 0f) {
            int topCol = data.healthColor == RUBY ? CRIMSON_TOP : (0xFF << 24) | (data.healthColor & 0xFFFFFF);
            int botCol = data.healthColor == RUBY ? CRIMSON_BOT : darken(data.healthColor);
            drawSeamlessBar(gui, BAR_X, y, BAR_WIDTH, HEALTH_H, data.healthFraction(), motion.trail(), topCol, botCol, health);

            if (ClientRpg.amount("shield") > 0) {
                float sf = HudData.fraction(ClientRpg.amount("shield"), ClientRpg.amount("shieldMax"));
                int sw = Math.round(BAR_WIDTH * sf);
                if (sw > 0) gui.fill(BAR_X, y, BAR_X + sw, y + 2, alpha(0xFFCEDBF6, health));
            }
            if (data.absorption > 0) {
                float af = HudData.fraction(data.absorption, data.maxHealth);
                int aw = Math.round(BAR_WIDTH * af);
                if (aw > 0) gui.fill(BAR_X, y + HEALTH_H - 2, BAR_X + aw, y + HEALTH_H, alpha(ABSORPTION, health));
            } else {
                boolean critical = data.health > 0 && data.healthFraction() <= CRITICAL_THRESHOLD;
                int glow = critical ? motion.criticalGlow() : Math.round(motion.recovery() * 115);
                if (glow > 0) {
                    gui.fill(BAR_X, y + HEALTH_H - 1, BAR_X + BAR_WIDTH, y + HEALTH_H,
                            Math.round(glow * health) << 24 | (SILVER_ACCENT & 0xFFFFFF));
                }
            }
            if (HudConfig.NUMBERS.get()) {
                String hp = AttributeDisplay.integer(data.health);
                String maxHp = AttributeDisplay.integer(Math.max(1f, data.maxHealth));
                drawBarValue(art, hp + " / " + maxHp, BAR_X + BAR_WIDTH / 2f, y + 3.2f, 0.78f, TEXT_IVORY, health);
            }
        }
        y += HEALTH_H;

        // Bar 2: Hunger (amber/ochre, full width, glued directly below health, centered "12 / 20")
        if (data.showFood && food > 0f) {
            drawSeamlessBar(gui, BAR_X, y, BAR_WIDTH, FOOD_H, HudData.fraction(data.food, 20), 0f, AMBER_TOP, AMBER_BOT, food);
            if (HudConfig.NUMBERS.get()) {
                drawBarValue(art, data.food + " / 20", BAR_X + BAR_WIDTH / 2f, y + 3.2f, 0.78f, TEXT_IVORY, food);
            }
            y += FOOD_H;
        }

        // Bar 3: Stamina / Mana / Fury (moss green, slender ~1/3 height, 75% width, glued directly below hunger)
        if (data.classResource != null) {
            float frac = HudData.fraction(data.classResource.current(), data.classResource.capacity());
            drawSeamlessBar(gui, BAR_X, y, RESOURCE_WIDTH, RESOURCE_H, frac, 0f, MOSS_TOP, MOSS_BOT, 1f);
            if (HudConfig.NUMBERS.get()) {
                int cur = Math.round(Math.max(0f, data.classResource.current()));
                int max = Math.max(1, Math.round(data.classResource.capacity()));
                drawBarValue(art, cur + " / " + max, BAR_X + RESOURCE_WIDTH / 2f, y + 0.6f, 0.50f, TEXT_IVORY, 0.92f);
            }
            y += RESOURCE_H;
        }

        // Underwater air indicator (thin seamless strip below resource bar when submerged)
        if (data.showAir) {
            drawSeamlessBar(gui, BAR_X, y + 1, RESOURCE_WIDTH, 3, HudData.fraction(data.air, data.maxAir), 0f,
                    0xFF6BA8D6, 0xFF42739A, 1f);
        }

        gui.setColor(1f, 1f, 1f, 1f);
    }

    private static void drawSeamlessBar(net.minecraft.client.gui.GuiGraphics gui, int x, int y, int w, int h,
                                        float fraction, float trail, int topColor, int botColor, float opacity) {
        gui.fill(x, y, x + w, y + h, alpha(TRACK_BG, opacity));
        if (trail > fraction) {
            int tw = Math.round(w * Math.min(1f, Math.max(0f, trail)));
            if (tw > 0) gui.fill(x, y, x + tw, y + h, alpha(SILVER_ACCENT, opacity * 0.55f));
        }
        int filled = Math.round(w * Math.min(1f, Math.max(0f, fraction)));
        if (filled > 0) {
            gui.fillGradient(x, y, x + filled, y + h, alpha(topColor, opacity), alpha(botColor, opacity));
            if (h >= 6) {
                gui.fill(x, y, x + filled, y + 1, alpha(0x28FFFFFF, opacity));
            }
        }
    }

    private static int darken(int rgb) {
        int r = ((rgb >> 16) & 255) * 3 / 4;
        int g = ((rgb >> 8) & 255) * 3 / 4;
        int b = (rgb & 255) * 3 / 4;
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    static void drawBarValue(ArcaneGraphics art, String text, float centerX, float y, float scale, int rgb, float opacity) {
        int alpha = Math.round(255 * Math.min(1f, Math.max(0f, opacity)));
        if (alpha < 8) return;
        var font = ArcaneFont.get();
        var comp = Component.literal(text);
        var pose = art.gui.pose();
        pose.pushPose();
        try {
            pose.translate(centerX, y, 0);
            pose.scale(scale, scale, 1);
            art.gui.drawString(font, comp, Math.round(-font.width(comp) / 2f), 0, alpha << 24 | (rgb & 0xFFFFFF), false);
        } finally {
            pose.popPose();
        }
    }
}