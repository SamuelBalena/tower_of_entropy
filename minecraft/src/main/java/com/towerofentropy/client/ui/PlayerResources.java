package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class PlayerResources {
    // Widened ~22.5% horizontally (160 -> 196) while keeping vertical height (80) & angel slice undistorted
    static final int BASE_WIDTH = 160;
    static final int WIDTH = 196;
    static final int HEIGHT = 80;

    private static final ResourceLocation DARK_ANGEL_TEX =
            ResourceLocation.fromNamespaceAndPath("towerofentropy", "textures/gui/hud_dark_angel.png");
    private static final int TEX_W = 2816;
    private static final int TEX_H = 1408;

    // Bar stack inside the widened dark angel wing cavity (angel left=35px & wingtip right=27px preserved)
    private static final int BAR_X = 35;
    private static final int BAR_Y = 34;
    private static final int RIGHT_WING_W = 27;
    private static final int BAR_WIDTH = WIDTH - BAR_X - RIGHT_WING_W; // 134px (+36px wider)
    private static final int HEALTH_H = 12;
    private static final int FOOD_H = 12;
    private static final int RESOURCE_H = 7;
    private static final int RESOURCE_WIDTH = Math.round(BAR_WIDTH * 0.75f); // 101px (75% of BAR_WIDTH)

    // 8-bit matte dark-fantasy palettes (ONLY own-palette tones: shadow / body / crest / foam)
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

    // Liquid physics state & previous frame player kinematics
    private final BarLiquidPhysics physics = new BarLiquidPhysics();
    private long lastStepMs = -1L;
    private boolean hasPrevKinematics = false;
    private float prevYaw, prevPitch;
    private float prevSideVel;
    private boolean prevOnGround = true;
    private float prevHealthFrac = 1f, prevFoodFrac = 1f, prevResFrac = 1f;

    int contentHeight(HudData data) {
        return HEIGHT;
    }

    private void updateLiquidPhysics(HudData data) {
        long now = Util.getMillis();
        float dt = lastStepMs < 0L ? 0.016f : (now - lastStepMs) / 1000f;
        lastStepMs = now;

        boolean healthCritical = data.health > 0 && data.healthFraction() <= CRITICAL_THRESHOLD;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = data.player;
        if (p == null || mc.isPaused() || mc.screen instanceof HudConfigScreen) {
            physics.stepIdle(dt, healthCritical);
            hasPrevKinematics = false;
            return;
        }

        float curYaw = p.getYRot();
        float curPitch = p.getXRot();
        float yawRad = curYaw * ((float) Math.PI / 180f);
        // Right vector in horizontal plane: (cos(yaw), sin(yaw))
        double vx = p.getDeltaMovement().x;
        double vz = p.getDeltaMovement().z;
        float sideVel = (float) (vx * Math.cos(yawRad) + vz * Math.sin(yawRad));
        boolean onGround = p.onGround();

        float hFrac = data.healthFraction();
        float fFrac = HudData.fraction(data.food, 20);
        float rFrac = data.classResource != null ? HudData.fraction(data.classResource.current(), data.classResource.capacity()) : 1f;

        if (!hasPrevKinematics) {
            prevYaw = curYaw;
            prevPitch = curPitch;
            prevSideVel = sideVel;
            prevOnGround = onGround;
            prevHealthFrac = hFrac;
            prevFoodFrac = fFrac;
            prevResFrac = rFrac;
            hasPrevKinematics = true;
            physics.stepIdle(dt, healthCritical);
            return;
        }

        float dYaw = BarLiquidPhysics.wrapAngleDelta(curYaw, prevYaw);
        float dPitch = curPitch - prevPitch;
        float latAccel = sideVel - prevSideVel;
        float vertImpulse = 0f;
        if (!prevOnGround && onGround) {
            vertImpulse = Math.min(1.0f, (float) Math.abs(p.getDeltaMovement().y) * 1.4f + 0.35f);
        } else if (prevOnGround && !onGround && p.getDeltaMovement().y > 0.2) {
            vertImpulse = 0.45f;
        }

        physics.step(dt, dYaw, dPitch, latAccel, vertImpulse, healthCritical,
                hFrac - prevHealthFrac, fFrac - prevFoodFrac, rFrac - prevResFrac);

        prevYaw = curYaw;
        prevPitch = curPitch;
        prevSideVel = sideVel;
        prevOnGround = onGround;
        prevHealthFrac = hFrac;
        prevFoodFrac = fFrac;
        prevResFrac = rFrac;
    }

    void render(ArcaneGraphics art, HudData data, HudMotion motion, float health, float food) {
        HudLayoutConfig cfg = HudLayoutConfig.current();
        float elemAlpha = cfg.status.opacity;
        boolean animate = cfg.animateBars;
        if (animate) {
            updateLiquidPhysics(data);
        }

        var gui = art.gui;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.setColor(1f, 1f, 1f, elemAlpha);

        // 4 pixel-art UV slices of hud_dark_angel.png:
        // Left angel (35px) & right wingtip (27px) keep exact natural proportions; middle wing arch extends smoothly.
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

        // Bar 1: Health (8-bit matte crimson liquid, full width)
        if (health > 0f) {
            float a = health * elemAlpha;
            boolean critical = data.health > 0 && data.healthFraction() <= CRITICAL_THRESHOLD;
            int shdCol = data.healthColor == RUBY ? CRIMSON_SHD : darken(data.healthColor);
            int bodyCol = data.healthColor == RUBY ? CRIMSON_BODY : (0xFF << 24) | (data.healthColor & 0xFFFFFF);
            int crestCol = data.healthColor == RUBY ? CRIMSON_CREST : brighten(data.healthColor);
            int foamCol = data.healthColor == RUBY ? CRIMSON_FOAM : brighten(crestCol);
            drawLiquidBar(gui, BarLiquidPhysics.HEALTH, BAR_X, y, BAR_WIDTH, HEALTH_H,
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

        // Bar 2: Hunger (8-bit matte amber liquid, full width, glued below health)
        if (data.showFood && food > 0f) {
            float a = food * elemAlpha;
            drawLiquidBar(gui, BarLiquidPhysics.FOOD, BAR_X, y, BAR_WIDTH, FOOD_H,
                    HudData.fraction(data.food, 20), 0f, AMBER_SHD, AMBER_BODY, AMBER_CREST, AMBER_FOAM, a, animate);
            if (numbersMaster && cfg.showFoodNumbers) {
                drawBarValue(art, data.food + " / 20", BAR_X + BAR_WIDTH / 2f, y + 2.8f, 0.76f, TEXT_IVORY, a);
            }
            y += FOOD_H;
        }

        // Bar 3: Stamina / Mana / Fury (8-bit matte moss-green liquid, slender 7px height, 75% width)
        if (data.classResource != null) {
            float frac = HudData.fraction(data.classResource.current(), data.classResource.capacity());
            drawLiquidBar(gui, BarLiquidPhysics.RESOURCE, BAR_X, y, RESOURCE_WIDTH, RESOURCE_H,
                    frac, 0f, MOSS_SHD, MOSS_BODY, MOSS_CREST, MOSS_FOAM, elemAlpha, animate);
            if (numbersMaster && cfg.showResourceNumbers) {
                int cur = Math.round(Math.max(0f, data.classResource.current()));
                int max = Math.max(1, Math.round(data.classResource.capacity()));
                drawBarValue(art, cur + " / " + max, BAR_X + RESOURCE_WIDTH / 2f, y + 1.2f, 0.56f, TEXT_IVORY, elemAlpha * 0.96f);
            }
            y += RESOURCE_H;
        }

        // Cohesive stepped pixel-art frame matching PlayerHotbar palette
        if (cfg.showBarFrame) {
            drawSteppedHotbarFrame(gui, BAR_X, BAR_Y, BAR_WIDTH, RESOURCE_WIDTH, topSectionBottom, resBottom,
                    data.showFood, data.classResource != null, elemAlpha);
        }

        // Underwater air indicator (thin seamless strip below resource bar when submerged)
        if (data.showAir) {
            int airY = y + (cfg.showBarFrame ? 3 : 1);
            drawStaticSteppedBar(gui, BAR_X, airY, RESOURCE_WIDTH, 3, HudData.fraction(data.air, data.maxAir), 0f,
                    0xFF3E6E94, 0xFF5D9AC7, 0xFF81BCE8, 0xFFA2D2F5, elemAlpha);
        }

        gui.setColor(1f, 1f, 1f, 1f);
    }

    /**
     * Renders an 8-bit reactive sloshing liquid bar using ONLY its own 4-tone matte palette
     * (zero white overlays, zero diagonal stripes, strictly clamped to [x, x + w] x [y, y + h]).
     */
    private void drawLiquidBar(GuiGraphics gui, int barIdx, int x, int y, int w, int h,
                               float fraction, float trail,
                               int shdCol, int bodyCol, int crestCol, int foamCol,
                               float opacity, boolean animate) {
        if (!animate) {
            drawStaticSteppedBar(gui, x, y, w, h, fraction, trail, shdCol, bodyCol, crestCol, foamCol, opacity);
            return;
        }

        // Dark matte empty track + 1px top depth line
        gui.fill(x, y, x + w, y + h, alpha(TRACK_BG, opacity));
        if (h >= 4) {
            gui.fill(x, y, x + w, y + 1, alpha(TRACK_TOP_SHADOW, opacity));
        }

        // Damage trail behind active liquid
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
        boolean partial = filled < w;

        // Precompute per-row meniscus right-edge X (for partial fill)
        int[] rowEdge = new int[h];
        int maxCol = filled;
        for (int r = 0; r < h; r++) {
            rowEdge[r] = partial ? physics.meniscusEdge(barIdx, r, h, filled, w) : w;
            if (rowEdge[r] > maxCol) maxCol = rowEdge[r];
        }

        // Layer 1 & 2: Column-by-column 1px wavy top surface, matte body, and lagged darker depth wave
        for (int col = 0; col < maxCol; col++) {
            int dip = physics.surfaceDip(barIdx, col, w, h);
            int depthY = physics.depthWaveRow(barIdx, col, w, h);
            int px = x + col;
            for (int r = dip; r < h; r++) {
                if (col >= rowEdge[r]) continue;
                int color;
                if (r == dip) {
                    color = cCrest;
                } else if (r >= depthY || r == h - 1) {
                    color = cShd;
                } else {
                    color = cBody;
                }
                gui.fill(px, y + r, px + 1, y + r + 1, color);
            }
        }

        // Layer 3: Live meniscus 1px highlight rim + discrete 1x1 splash droplets when agitated & partial
        BarLiquidPhysics.BarState st = physics.bar(barIdx);
        if (partial) {
            for (int r = 0; r < h; r++) {
                int edgeCol = rowEdge[r] - 1;
                if (edgeCol >= 0) {
                    int dip = physics.surfaceDip(barIdx, edgeCol, w, h);
                    if (r >= dip) {
                        gui.fill(x + edgeCol, y + r, x + edgeCol + 1, y + r + 1, r <= dip + 1 ? cFoam : cCrest);
                    }
                }
            }
            // 1 to 3 discrete 1x1 foam droplets in the empty track when agitated
            if (st.agitation > 0.32f && w - filled >= 4) {
                int dropCount = st.agitation > 0.65f ? 3 : 2;
                for (int d = 0; d < dropCount; d++) {
                    float t = (st.phase * 0.65f + d * 2.1f) % 6.283f;
                    int dx = filled + 1 + Math.round((0.5f + 0.5f * (float) Math.sin(t)) * Math.min(4, w - filled - 2));
                    int dy = Math.round(1 + (0.5f + 0.5f * (float) Math.cos(t * 1.3f + d)) * Math.max(1, h - 3));
                    if (dx >= 0 && dx < w && dy >= 0 && dy < h && dx >= rowEdge[dy]) {
                        gui.fill(x + dx, y + dy, x + dx + 1, y + dy + 1, cFoam);
                    }
                }
            }
        }

        // Layer 4: 2 to 3 sparse internal 1x1 bubbles rising slowly in own lighter tone
        if (filled >= 8 && h >= 6) {
            int bubbleCount = h >= 10 ? 3 : 2;
            for (int b = 0; b < bubbleCount; b++) {
                int bx = Math.floorMod(Math.round((b * 37 + 11) + (float) Math.sin(st.phase * 0.4f + b * 2.0f) * 3f), Math.max(1, filled - 3)) + 1;
                float rise = (st.phase * (0.28f + 0.25f * st.agitation) + b * 0.37f) % 1.0f;
                int by = h - 2 - Math.round(rise * Math.max(1, h - 4));
                int dip = physics.surfaceDip(barIdx, bx, w, h);
                if (by > dip && by < h - 1 && bx < rowEdge[by] - 1) {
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
