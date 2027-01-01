package com.towerofentropy.rpg;

import java.util.List;
import java.util.Locale;

/**
 * Pure, headless-testable base/material implicit rules for weapons, armor, shields, off-hands, and belts.
 * Reuses {@link JewelryRules#implicits} for rings and amulets (no duplicated logic).
 * Unknown or third-party mod items safely return an empty list.
 */
public final class ItemImplicitRules {
    private ItemImplicitRules() {}

    public record Implicit(String statName, double value, boolean percent) {}

    /**
     * Resolves balanced base/material implicits for a non-jewelry item from its registry path and item level.
     * Returns an empty list for unknown or non-combat items.
     */
    public static List<Implicit> forBaseItem(String itemPath, int itemLevel) {
        if (itemPath == null || itemPath.isEmpty()) return List.of();
        String p = itemPath.toLowerCase(Locale.ROOT);
        int iLvl = ArpgScale.clampLevel(itemLevel <= 0 ? 1 : itemLevel);

        // Swords by material
        if (p.endsWith("_sword")) {
            if (p.contains("stone")) return List.of(new Implicit("BLEED", 0.15, true));
            if (p.contains("iron")) return List.of(new Implicit("CHILL", 0.18, true));
            if (p.contains("golden") || p.contains("gold_")) return List.of(new Implicit("BURN", 0.18, true));
            if (p.contains("diamond")) return List.of(new Implicit("PHYSICAL_PEN", 0.08, true));
            if (p.contains("netherite")) return List.of(
                    new Implicit("PHYSICAL_PEN", 0.12, true),
                    new Implicit("CRIT", 0.05, true));
            return List.of(new Implicit("BLEED", 0.10, true));
        }

        // Axes by material
        if (p.endsWith("_axe")) {
            if (p.contains("diamond") || p.contains("netherite")) {
                return List.of(
                        new Implicit("STUN", 0.16, true),
                        new Implicit("PHYSICAL_PEN", 0.06, true));
            }
            return List.of(new Implicit("STUN", 0.12, true));
        }

        // Daggers
        if (p.equals("ranger_dagger")) return List.of(new Implicit("VENOM", 0.15, true));
        if (p.equals("arcane_dagger")) return List.of(new Implicit("CRIT", 0.06, true));

        // Bows & Crossbows
        if (p.equals("bow") || p.endsWith("_bow")) {
            return List.of(new Implicit("PIERCE", 1.0, false));
        }
        if (p.equals("crossbow") || p.endsWith("_crossbow")) {
            return List.of(
                    new Implicit("PIERCE", 1.0, false),
                    new Implicit("EXTRA_PROJECTILE", 0.25, true));
        }

        // Class off-hands & grimoire
        if (p.equals("fire_grimoire") || p.contains("grimoire")) {
            return List.of(
                    new Implicit("ELEMENTAL_PEN", 0.06, true),
                    new Implicit("RECOVERY", 0.08, true));
        }
        if (p.equals("mage_scroll")) {
            return List.of(
                    new Implicit("RECOVERY", 0.10, true),
                    new Implicit("SHIELD", ArpgScale.playerBaseHp(iLvl) * 0.04, false));
        }
        if (p.equals("quiver")) {
            return List.of(
                    new Implicit("PROJECTILE", 0.08, true),
                    new Implicit("PIERCE", 1.0, false));
        }

        // Shield
        if (p.equals("shield") || p.endsWith("_shield")) {
            return List.of(new Implicit("BLOCK_CHANCE", 0.10, true));
        }

        // Belts
        if (p.equals("leather_belt")) {
            return List.of(new Implicit("HEALTH", ArpgScale.playerBaseHp(iLvl) * 0.05, false));
        }
        if (p.equals("iron_belt")) {
            return List.of(
                    new Implicit("HEALTH", ArpgScale.playerBaseHp(iLvl) * 0.07, false),
                    new Implicit("FIRE_RESIST", 0.05, true));
        }

        // Armors (vanilla + ClassArmor)
        if (p.endsWith("_helmet") || p.endsWith("_hood") || p.endsWith("_hat")
                || p.endsWith("_chestplate") || p.endsWith("_leggings") || p.endsWith("_boots")) {
            if (p.contains("archer") || p.contains("leather")) {
                return List.of(new Implicit("EVASION", ArpgScale.mobAccuracy(iLvl) * 0.04, false));
            }
            if (p.contains("mage") || p.contains("golden")) {
                return List.of(new Implicit("SHIELD", ArpgScale.playerBaseHp(iLvl) * 0.03, false));
            }
            if (p.contains("diamond") || p.contains("netherite")) {
                return List.of(
                        new Implicit("ARMOR", ArpgScale.mobDmgNormal(iLvl) * 0.25, false),
                        new Implicit("DAMAGE_REDUCTION", 0.02, true));
            }
            return List.of(new Implicit("ARMOR", ArpgScale.mobDmgNormal(iLvl) * 0.18, false));
        }

        return List.of();
    }

    public static double implicitValue(String itemPath, int itemLevel, String statName) {
        double sum = 0.0;
        for (Implicit imp : forBaseItem(itemPath, itemLevel)) {
            if (imp.statName().equals(statName)) sum += imp.value();
        }
        return sum;
    }
}
