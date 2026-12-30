package com.towerofentropy.client.ui.menu;

/**
 * Pure, headless-testable rules for animated menu background cover-fit,
 * frame-loop timing, and scrim contrast clamping.
 */
public final class MenuVideoRules {
    public static final float DEFAULT_SCRIM_ALPHA = 0.42f;
    public static final float BACKGROUND_BRIGHTNESS = 1.0f;

    public record Rect(int x, int y, int width, int height) {}

    private MenuVideoRules() {}

    /** Computes aspect-preserving CSS 'cover' rectangle filling 100% of screenW x screenH with zero black bars. */
    public static Rect coverRect(int screenW, int screenH, int srcW, int srcH) {
        if (screenW <= 0 || screenH <= 0 || srcW <= 0 || srcH <= 0) {
            return new Rect(0, 0, Math.max(0, screenW), Math.max(0, screenH));
        }
        double scale = Math.max((double) screenW / srcW, (double) screenH / srcH);
        int drawW = (int) Math.ceil(srcW * scale);
        int drawH = (int) Math.ceil(srcH * scale);
        int x = (screenW - drawW) / 2;
        int y = (screenH - drawH) / 2;
        return new Rect(x, y, drawW, drawH);
    }

    /** Returns the looping 0-based frame index for elapsedMs at the given FPS, or -1 if no frames exist. */
    public static int frameIndex(long elapsedMs, int frameCount, int fps) {
        if (frameCount <= 0 || fps <= 0) return -1;
        if (frameCount == 1) return 0;
        long positive = Math.max(0L, elapsedMs);
        long totalFrames = (positive * fps) / 1000L;
        return (int) (totalFrames % frameCount);
    }

    public static float clampScrimAlpha(float alpha) {
        if (!Float.isFinite(alpha)) return DEFAULT_SCRIM_ALPHA;
        return Math.max(0.0f, Math.min(0.85f, alpha));
    }
}
