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

    private GearRules() {}

    /** Applies physical penetration against target armor mitigation (clamped, never negative mitigation). */
    public static double applyPhysicalPenetration(double rawMitigation, double physicalPen) {
        double pen = Math.max(0.0, Math.min(MAX_PHYSICAL_PEN, physicalPen));
        double mit = Math.max(0.0, Math.min(0.80, rawMitigation));
        return Math.max(0.0, mit * (1.0 - pen));
    }

    /** Applies elemental penetration against target elemental resistance (clamped, never negative). */
    public static double applyElementalPenetration(double rawResist, double elementalPen) {
        double pen = Math.max(0.0, Math.min(MAX_ELEMENTAL_PEN, elementalPen));
        double res = Math.max(0.0, Math.min(0.50, rawResist));
        return Math.max(0.0, res - pen);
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
}
