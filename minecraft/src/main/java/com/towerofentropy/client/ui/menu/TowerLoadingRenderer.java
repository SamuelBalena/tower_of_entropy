package com.towerofentropy.client.ui.menu;

import com.towerofentropy.client.ui.ArcaneFont;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Shared Dark Fantasy loading screen renderer (real high-res backdrop, transparent logo, forged bronze bar, tips). */
public final class TowerLoadingRenderer {
    public static final ResourceLocation LOGO =
            new ResourceLocation("towerofentropy", "textures/gui/menu/tower_of_entropy_logo.png");
    private static final long START_MS = Util.getMillis();

    private TowerLoadingRenderer() {}

    /**
     * Renders the unified Dark Fantasy loading overlay.
     * @param progress 0..1 progress value, or negative for indeterminate pulsing bar
     */
    public static void render(GuiGraphics gui, int width, int height, Component stageLabel, float progress, boolean showLogo) {
        MenuBackgroundRenderer.renderStatic(gui, width, height, 0x7A0B0806);

        var font = ArcaneFont.get();
        int cx = width / 2;

        if (showLogo) {
            int logoW = Math.min(310, Math.max(170, (int) (width * 0.48f)));
            int logoH = Math.max(32, Math.round(logoW * ((float) MenuLayoutRules.LOGO_TEX_H / MenuLayoutRules.LOGO_TEX_W)));
            int logoY = Math.max(16, (int) (height * 0.14f));
            gui.blit(LOGO, cx - logoW / 2, logoY, logoW, logoH, 0, 0, MenuLayoutRules.LOGO_TEX_W, MenuLayoutRules.LOGO_TEX_H, MenuLayoutRules.LOGO_TEX_W, MenuLayoutRules.LOGO_TEX_H);
        }

        // Forged iron & aged-bronze progress bar
        int barW = Math.min(260, Math.max(140, (int) (width * 0.42f)));
        int barH = 10;
        int barX = cx - barW / 2;
        int barY = height - 66;

        // Stage text above bar
        if (stageLabel != null && !stageLabel.getString().isEmpty()) {
            gui.drawString(font, stageLabel, cx - font.width(stageLabel) / 2, barY - 15, 0xFFE6D5B8, false);
        }

        // Bar frame
        gui.fill(barX - 2, barY - 2, barX + barW + 2, barY + barH + 2, 0xFF0C0907);
        gui.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xFF857052);
        gui.fill(barX, barY, barX + barW, barY + barH, 0xFF171310);

        if (progress >= 0.0f) {
            float p = TowerLoadingRules.clampProgress(progress);
            int fillW = Math.round(barW * p);
            if (fillW > 0) {
                gui.fillGradient(barX, barY, barX + fillW, barY + barH, 0xFFE6B566, 0xFFA46A24);
                gui.fill(barX + fillW - 2, barY, barX + fillW, barY + barH, 0xFFFFF0C8);
            }
            String pct = TowerLoadingRules.percent(p) + "%";
            gui.drawString(font, pct, cx - font.width(pct) / 2, barY + barH + 5, 0xFFC2A578, false);
        } else {
            // Smooth indeterminate bronze pulse
            float phase = (float) ((Util.getMillis() % 1600L) / 1600.0);
            int segW = Math.max(28, barW / 4);
            int sx = barX + Math.round((barW - segW) * phase);
            gui.fillGradient(sx, barY, sx + segW, barY + barH, 0xFFE6B566, 0xFFA46A24);
        }

        // Rotating Dark Fantasy gameplay tip at bottom
        Component tip = Component.translatable(TowerLoadingRules.tipKey(Util.getMillis() - START_MS));
        int maxTipW = width - 24;
        String shown = font.plainSubstrByWidth(tip.getString(), maxTipW);
        gui.drawString(font, shown, cx - font.width(shown) / 2, height - 22, 0xFFB8A990, false);
    }
}
