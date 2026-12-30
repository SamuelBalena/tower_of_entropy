package com.towerofentropy.client.ui.menu;

/** Pure, headless-testable rules for looped menu ambience audio volume, fade-out, and WAV validation. */
public final class MenuAudioRules {
    public static final float BASE_GAIN = 0.85f;
    public static final long FADE_OUT_MS = 500L;

    private MenuAudioRules() {}

    /** Computes effective OpenAL gain from MASTER * category volume (clamped 0..1; 0 silences immediately). */
    public static float effectiveGain(float masterVolume, float categoryVolume, float fadeMultiplier) {
        if (!Float.isFinite(masterVolume) || !Float.isFinite(categoryVolume) || !Float.isFinite(fadeMultiplier)) {
            return 0.0f;
        }
        float m = Math.max(0.0f, Math.min(1.0f, masterVolume));
        float c = Math.max(0.0f, Math.min(1.0f, categoryVolume));
        float f = Math.max(0.0f, Math.min(1.0f, fadeMultiplier));
        if (m <= 0.0001f || c <= 0.0001f || f <= 0.0001f) return 0.0f;
        return Math.min(1.0f, m * c * f * BASE_GAIN);
    }

    public static float fadeOutFactor(long elapsedFadeMs) {
        if (elapsedFadeMs <= 0L) return 1.0f;
        if (elapsedFadeMs >= FADE_OUT_MS) return 0.0f;
        return 1.0f - (float) elapsedFadeMs / (float) FADE_OUT_MS;
    }
}
