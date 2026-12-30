package com.towerofentropy.client.ui.menu;

/**
 * Pure, headless-testable rules for the minimalist Dark Fantasy loading screen:
 * backdrop + unified Tower of Entropy logo + subtle progress bar ONLY
 * (zero percentage text, zero stage labels like "Forging the world...", zero bottom tips).
 */
public final class TowerLoadingRules {
    public static final boolean SHOW_PERCENTAGE = false;
    public static final boolean SHOW_STAGE_TEXT = false;
    public static final boolean SHOW_TIPS = false;

    private TowerLoadingRules() {}

    public static float clampProgress(float raw) {
        if (!Float.isFinite(raw)) return 0.0f;
        return Math.max(0.0f, Math.min(1.0f, raw));
    }

    public static int barFillWidth(int barWidth, float rawProgress) {
        if (barWidth <= 0) return 0;
        return Math.round(barWidth * clampProgress(rawProgress));
    }
}
