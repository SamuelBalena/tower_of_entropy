package com.towerofentropy.rpg;

/**
 * Pure, headless-testable attribute requirement rules (STR / DEX / INT) replacing hard class locks.
 * Classes only define starting attribute baselines (WARRIOR 9/4/2, ARCHER 2/9/4, MAGE 2/4/9);
 * any character meeting an item's STR/DEX/INT requirements can equip and use it.
 */
public final class AttributeRequirements {
    private AttributeRequirements() {}

    public static final Requirement NONE = new Requirement(0, 0, 0);

    public record Requirement(int str, int dex, int intel) {
        public boolean isEmpty() {
            return str <= 0 && dex <= 0 && intel <= 0;
        }

        public boolean metBy(int playerStr, int playerDex, int playerInt) {
            return playerStr >= str && playerDex >= dex && playerInt >= intel;
        }

        public String formatCompact() {
            if (isEmpty()) return "";
            StringBuilder sb = new StringBuilder();
            if (str > 0) sb.append(str).append(" STR");
            if (dex > 0) {
                if (sb.length() > 0) sb.append(" / ");
                sb.append(dex).append(" DEX");
            }
            if (intel > 0) {
                if (sb.length() > 0) sb.append(" / ");
                sb.append(intel).append(" INT");
            }
            return sb.toString();
        }
    }

    public enum ItemFamily {
        SWORD,
        BOW,
        GRIMOIRE,
        SHIELD,
        QUIVER,
        MAGE_SCROLL,
        DAGGER,
        ARCANE_DAGGER,
        ARMOR_HEAVY,
        ARMOR_LIGHT,
        ARMOR_MYSTIC,
        ARMOR_HYBRID_STR_DEX,
        ARMOR_HYBRID_STR_INT,
        ARMOR_HYBRID_DEX_INT,
        ACCESSORY_RING,
        ACCESSORY_AMULET,
        ACCESSORY_BELT,
        TOOL,
        OTHER
    }

    private static final int[] PURE_CURVE = { 4, 8, 10, 14, 18 };
    private static final int[] HYBRID_CURVE = { 3, 5, 7, 9, 12 };

    /**
     * Returns the STR/DEX/INT requirement for an item family and material tier (0=wood/leather, 1=stone/class-base,
     * 2=iron/gold, 3=diamond, 4=netherite).
     */
    public static Requirement forFamily(ItemFamily family, int tierIndex) {
        if (family == null) return NONE;
        int idx = Math.max(0, Math.min(PURE_CURVE.length - 1, tierIndex));
        int pure = PURE_CURVE[idx];
        int hyb = HYBRID_CURVE[idx];
        return switch (family) {
            case SWORD, SHIELD, ARMOR_HEAVY -> new Requirement(pure, 0, 0);
            case BOW, QUIVER, DAGGER, ARMOR_LIGHT -> new Requirement(0, pure, 0);
            case GRIMOIRE, MAGE_SCROLL, ARMOR_MYSTIC -> new Requirement(0, 0, pure);
            case ARCANE_DAGGER, ARMOR_HYBRID_DEX_INT -> new Requirement(0, hyb, hyb);
            case ARMOR_HYBRID_STR_DEX -> new Requirement(hyb, hyb, 0);
            case ARMOR_HYBRID_STR_INT -> new Requirement(hyb, 0, hyb);
            case ACCESSORY_RING, ACCESSORY_AMULET, ACCESSORY_BELT, TOOL, OTHER -> NONE;
        };
    }

    /**
     * Resolves material tier index (0..4) from an item's registry path name.
     */
    public static int tierFromId(String itemPath) {
        if (itemPath == null) return 1;
        String p = itemPath.toLowerCase(java.util.Locale.ROOT);
        if (p.contains("netherite")) return 4;
        if (p.contains("diamond")) return 3;
        if (p.contains("iron") || p.contains("golden") || p.contains("gold_")) return 2;
        if (p.contains("wooden") || p.contains("leather")) return 0;
        return 1;
    }
}
