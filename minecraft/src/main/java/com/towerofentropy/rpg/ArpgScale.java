package com.towerofentropy.rpg;

/**
 * Pure, headless-testable ARPG big-number scaling engine for Tower of Entropy (Levels 1..150).
 * Replaces legacy small-number multipliers (no stacking) and supports an authoritative double HP pool
 * that bypasses Minecraft 1.20.1's 1024 MAX_HEALTH attribute ceiling.
 */
public final class ArpgScale {
    private ArpgScale() {}

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 150;

    public static final double ARMOR_MITIGATION_CAP = 0.80;
    public static final double EVASION_CAP = 0.75;
    public static final double RESIST_CAP = 0.75;
    public static final double LIFESTEAL_MAX_HP_FRACTION_PER_SEC = 0.18;

    public static final double[] MOB_RARITY_HP = { 1.0, 1.5, 3.0, 7.0, 18.0 };
    public static final double[] MOB_RARITY_DMG = { 1.0, 1.18, 1.45, 1.80, 2.40 };

    public enum WeaponFamily {
        SWORD(1.05),
        AXE(1.35),
        BOW_QUICK(0.85),
        BOW_CHARGED(1.60),
        CROSSBOW(1.25),
        GRIMOIRE(1.05),
        TRIDENT(1.10),
        TOOL(0.50),
        UNARMED(0.15);

        public final double factor;
        WeaponFamily(double factor) { this.factor = factor; }
    }

    public static int clampLevel(int level) {
        return Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
    }

    /** Player base HP curve: Lv1=250, Lv15=589, Lv50=1712, Lv100=3996, Lv150=7080. */
    public static double playerBaseHp(int level) {
        int n = clampLevel(level) - 1;
        return 250.0 + 22.0 * n + 0.16 * n * n;
    }

    /** Normal mob base HP curve: Lv1=180, Lv15=713, Lv50=3281, Lv100=10009, Lv150=20337. */
    public static double mobHpNormal(int level) {
        int n = clampLevel(level) - 1;
        return 180.0 + 28.0 * n + 0.72 * n * n;
    }

    /** Normal mob base damage curve: Lv1=40, Lv15=99, Lv50=293, Lv100=691, Lv150=1228. */
    public static double mobDmgNormal(int level) {
        int n = clampLevel(level) - 1;
        return 40.0 + 3.8 * n + 0.028 * n * n;
    }

    /** Mob accuracy curve for PoE-style Evasion rating formula. */
    public static double mobAccuracy(int level) {
        int n = clampLevel(level) - 1;
        return 100.0 + 25.0 * n + 0.35 * n * n;
    }

    /** Archetype factor derived from vanilla base HP (passive ~0.35-0.50, normal 1.0, heavy 1.4-2.2). */
    public static double archetypeFactor(double vanillaBaseHp) {
        return Math.max(0.35, Math.min(2.20, vanillaBaseHp / 20.0));
    }

    public static double mobHp(int level, int rarityId, double vanillaBaseHp) {
        int r = Math.max(0, Math.min(MOB_RARITY_HP.length - 1, rarityId));
        return mobHpNormal(level) * MOB_RARITY_HP[r] * archetypeFactor(vanillaBaseHp);
    }

    public static double mobDmg(int level, int rarityId) {
        int r = Math.max(0, Math.min(MOB_RARITY_DMG.length - 1, rarityId));
        return mobDmgNormal(level) * MOB_RARITY_DMG[r];
    }

    /** Weapon base damage curve: Lv1=40, Lv15=109, Lv50=333, Lv100=780, Lv150=1377. */
    public static double weaponBase(int itemLevel) {
        int n = clampLevel(itemLevel) - 1;
        return 40.0 + 4.5 * n + 0.03 * n * n;
    }

    /** Material multiplier from item registry path (wood 0.85 .. netherite 1.35). */
    public static double materialMultiplier(String itemPath) {
        if (itemPath == null) return 1.00;
        String p = itemPath.toLowerCase(java.util.Locale.ROOT);
        if (p.contains("netherite")) return 1.35;
        if (p.contains("diamond")) return 1.20;
        if (p.contains("golden") || p.contains("gold_")) return 1.05;
        if (p.contains("iron")) return 1.00;
        if (p.contains("stone")) return 0.95;
        if (p.contains("wooden") || p.contains("leather")) return 0.85;
        return 1.00;
    }

    public static double weaponDamage(int itemLevel, WeaponFamily family, double materialMult, double rarityQualityMult) {
        double f = family == null ? 1.0 : family.factor;
        return weaponBase(itemLevel) * f * materialMult * rarityQualityMult;
    }

    /** Fallback for unmapped modded/vanilla weapons so no weapon deals tiny flat damage vs high-HP mobs. */
    public static double fallbackWeaponDamage(int itemLevel, double vanillaDamage) {
        double ratio = Math.max(0.35, Math.min(1.50, vanillaDamage / 6.0));
        return weaponBase(itemLevel) * ratio;
    }

    /** PoE-style Armor mitigation: min(0.80, Armor / (Armor + 5 * rawDmg)). */
    public static double armorMitigation(double armor, double rawDamage) {
        if (!Double.isFinite(armor) || armor <= 0.0) return 0.0;
        if (!Double.isFinite(rawDamage) || rawDamage <= 0.0) return ARMOR_MITIGATION_CAP;
        double denom = armor + 5.0 * rawDamage;
        return Math.min(ARMOR_MITIGATION_CAP, Math.max(0.0, armor / denom));
    }

    /** PoE-style Evasion chance: min(0.75, Evasion / (Evasion + 1.5 * mobAccuracy(L))). */
    public static double evasionChance(double evasion, int mobLevel) {
        if (evasion <= 0.0) return 0.0;
        double denom = evasion + 1.5 * mobAccuracy(mobLevel);
        return Math.min(EVASION_CAP, Math.max(0.0, evasion / denom));
    }

    /** Authoritative double HP -> vanilla 0..20 mirror (never truncates at 1024; 0 only when dead). */
    public static float vanillaMirrorHealth(double rpgHp, double rpgMaxHp) {
        if (rpgHp <= 0.0) return 0.0f;
        double ratio = rpgHp / Math.max(1.0, rpgMaxHp);
        return (float) Math.max(0.5, Math.min(20.0, 20.0 * ratio));
    }

    /** Safe migration: initializes authoritative HP preserving the entity's current health fraction. */
    public static double migrateHpPreservingFraction(double currentVanillaHp, double currentVanillaMaxHp, double newRpgMaxHp) {
        double frac = currentVanillaMaxHp > 0.0 ? Math.max(0.0, Math.min(1.0, currentVanillaHp / currentVanillaMaxHp)) : 1.0;
        if (currentVanillaHp > 0.0 && frac < 0.02) frac = 0.02;
        return Math.max(currentVanillaHp > 0.0 ? 1.0 : 0.0, newRpgMaxHp * frac);
    }

    /** Converts vanilla environmental/hazard damage (20-HP scale) to proportional % of rpgMaxHp. */
    public static double environmentalDamage(double rpgMaxHp, double vanillaDamage) {
        if (vanillaDamage <= 0.0) return 0.0;
        double frac = Math.max(0.02, Math.min(0.95, vanillaDamage / 20.0));
        return Math.max(1.0, rpgMaxHp * frac);
    }

    /** Converts vanilla weapon enchant levels into % multipliers (+7% per level, capped cleanly). */
    public static double enchantDamageMultiplier(int totalRelevantEnchantLevels) {
        int lv = Math.max(0, Math.min(10, totalRelevantEnchantLevels));
        return 1.0 + lv * 0.07;
    }

    /** Caps lifesteal healing per second to 18% of rpgMaxHp to prevent immortality on huge hits. */
    public static double capLifestealHeal(double rawHeal, double rpgMaxHp) {
        return Math.max(0.0, Math.min(rawHeal, rpgMaxHp * LIFESTEAL_MAX_HP_FRACTION_PER_SEC));
    }

    /** Scales flat affixes with ItemLevel in real ARPG numbers (percentage stats return 1.0 so caps are preserved). */
    public static double flatAffixScale(String statName, int itemLevel) {
        if (statName == null) return 1.0;
        int iLvl = clampLevel(itemLevel);
        return switch (statName) {
            case "PHYSICAL", "MAGIC" -> weaponBase(iLvl) / 6.0;
            case "FIRE", "ICE", "LIGHTNING", "NECROTIC" -> weaponBase(iLvl) / 7.5;
            case "VENOM", "BLEED" -> weaponBase(iLvl) / 10.0;
            case "HEALTH", "HEALTH_REGEN", "SHIELD" -> playerBaseHp(iLvl) / 40.0;
            case "ARMOR" -> mobDmgNormal(iLvl) / 40.0;
            case "EVASION" -> mobAccuracy(iLvl) / 100.0;
            default -> 1.0;
        };
    }

    /**
     * Computes total flat weapon damage (base weapon damage + flat physical/magic + all flat elemental damages).
     * Strictly excludes crit chance, crit damage, attack speed, penetration, pierce, and status chances.
     */
    public static double totalFlatDamage(double baseWeaponDmg, double flatMain,
                                         double fire, double ice, double lightning, double necrotic) {
        return safePos(baseWeaponDmg) + safePos(flatMain)
                + safePos(fire) + safePos(ice) + safePos(lightning) + safePos(necrotic);
    }

    private static double safePos(double v) {
        return Double.isFinite(v) && v > 0.0 ? v : 0.0;
    }

    /** Formats big ARPG integers cleanly with dot separators (e.g. 14500 -> "14.500"). */
    public static String formatBigInt(double value) {
        long v = Math.max(0L, Math.round(Double.isFinite(value) ? value : 0.0));
        String s = Long.toString(v);
        if (s.length() <= 3) return s;
        StringBuilder sb = new StringBuilder(s.length() + s.length() / 3);
        int rem = s.length() % 3;
        if (rem > 0) sb.append(s, 0, rem);
        for (int i = rem; i < s.length(); i += 3) {
            if (sb.length() > 0) sb.append('.');
            sb.append(s, i, i + 3);
        }
        return sb.toString();
    }
}
