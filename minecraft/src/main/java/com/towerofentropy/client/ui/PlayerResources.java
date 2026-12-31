package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class PlayerResources {
    static final int WIDTH = 160;
    static final int HEIGHT = 80;

    private static final ResourceLocation DARK_ANGEL_TEX =
            ResourceLocation.fromNamespaceAndPath("towerofentropy", "textures/gui/hud_dark_angel.png");
    private static final int TEX_W = 2816;
    private static final int TEX_H = 1408;

    // Bar stack positioned directly inside the dark angel wing cavity
    private static final int BAR_X = 35;
    private static final int BAR_Y = 34;
    private static final int BAR_WIDTH = 98;
    private static final int HEALTH_H = 12;
    private static final int FOOD_H = 12;
    private static final int RESOURCE_H = 7;
    private static final int RESOURCE_WIDTH = Math.round(BAR_WIDTH * 0.75f);

    // Matte dark-fantasy bar palette (frames match PlayerHotbar: DEEP, IRON_MID, IRON_LIGHT, BRONZE_RIVET)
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
        HudLayoutConfig cfg = HudLayoutConfig.current();
        float elemAlpha = cfg.status.opacity;
        var gui = art.gui;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.setColor(1f, 1f, 1f, elemAlpha);

        // 4 pixel-art UV slices of hud_dark_angel.png (angel + top wing arch + right wingtip + lower robe)
        int uLeft = 616;
        int uRight = 2340;
        int vTop = 596;
        int vBot = 1164;
        gui.blit(DARK_ANGEL_TEX, 0, 0, BAR_X, HEIGHT, 0, 0, uLeft, TEX_H, TEX_W, TEX_H);
        gui.blit(DARK_ANGEL_TEX, BAR_X, 0, BAR_WIDTH, BAR_Y, uLeft, 0, uRight - uLeft, vTop, TEX_W, TEX_H);
        gui.blit(DARK_ANGEL_TEX, BAR_X + BAR_WIDTH, 0, WIDTH - (BAR_X + BAR_WIDTH), HEIGHT, uRight, 0, TEX_W - uRight, TEX_H, TEX_W, TEX_H);
        gui.blit(DARK_ANGEL_TEX, BAR_X, 66, BAR_WIDTH, HEIGHT - 66, uLeft, vBot, uRight - uLeft, TEX_H - vBot, TEX_W, TEX_H);
        gui.setColor(1f, 1f, 1f, 1f);

        boolean numbersMaster = HudConfig.NUMBERS.get();
        int y = BAR_Y;
        int topSectionBottom = y + HEALTH_H + (data.showFood ? FOOD_H : 0);
        int resBottom = topSectionBottom + (data.classResource != null ? RESOURCE_H : 0);

        // Bar 1: Health (matte crimson, full width)
        if (health > 0f) {
            float a = health * elemAlpha;
            int topCol = data.healthColor == RUBY ? CRIMSON_TOP : (0xFF << 24) | (data.healthColor & 0xFFFFFF);
            int botCol = data.healthColor == RUBY ? CRIMSON_BOT : darken(data.healthColor);
            drawSeamlessBar(gui, BAR_X, y, BAR_WIDTH, HEALTH_H, data.healthFraction(), motion.trail(), topCol, botCol, a);

            if (ClientRpg.amount("shield") > 0) {
                float sf = HudData.fraction(ClientRpg.amount("shield"), ClientRpg.amount("shieldMax"));
                int sw = Math.round(BAR_WIDTH * sf);
                if (sw > 0) gui.fill(BAR_X, y, BAR_X + sw, y + 2, alpha(0xFFCEDBF6, a));
            }
            if (data.absorption > 0) {
                float af = HudData.fraction(data.absorption, data.maxHealth);
                int aw = Math.round(BAR_WIDTH * af);
                if (aw > 0) gui.fill(BAR_X, y + HEALTH_H - 2, BAR_X + aw, y + HEALTH_H, alpha(ABSORPTION, a));
            } else {
                boolean critical = data.health > 0 && data.healthFraction() <= CRITICAL_THRESHOLD;
                int glow = critical ? motion.criticalGlow() : Math.round(motion.recovery() * 115);
                if (glow > 0) {
                    gui.fill(BAR_X, y + HEALTH_H - 1, BAR_X + BAR_WIDTH, y + HEALTH_H,
                            Math.round(glow * a) << 24 | (SILVER_ACCENT & 0xFFFFFF));
                }
            }
            if (numbersMaster && cfg.showHealthNumbers) {
                String hp = AttributeDisplay.integer(data.health);
                String maxHp = AttributeDisplay.integer(Math.max(1f, data.maxHealth));
                drawBarValue(art, hp + " / " + maxHp, BAR_X + BAR_WIDTH / 2f, y + 2.8f, 0.76f, TEXT_IVORY, a);
            }
        }
        y += HEALTH_H;

        // Bar 2: Hunger (amber/ochre, full width, glued directly below health)
        if (data.showFood && food > 0f) {
            float a = food * elemAlpha;
            drawSeamlessBar(gui, BAR_X, y, BAR_WIDTH, FOOD_H, HudData.fraction(data.food, 20), 0f, AMBER_TOP, AMBER_BOT, a);
            if (numbersMaster && cfg.showFoodNumbers) {
                drawBarValue(art, data.food + " / 20", BAR_X + BAR_WIDTH / 2f, y + 2.8f, 0.76f, TEXT_IVORY, a);
            }
            y += FOOD_H;
        }

        // Bar 3: Stamina / Mana / Fury (moss green, slender 7px height, 75% width, glued below hunger)
        if (data.classResource != null) {
            float frac = HudData.fraction(data.classResource.current(), data.classResource.capacity());
            drawSeamlessBar(gui, BAR_X, y, RESOURCE_WIDTH, RESOURCE_H, frac, 0f, MOSS_TOP, MOSS_BOT, elemAlpha);
            if (numbersMaster && cfg.showResourceNumbers) {
                int cur = Math.round(Math.max(0f, data.classResource.current()));
                int max = Math.max(1, Math.round(data.classResource.capacity()));
                drawBarValue(art, cur + " / " + max, BAR_X + RESOURCE_WIDTH / 2f, y + 1.2f, 0.56f, TEXT_IVORY, elemAlpha * 0.96f);
            }
            y += RESOURCE_H;
        }

        // Cohesive stepped pixel-art frame matching PlayerHotbar palette (DEEP + IRON_MID + IRON_LIGHT + BRONZE_RIVET)
        if (cfg.showBarFrame) {
            drawSteppedHotbarFrame(gui, BAR_X, BAR_Y, BAR_WIDTH, RESOURCE_WIDTH, topSectionBottom, resBottom,
                    data.showFood, data.classResource != null, elemAlpha);
        }

        // Underwater air indicator (thin seamless strip below resource bar when submerged)
        if (data.showAir) {
            int airY = y + (cfg.showBarFrame ? 3 : 1);
            drawSeamlessBar(gui, BAR_X, airY, RESOURCE_WIDTH, 3, HudData.fraction(data.air, data.maxAir), 0f,
                    0xFF6BA8D6, 0xFF42739A, elemAlpha);
        }

        gui.setColor(1f, 1f, 1f, 1f);
    }

    /**
     * Pixel-art frame around the glued 3-bar stepped silhouette using exact PlayerHotbar colors:
     * 1px DEEP outer outline, 1px IRON_MID bevel with IRON_LIGHT top sheen, 1px dark dividers between bars,
     * and subtle BRONZE_RIVET corner accents.
     */
    private static void drawSteppedHotbarFrame(GuiGraphics gui, int x, int yTop, int fullW, int resW,
                                               int midY, int botY, boolean hasFood, boolean hasRes, float opacity) {
        int deep = alpha(DEEP, opacity);
        int iron = alpha(IRON_MID, opacity);
        int sheen = alpha(IRON_LIGHT, opacity);
        int rivet = alpha(BRONZE_RIVET, opacity);
        int fullRight = x + fullW;
        int resRight = x + resW;

        // 1px dark horizontal dividers between glued bars (no transparent gap)
        if (hasFood) {
            gui.fill(x, yTop + HEALTH_H - 1, fullRight, yTop + HEALTH_H, deep);
        }
        if (hasRes) {
            gui.fill(x, midY - 1, resRight, midY, deep);
        }

        // Top outer edge (2px: 1px DEEP + 1px IRON_LIGHT sheen)
        gui.fill(x - 2, yTop - 2, fullRight + 2, yTop - 1, deep);
        gui.fill(x - 1, yTop - 1, fullRight + 1, yTop, sheen);

        // Left outer edge (full height down to botY)
        gui.fill(x - 2, yTop - 1, x - 1, botY + 2, deep);
        gui.fill(x - 1, yTop, x, botY + 1, iron);

        // Right outer edge of upper full-width bars (health + food)
        gui.fill(fullRight + 1, yTop - 1, fullRight + 2, midY + 2, deep);
        gui.fill(fullRight, yTop, fullRight + 1, midY + 1, iron);

        if (hasRes) {
            // Stepped underside of the food bar to the right of the 75%-width 3rd bar
            gui.fill(resRight, midY, fullRight + 1, midY + 1, iron);
            gui.fill(resRight + 1, midY + 1, fullRight + 2, midY + 2, deep);

            // Right outer edge of the 75%-width 3rd bar
            gui.fill(resRight, midY, resRight + 1, botY + 1, iron);
            gui.fill(resRight + 1, midY + 1, resRight + 2, botY + 2, deep);

            // Bottom outer edge of the 3rd bar
            gui.fill(x - 1, botY, resRight + 1, botY + 1, iron);
            gui.fill(x - 2, botY + 1, resRight + 2, botY + 2, deep);
        } else {
            // Bottom outer edge when no 3rd bar
            gui.fill(x - 1, midY, fullRight + 1, midY + 1, iron);
            gui.fill(x - 2, midY + 1, fullRight + 2, midY + 2, deep);
        }

        // Subtle aged-bronze rivets at outer corners (same muted bronze as hotbar)
        gui.fill(x - 1, yTop - 1, x, yTop, rivet);
        gui.fill(fullRight, yTop - 1, fullRight + 1, yTop, rivet);
        gui.fill(fullRight, midY, fullRight + 1, midY + 1, rivet);
        if (hasRes) {
            gui.fill(x - 1, botY, x, botY + 1, rivet);
            gui.fill(resRight, botY, resRight + 1, botY + 1, rivet);
        }
    }

    private static void drawSeamlessBar(GuiGraphics gui, int x, int y, int w, int h,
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
