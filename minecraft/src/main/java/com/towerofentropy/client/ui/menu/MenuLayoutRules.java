package com.towerofentropy.client.ui.menu;

/**
 * Pure, headless-testable centered Dark Fantasy layout for {@code TowerTitleScreen}:
 * - Title centered horizontally around y ~ 20% (bottom ~ 35%)
 * - Balanced central gap (~12%..14% height) between title and options
 * - 5 borderless floating text options centered around y ~ 48%..80% (safely above corner icons & footer).
 */
public final class MenuLayoutRules {
    public static final int LOGO_TEX_W = 760;
    public static final int LOGO_TEX_H = 136;

    public record TitleLayout(
            int logoX, int logoY, int logoW, int logoH,
            int btnX, int btnY, int btnW, int btnH, int btnGap,
            int cornerY, int footerY
    ) {
        public int logoCenterX() { return logoX + logoW / 2; }
        public int optionCenterX() { return btnX + btnW / 2; }
        public int stackBottom() { return btnY + 5 * btnH + 4 * btnGap; }
        public int centralGap() { return btnY - (logoY + logoH); }
    }

    private MenuLayoutRules() {}

    public static TitleLayout compute(int screenW, int screenH) {
        int safeW = Math.max(240, screenW);
        int safeH = Math.max(180, screenH);
        int centerX = safeW / 2;

        // Title lowered gracefully to y ~ 20%, balanced width
        int maxLogoH = Math.max(26, (int) (safeH * 0.16f));
        int logoW = Math.min(340, Math.min((int) (safeW * 0.56f), Math.round(maxLogoH * ((float) LOGO_TEX_W / LOGO_TEX_H))));
        int logoH = Math.max(24, Math.round(logoW * ((float) LOGO_TEX_H / LOGO_TEX_W)));
        int logoY = Math.max(14, (int) (safeH * 0.20f));
        int logoX = centerX - logoW / 2;

        // Balanced vertical gap (~13% of screen height) between title bottom and first option
        int gap = Math.max(16, (int) (safeH * 0.13f));
        int footerY = safeH - 11;
        int cornerY = safeH - 22;
        int maxStackBottom = Math.min(footerY - 6, (int) (safeH * 0.86f));

        int btnY = Math.min((int) (safeH * 0.49f), logoY + logoH + gap);
        // Ensure gap sits cleanly inside 10%..16%
        int minGap = (int) Math.ceil(safeH * 0.10f);
        int maxGap = (int) Math.floor(safeH * 0.16f);
        btnY = Math.max(logoY + logoH + minGap, Math.min(logoY + logoH + maxGap, btnY));

        int availStackH = Math.max(58, maxStackBottom - btnY);
        int btnGap = safeH < 240 ? 2 : 4;
        int btnH = Math.max(11, Math.min(18, (availStackH - 4 * btnGap) / 5));

        int btnW = Math.min(200, Math.max(132, (int) (safeW * 0.34f)));
        int btnX = centerX - btnW / 2;

        return new TitleLayout(logoX, logoY, logoW, logoH, btnX, btnY, btnW, btnH, btnGap, cornerY, footerY);
    }
}
