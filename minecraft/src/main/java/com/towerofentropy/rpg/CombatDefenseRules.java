package com.towerofentropy.rpg;

/**
 * Pure, headless-testable PoE-inspired defensive layer formulas and hard caps.
 * Zero Minecraft/client dependencies: safe on dedicated server and JUnit/headless tests.
 *
 * Official defensive caps:
 * - Armor (physical mitigation): A / (A + 5 * D), hard cap 80%
 * - Evasion (normal hits/attacks): hard cap 75%, deterministic entropy counter (ignores DoTs & spells/AoE)
 * - Deflection (spell suppression — magic, elemental, ranged projectiles): 0..100% chance, fixed 40% mitigation
 * - Elemental Resistances (Fire, Ice, Lightning, Necrotic): hard cap 75% each
 * - Elemental Ailment Avoidance: 0..100% chance (blocks burn, chill, poison/shock)
 */
public final class CombatDefenseRules {
    private CombatDefenseRules() {}

    public static final double ARMOR_MITIGATION_CAP = 0.80;
    public static final double ARMOR_DAMAGE_FACTOR = 5.0;
    public static final double EVASION_CAP = 0.75;
    public static final double DEFLECT_CHANCE_CAP = 1.00;
    public static final double DEFLECT_MITIGATION = 0.40;
    public static final double RESIST_CAP = 0.75;
    public static final double AILMENT_AVOID_CAP = 1.00;

    /** Armor physical mitigation: min(0.80, A / (A + 5 * D)). Safe for D <= 0, negative, NaN, Infinity. */
    public static double armorMitigation(double armor, double rawDamage) {
        if (!Double.isFinite(armor) || armor <= 0.0) return 0.0;
        if (!Double.isFinite(rawDamage) || rawDamage <= 0.0) return ARMOR_MITIGATION_CAP;
        double denom = armor + ARMOR_DAMAGE_FACTOR * rawDamage;
        if (!Double.isFinite(denom) || denom <= 0.0) return 0.0;
        return Math.min(ARMOR_MITIGATION_CAP, Math.max(0.0, armor / denom));
    }

    /** Clamps evasion chance to [0.0, 0.75]. */
    public static double clampEvasionChance(double evasionChance) {
        if (!Double.isFinite(evasionChance) || evasionChance <= 0.0) return 0.0;
        return Math.min(EVASION_CAP, evasionChance);
    }

    /**
     * Deterministic PoE-style evasion entropy step.
     * Prevents unfair hit streaks while preserving the exact long-term evasion rate.
     */
    public record EvasionStep(boolean evaded, double nextEntropy) {}

    public static EvasionStep stepEvasionEntropy(double currentEntropy, double rawEvasionChance) {
        double chance = clampEvasionChance(rawEvasionChance);
        double ent = Double.isFinite(currentEntropy) ? Math.max(0.0, Math.min(0.999999, currentEntropy)) : 0.0;
        if (chance <= 0.0) return new EvasionStep(false, ent);
        double next = ent + chance;
        if (next >= 1.0) {
            return new EvasionStep(true, next - 1.0);
        }
        return new EvasionStep(false, next);
    }

    /** Clamps deflection (spell suppression) chance to [0.0, 1.0]. */
    public static double clampDeflectChance(double chance) {
        if (!Double.isFinite(chance) || chance <= 0.0) return 0.0;
        return Math.min(DEFLECT_CHANCE_CAP, chance);
    }

    /** Applies fixed 40% mitigation when deflection triggers. */
    public static double applyDeflect(double damage, boolean deflected) {
        if (!Double.isFinite(damage) || damage <= 0.0) return 0.0;
        return deflected ? damage * (1.0 - DEFLECT_MITIGATION) : damage;
    }

    /** Clamps elemental resistance to [0.0, 0.75]. */
    public static double clampResist(double resist) {
        if (!Double.isFinite(resist) || resist <= 0.0) return 0.0;
        return Math.min(RESIST_CAP, resist);
    }

    /**
     * Combines elemental resistance (capped at 75%) and deflection (fixed 40% mitigation).
     * Example: 75% resist + deflected -> 0.25 * 0.60 = 0.15 (15% damage taken = 85% mitigated).
     */
    public static double applyElementalAndDeflect(double rawDamage, double resist, boolean deflected) {
        if (!Double.isFinite(rawDamage) || rawDamage <= 0.0) return 0.0;
        double afterResist = rawDamage * (1.0 - clampResist(resist));
        return applyDeflect(afterResist, deflected);
    }

    /** Clamps elemental ailment avoidance to [0.0, 1.0]. */
    public static double clampAilmentAvoid(double chance) {
        if (!Double.isFinite(chance) || chance <= 0.0) return 0.0;
        return Math.min(AILMENT_AVOID_CAP, chance);
    }

    /** Returns true if an elemental ailment (burn, chill, poison/shock) is avoided for a given roll in [0, 1). */
    public static boolean shouldAvoidAilment(double avoidChance, double roll01) {
        double c = clampAilmentAvoid(avoidChance);
        if (c <= 0.0) return false;
        if (c >= 1.0) return true;
        double r = Double.isFinite(roll01) ? roll01 : 1.0;
        return r < c;
    }

    /** Local armor/evasion/arcane-shield scaling: flat * (1 + increasedPct). */
    public static double localDefense(double flat, double increasedPct) {
        double f = Double.isFinite(flat) && flat > 0.0 ? flat : 0.0;
        double pct = Double.isFinite(increasedPct) && increasedPct > 0.0 ? increasedPct : 0.0;
        return f * (1.0 + pct);
    }
}
