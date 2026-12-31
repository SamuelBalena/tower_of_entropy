package com.towerofentropy.client.ui.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.towerofentropy.client.ui.ArcaneFont;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Shared lightweight Gothic Riveted Iron renderer for PauseScreen, options/submenus,
 * Statistics, Advancements, and HudConfigScreen.
 * Explicitly excludes all AbstractContainerScreen (inventories, chests, crafting, furnaces).
 */
public final class GothicUiRenderer {
    public static final ResourceLocation PAUSE_FRAME_TEX =
            ResourceLocation.fromNamespaceAndPath("towerofentropy", "textures/gui/pause_menu_frame.png");
    public static final int TEX_SIZE = 2048;

    // Unified matte gothic iron palette
    public static final int BG_INNER = 0xEE141417;
    public static final int BORDER_OUTER = 0xFF0D0D0F;
    public static final int IRON_BODY = 0xFF38373D;
    public static final int IRON_BEVEL = 0xFF4A4850;
    public static final int IRON_HIGHLIGHT = 0xFF5A5860;
    public static final int RIVET_BRONZE = 0xFF635849;
    public static final int RIVET_STEEL = 0xFF6E6A70;

    public static final int BTN_FILL = 0xFF2A292E;
    public static final int BTN_FILL_HOVER = 0xFF36353D;
    public static final int BTN_PRIMARY_FILL = 0xFF403E46;
    public static final int BTN_PRIMARY_HOVER = 0xFF4C4A54;
    public static final int BTN_DANGER_BORDER = 0xFF5B2C30;
    public static final int BTN_DANGER_HOVER = 0xFF6E353A;
    public static final int BTN_DISABLED_FILL = 0xFF1C1B1F;

    public static final int TEXT_MAIN = 0xFFEAE6DF;
    public static final int TEXT_DISABLED = 0xFF77757B;

    public enum ButtonStyle { NORMAL, PRIMARY, DANGER }

    private GothicUiRenderer() {}

    public static boolean isStyledMenuScreen(Screen screen) {
        if (screen == null || screen instanceof AbstractContainerScreen<?>) return false;
        return GothicMenuRules.isStyledMenuClassName(screen.getClass().getSimpleName(), false);
    }

    public static boolean allowsGargoyles(Screen screen) {
        if (screen == null || screen instanceof AbstractContainerScreen<?>) return false;
        return GothicMenuRules.allowsGargoylesByClassName(screen.getClass().getSimpleName(), false);
    }

    /** Clean riveted-iron frame without gargoyles (~14 fill calls total). */
    public static void drawRivetedFrame(GuiGraphics gui, int x, int y, int w, int h, boolean fillCenter) {
        int x2 = x + w, y2 = y + h;
        if (fillCenter) {
            gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, BG_INNER);
        }
        // Outer 1px #0D0D0F border
        gui.fill(x, y, x2, y + 1, BORDER_OUTER);
        gui.fill(x, y2 - 1, x2, y2, BORDER_OUTER);
        gui.fill(x, y, x + 1, y2, BORDER_OUTER);
        gui.fill(x2 - 1, y, x2, y2, BORDER_OUTER);
        // Iron body 1px ring + top bevel highlight
        gui.fill(x + 1, y + 1, x2 - 1, y + 2, IRON_BEVEL);
        gui.fill(x + 1, y2 - 2, x2 - 1, y2 - 1, IRON_BODY);
        gui.fill(x + 1, y + 1, x + 2, y2 - 1, IRON_BODY);
        gui.fill(x2 - 2, y + 1, x2 - 1, y2 - 1, IRON_BODY);
        // Inner dark recess 1px
        gui.fill(x + 2, y + 2, x2 - 2, y + 3, BORDER_OUTER);
        gui.fill(x + 2, y2 - 3, x2 - 2, y2 - 2, BORDER_OUTER);
        // 4 corner rivets
        gui.fill(x + 3, y + 3, x + 4, y + 4, RIVET_BRONZE);
        gui.fill(x2 - 4, y + 3, x2 - 3, y + 4, RIVET_BRONZE);
        gui.fill(x + 3, y2 - 4, x + 4, y2 - 3, RIVET_BRONZE);
        gui.fill(x2 - 4, y2 - 4, x2 - 3, y2 - 3, RIVET_BRONZE);
        // Subtle bottom center diamond
        int cx = x + w / 2;
        gui.fill(cx - 2, y2 - 2, cx + 3, y2 + 1, BORDER_OUTER);
        gui.fill(cx - 1, y2 - 1, cx + 2, y2, RIVET_STEEL);
    }

    /**
     * Renders a riveted-iron frame and, if allowed and space permits, anchors 1:1 cropped UV ornaments
     * (gargoyles, gothic crest, bottom diamond & chains) from pause_menu_frame.png with zero stretching.
     */
    public static void drawAdaptiveGothicFrame(GuiGraphics gui, int x, int y, int w, int h,
                                               int screenW, int screenH, boolean allowGargoyles, boolean fillCenter) {
        drawRivetedFrame(gui, x, y, w, h, fillCenter);
        if (!allowGargoyles || !GothicMenuRules.hasSpaceForGargoyles(x, y, w, h, screenW, screenH)) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.setColor(1f, 1f, 1f, 1f);

        // 1:1 aspect ratio cropped ornaments (scale factor ~0.075 keeps crisp 42x51 gargoyles)
        float s = 0.074f;
        int gW = Math.round(565 * s), gH = Math.round(685 * s);
        // Left gargoyle anchored to top-left corner
        gui.blit(PAUSE_FRAME_TEX, x - Math.round(gW * 0.62f), y - Math.round(gH * 0.28f), gW, gH, 0, 215, 565, 685, TEX_SIZE, TEX_SIZE);
        // Right gargoyle anchored to top-right corner
        gui.blit(PAUSE_FRAME_TEX, x + w - Math.round(gW * 0.38f), y - Math.round(gH * 0.28f), gW, gH, 1483, 215, 565, 685, TEX_SIZE, TEX_SIZE);
        // Top gothic crest centered
        int cW = Math.round(728 * s), cH = Math.round(265 * s);
        gui.blit(PAUSE_FRAME_TEX, x + (w - cW) / 2, y - cH + 3, cW, cH, 660, 180, 728, 265, TEX_SIZE, TEX_SIZE);
        // Bottom center diamond
        int dW = Math.round(138 * s), dH = Math.round(205 * s);
        gui.blit(PAUSE_FRAME_TEX, x + (w - dW) / 2, y + h - dH / 2, dW, dH, 955, 1605, 138, 205, TEX_SIZE, TEX_SIZE);
        // Left & right hanging chains
        int chW = Math.round(105 * s), chH = Math.round(200 * s);
        gui.blit(PAUSE_FRAME_TEX, x + 12, y + h - 2, chW, chH, 340, 1715, 105, 200, TEX_SIZE, TEX_SIZE);
        gui.blit(PAUSE_FRAME_TEX, x + w - 12 - chW, y + h - 2, chW, chH, 1603, 1715, 105, 200, TEX_SIZE, TEX_SIZE);
    }

    /** Thin iron horizontal divider with small center diamond (~4 fill calls). */
    public static void drawIronDivider(GuiGraphics gui, int x, int y, int w) {
        gui.fill(x, y, x + w, y + 1, IRON_BODY);
        int cx = x + w / 2;
        gui.fill(cx - 2, y - 1, cx + 3, y + 2, BORDER_OUTER);
        gui.fill(cx - 1, y, cx + 2, y + 1, RIVET_STEEL);
    }

    /** Chamfered riveted-iron button (~11 fill calls, zero pixel loops). */
    public static void drawButton(GuiGraphics gui, int x, int y, int w, int h,
                                  Component label, boolean active, boolean hovered, ButtonStyle style) {
        int x2 = x + w, y2 = y + h;
        int fill = !active ? BTN_DISABLED_FILL
                : style == ButtonStyle.PRIMARY ? (hovered ? BTN_PRIMARY_HOVER : BTN_PRIMARY_FILL)
                : (hovered ? BTN_FILL_HOVER : BTN_FILL);
        int edge = !active ? IRON_BODY
                : style == ButtonStyle.DANGER ? (hovered ? BTN_DANGER_HOVER : BTN_DANGER_BORDER)
                : (hovered ? IRON_HIGHLIGHT : IRON_BEVEL);

        gui.fill(x, y, x2, y2, BORDER_OUTER);
        gui.fill(x + 1, y + 1, x2 - 1, y2 - 1, edge);
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, fill);
        // Subtle top bevel highlight inside face
        if (active && h >= 8) {
            gui.fill(x + 2, y + 2, x2 - 2, y + 3, style == ButtonStyle.DANGER ? 0x22FFFFFF : 0x1AFFFFFF);
        }
        // 4 subtle 1x1 inner corner rivets
        int rivet = !active ? IRON_BODY : RIVET_BRONZE;
        gui.fill(x + 2, y + 2, x + 3, y + 3, rivet);
        gui.fill(x2 - 3, y + 2, x2 - 2, y + 3, rivet);
        gui.fill(x + 2, y2 - 3, x + 3, y2 - 2, rivet);
        gui.fill(x2 - 3, y2 - 3, x2 - 2, y2 - 2, rivet);

        if (label != null && !label.getString().isEmpty()) {
            drawCenteredFittedText(gui, x, y, w, h, label, active ? TEXT_MAIN : TEXT_DISABLED);
        }
    }

    /** Recessed dark-iron slider with square chamfered iron thumb (~10 fill calls). */
    public static void drawSlider(GuiGraphics gui, int x, int y, int w, int h,
                                  Component label, float normValue, boolean active, boolean hovered) {
        int x2 = x + w, y2 = y + h;
        gui.fill(x, y, x2, y2, BORDER_OUTER);
        gui.fill(x + 1, y + 1, x2 - 1, y2 - 1, hovered && active ? IRON_HIGHLIGHT : IRON_BODY);
        gui.fill(x + 2, y + 2, x2 - 2, y2 - 2, 0xFF141417);

        float clamped = Mth.clamp(normValue, 0f, 1f);
        int innerW = Math.max(0, w - 4);
        int fillW = Math.round(innerW * clamped);
        if (fillW > 0) {
            gui.fill(x + 2, y + 2, x + 2 + fillW, y2 - 2, active ? 0xFF33323A : 0xFF222126);
        }

        // Square chamfered iron thumb
        int thumbW = 6;
        int thumbX = x + 2 + Math.round(Math.max(0, innerW - thumbW) * clamped);
        gui.fill(thumbX, y + 1, thumbX + thumbW, y2 - 1, BORDER_OUTER);
        gui.fill(thumbX + 1, y + 2, thumbX + thumbW - 1, y2 - 2, hovered && active ? IRON_HIGHLIGHT : IRON_BEVEL);

        if (label != null && !label.getString().isEmpty()) {
            drawCenteredFittedText(gui, x, y, w, h, label, active ? TEXT_MAIN : TEXT_DISABLED);
        }
    }

    /** Perfectly centers text H/V inside [x, y, w, h] with 6px lateral padding and auto-scale down to 0.72f. */
    public static void drawCenteredFittedText(GuiGraphics gui, int x, int y, int w, int h, Component label, int color) {
        var font = ArcaneFont.get();
        int textW = font.width(label);
        int innerW = Math.max(8, w - 12);
        float scale = textW > innerW ? Math.max(0.72f, (float) innerW / textW) : 1.0f;
        float cx = x + w * 0.5f;
        float cy = y + (h - font.lineHeight * scale) * 0.5f + 0.5f;
        var pose = gui.pose();
        pose.pushPose();
        try {
            pose.translate(cx, cy, 0);
            if (scale < 0.999f) pose.scale(scale, scale, 1f);
            gui.drawString(font, label, Math.round(-textW * 0.5f), 0, color, true);
        } finally {
            pose.popPose();
        }
    }
}
