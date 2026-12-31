package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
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

    // 8-bit matte dark-fantasy palettes (quantized highlight / base / shadow / crisp tip)
    private static final int TRACK_BG = 0xE6141418;
    private static final int TRACK_TOP_SHADOW = 0xE60D0D0F;

    private static final int CRIMSON_HI = 0xFFB9313B;
    private static final int CRIMSON_BASE = 0xFF9E1F28;
    private static final int CRIMSON_SHD = 0xFF74141B;
    private static final int CRIMSON_TIP = 0xFFCC4B54;

    private static final int AMBER_HI = 0xFFCE8B32;
    private static final int AMBER_BASE = 0xFFB8741E;
    private static final int AMBER_SHD = 0xFF875112;
    private static final int AMBER_TIP = 0xFFDDA14B;

    private static final int MOSS_HI = 0xFF55944E;
    private static final int MOSS_BASE = 0xFF3E7A38;
    private static final int MOSS_SHD = 0xFF2B5927;
    private static final int MOSS_TIP = 0xFF6CAD64;

    private static final int TEXT_IVORY = 0xFFE6DFD3;

    int contentHeight(HudData data) {
        return HEIGHT;
    }

    void render(ArcaneGraphics art, HudData data, HudMotion motion, float health, float food) {
        HudLayoutConfig cfg = HudLayoutConfig.current();
        float elemAlpha = cfg.status.opacity;
        boolean animate = cfg.animateBars;
        double animSec = (Util.getMillis() % 3_600_000L) / 1000.0;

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

        // Bar 1: Health (8-bit matte crimson, full width)
        if (health > 0f) {
            float a = health * elemAlpha;
            boolean critical = data.health > 0 && data.healthFraction() <= CRITICAL_THRESHOLD;
            int hiCol = data.healthColor == RUBY ? CRIMSON_HI : brighten(data.healthColor);
            int baseCol = data.healthColor == RUBY ? CRIMSON_BASE : (0xFF << 24) | (data.healthColor & 0xFFFFFF);
            int shdCol = data.healthColor == RUBY ? CRIMSON_SHD : darken(data.healthColor);
            int tipCol = data.healthColor == RUBY ? CRIMSON_TIP : brighten(hiCol);
            double speed = critical ? 17.0 : 10.0;
            drawPixelBar(gui, BAR_X, y, BAR_WIDTH, HEALTH_H, data.healthFraction(), motion.trail(),
                    hiCol, baseCol, shdCol, tipCol, a, animate, animSec, speed, 0.0, critical);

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

        // Bar 2: Hunger (8-bit matte amber/ochre, full width, glued directly below health)
        if (data.showFood && food > 0f) {
            float a = food * elemAlpha;
            drawPixelBar(gui, BAR_X, y, BAR_WIDTH, FOOD_H, HudData.fraction(data.food, 20), 0f,
                    AMBER_HI, AMBER_BASE, AMBER_SHD, AMBER_TIP, a, animate, animSec, 7.0, 5.0, false);
            if (numbersMaster && cfg.showFoodNumbers) {
                drawBarValue(art, data.food + " / 20", BAR_X + BAR_WIDTH / 2f, y + 2.8f, 0.76f, TEXT_IVORY, a);
            }
            y += FOOD_H;
        }

        // Bar 3: Stamina / Mana / Fury (8-bit matte moss green, slender 7px height, 75% width, glued below hunger)
        if (data.classResource != null) {
            float frac = HudData.fraction(data.classResource.current(), data.classResource.capacity());
            drawPixelBar(gui, BAR_X, y, RESOURCE_WIDTH, RESOURCE_H, frac, 0f,
                    MOSS_HI, MOSS_BASE, MOSS_SHD, MOSS_TIP, elemAlpha, animate, animSec, 13.5, 11.0, false);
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
            drawPixelBar(gui, BAR_X, airY, RESOURCE_WIDTH, 3, HudData.fraction(data.air, data.maxAir), 0f,
                    0xFF81BCE8, 0xFF5D9AC7, 0xFF3E6E94, 0xFFA2D2F5, elemAlpha, false, animSec, 0.0, 0.0, false);
        }

        gui.setColor(1f, 1f, 1f, 1f);
    }

    /**
     * Draws an 8-bit quantized matte bar with discrete horizontal bands, crisp right tip edge,
     * and procedural pixel-art animation strictly clamped to [x, x + filled] in local bar space.
     */
    private static void drawPixelBar(GuiGraphics gui, int x, int y, int w, int h,
                                     float fraction, float trail,
                                     int hiCol, int baseCol, int shdCol, int tipCol,
                                     float opacity, boolean animate, double animSec,
                                     double speedPxPerSec, double phaseOffset, boolean criticalPulse) {
        // Dark matte empty track + 1px top depth line (no shimmer on empty track)
        gui.fill(x, y, x + w, y + h, alpha(TRACK_BG, opacity));
        if (h >= 4) {
            gui.fill(x, y, x + w, y + 1, alpha(TRACK_TOP_SHADOW, opacity));
        }

        // Damage trail (behind active fill)
        if (trail > fraction) {
            int tw = Math.round(w * Math.min(1f, Math.max(0f, trail)));
            if (tw > 0) gui.fill(x, y, x + tw, y + h, alpha(SILVER_ACCENT, opacity * 0.50f));
        }

        int filled = Math.round(w * Math.min(1f, Math.max(0f, fraction)));
        if (filled <= 0) return;

        int fillRight = x + filled;
        int topBand = h >= 10 ? 2 : 1;
        int botBand = h >= 10 ? 2 : 1;

        // Quantized 8-bit horizontal bands (flat matte colors, zero smooth gradient)
        gui.fill(x, y, fillRight, y + topBand, alpha(hiCol, opacity));
        if (h > topBand + botBand) {
            gui.fill(x, y + topBand, fillRight, y + h - botBand, alpha(baseCol, opacity));
        }
        gui.fill(x, y + h - botBand, fillRight, y + h, alpha(shdCol, opacity));

        // Procedural pixel-art animation strictly clamped inside [x, fillRight] and [y, y + h]
        if (animate && h >= 5 && filled >= 3) {
            int shimmerCol = alpha(0x28FFFFFF, opacity); // ~16% matte diagonal shimmer
            int period = 18;
            int bandW = 3;
            int shift = (int) Math.floor(animSec * speedPxPerSec + phaseOffset);

            // 1) Stepped 1px-per-row diagonal shimmer bands (bottom-left -> top-right)
            for (int ry = 0; ry < h; ry++) {
                int rowShift = h - 1 - ry;
                int startMod = Math.floorMod(shift + rowShift, period);
                for (int sx = startMod - period; sx < filled; sx += period) {
                    int x0 = x + Math.max(0, sx);
                    int x1 = x + Math.min(filled, sx + bandW);
                    if (x1 > x0) {
                        gui.fill(x0, y + ry, x1, y + ry + 1, shimmerCol);
                    }
                }
            }

            // 2) Subtle sparse 2x2 pixel micro-texture drift (~7% contrast)
            int microCol = alpha(0x13FFFFFF, opacity);
            int drift = (int) Math.floor(animSec * (speedPxPerSec * 0.45) + phaseOffset * 3.0);
            int cellW = 10;
            int yMin = y + 1;
            int yMax = y + h - 1;
            for (int row = 0; yMin + row * 4 < yMax; row++) {
                int py0 = yMin + row * 4;
                int py1 = Math.min(yMax, py0 + 2);
                int rowOff = Math.floorMod(drift + row * 5, cellW);
                for (int px = rowOff - cellW; px < filled; px += cellW) {
                    int x0 = x + Math.max(0, px);
                    int x1 = x + Math.min(filled, px + 2);
                    if (x1 > x0 && py1 > py0) {
                        gui.fill(x0, py0, x1, py1, microCol);
                    }
                }
            }
        }

        // Crisp 1px right tip edge when bar is partially filled (subtle pulse when critical)
        if (filled > 1 && filled < w) {
            gui.fill(fillRight - 1, y, fillRight, y + h, alpha(tipCol, opacity));
            if (criticalPulse && animate) {
                float pulse = 0.5f + 0.5f * (float) Math.sin(animSec * 6.5);
                gui.fill(fillRight - 1, y, fillRight, y + h, alpha(0x48FFFFFF, opacity * pulse));
            }
        }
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

        if (hasFood) {
            gui.fill(x, yTop + HEALTH_H - 1, fullRight, yTop + HEALTH_H, deep);
        }
        if (hasRes) {
            gui.fill(x, midY - 1, resRight, midY, deep);
        }

        gui.fill(x - 2, yTop - 2, fullRight + 2, yTop - 1, deep);
        gui.fill(x - 1, yTop - 1, fullRight + 1, yTop, sheen);

        gui.fill(x - 2, yTop - 1, x - 1, botY + 2, deep);
        gui.fill(x - 1, yTop, x, botY + 1, iron);

        gui.fill(fullRight + 1, yTop - 1, fullRight + 2, midY + 2, deep);
        gui.fill(fullRight, yTop, fullRight + 1, midY + 1, iron);

        if (hasRes) {
            gui.fill(resRight, midY, fullRight + 1, midY + 1, iron);
            gui.fill(resRight + 1, midY + 1, fullRight + 2, midY + 2, deep);

            gui.fill(resRight, midY, resRight + 1, botY + 1, iron);
            gui.fill(resRight + 1, midY + 1, resRight + 2, botY + 2, deep);

            gui.fill(x - 1, botY, resRight + 1, botY + 1, iron);
            gui.fill(x - 2, botY + 1, resRight + 2, botY + 2, deep);
        } else {
            gui.fill(x - 1, midY, fullRight + 1, midY + 1, iron);
            gui.fill(x - 2, midY + 1, fullRight + 2, midY + 2, deep);
        }

        gui.fill(x - 1, yTop - 1, x, yTop, rivet);
        gui.fill(fullRight, yTop - 1, fullRight + 1, yTop, rivet);
        gui.fill(fullRight, midY, fullRight + 1, midY + 1, rivet);
        if (hasRes) {
            gui.fill(x - 1, botY, x, botY + 1, rivet);
            gui.fill(resRight, botY, resRight + 1, botY + 1, rivet);
        }
    }

    private static int brighten(int rgb) {
        int r = Math.min(255, ((rgb >> 16) & 255) + 26);
        int g = Math.min(255, ((rgb >> 8) & 255) + 22);
        int b = Math.min(255, (rgb & 255) + 20);
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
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
