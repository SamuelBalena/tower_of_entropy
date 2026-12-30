package com.towerofentropy.rpg;

/**
 * Pure, headless-testable rules for immediate long-range hit aggro on hostile mobs and bosses.
 */
public final class AggroRules {
    public static final double MAX_FOLLOW_RANGE = 128.0;
    public static final double FOLLOW_RANGE_MARGIN = 16.0;
    public static final int FORCED_AGGRO_TICKS = 500; // 25 seconds, renewed on every hit
    public static final int REPATH_INTERVAL_TICKS = 15;

    private AggroRules() {}

    public static boolean shouldAggro(boolean hostileOrBoss, boolean passive, boolean petOrAlly,
                                      boolean attackerAlive, boolean attackerCreativeOrSpectator) {
        if (!hostileOrBoss || passive || petOrAlly) return false;
        if (!attackerAlive || attackerCreativeOrSpectator) return false;
        return true;
    }

    /** Target effective FOLLOW_RANGE: max(current, distance + 16), capped safely at 128 blocks. */
    public static double requiredFollowRange(double currentFollowRange, double distanceToPlayer) {
        double desired = Math.max(currentFollowRange, Math.max(0.0, distanceToPlayer) + FOLLOW_RANGE_MARGIN);
        return Math.min(MAX_FOLLOW_RANGE, desired);
    }

    /** Idempotent additive bonus needed on top of base FOLLOW_RANGE (never negative, never exceeds cap). */
    public static double followRangeBonus(double baseFollowRange, double distanceToPlayer) {
        return Math.max(0.0, requiredFollowRange(baseFollowRange, distanceToPlayer) - baseFollowRange);
    }
}
