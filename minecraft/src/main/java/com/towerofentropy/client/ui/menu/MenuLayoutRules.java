package com.towerofentropy.client.ui.menu;

/**
 * Pure, headless-testable responsive layout rules for {@code TowerTitleScreen}.
 * Places the logo and 5-button stack cleanly on the center-left so the tower silhouette (right)
 * and campfire (bottom-left) remain clearly visible across 1280x720, 1920x1080, 854x480 and GUI scales 1..4.
 */
public final class MenuLayoutRules {
    public record TitleLayout(
            int logoX, int logoY, int logoW, int logoH,
            int btnX, int btnY, int btnW, int btnH, int btnGap,
            int cornerY, int footerY
    ) {}

    private MenuLayoutRules() {}

    public static TitleLayout compute(int screenW, int screenH) {
        int safeW = Math.max(240, screenW);
        int safeH = Math.max(180, screenH);

        int logoW = Math.min(260, Math.max(160, (int) (safeW * 0.44f)));
        int logoH = Math.max(32, Math.round(logoW * (64f / 320f)));
        int btnW = Math.min(184, Math.max(130, logoW - 36));
        int btnH = safeH < 240 ? 18 : 20;
        int btnGap = safeH < 240 ? 3 : 5;
        int stackH = 5 * btnH + 4 * btnGap;

        int footerH = 18;
        int totalBlockH = logoH + 12 + stackH;
        int topY = Math.max(10, Math.min((safeH - footerH - totalBlockH) / 2, safeH - footerH - totalBlockH - 6));

        // Anchor center-left (~36% of screen width on wide viewports, centered on narrow ones)
        int anchorCenterX = safeW >= 420 ? (int) (safeW * 0.36f) : safeW / 2;
        int logoX = Math.max(10, Math.min(safeW - logoW - 10, anchorCenterX - logoW / 2));
        int btnX = Math.max(10, Math.min(safeW - btnW - 10, anchorCenterX - btnW / 2));
        int btnY = topY + logoH + 12;
        int cornerY = safeH - 24;
        int footerY = safeH - 12;

        return new TitleLayout(logoX, topY, logoW, logoH, btnX, btnY, btnW, btnH, btnGap, cornerY, footerY);
    }
}
