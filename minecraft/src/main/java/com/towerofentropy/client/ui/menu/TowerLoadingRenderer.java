package com.towerofentropy.client.ui.menu;

import com.towerofentropy.client.ui.ArcaneFont;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Unified Dark Fantasy loading screen renderer:
 * - Real high-res tower backdrop ({@code menu_bg_static.png}) in aspect-ratio cover
 * - Unified {@link TowerTitleLogo} centered with smooth GL_LINEAR filtering
 * - Minimalist forged-iron/bronze progress bar with warm amber-gold fill
 * - Cleanly positioned Tower of Entropy stage label, real percentage, and rotating gameplay tip
 *   (vanilla Minecraft loading texts are canceled in {@link DarkFantasyMenuHooks}).
 */
public final class TowerLoadingRenderer {
    private static final long START_MS = Util.getMillis();

    private TowerLoadingRenderer() {}

    /**
     * Renders the unified Dark Fantasy loading screen.
     * @param progress 0..1 progress value, or negative for smooth indeterminate pulse
     */
    public static void render(GuiGraphics gui, int width, int height, Component stageLabel, float progress) {
        // Atmospheric cover backdrop with gentle vignette
        MenuBackgroundRenderer.renderStatic(gui, width, height, 0x740B0806);
        gui.fillGradient(0, 0, width, Math.max(40, height / 4), 0x80070504, 0x00070504);
        gui.fillGradient(0, height - Math.max(64, height / 3), width, height, 0x00070504, 0xC4070504);

        var font = ArcaneFont.get();
        int cx = width / 2;

        // Unified "TOWER OF ENTROPY" logo (exact same font/texture & GL_LINEAR as TitleScreen)
        int maxLogoH = Math.max(26, (int) (height * 0.16f));
        int logoW = Math.min(340, Math.min((int) (width * 0.54f),
                Math.round(maxLogoH * ((float) MenuLayoutRules.LOGO_TEX_W / MenuLayoutRules.LOGO_TEX_H))));
        int logoH = Math.max(20, Math.round(logoW * ((float) MenuLayoutRules.LOGO_TEX_H / MenuLayoutRules.LOGO_TEX_W)));
        int logoY = Math.max(16, (int) (height * 0.18f));
        TowerTitleLogo.render(gui, cx - logoW / 2, logoY, logoW, logoH);

        // Minimalist forged-iron & aged-bronze progress bar (well below logo)
        int barW = Math.min(250, Math.max(130, (int) (width * 0.40f)));
        int barH = 7;
        int barX = cx - barW / 2;
        int barY = Math.max(logoY + logoH + 34, height - 64);

        // Custom localized stage label above bar
        if (stageLabel != null && !stageLabel.getString().isEmpty()) {
            gui.drawString(font, stageLabel, cx - font.width(stageLabel) / 2, barY - 15, 0xFFE6D5B8, false);
        }

        // Bar frame
        gui.fill(barX - 2, barY - 2, barX + barW + 2, barY + barH + 2, 0xD0090706);
        gui.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xB8857052);
        gui.fill(barX, barY, barX + barW, barY + barH, 0xE614100D);

        if (progress >= 0.0f) {
            float p = TowerLoadingRules.clampProgress(progress);
            int fillW = TowerLoadingRules.barFillWidth(barW, p);
            if (fillW > 0) {
                gui.fillGradient(barX, barY, barX + fillW, barY + barH, 0xFFE2AE5C, 0xFF9C6624);
                gui.fill(barX + Math.max(0, fillW - 2), barY, barX + fillW, barY + barH, 0xFFFFEBC0);
            }
            String pct = TowerLoadingRules.percent(p) + "%";
            gui.drawString(font, pct, cx - font.width(pct) / 2, barY + barH + 5, 0xFFC2A578, false);
        } else {
            // Smooth indeterminate bronze-amber pulse
            float phase = (float) ((Util.getMillis() % 1800L) / 1800.0);
            int segW = Math.max(26, barW / 4);
            int sx = barX + Math.round((barW - segW) * phase);
            gui.fillGradient(sx, barY, sx + segW, barY + barH, 0xFFE2AE5C, 0xFF9C6624);
        }

        // Rotating Dark Fantasy gameplay tip at bottom
        Component tip = Component.translatable(TowerLoadingRules.tipKey(Util.getMillis() - START_MS));
        String shown = font.plainSubstrByWidth(tip.getString(), Math.max(80, width - 24));
        gui.drawString(font, shown, cx - font.width(shown) / 2, height - 20, 0xFFB8A990, false);
    }
}
