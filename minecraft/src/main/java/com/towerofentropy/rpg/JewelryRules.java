package com.towerofentropy.rpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure, headless-testable rules for tiered Rings and Amulets with PoE / God-of-War style Cores.
 * Calibrated directly to ArpgScale (Lv 1..150) with zero penetration on pure defensive jewelry.
 */
public final class JewelryRules {
    private JewelryRules() {}

    public enum Kind {
        RING("ring"),
        AMULET("amulet");

        public final String key;
        Kind(String key) { this.key = key; }
    }

    public enum Tier {
        COPPER("copper", 1, 20),
        IRON("iron", 15, 45),
        GOLD("gold", 35, 70),
        EMERALD("emerald", 60, 100),
        DIAMOND("diamond", 90, 150);

        public final String key;
        public final int minILvl;
        public final int maxILvl;

        Tier(String key, int minILvl, int maxILvl) {
            this.key = key;
            this.minILvl = minILvl;
            this.maxILvl = maxILvl;
        }

        public int craftingItemLevel(int playerLevel) {
            return Math.max(minILvl, Math.min(maxILvl, Math.max(1, playerLevel)));
        }
    }

    public enum Core {
        PURE("pure", 0xFFB8B0A0),
        REDSTONE("redstone", 0xFFC94A4A),
        EMERALD("emerald", 0xFF55B86E),
        LAPIS("lapis", 0xFF5282D8),
        AMETHYST("amethyst", 0xFFA46BD8),
        QUARTZ("quartz", 0xFFE2DDD2);

        public final String key;
        public final int color;

        Core(String key, int color) {
            this.key = key;
            this.color = color;
        }

        public static Core fromKey(String key) {
            if (key == null || key.isEmpty()) return PURE;
            String k = key.toLowerCase(Locale.ROOT);
            for (Core c : values()) {
                if (c.key.equals(k)) return c;
            }
            return PURE;
        }

        public static Core fromIngredientId(String itemPath) {
            if (itemPath == null) return PURE;
            return switch (itemPath.toLowerCase(Locale.ROOT)) {
                case "redstone" -> REDSTONE;
                case "emerald" -> EMERALD;
                case "lapis_lazuli" -> LAPIS;
                case "amethyst_shard" -> AMETHYST;
                case "quartz" -> QUARTZ;
                default -> PURE;
            };
        }
    }

    public record ImplicitBonus(String statName, double value, boolean percent) {}

    /**
     * Computes implicit bonuses for a Ring or Amulet based on its Tier, Core, and ItemLevel.
     * Scales smoothly with ArpgScale.playerBaseHp and ArpgScale.weaponBase.
     */
    public static List<ImplicitBonus> implicits(Kind kind, Tier tier, Core core, int itemLevel) {
        int iLvl = Math.max(tier.minILvl, Math.min(150, itemLevel <= 0 ? tier.minILvl : itemLevel));
        Core c = core == null ? Core.PURE : core;
        double hp = ArpgScale.playerBaseHp(iLvl);
        double wp = ArpgScale.weaponBase(iLvl);
        double mobDmg = ArpgScale.mobDmgNormal(iLvl);
        double mobAcc = ArpgScale.mobAccuracy(iLvl);
        List<ImplicitBonus> out = new ArrayList<>();

        if (kind == Kind.RING) {
            switch (c) {
                case PURE -> {
                    out.add(new ImplicitBonus("HEALTH", hp * 0.04, false));
                    out.add(new ImplicitBonus("ARMOR", mobDmg * 0.36, false));
                }
                case REDSTONE -> {
                    out.add(new ImplicitBonus("PHYSICAL", wp * 0.06, false));
                    out.add(new ImplicitBonus("HEALTH", hp * 0.05, false));
                }
                case EMERALD -> {
                    out.add(new ImplicitBonus("CRIT", Math.min(0.06, 0.015 + 0.00025 * iLvl), true));
                    out.add(new ImplicitBonus("EVASION", mobAcc * 0.08, false));
                }
                case LAPIS -> {
                    out.add(new ImplicitBonus("MAGIC", wp * 0.06, false));
                    out.add(new ImplicitBonus("CAPACITY", 6.0 + 0.14 * iLvl, false));
                }
                case AMETHYST -> {
                    double res = Math.min(0.08, 0.02 + 0.0003 * iLvl);
                    out.add(new ImplicitBonus("FIRE_RESIST", res, true));
                    out.add(new ImplicitBonus("ICE_RESIST", res, true));
                    out.add(new ImplicitBonus("LIGHTNING_RESIST", res, true));
                    out.add(new ImplicitBonus("NECROTIC_RESIST", res, true));
                }
                case QUARTZ -> {
                    out.add(new ImplicitBonus("MOVE", Math.min(0.05, 0.015 + 0.0002 * iLvl), true));
                    out.add(new ImplicitBonus("RECOVERY", Math.min(0.12, 0.03 + 0.0005 * iLvl), true));
                }
            }
        } else {
            // AMULET: stronger God-of-War style implicits
            switch (c) {
                case PURE -> {
                    int allAttr = Math.max(1, 1 + iLvl / 30);
                    out.add(new ImplicitBonus("STRENGTH", allAttr, false));
                    out.add(new ImplicitBonus("DEXTERITY", allAttr, false));
                    out.add(new ImplicitBonus("INTELLIGENCE", allAttr, false));
                    out.add(new ImplicitBonus("ARMOR", mobDmg * 0.70, false));
                }
                case REDSTONE -> {
                    out.add(new ImplicitBonus("PHYSICAL", wp * 0.12, false));
                    out.add(new ImplicitBonus("HEALTH", hp * 0.09, false));
                }
                case EMERALD -> {
                    out.add(new ImplicitBonus("CRIT", Math.min(0.09, 0.025 + 0.00035 * iLvl), true));
                    out.add(new ImplicitBonus("CRIT_DAMAGE", Math.min(0.28, 0.08 + 0.0012 * iLvl), true));
                    out.add(new ImplicitBonus("DEXTERITY", Math.max(1, 1 + iLvl / 25), false));
                }
                case LAPIS -> {
                    out.add(new ImplicitBonus("MAGIC", wp * 0.12, false));
                    out.add(new ImplicitBonus("SHIELD", hp * 0.08, false));
                    out.add(new ImplicitBonus("INTELLIGENCE", Math.max(1, 1 + iLvl / 25), false));
                }
                case AMETHYST -> {
                    double res = Math.min(0.12, 0.035 + 0.00045 * iLvl);
                    out.add(new ImplicitBonus("FIRE_RESIST", res, true));
                    out.add(new ImplicitBonus("ICE_RESIST", res, true));
                    out.add(new ImplicitBonus("LIGHTNING_RESIST", res, true));
                    out.add(new ImplicitBonus("NECROTIC_RESIST", res, true));
                    out.add(new ImplicitBonus("DAMAGE_REDUCTION", Math.min(0.07, 0.02 + 0.0003 * iLvl), true));
                }
                case QUARTZ -> {
                    out.add(new ImplicitBonus("ATTACK_SPEED", Math.min(0.10, 0.03 + 0.0004 * iLvl), true));
                    out.add(new ImplicitBonus("MOVE", Math.min(0.08, 0.025 + 0.0003 * iLvl), true));
                }
            }
        }
        return out;
    }

    /** Returns the sum of a specific stat from a jewelry item's implicits. */
    public static double implicitValue(Kind kind, Tier tier, Core core, int itemLevel, String statName) {
        double sum = 0.0;
        for (ImplicitBonus b : implicits(kind, tier, core, itemLevel)) {
            if (b.statName().equals(statName)) sum += b.value();
        }
        return sum;
    }
}
