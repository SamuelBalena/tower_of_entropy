package com.towerofentropy.rpg;

/**
 * Pure durability rules: items never break (stop at 1 remaining = "worn"),
 * efficiency degrades smoothly below 50%, and drops to 45% when worn.
 */
public final class DurabilityRules {
    public static final double WORN_EFFICIENCY = 0.45;
    public static final double MID_MIN_EFFICIENCY = 0.55;

    private DurabilityRules() {}

    public static boolean isWorn(int remaining, int max) {
        return max > 0 && remaining <= 1;
    }

    public static int clampDamage(int damage, int max) {
        if (max <= 1) return 0;
        return Math.max(0, Math.min(damage, max - 1));
    }

    public static double efficiency(int remaining, int max) {
        if (max <= 0) return 1.0;
        int clamped = Math.max(0, Math.min(remaining, max));
        double ratio = (double) clamped / max;
        if (ratio > 0.5) return 1.0;
        if (clamped <= 1) return WORN_EFFICIENCY;
        // Gradual reduction between 50% (1.0) and 1% (0.55)
        return MID_MIN_EFFICIENCY + (ratio / 0.5) * (1.0 - MID_MIN_EFFICIENCY);
    }

    public static int repairCost(int damageLost, int max, int materialCount) {
        if (max <= 0 || damageLost <= 0) return 0;
        double fraction = Math.min(1.0, (double) damageLost / max);
        int base = Math.max(1, (int) Math.ceil(fraction * 4.0));
        return Math.max(1, Math.min(base, Math.max(1, materialCount)));
    }

    public static int repairAmount(int max, int materialCount) {
        if (max <= 0 || materialCount <= 0) return 0;
        return Math.max(1, (int) Math.ceil(max * 0.25) * materialCount);
    }
}
