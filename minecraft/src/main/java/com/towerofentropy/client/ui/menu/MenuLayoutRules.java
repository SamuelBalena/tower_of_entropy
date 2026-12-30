package com.towerofentropy.client.ui.menu;

/**
 * Pure, headless-testable responsive layout rules for {@code TowerTitleScreen}.
 * Places the transparent logo and 5-button stack strictly inside the open stormy sky
 * (upper center-left: x ~ 14%..58%, y ~ 5%..68%), staying clear of BOTH
 * the traveler + campfire (bottom-left, y >= 72%) AND the obsidian tower (right, x >= 66%).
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

        // Keep vertical block inside the upper ~68% sky zone (above campfire at y >= 72%)
        int maxStackBottom = Math.max(150, (int) (safeH * 0.69f));
        int logoW = Math.min(268, Math.max(156, (int) (safeW * 0.42f)));
        int logoH = Math.max(34, Math.round(logoW * (96f / 440f)));
        int btnW = Math.min(176, Math.max(126, logoW - 44));
        int btnH = safeH < 240 ? 17 : 20;
        int btnGap = safeH < 240 ? 3 : 4;
        int stackH = 5 * btnH + 4 * btnGap;

        int logoGap = safeH < 240 ? 4 : 8;
        int totalH = logoH + logoGap + stackH;
        // If screen is very short (e.g. GUI scale 4), tighten slightly so buttons stay above campfire
        if (totalH + 10 > maxStackBottom) {
            btnH = Math.max(15, (maxStackBottom - logoH - logoGap - 10 - 4 * 2) / 5);
            btnGap = 2;
            stackH = 5 * btnH + 4 * btnGap;
            totalH = logoH + logoGap + stackH;
        }

        int topY = Math.max(6, Math.min((int) (safeH * 0.08f), maxStackBottom - totalH));

        // Center-left anchor (~34% width) keeps right edge well left of the obsidian tower (x >= 66%)
        int anchorCenterX = safeW >= 400 ? (int) (safeW * 0.34f) : safeW / 2;
        int maxRight = safeW >= 400 ? (int) (safeW * 0.65f) : safeW - 10;
        int logoX = Math.max(10, Math.min(maxRight - logoW, anchorCenterX - logoW / 2));
        int btnX = Math.max(10, Math.min(maxRight - btnW, anchorCenterX - btnW / 2));
        int btnY = topY + logoH + logoGap;
        int cornerY = safeH - 24;
        int footerY = safeH - 12;

        return new TitleLayout(logoX, topY, logoW, logoH, btnX, btnY, btnW, btnH, btnGap, cornerY, footerY);
    }
}
