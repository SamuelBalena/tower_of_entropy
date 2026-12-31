package com.towerofentropy.client.ui;

/**
 * Lightweight pure-Java calm 8-bit liquid wave helper for the 3 HUD status bars
 * (Health, Food, Resource). Completely decoupled from camera/player motion for
 * zero-overhead, smooth, continuous pixel-art waves.
 */
public final class BarLiquidPhysics {
    public static final int HEALTH = 0;
    public static final int FOOD = 1;
    public static final int RESOURCE = 2;
    public static final int COUNT = 3;

    public static final float MAX_DT = 0.05f;

    private final float[] phase = {0.0f, 2.1f, 4.3f};
    private final float[] speed = {1.85f, 1.35f, 2.35f};

    public void step(float rawDt) {
        float dt = clamp(rawDt, 0f, MAX_DT);
        if (dt <= 0f) return;
        for (int i = 0; i < COUNT; i++) {
            phase[i] = (phase[i] + dt * speed[i]) % 628.3185f;
        }
    }

    public float phase(int barIdx) {
        return phase[barIdx];
    }

    /** Calm integer pixel dip [0..1] along the top liquid surface (1-2 smooth crests across the bar). */
    public int surfaceDip(int barIdx, int col, int barWidth, int barHeight) {
        if (barWidth <= 1 || barHeight < 6) return 0;
        float normX = (float) col / Math.max(1, barWidth - 1);
        float w = (float) Math.sin(normX * 7.4f - phase[barIdx]);
        return w < -0.25f ? 1 : 0;
    }

    /** Calm integer Y row (relative to bar top) where the darker inner depth wave begins. */
    public int depthWaveRow(int barIdx, int col, int barWidth, int barHeight) {
        float normX = (float) col / Math.max(1, barWidth - 1);
        int base = barHeight >= 10 ? barHeight - 4 : barHeight - 2;
        float w = (float) Math.sin(normX * 6.2f - phase[barIdx] * 0.8f + 1.5f);
        int delta = w > 0.35f ? 1 : (w < -0.35f ? -1 : 0);
        return clampInt(base + delta, 2, Math.max(2, barHeight - 1));
    }

    /** Subtle zero-mean curved right meniscus edge for partially filled bars, strictly clamped to [1..maxWidth]. */
    public int meniscusEdge(int barIdx, int row, int barHeight, int filled, int maxWidth) {
        if (filled <= 0) return 0;
        if (filled >= maxWidth) return maxWidth;
        float rowNorm = barHeight > 1 ? ((float) row / (barHeight - 1)) * 2.0f - 1.0f : 0f;
        float ripple = (float) Math.sin(rowNorm * 2.3f + phase[barIdx] * 1.1f) * 0.85f;
        return clampInt(filled + Math.round(ripple), 1, maxWidth);
    }

    private static float clamp(float v, float min, float max) {
        if (!Float.isFinite(v)) return min;
        return Math.max(min, Math.min(max, v));
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
