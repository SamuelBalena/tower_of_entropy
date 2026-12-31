package com.towerofentropy.client.ui;

/**
 * Pure-Java spring-damper 2D liquid slosh simulation for the 3 HUD status bars
 * (Health, Food, Resource). Designed for deterministic 8-bit pixel-art rendering
 * and headless unit testing with zero Minecraft/LWJGL dependencies.
 */
public final class BarLiquidPhysics {
    public static final int HEALTH = 0;
    public static final int FOOD = 1;
    public static final int RESOURCE = 2;
    public static final int COUNT = 3;

    public static final float MAX_DT = 0.05f;
    private static final float TELEPORT_YAW_LIMIT = 95f;
    private static final float TELEPORT_PITCH_LIMIT = 75f;
    private static final float TELEPORT_ACCEL_LIMIT = 4.0f;

    public static final class BarState {
        public float sloshPos;   // [-1, 1] horizontal tilt/slosh displacement
        public float sloshVel;   // velocity of sloshPos
        public float agitation;  // [idleFloor, 1] wave energy
        public float phase;      // continuous wave phase (radians)
        public final float stiffness;
        public final float damping;
        public final float idleFloor;
        public final float phaseSpeed;

        BarState(float stiffness, float damping, float idleFloor, float phaseSpeed, float initialPhase) {
            this.stiffness = stiffness;
            this.damping = damping;
            this.idleFloor = idleFloor;
            this.phaseSpeed = phaseSpeed;
            this.agitation = idleFloor;
            this.phase = initialPhase;
        }
    }

    private final BarState[] bars = new BarState[]{
            new BarState(26.0f, 4.6f, 0.09f, 2.3f, 0.0f),   // HEALTH: balanced
            new BarState(19.0f, 5.2f, 0.06f, 1.7f, 2.1f),   // FOOD: denser, calmer
            new BarState(34.0f, 4.1f, 0.11f, 2.9f, 4.3f)    // RESOURCE: lighter, livelier
    };

    public BarState bar(int index) {
        return bars[index];
    }

    /** Wraps an angular delta in degrees into [-180, 180]. */
    public static float wrapAngleDelta(float currentDeg, float previousDeg) {
        float d = (currentDeg - previousDeg) % 360f;
        if (d > 180f) d -= 360f;
        if (d < -180f) d += 360f;
        return d;
    }

    /**
     * Advances all 3 bars by dt seconds (clamped to [0, MAX_DT]).
     * Motion impulses are safely clamped and ignored on extreme teleport/respawn spikes.
     */
    public void step(float rawDt, float deltaYaw, float deltaPitch, float lateralAccel,
                     float verticalImpulse, boolean healthCritical,
                     float healthChange, float foodChange, float resourceChange) {
        float dt = clamp(rawDt, 0f, MAX_DT);
        if (dt <= 0f) return;

        // Teleport / respawn spike guard
        boolean spike = !Float.isFinite(deltaYaw) || !Float.isFinite(deltaPitch) || !Float.isFinite(lateralAccel)
                || Math.abs(deltaYaw) > TELEPORT_YAW_LIMIT
                || Math.abs(deltaPitch) > TELEPORT_PITCH_LIMIT
                || Math.abs(lateralAccel) > TELEPORT_ACCEL_LIMIT;

        float dYaw = spike ? 0f : clamp(deltaYaw, -35f, 35f);
        float dPitch = spike ? 0f : clamp(deltaPitch, -25f, 25f);
        float lat = spike ? 0f : clamp(lateralAccel, -1.5f, 1.5f);
        float vert = Float.isFinite(verticalImpulse) ? clamp(verticalImpulse, 0f, 1.2f) : 0f;

        float[] localChanges = {
                Float.isFinite(healthChange) ? clamp(Math.abs(healthChange), 0f, 1f) : 0f,
                Float.isFinite(foodChange) ? clamp(Math.abs(foodChange), 0f, 1f) : 0f,
                Float.isFinite(resourceChange) ? clamp(Math.abs(resourceChange), 0f, 1f) : 0f
        };

        for (int i = 0; i < COUNT; i++) {
            BarState b = bars[i];
            float minAg = (i == HEALTH && healthCritical) ? Math.max(b.idleFloor, 0.24f) : b.idleFloor;

            // Camera turn & strafe push liquid with opposite inertia
            float reactivity = (i == RESOURCE) ? 1.18f : (i == FOOD ? 0.78f : 1.0f);
            float impulse = (-dYaw * 0.085f - lat * 1.45f) * reactivity;
            if (localChanges[i] > 0.005f) {
                impulse += (localChanges[i] * 2.2f) * (b.sloshPos >= 0f ? -1f : 1f);
            }

            float agBoost = (Math.abs(dYaw) * 0.022f + Math.abs(dPitch) * 0.015f
                    + Math.abs(lat) * 0.35f + vert * 0.55f + localChanges[i] * 0.95f) * reactivity;
            b.agitation = clamp(Math.max(b.agitation, minAg) + agBoost, minAg, 1.0f);

            // Spring-damper integration
            float accel = -b.stiffness * b.sloshPos - b.damping * b.sloshVel;
            b.sloshVel = clamp(b.sloshVel + accel * dt + impulse, -6.5f, 6.5f);
            b.sloshPos = clamp(b.sloshPos + b.sloshVel * dt, -1.0f, 1.0f);

            // Exponential decay of agitation back to calm idle floor
            float decay = 1.0f - (float) Math.exp(-2.4 * dt);
            b.agitation = clamp(b.agitation + (minAg - b.agitation) * decay, minAg, 1.0f);

            // Advance continuous wave phase (faster when agitated)
            b.phase = (b.phase + dt * (b.phaseSpeed + b.agitation * 4.4f)) % 628.3185f;
        }
    }

    /** Calm idle step (used when paused or in /toe hud preview). */
    public void stepIdle(float rawDt, boolean healthCritical) {
        step(rawDt, 0f, 0f, 0f, 0f, healthCritical, 0f, 0f, 0f);
    }

    /**
     * Integer pixel dip [0..maxDip] at column col along the top liquid surface.
     * Uses a long continuous wavelength (1-2 smooth crests across the bar).
     */
    public int surfaceDip(int barIdx, int col, int barWidth, int barHeight) {
        if (barWidth <= 1 || barHeight < 6) return 0;
        BarState b = bars[barIdx];
        int maxDip = barHeight >= 10 ? 2 : 1;
        float normX = (float) col / Math.max(1, barWidth - 1); // 0..1
        float tilt = (normX - 0.5f) * 2.0f * b.sloshPos * (barHeight >= 10 ? 1.35f : 0.75f);
        float wave = (float) Math.sin(normX * 7.8f - b.phase) * (0.28f + b.agitation * (barHeight >= 10 ? 1.15f : 0.65f));
        float wave2 = (float) Math.sin(normX * 13.0f + b.phase * 0.72f) * (b.agitation * 0.35f);
        // Shift into [0..maxDip]: calm idle mostly 0..1, agitated 0..2
        float raw = 0.45f - (tilt + wave + wave2) * 0.55f;
        return clampInt(Math.round(raw), 0, maxDip);
    }

    /** Integer Y row (relative to bar top) where the darker inner depth wave begins. */
    public int depthWaveRow(int barIdx, int col, int barWidth, int barHeight) {
        BarState b = bars[barIdx];
        float normX = (float) col / Math.max(1, barWidth - 1);
        float baseRow = barHeight >= 10 ? barHeight * 0.58f : barHeight * 0.62f;
        float wave = (float) Math.sin(normX * 6.4f - b.phase * 0.82f + 1.4f) * (0.4f + b.agitation * 1.1f);
        float tilt = (normX - 0.5f) * b.sloshPos * 1.2f;
        return clampInt(Math.round(baseRow + wave + tilt), 2, Math.max(2, barHeight - 1));
    }

    /**
     * Integer horizontal pixel offset for the live right meniscus edge at row [0..barHeight-1].
     * Zero-mean across rows so it never misrepresents the true fill value, clamped strictly in [1..maxWidth].
     */
    public int meniscusEdge(int barIdx, int row, int barHeight, int filled, int maxWidth) {
        if (filled <= 0) return 0;
        if (filled >= maxWidth) return maxWidth;
        BarState b = bars[barIdx];
        float rowNorm = barHeight > 1 ? ((float) row / (barHeight - 1)) * 2.0f - 1.0f : 0f; // -1 (top) .. +1 (bottom)
        // Top lags/tilts opposite to sloshPos; zero-mean across rows
        float slant = -rowNorm * b.sloshPos * (barHeight >= 10 ? 2.2f : 1.1f);
        float ripple = (float) Math.sin(rowNorm * 2.4f + b.phase * 1.15f) * (0.35f + b.agitation * 0.95f);
        int offset = Math.round(slant + ripple);
        return clampInt(filled + offset, 1, maxWidth);
    }

    private static float clamp(float v, float min, float max) {
        if (!Float.isFinite(v)) return min;
        return Math.max(min, Math.min(max, v));
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
