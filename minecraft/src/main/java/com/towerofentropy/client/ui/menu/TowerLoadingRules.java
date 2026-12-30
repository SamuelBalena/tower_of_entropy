package com.towerofentropy.client.ui.menu;

/** Pure, headless-testable rules for Dark Fantasy loading progress, percentage clamping, and rotating tips. */
public final class TowerLoadingRules {
    public static final int TIP_COUNT = 6;

    private TowerLoadingRules() {}

    public static float clampProgress(float raw) {
        if (!Float.isFinite(raw)) return 0.0f;
        return Math.max(0.0f, Math.min(1.0f, raw));
    }

    public static int percent(float raw) {
        return Math.round(clampProgress(raw) * 100.0f);
    }

    public static int barFillWidth(int barWidth, float rawProgress) {
        if (barWidth <= 0) return 0;
        return Math.round(barWidth * clampProgress(rawProgress));
    }

    public static String tipKey(long elapsedMs) {
        int idx = (int) (Math.max(0L, elapsedMs / 5500L) % TIP_COUNT);
        return "toe.loading.tip." + idx;
    }
}
