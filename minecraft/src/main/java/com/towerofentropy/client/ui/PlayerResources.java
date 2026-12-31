package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class PlayerResources {
    static final int BASE_WIDTH = 160;
    static final int WIDTH = 196;
    static final int HEIGHT = 80;

    private static final ResourceLocation DARK_ANGEL_TEX =
            ResourceLocation.fromNamespaceAndPath("towerofentropy", "textures/gui/hud_dark_angel.png");
    private static final int TEX_W = 2816;
    private static final int TEX_H = 1408;

    private static final int BAR_X = 35;
    private static final int BAR_Y = 34;
    private static final int RIGHT_WING_W = 27;
    private static final int BAR_WIDTH = WIDTH - BAR_X - RIGHT_WING_W; // 134px
    private static final int HEALTH_H = 12;
    private static final int FOOD_H = 12;
    private static final int RESOURCE_H = 7;
    private static final int RESOURCE_WIDTH = Math.round(BAR_WIDTH * 0.75f); // 101px

    // 8-bit matte dark-fantasy palettes (shadow / body / crest / foam)
    private static final int TRACK_BG = 0xE6141418;
    private static final int TRACK_TOP_SHADOW = 0xE60D0D0F;

    private static final int CRIMSON_SHD = 0xFF74141B;
    private static final int CRIMSON_BODY = 0xFF9E1F28;
    private static final int CRIMSON_CREST = 0xFFB9313B;
    private static final int CRIMSON_FOAM = 0xFFCC4B54;

    private static final int AMBER_SHD = 0xFF875112;
    private static final int AMBER_BODY = 0xFFB8741E;
    private static final int AMBER_CREST = 0xFFCE8B32;
    private static final int AMBER_FOAM = 0xFFDDA14B;

    private static final int MOSS_SHD = 0xFF2B5927;
    private static final int MOSS_BODY = 0xFF3E7A38;
    private static final int MOSS_CREST = 0xFF55944E;
    private static final int MOSS_FOAM = 0xFF6CAD64;

    private static final int TEXT_IVORY = 0xFFE6DFD3;

    private final BarLiquidPhysics waves = new BarLiquidPhysics();
    private long lastStepMs = -1L;

    int contentHeight(HudData data) {
        return HEIGHT;
    }

    void render(ArcaneGraphics art, HudData data, HudMotion motion, float health, float food) {
        HudLayoutConfig cfg = HudLayoutConfig.current();
        float elemAlpha = cfg.status.opacity;
        boolean animate = cfg.animateBars;
        if (animate) {
            long now = Util.getMillis();
            float dt = lastStepMs < 0L ? 0.016f : (now - lastStepMs) / 1000f;
            lastStepMs = now;
            waves.step(dt);
        }

        var gui = art.gui;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.setColor(1f, 1f, 1f, elemAlpha);

        // 4 pixel-art UV slices of hud_dark_angel.png
        int uLeft = 616;
        int uRight = 2340;
        int vTop = 596;
        int vBot = 1164;
        gui.blit(DARK_ANGEL_TEX, 0, 0, BAR_X, HEIGHT, 0, 0, uLeft, TEX_H, TEX_W, TEX_H);
        gui.blit(DARK_ANGEL_TEX, BAR_X, 0, BAR_WIDTH, BAR_Y, uLeft, 0, uRight - uLeft, vTop, TEX_W, TEX_H);
        gui.blit(DARK_ANGEL_TEX, BAR_X + BAR_WIDTH, 0, RIGHT_WING_W, HEIGHT, uRight, 0, TEX_W - uRight, TEX_H, TEX_W, TEX_H);
        gui.blit(DARK_ANGEL_TEX, BAR_X, 66, BAR_WIDTH, HEIGHT - 66, uLeft, vBot, uRight - uLeft, TEX_H - vBot, TEX_W, TEX_H);
        gui.setColor(1f, 1f, 1f, 1f);

        boolean numbersMaster = HudConfig.NUMBERS.get();
        int y = BAR_Y;
        int topSectionBottom = y + HEALTH_H + (data.showFood ? FOOD_H : 0);
        int resBottom = topSectionBottom + (data.classResource != null ? RESOURCE_H : 0);

        // Bar 1: Health
        if (health > 0f) {
            float a = health * elemAlpha;
            boolean critical = data.health > 0 && data.healthFraction() <= CRITICAL_THRESHOLD;
            int shdCol = data.healthColor == RUBY ? CRIMSON_SHD : darken(data.healthColor);
            int bodyCol = data.healthColor == RUBY ? CRIMSON_BODY : (0xFF << 24) | (data.healthColor & 0xFFFFFF);
            int crestCol = data.healthColor == RUBY ? CRIMSON_CREST : brighten(data.healthColor);
            int foamCol = data.healthColor == RUBY ? CRIMSON_FOAM : brighten(crestCol);
            drawBatchedLiquidBar(gui, BarLiquidPhysics.HEALTH, BAR_X, y, BAR_WIDTH, HEALTH_H,
                    data.healthFraction(), motion.trail(), shdCol, bodyCol, crestCol, foamCol, a, animate);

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

        // Bar 2: Hunger
        if (data.showFood && food > 0f) {
            float a = food * elemAlpha;
            drawBatchedLiquidBar(gui, BarLiquidPhysics.FOOD, BAR_X, y, BAR_WIDTH, FOOD_H,
                    HudData.fraction(data.food, 20), 0f, AMBER_SHD, AMBER_BODY, AMBER_CREST, AMBER_FOAM, a, animate);
            if (numbersMaster && cfg.showFoodNumbers) {
                drawBarValue(art, data.food + " / 20", BAR_X + BAR_WIDTH / 2f, y + 2.8f, 0.76f, TEXT_IVORY, a);
            }
            y += FOOD_H;
        }

        // Bar 3: Stamina / Mana / Fury (75% width, slender 7px height)
        if (data.classResource != null) {
            float frac = HudData.fraction(data.classResource.current(), data.classResource.capacity());
            drawBatchedLiquidBar(gui, BarLiquidPhysics.RESOURCE, BAR_X, y, RESOURCE_WIDTH, RESOURCE_H,
                    frac, 0f, MOSS_SHD, MOSS_BODY, MOSS_CREST, MOSS_FOAM, elemAlpha, animate);
            if (numbersMaster && cfg.showResourceNumbers) {
                int cur = Math.round(Math.max(0f, data.classResource.current()));
                int max = Math.max(1, Math.round(data.classResource.capacity()));
                drawBarValue(art, cur + " / " + max, BAR_X + RESOURCE_WIDTH / 2f, y + 1.2f, 0.56f, TEXT_IVORY, elemAlpha * 0.96f);
            }
            y += RESOURCE_H;
        }

        if (cfg.showBarFrame) {
            drawSteppedHotbarFrame(gui, BAR_X, BAR_Y, BAR_WIDTH, RESOURCE_WIDTH, topSectionBottom, resBottom,
                    data.showFood, data.classResource != null, elemAlpha);
        }

        if (data.showAir) {
            int airY = y + (cfg.showBarFrame ? 3 : 1);
            drawStaticSteppedBar(gui, BAR_X, airY, RESOURCE_WIDTH, 3, HudData.fraction(data.air, data.maxAir), 0f,
                    0xFF3E6E94, 0xFF5D9AC7, 0xFF81BCE8, 0xFFA2D2F5, elemAlpha);
        }

        gui.setColor(1f, 1f, 1f, 1f);
    }

    /**
     * Batched horizontal-run 8-bit liquid renderer: ~12-16 fill() calls per bar instead of ~1,600.
     * Strictly clamped in local [x, x + w] x [y, y + h] with zero diagonal stripes and zero white overlays.
     */
    private void drawBatchedLiquidBar(GuiGraphics gui, int barIdx, int x, int y, int w, int h,
                                      float fraction, float trail,
                                      int shdCol, int bodyCol, int crestCol, int foamCol,
                                      float opacity, boolean animate) {
        if (!animate) {
            drawStaticSteppedBar(gui, x, y, w, h, fraction, trail, shdCol, bodyCol, crestCol, foamCol, opacity);
            return;
        }

        // Empty track (2 fill calls)
        gui.fill(x, y, x + w, y + h, alpha(TRACK_BG, opacity));
        if (h >= 4) gui.fill(x, y, x + w, y + 1, alpha(TRACK_TOP_SHADOW, opacity));

        // Damage trail (0-1 fill call)
        if (trail > fraction) {
            int tw = Math.round(w * Mth.clamp(trail, 0f, 1f));
            if (tw > 0) gui.fill(x, y, x + tw, y + h, alpha(SILVER_ACCENT, opacity * 0.45f));
        }

        int filled = Math.round(w * Mth.clamp(fraction, 0f, 1f));
        if (filled <= 0) return;

        int cShd = alpha(shdCol, opacity);
        int cBody = alpha(bodyCol, opacity);
        int cCrest = alpha(crestCol, opacity);
        int cFoam = alpha(foamCol, opacity);
        int cTrack = alpha(TRACK_BG, opacity);

        // 1) Solid base liquid body + bottom shadow (2 fill calls)
        int botH = h >= 10 ? 3 : 2;
        gui.fill(x, y + 1, x + filled, y + h - botH, cBody);
        gui.fill(x, y + h - botH, x + filled, y + h, cShd);

        // 2) Merged horizontal runs for the wavy top surface (dip=0 -> crest at y+0, dip=1 -> crest at y+1)
        int col = 0;
        while (col < filled) {
            int dip = waves.surfaceDip(barIdx, col, w, h);
            int runEnd = col + 2;
            while (runEnd < filled && waves.surfaceDip(barIdx, runEnd, w, h) == dip) {
                runEnd += 2;
            }
            if (runEnd > filled) runEnd = filled;
            if (dip == 0) {
                gui.fill(x + col, y, x + runEnd, y + 1, cCrest);
            } else {
                gui.fill(x + col, y + 1, x + runEnd, y + 2, cCrest);
            }
            col = runEnd;
        }

        // 3) Merged horizontal runs for lagged inner depth wave (1px dark crest rising into body)
        int depthBase = h >= 10 ? h - 4 : h - 2;
        col = 0;
        while (col < filled) {
            int dr = waves.depthWaveRow(barIdx, col, w, h);
            int runEnd = col + 2;
            while (runEnd < filled && waves.depthWaveRow(barIdx, runEnd, w, h) == dr) {
                runEnd += 2;
            }
            if (runEnd > filled) runEnd = filled;
            if (dr < depthBase) {
                gui.fill(x + col, y + dr, x + runEnd, y + depthBase, cShd);
            }
            col = runEnd;
        }

        // 4) Subtle curved meniscus right edge when partially filled (only when 0 < filled < w)
        if (filled < w) {
            for (int r = 1; r < h; r++) {
                int edge = waves.meniscusEdge(barIdx, r, h, filled, w);
                if (edge > filled) {
                    gui.fill(x + filled, y + r, x + edge, y + r + 1, r <= 2 ? cFoam : cCrest);
                } else if (edge < filled) {
                    gui.fill(x + edge, y + r, x + filled, y + r + 1, cTrack);
                    if (edge > 0) gui.fill(x + edge - 1, y + r, x + edge, y + r + 1, r <= 2 ? cFoam : cCrest);
                } else {
                    gui.fill(x + filled - 1, y + r, x + filled, y + r + 1, r <= 2 ? cFoam : cCrest);
                }
            }
        }

        // 5) 2 subtle rising 1x1 internal bubbles (2 fill calls)
        if (filled >= 10 && h >= 6) {
            float p = waves.phase(barIdx);
            for (int b = 0; b < 2; b++) {
                int bx = Math.floorMod(b * 47 + 15 + Math.round((float) Math.sin(p * 0.45f + b * 2.3f) * 3f), Math.max(1, filled - 4)) + 2;
                float rise = (p * 0.22f + b * 0.51f) % 1.0f;
                int by = h - 2 - Math.round(rise * Math.max(1, h - 4));
                if (by >= 2 && by < h - 1) {
                    gui.fill(x + bx, y + by, x + bx + 1, y + by + 1, cCrest);
                }
            }
        }
    }

    private static void drawStaticSteppedBar(GuiGraphics gui, int x, int y, int w, int h,
                                             float fraction, float trail,
                                             int shdCol, int bodyCol, int crestCol, int foamCol, float opacity) {
        gui.fill(x, y, x + w, y + h, alpha(TRACK_BG, opacity));
        if (h >= 4) gui.fill(x, y, x + w, y + 1, alpha(TRACK_TOP_SHADOW, opacity));
        if (trail > fraction) {
            int tw = Math.round(w * Mth.clamp(trail, 0f, 1f));
            if (tw > 0) gui.fill(x, y, x + tw, y + h, alpha(SILVER_ACCENT, opacity * 0.45f));
        }
        int filled = Math.round(w * Mth.clamp(fraction, 0f, 1f));
        if (filled <= 0) return;
        int topBand = h >= 10 ? 2 : 1;
        int botBand = h >= 10 ? 2 : 1;
        gui.fill(x, y, x + filled, y + topBand, alpha(crestCol, opacity));
        if (h > topBand + botBand) {
            gui.fill(x, y + topBand, x + filled, y + h - botBand, alpha(bodyCol, opacity));
        }
        gui.fill(x, y + h - botBand, x + filled, y + h, alpha(shdCol, opacity));
        if (filled > 1 && filled < w) {
            gui.fill(x + filled - 1, y, x + filled, y + h, alpha(foamCol, opacity));
        }
    }

    private static void drawSteppedHotbarFrame(GuiGraphics gui, int x, int yTop, int fullW, int resW,
                                               int midY, int botY, boolean hasFood, boolean hasRes, float opacity) {
        int deep = alpha(DEEP, opacity);
        int iron = alpha(IRON_MID, opacity);
        int sheen = alpha(IRON_LIGHT, opacity);
        int rivet = alpha(BRONZE_RIVET, opacity);
        int fullRight = x + fullW;
        int resRight = x + resW;

        if (hasFood) gui.fill(x, yTop + HEALTH_H - 1, fullRight, yTop + HEALTH_H, deep);
        if (hasRes) gui.fill(x, midY - 1, resRight, midY, deep);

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
