package com.towerofentropy.rpg;

/**
 * Pure, headless-testable combat status rules for scaled DoTs (bleed/venom/burn),
 * chill renewal, stun with DR/immunity, pierce cap, and anti-duplication extra projectile.
 */
public final class CombatStatusRules {
    private CombatStatusRules() {}

    /**
     * Scales DoT tick damage with hit damage and ArpgScale (replaces the old flat cap of 2.0).
     * Returns 0 for non-positive or non-finite inputs, clamped safely to 1.25x weaponBase(level).
     */
    public static double scaledDotTickDamage(double rawDot, double hitDamage, int attackerLevel) {
        if (!Double.isFinite(rawDot) || !Double.isFinite(hitDamage)) return 0.0;
        if (rawDot <= 0.0 && hitDamage <= 0.0) return 0.0;
        double base = Math.max(Math.max(0.0, rawDot), Math.max(0.0, hitDamage) * 0.12);
        double cap = ArpgScale.weaponBase(ArpgScale.clampLevel(attackerLevel)) * 1.25;
        return Math.max(0.0, Math.min(cap, base));
    }

    /** Returns true if the target is not currently under stun DR immunity. */
    public static boolean canApplyStun(long nowTick, long immuneUntilTick) {
        return nowTick >= immuneUntilTick;
    }

    /** Computes the game tick until which the target is immune to further stuns. */
    public static long nextStunImmunityUntil(long nowTick) {
        return nowTick + GearRules.STUN_IMMUNITY_TICKS;
    }

    /** Clamps projectile pierce level to [0, GearRules.MAX_PIERCE_LEVEL]. */
    public static int clampPierceLevel(double rawPierce) {
        if (!Double.isFinite(rawPierce) || rawPierce <= 0.0) return 0;
        return Math.max(0, Math.min(GearRules.MAX_PIERCE_LEVEL, (int) Math.floor(rawPierce)));
    }

    /** Clamps extra projectile proc chance to [0, GearRules.MAX_EXTRA_PROJECTILE_CHANCE]. */
    public static double clampExtraProjectileChance(double rawChance) {
        if (!Double.isFinite(rawChance) || rawChance <= 0.0) return 0.0;
        return Math.max(0.0, Math.min(GearRules.MAX_EXTRA_PROJECTILE_CHANCE, rawChance));
    }
}
