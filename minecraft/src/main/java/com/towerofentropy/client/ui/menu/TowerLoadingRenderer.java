package com.towerofentropy.client.ui.menu;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Clean, atmospheric Dark Fantasy loading screen renderer:
 * - Real high-res tower backdrop ({@code menu_bg_static.png}) in aspect-ratio cover
 * - Unified {@link TowerTitleLogo} centered with smooth GL_LINEAR filtering
 * - Minimalist dark-iron/bronze progress bar with warm amber-gold fill near the bottom
 * - ZERO percentage text, ZERO "Forging the world..." / "Entrando no mundo" messages, ZERO tips.
 */
public final class TowerLoadingRenderer {
    private TowerLoadingRenderer() {}

    /**
     * Renders the clean Dark Fantasy loading screen.
     * @param progress 0..1 progress value, or negative for smooth indeterminate pulse
     */
    public static void render(GuiGraphics gui, int width, int height, float progress) {
        // Atmospheric cover backdrop with gentle vignette
        MenuBackgroundRenderer.renderStatic(gui, width, height, 0x6E0B0806);
        gui.fillGradient(0, 0, width, Math.max(40, height / 4), 0x80070504, 0x00070504);
        gui.fillGradient(0, height - Math.max(56, height / 3), width, height, 0x00070504, 0xB8070504);

        int cx = width / 2;

        // Unified "TOWER OF ENTROPY" logo (exact same font/texture & GL_LINEAR as TitleScreen)
        int maxLogoH = Math.max(26, (int) (height * 0.16f));
        int logoW = Math.min(340, Math.min((int) (width * 0.54f),
                Math.round(maxLogoH * ((float) MenuLayoutRules.LOGO_TEX_W / MenuLayoutRules.LOGO_TEX_H))));
        int logoY = Math.max(18, (int) (height * 0.22f));
        TowerTitleLogo.renderCentered(gui, cx, logoY, logoW);

        // Minimalist forged-iron & aged-bronze progress bar (zero text above or below)
        int barW = Math.min(250, Math.max(130, (int) (width * 0.38f)));
        int barH = 6;
        int barX = cx - barW / 2;
        int barY = Math.max(logoY + maxLogoH + 36, height - Math.max(38, (int) (height * 0.14f)));

        gui.fill(barX - 2, barY - 2, barX + barW + 2, barY + barH + 2, 0xD0090706);
        gui.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xB8857052);
        gui.fill(barX, barY, barX + barW, barY + barH, 0xE614100D);

        if (progress >= 0.0f) {
            int fillW = TowerLoadingRules.barFillWidth(barW, progress);
            if (fillW > 0) {
                gui.fillGradient(barX, barY, barX + fillW, barY + barH, 0xFFE2AE5C, 0xFF9C6624);
                gui.fill(barX + Math.max(0, fillW - 2), barY, barX + fillW, barY + barH, 0xFFFFEBC0);
            }
        } else {
            // Smooth indeterminate bronze-amber pulse
            float phase = (float) ((Util.getMillis() % 1800L) / 1800.0);
            int segW = Math.max(26, barW / 4);
            int sx = barX + Math.round((barW - segW) * phase);
            gui.fillGradient(sx, barY, sx + segW, barY + barH, 0xFFE2AE5C, 0xFF9C6624);
        }
    }
}
