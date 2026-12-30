package com.towerofentropy.client.ui.menu;

import com.towerofentropy.client.ui.ArcaneFont;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Single source of truth for rendering the unified "TOWER OF ENTROPY" title across
 * TitleScreen, all loading screens, and PauseScreen using the exact same {@link ArcaneFont}
 * used in the inventory and throughout the game, in a restrained darker-white / weathered-bone
 * suspense tone (#B8B0A4) with a soft dark halo for crisp readability over lightning and campfire.
 */
public final class TowerTitleLogo {
    public static final String TITLE_TEXT = "TOWER OF ENTROPY";
    public static final int TITLE_COLOR = 0xFFB8B0A4;
    private static final int HALO_COLOR = 0xB8080606;

    private TowerTitleLogo() {}

    public static void render(GuiGraphics gui, int x, int y, int width, int height) {
        var font = ArcaneFont.get();
        int rawW = Math.max(1, font.width(TITLE_TEXT));
        int rawH = Math.max(1, font.lineHeight);

        float scaleByW = (width * 0.94f) / rawW;
        float scaleByH = (height * 0.72f) / rawH;
        float scale = Math.max(1.0f, Math.min(scaleByW, scaleByH));

        int drawW = Math.round(rawW * scale);
        int drawH = Math.round(rawH * scale);
        float drawX = x + (width - drawW) / 2.0f;
        float drawY = y + (height - drawH) / 2.0f;

        gui.pose().pushPose();
        gui.pose().translate(drawX, drawY, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);

        // Soft 4-direction dark outline (dropShadow = false, per AGENTS.md)
        gui.drawString(font, TITLE_TEXT, -1, 0, HALO_COLOR, false);
        gui.drawString(font, TITLE_TEXT, 1, 0, HALO_COLOR, false);
        gui.drawString(font, TITLE_TEXT, 0, -1, HALO_COLOR, false);
        gui.drawString(font, TITLE_TEXT, 0, 1, HALO_COLOR, false);

        gui.drawString(font, TITLE_TEXT, 0, 0, TITLE_COLOR, false);
        gui.pose().popPose();
    }

    public static void renderCentered(GuiGraphics gui, int centerX, int y, int width) {
        int height = Math.max(20, Math.round(width * ((float) MenuLayoutRules.LOGO_TEX_H / MenuLayoutRules.LOGO_TEX_W)));
        render(gui, centerX - width / 2, y, width, height);
    }
}
