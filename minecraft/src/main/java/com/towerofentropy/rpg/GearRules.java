package com.towerofentropy.rpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pure, headless-testable D013 rules for TowerGear:
 * - 34 stats (including PHYSICAL_PEN, ELEMENTAL_PEN, LUCK)
 * - 70/30 elemental vs ailment weighting (centralized constant)
 * - Safe server-side clamps for penetration, luck, and melee attack speed (+30% cap)
 * - Clean unit formatting (never raw fractions like 0.025)
 */
public final class GearRules {
    /** Centralized elemental vs ailment prefix group weight (70% elemental / 30% ailment). */
    public static final double ELEMENTAL_GROUP_WEIGHT = 0.70;
    public static final double AILMENT_GROUP_WEIGHT = 0.30;

    public static final double MAX_PHYSICAL_PEN = 0.35;
    public static final double MAX_ELEMENTAL_PEN = 0.35;
    public static final double MAX_LUCK_BONUS = 0.30;
    public static final double MAX_MELEE_ATTACK_SPEED = 0.30;
    public static final double MAX_BLOCK_CHANCE = 0.50;
    public static final double BLOCK_DAMAGE_MITIGATION = 0.65;
    public static final double MAX_ELEMENTAL_RESIST = 0.75;
    public static final int MAX_GEAR_ATTR_BONUS = 350;

    // Combat status caps (chill, burn, stun with DR/immunity, extra projectile, pierce)
    public static final double MAX_CHILL_CHANCE = 0.50;
    public static final double MAX_BURN_CHANCE = 0.50;
    public static final double MAX_STUN_CHANCE = 0.35;
    public static final int STUN_DURATION_TICKS = 16;   // 0.8s short interrupt
    public static final int STUN_IMMUNITY_TICKS = 100;  // 5.0s DR immunity preventing permastun
    public static final double MAX_EXTRA_PROJECTILE_CHANCE = 0.50;
    public static final int MAX_PIERCE_LEVEL = 4;

    public static final int CURRENT_VERSION = 2;
    public static final int MAX_POWER_TIER = 1; // Strongest (5.00x)
    public static final int MIN_POWER_TIER = 7; // Weakest   (1.00x)

    public record TierRange(int strongestTier, int weakestTier) {
        public TierRange {
            if (strongestTier < MAX_POWER_TIER || weakestTier > MIN_POWER_TIER || strongestTier > weakestTier) {
                throw new IllegalArgumentException("Invalid PoE tier range: T" + strongestTier + "..T" + weakestTier);
            }
        }
    }

    /** Centralized rarity tier ranges (PoE scale: T7 weakest -> T1 strongest). */
    public static final TierRange[] RANK_TIER_RANGES = {
            new TierRange(7, 7), // COMMON:    T7
            new TierRange(5, 7), // UNCOMMON:  T7-T5
            new TierRange(3, 7), // RARE:      T7-T3
            new TierRange(2, 5), // EPIC:      T5-T2
            new TierRange(1, 2), // LEGENDARY: T2-T1
    };

    /** Reference tier ranges ready for future equipment orbs (no orbs registered yet). */
    public static final TierRange ORB_I = new TierRange(5, 7);   // T7..T5
    public static final TierRange ORB_II = new TierRange(3, 5);  // T5..T3
    public static final TierRange ORB_III = new TierRange(1, 3); // T3..T1

    /** Preserves the 1.00x..5.00x power ceiling across 7 tiers: T7=1.00, T6=1.67, T5=2.33, T4=3.00, T3=3.67, T2=4.33, T1=5.00. */
    public static double tierMultiplier(int tier) {
        int clamped = Math.max(MAX_POWER_TIER, Math.min(MIN_POWER_TIER, tier));
        return 1.0 + (MIN_POWER_TIER - clamped) * (4.0 / 6.0);
    }

    /**
     * Elemental resistance bounds (0%-baseline, 75% cap, NO resistance penalty in Tower of Entropy).
     * Indexed by tier (1..7): T7=4-6%, T6=7-9%, T5=10-12%, T4=13-15%, T3=16-19%, T2=20-23%, T1=24-28%.
     */
    private static final double[][] ELEMENTAL_RESIST_BOUNDS = {
            {0.00, 0.00}, // unused 0
            {0.24, 0.28}, // T1
            {0.20, 0.23}, // T2
            {0.16, 0.19}, // T3
            {0.13, 0.15}, // T4
            {0.10, 0.12}, // T5
            {0.07, 0.09}, // T6
            {0.04, 0.06}, // T7
    };

    public static boolean isElementalResistStat(String statName) {
        if (statName == null) return false;
        return statName.equals("FIRE_RESIST") || statName.equals("ICE_RESIST")
                || statName.equals("LIGHTNING_RESIST") || statName.equals("NECROTIC_RESIST");
    }

    public static double elementalResistMin(int tier) {
        int t = Math.max(MAX_POWER_TIER, Math.min(MIN_POWER_TIER, tier));
        return ELEMENTAL_RESIST_BOUNDS[t][0];
    }

    public static double elementalResistMax(int tier) {
        int t = Math.max(MAX_POWER_TIER, Math.min(MIN_POWER_TIER, tier));
        return ELEMENTAL_RESIST_BOUNDS[t][1];
    }

    public static double rollElementalResist(int tier, double roll01) {
        double min = elementalResistMin(tier);
        double max = elementalResistMax(tier);
        double r = Double.isFinite(roll01) ? Math.max(0.0, Math.min(1.0, roll01)) : 0.5;
        return min + (max - min) * r;
    }

    public static TierRange rangeForRank(int rankOrdinal) {
        int idx = Math.max(0, Math.min(RANK_TIER_RANGES.length - 1, rankOrdinal));
        return RANK_TIER_RANGES[idx];
    }

    public static int rollTierInRange(int strongestTier, int weakestTier, Random random) {
        if (strongestTier < MAX_POWER_TIER || weakestTier > MIN_POWER_TIER || strongestTier > weakestTier) {
            throw new IllegalArgumentException("Invalid PoE tier range: T" + strongestTier + "..T" + weakestTier);
        }
        return strongestTier + (weakestTier > strongestTier ? random.nextInt(weakestTier - strongestTier + 1) : 0);
    }

    public static int rollTierInRange(TierRange range, Random random) {
        return rollTierInRange(range.strongestTier(), range.weakestTier(), random);
    }

    /** Idempotent V1 (1..5 ascending) -> V2 (T7..T1 descending) tier number mapping. */
    public static int migrateLegacyTierV1ToV2(int oldTier) {
        return switch (oldTier) {
            case 1 -> 7;
            case 2 -> 5;
            case 3 -> 4;
            case 4 -> 2;
            case 5 -> 1;
            default -> Math.max(MAX_POWER_TIER, Math.min(MIN_POWER_TIER, 8 - oldTier));
        };
    }

    private GearRules() {}

    /** Applies physical penetration against target armor mitigation (clamped, never negative mitigation). */
    public static double applyPhysicalPenetration(double rawMitigation, double physicalPen) {
        double pen = Math.max(0.0, Math.min(MAX_PHYSICAL_PEN, physicalPen));
        double mit = Math.max(0.0, Math.min(0.80, rawMitigation));
        return Math.max(0.0, mit * (1.0 - pen));
    }

    /** Applies elemental penetration against target elemental resistance (clamped to MAX_ELEMENTAL_RESIST, never negative). */
    public static double applyElementalPenetration(double rawResist, double elementalPen) {
        double pen = Math.max(0.0, Math.min(MAX_ELEMENTAL_PEN, elementalPen));
        double res = Math.max(0.0, Math.min(MAX_ELEMENTAL_RESIST, rawResist));
        return Math.max(0.0, res - pen);
    }

    /** Clamps block chance to [0, MAX_BLOCK_CHANCE] (50% cap). */
    public static double clampBlockChance(double blockChance) {
        return Math.max(0.0, Math.min(MAX_BLOCK_CHANCE, blockChance));
    }

    /** Applies server-side block mitigation (blocked hits take 35% damage = 65% mitigated). */
    public static double applyBlockMitigation(double incomingDamage, boolean blocked) {
        if (!blocked || incomingDamage <= 0.0) return Math.max(0.0, incomingDamage);
        return Math.max(0.0, incomingDamage * (1.0 - BLOCK_DAMAGE_MITIGATION));
    }

    /** Clamps luck bonus to [0, MAX_LUCK_BONUS] for rarity/drop weighting. */
    public static double clampLuck(double luck) {
        return Math.max(0.0, Math.min(MAX_LUCK_BONUS, luck));
    }

    /**
     * Scales melee attack duration ticks by ATTACK_SPEED bonus (capped at +30%, aligned with RpgBow).
     * Never reduces duration below 4 ticks so hit windows remain fair and readable.
     */
    public static int meleeDurationTicks(int baseDurationTicks, double attackSpeedBonus) {
        double clamped = Math.max(0.0, Math.min(MAX_MELEE_ATTACK_SPEED, attackSpeedBonus));
        return Math.max(4, (int) Math.round(baseDurationTicks / (1.0 + clamped)));
    }

    /** Picks a weighted prefix index respecting the 70/30 elemental vs ailment group split. */
    public static int pickPrefixIndex(List<String> statNames, Random random) {
        List<Integer> elementals = new ArrayList<>();
        List<Integer> ailments = new ArrayList<>();
        List<Integer> others = new ArrayList<>();
        for (int i = 0; i < statNames.size(); i++) {
            String s = statNames.get(i);
            if (s.equals("FIRE") || s.equals("ICE") || s.equals("LIGHTNING") || s.equals("NECROTIC")) {
                elementals.add(i);
            } else if (s.equals("VENOM") || s.equals("BLEED")) {
                ailments.add(i);
            } else {
                others.add(i);
            }
        }
        if (elementals.isEmpty() || ailments.isEmpty()) {
            return random.nextInt(statNames.size());
        }
        // Group weight: each non-elemental/non-ailment stat gets weight 1.0;
        // the combined elemental+ailment block gets weight 2.0 split 70/30.
        double otherWeight = others.size();
        double elemAilBlock = 2.0;
        double roll = random.nextDouble() * (otherWeight + elemAilBlock);
        if (roll < otherWeight) {
            return others.get(random.nextInt(others.size()));
        }
        double sub = (roll - otherWeight) / elemAilBlock;
        if (sub < ELEMENTAL_GROUP_WEIGHT) {
            return elementals.get(random.nextInt(elementals.size()));
        }
        return ailments.get(random.nextInt(ailments.size()));
    }

    /**
     * Formats a gear affix or status display value as a clean integer (zero decimals, never "&lt;1").
     * Any positive non-zero value rounds to at least 1 (preventing misleading "+0"); negative to at most -1.
     */
    public static String formatAffixAmount(double displayValue) {
        if (!Double.isFinite(displayValue) || Math.abs(displayValue) < 1e-9) return "0";
        long rounded = Math.round(displayValue);
        if (displayValue > 0 && rounded < 1) rounded = 1;
        if (displayValue < 0 && rounded > -1) rounded = -1;
        return Long.toString(rounded);
    }
}
