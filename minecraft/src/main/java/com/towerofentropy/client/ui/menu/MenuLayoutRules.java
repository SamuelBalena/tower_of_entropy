package com.towerofentropy.client.ui.menu;

/**
 * Pure, headless-testable centered top/bottom split layout for {@code TowerTitleScreen}:
 * - Title centered horizontally at top (y ~ 7..10%, bottom <= 28% height)
 * - Huge open central gap (>= 30% height) showcasing the stormy sky, dead trees, and obsidian tower
 * - 5 borderless floating text options centered horizontally at bottom (top ~ 58..61%, bottom <= 91%)
 * - Minimalist corner icons (bottom-left) and faint footer safely below options.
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

        // Title at top: bottom <= 28% of screen height, width balanced so it frames nicely without crowding tower
        int maxLogoH = Math.max(28, (int) (safeH * 0.17f));
        int logoW = Math.min(340, Math.min((int) (safeW * 0.56f), Math.round(maxLogoH * ((float) LOGO_TEX_W / LOGO_TEX_H))));
        int logoH = Math.max(24, Math.round(logoW * ((float) LOGO_TEX_H / LOGO_TEX_W)));
        int logoY = Math.max(8, (int) (safeH * 0.08f));
        int logoX = centerX - logoW / 2;

        // 5 borderless text options centered in the lower band (top ~ 59%, bottom <= 90%)
        int footerY = safeH - 11;
        int cornerY = safeH - 22;
        int maxStackBottom = Math.min(footerY - 6, (int) (safeH * 0.91f));
        int desiredBtnY = Math.max(logoY + logoH + (int) (safeH * 0.31f), (int) (safeH * 0.59f));
        int availStackH = Math.max(60, maxStackBottom - desiredBtnY);

        int btnGap = safeH < 240 ? 2 : 3;
        int btnH = Math.max(11, Math.min(18, (availStackH - 4 * btnGap) / 5));
        int stackH = 5 * btnH + 4 * btnGap;
        int btnY = Math.min(desiredBtnY, maxStackBottom - stackH);
        // Ensure gap stays >= 28% of screen height whenever physically possible
        int minGap = (int) Math.ceil(safeH * 0.28f);
        if (btnY - (logoY + logoH) < minGap) {
            btnY = Math.min(maxStackBottom - stackH, logoY + logoH + minGap);
        }

        int btnW = Math.min(200, Math.max(132, (int) (safeW * 0.34f)));
        int btnX = centerX - btnW / 2;

        return new TitleLayout(logoX, logoY, logoW, logoH, btnX, btnY, btnW, btnH, btnGap, cornerY, footerY);
    }
}
