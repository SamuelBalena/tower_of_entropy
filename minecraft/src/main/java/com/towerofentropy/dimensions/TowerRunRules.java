package com.towerofentropy.dimensions;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pure, headless-testable rules and centralized configuration for Tower dungeon runs:
 * - Boss scaling tiers (0/1/2/3 at 0/30/50/75 kills)
 * - Kill quest milestone state machine (30 -> 50 -> 75, rush allowed at Tier 0)
 * - Safe boss-arena teleport point selection & facing angles
 * - Tiered boss reward chest loot weights (verified vanilla + towerofentropy item IDs)
 */
public final class TowerRunRules {
    public static final int MILESTONE_1 = 30;
    public static final int MILESTONE_2 = 50;
    public static final int MILESTONE_3 = 75;
    public static final int POST_TELEPORT_INVULN_TICKS = 60; // 3 seconds

    private TowerRunRules() {}

    /** Centralized boss scaling & visual configuration table. Easy to tune in one place. */
    public record TierSpec(
            int tier,
            int minKills,
            double damageMultiplier,
            double healthMultiplier,
            int lootBonusTier,
            String bonusLabel,
            float[] beaconRgb,
            int mapMarkerColor
    ) {}

    public static final TierSpec[] TIERS = {
            new TierSpec(0, 0,           1.00, 1.00, 0, "Base",                     new float[]{0.75f, 0.90f, 1.00f}, 0xFFBFDFFF),
            new TierSpec(1, MILESTONE_1, 1.15, 1.00, 1, "Tier 1 (+15% | Bônus I)",  new float[]{1.00f, 0.85f, 0.25f}, 0xFFFFD840),
            new TierSpec(2, MILESTONE_2, 1.30, 1.00, 2, "Tier 2 (+30% | Bônus II)", new float[]{0.82f, 0.35f, 1.00f}, 0xFFD05AFF),
            new TierSpec(3, MILESTONE_3, 1.45, 1.00, 3, "Tier 3 (+45% | Bônus III)",new float[]{1.00f, 0.18f, 0.32f}, 0xFFFF2E52),
    };

    public static TierSpec specForTier(int tier) {
        int clamped = Math.max(0, Math.min(TIERS.length - 1, tier));
        return TIERS[clamped];
    }

    public static int tierForKills(int kills) {
        if (kills >= MILESTONE_3) return 3;
        if (kills >= MILESTONE_2) return 2;
        if (kills >= MILESTONE_1) return 1;
        return 0;
    }

    /** Persistent run progress state machine for a tower dimension instance. */
    public static final class RunState {
        private int kills;
        private int currentTarget = MILESTONE_1;
        private int tier;
        private int pendingPrompt; // 0 = none, 30 / 50 / 75 = active prompt milestone
        private boolean bossDefeated;
        private boolean rewardClaimed;
        private int appliedBossTier = -1;

        public RunState() {}

        public RunState(int kills, int currentTarget, int tier, int pendingPrompt,
                        boolean bossDefeated, boolean rewardClaimed, int appliedBossTier) {
            this.kills = Math.max(0, kills);
            this.currentTarget = currentTarget <= 0 ? MILESTONE_1 : currentTarget;
            this.tier = Math.max(0, Math.min(3, tier));
            this.pendingPrompt = pendingPrompt;
            this.bossDefeated = bossDefeated;
            this.rewardClaimed = rewardClaimed;
            this.appliedBossTier = appliedBossTier;
        }

        public int kills() { return kills; }
        public int currentTarget() { return currentTarget; }
        public int tier() { return tier; }
        public int pendingPrompt() { return pendingPrompt; }
        public boolean bossDefeated() { return bossDefeated; }
        public boolean rewardClaimed() { return rewardClaimed; }
        public int appliedBossTier() { return appliedBossTier; }

        public boolean canDeclinePrompt() {
            return pendingPrompt == MILESTONE_1 || pendingPrompt == MILESTONE_2;
        }

        public boolean isFinalForcedPrompt() {
            return pendingPrompt == MILESTONE_3;
        }

        /**
         * Registers one eligible monster kill in the tower dimension.
         * Returns the newly triggered prompt milestone (30, 50, or 75), or 0 if no new prompt triggered.
         */
        public int onKill() {
            if (bossDefeated) return 0;
            kills++;
            int computedTier = tierForKills(kills);
            if (computedTier > tier) tier = computedTier;

            if (kills == MILESTONE_1 && currentTarget == MILESTONE_1) {
                pendingPrompt = MILESTONE_1;
                return MILESTONE_1;
            }
            if (kills == MILESTONE_2 && currentTarget <= MILESTONE_2) {
                currentTarget = MILESTONE_2;
                pendingPrompt = MILESTONE_2;
                return MILESTONE_2;
            }
            if (kills == MILESTONE_3 && currentTarget <= MILESTONE_3) {
                currentTarget = MILESTONE_3;
                pendingPrompt = MILESTONE_3;
                return MILESTONE_3;
            }
            return 0;
        }

        public enum PromptAction { NONE, TELEPORT, DECLINED }

        /** Handles player response to an active milestone prompt (Sim = true, Não = false). */
        public PromptAction respondPrompt(boolean accept) {
            if (bossDefeated || pendingPrompt == 0) return PromptAction.NONE;
            if (accept) {
                pendingPrompt = 0;
                return PromptAction.TELEPORT;
            }
            // At 75/75 (final prompt), "Não" is forbidden — only "Sim" is allowed.
            if (pendingPrompt >= MILESTONE_3) {
                return PromptAction.NONE;
            }
            if (pendingPrompt == MILESTONE_1) {
                currentTarget = MILESTONE_2;
            } else if (pendingPrompt == MILESTONE_2) {
                currentTarget = MILESTONE_3;
            }
            pendingPrompt = 0;
            return PromptAction.DECLINED;
        }

        /** Marks the boss as defeated, cancelling any pending teleport prompt immediately. */
        public void onBossDefeated() {
            bossDefeated = true;
            pendingPrompt = 0;
        }

        public boolean claimRewardOnce() {
            if (rewardClaimed) return false;
            rewardClaimed = true;
            return true;
        }

        /** Returns true only when boss attributes need to be applied/updated for the current tier (prevents double-stacking). */
        public boolean needsBossScalingUpdate() {
            return appliedBossTier != tier;
        }

        public void markBossScalingApplied(int appliedTier) {
            this.appliedBossTier = appliedTier;
        }
    }

    // ---------- Safe Teleport Rules ----------

    @FunctionalInterface
    public interface SafePositionCheck {
        boolean isSafe(int x, int y, int z);
    }

    @FunctionalInterface
    public interface SurfaceHeightLookup {
        int surfaceY(int x, int z);
    }

    public record SafePoint(double x, double y, double z, float yaw, float pitch) {}

    /**
     * Finds a safe teleport point 8..14 blocks away from the boss/arena center (never on top of the boss),
     * trying preferred cardinal/diagonal approach angles first and falling back to a wider ring if blocked.
     */
    public static SafePoint findSafeTeleport(int bossX, int bossY, int bossZ,
                                             SurfaceHeightLookup surfaceLookup,
                                             SafePositionCheck safetyCheck) {
        // Preferred distances (7..14 blocks from boss; 10 north hits VolcanicArena bridge, 7 covers E/W/S platform edges)
        int[] radii = {10, 9, 11, 8, 12, 7, 13, 14};
        double[] anglesDeg = {180, 160, 200, 135, 225, 90, 270, 45, 315, 0};

        for (int radius : radii) {
            for (double deg : anglesDeg) {
                double rad = Math.toRadians(deg);
                int cx = bossX + (int) Math.round(Math.sin(rad) * radius);
                int cz = bossZ + (int) Math.round(Math.cos(rad) * radius);
                if (cx == bossX && cz == bossZ) continue;
                int cy = surfaceLookup.surfaceY(cx, cz);
                if (safetyCheck.isSafe(cx, cy, cz)) {
                    return facingPoint(cx + 0.5, cy, cz + 0.5, bossX + 0.5, bossY + 1.0, bossZ + 0.5);
                }
                // Also try arena floor Y directly in case of overhanging roof/arch
                if (cy != bossY && safetyCheck.isSafe(cx, bossY, cz)) {
                    return facingPoint(cx + 0.5, bossY, cz + 0.5, bossX + 0.5, bossY + 1.0, bossZ + 0.5);
                }
            }
        }
        return null;
    }

    public static SafePoint facingPoint(double px, double py, double pz, double tx, double ty, double tz) {
        double dx = tx - px;
        double dy = ty - (py + 1.62);
        double dz = tz - pz;
        double horiz = Math.hypot(dx, dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.max(1e-4, horiz))));
        return new SafePoint(px, py, pz, yaw, pitch);
    }

    // ---------- Centralized Tiered Boss Reward Chest Loot Rules ----------

    public record LootEntry(String itemId, int minCount, int maxCount, int rarityScore, int[] tierWeights) {}
    public record LootRoll(String itemId, int count, int rarityScore) {}

    /**
     * Centralized reward table using ONLY verified vanilla + towerofentropy item IDs.
     * ORE_POOL uses exact integer total 200 per tier.
     */
    public static final List<LootEntry> ORE_POOL = List.of(
            new LootEntry("minecraft:coal",             4, 10, 1, new int[]{68, 50, 36, 20}),
            new LootEntry("minecraft:iron_ingot",       3,  8, 2, new int[]{64, 60, 48, 36}),
            new LootEntry("minecraft:redstone",         4, 10, 2, new int[]{32, 32, 30, 24}),
            new LootEntry("minecraft:lapis_lazuli",     4,  9, 2, new int[]{24, 28, 28, 24}),
            new LootEntry("minecraft:gold_ingot",       2,  6, 3, new int[]{12, 22, 30, 36}),
            new LootEntry("minecraft:emerald",          1,  3, 4, new int[]{ 0,  6, 14, 22}),
            new LootEntry("minecraft:diamond",          1,  2, 5, new int[]{ 0,  2, 12, 28}),
            new LootEntry("minecraft:ancient_debris",   1,  1, 6, new int[]{ 0,  0,  2,  6}),
            new LootEntry("minecraft:netherite_scrap",  1,  1, 6, new int[]{ 0,  0,  0,  3}),
            new LootEntry("minecraft:netherite_ingot",  1,  1, 7, new int[]{ 0,  0,  0,  1})
    );

    /**
     * GEAR_POOL uses exact integer total 1200 per tier so category percentages are exact:
     * Iron: 72%/58%/40%/26% | Mod items: 26%/26%/24%/20% | 3D Armor: 2%/12%/24%/30% |
     * Diamond: 0%/4%/12%/22% | Netherite: 0%/0%/0%/2%.
     */
    public static final List<LootEntry> GEAR_POOL = List.of(
            // Iron tier (6 items -> 864 / 696 / 480 / 312)
            new LootEntry("minecraft:iron_sword",               1, 1, 2, new int[]{144, 116, 80, 52}),
            new LootEntry("minecraft:iron_axe",                 1, 1, 2, new int[]{144, 116, 80, 52}),
            new LootEntry("minecraft:iron_pickaxe",             1, 1, 2, new int[]{144, 116, 80, 52}),
            new LootEntry("minecraft:iron_chestplate",          1, 1, 2, new int[]{144, 116, 80, 52}),
            new LootEntry("minecraft:iron_leggings",            1, 1, 2, new int[]{144, 116, 80, 52}),
            new LootEntry("minecraft:shield",                   1, 1, 2, new int[]{144, 116, 80, 52}),
            // Verified Tower of Entropy custom weapons & offhand gear (quiver/mage_scroll removed from T2/T3)
            // T0/T1: 6 items x 52 = 312 (26%) | T2: 4 items x 72 = 288 (24%) | T3: 4 items x 60 = 240 (20%)
            new LootEntry("towerofentropy:greataxe",            1, 1, 4, new int[]{ 52,  52, 72, 60}),
            new LootEntry("towerofentropy:ranger_dagger",       1, 1, 4, new int[]{ 52,  52, 72, 60}),
            new LootEntry("towerofentropy:arcane_dagger",       1, 1, 4, new int[]{ 52,  52, 72, 60}),
            new LootEntry("towerofentropy:fire_grimoire",       1, 1, 5, new int[]{ 52,  52, 72, 60}),
            new LootEntry("towerofentropy:quiver",              1, 1, 3, new int[]{ 52,  52,  0,  0}),
            new LootEntry("towerofentropy:mage_scroll",         1, 1, 3, new int[]{ 52,  52,  0,  0}),
            // Verified Tower of Entropy 3D class armor sets (12 pieces -> 24 / 144 / 288 / 360)
            new LootEntry("towerofentropy:warrior_helmet",      1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:warrior_chestplate",  1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:warrior_leggings",    1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:warrior_boots",       1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:archer_hood",         1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:archer_chestplate",   1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:archer_leggings",     1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:archer_boots",        1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:mage_hat",            1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:mage_chestplate",     1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:mage_leggings",       1, 1, 5, new int[]{  2,  12, 24, 30}),
            new LootEntry("towerofentropy:mage_boots",          1, 1, 5, new int[]{  2,  12, 24, 30}),
            // Diamond tier (5 items -> 0 / 48 / 144 / 264)
            new LootEntry("minecraft:diamond_sword",            1, 1, 5, new int[]{  0,  10, 29, 53}),
            new LootEntry("minecraft:diamond_axe",              1, 1, 5, new int[]{  0,  10, 29, 53}),
            new LootEntry("minecraft:diamond_pickaxe",          1, 1, 5, new int[]{  0,  10, 29, 53}),
            new LootEntry("minecraft:diamond_chestplate",       1, 1, 5, new int[]{  0,   9, 29, 53}),
            new LootEntry("minecraft:diamond_leggings",         1, 1, 5, new int[]{  0,   9, 28, 52}),
            // Netherite tier (4 items -> 0 / 0 / 0 / 24)
            new LootEntry("minecraft:netherite_sword",          1, 1, 7, new int[]{  0,   0,  0,  6}),
            new LootEntry("minecraft:netherite_axe",            1, 1, 7, new int[]{  0,   0,  0,  6}),
            new LootEntry("minecraft:netherite_chestplate",     1, 1, 7, new int[]{  0,   0,  0,  6}),
            new LootEntry("minecraft:netherite_leggings",       1, 1, 7, new int[]{  0,   0,  0,  6})
    );

    /** Dedicated TowerLootChest rarity weights {COMMON, UNCOMMON, RARE, EPIC, LEGENDARY} per tier T0..T3. */
    public static final int[][] CHEST_RARITY_WEIGHTS = {
            {65, 25,  8,  2, 0}, // T0
            {55, 28, 13,  3, 1}, // T1
            {42, 30, 19,  7, 2}, // T2
            {28, 30, 24, 13, 5}  // T3
    };

    public static int rollChestRarityOrdinal(int tier, Random random) {
        int[] w = CHEST_RARITY_WEIGHTS[Math.max(0, Math.min(3, tier))];
        int total = 0;
        for (int v : w) total += v;
        int roll = random.nextInt(total);
        int acc = 0;
        for (int i = 0; i < w.length; i++) {
            acc += w[i];
            if (roll < acc) return i;
        }
        return 0;
    }

    public static List<LootRoll> rollChestLoot(int tier, Random random) {
        int t = Math.max(0, Math.min(3, tier));
        int oreRolls = switch (t) {
            case 0 -> 3;
            case 1 -> 4;
            case 2 -> 5;
            default -> 6;
        };
        int gearRolls = switch (t) {
            case 0 -> 1;
            case 1 -> 2;
            case 2 -> 3;
            default -> 4;
        };
        List<LootRoll> out = new ArrayList<>(oreRolls + gearRolls);
        for (int i = 0; i < oreRolls; i++) {
            out.add(pickWeighted(ORE_POOL, t, random));
        }
        for (int i = 0; i < gearRolls; i++) {
            out.add(pickWeighted(GEAR_POOL, t, random));
        }
        return out;
    }

    /** Bonus orb drops per boss chest tier (weighted by type and level, easy to tune). */
    public static final String[] ORB_TYPES = {
            "transmutation", "augmentation", "alchemy", "regal", "chaos", "exalted", "annulment"
    };
    /** Type weights summing to 100: transmutation=28, augmentation=22, alchemy=8, regal=18, chaos=10, exalted=8, annulment=6. */
    public static final int[] ORB_TYPE_WEIGHTS = {28, 22, 8, 18, 10, 8, 6};

    private static String pickOrbType(Random random) {
        int total = 0;
        for (int w : ORB_TYPE_WEIGHTS) total += w;
        int roll = random.nextInt(total);
        int acc = 0;
        for (int i = 0; i < ORB_TYPES.length; i++) {
            acc += ORB_TYPE_WEIGHTS[i];
            if (roll < acc) return ORB_TYPES[i];
        }
        return ORB_TYPES[0];
    }

    public static List<String> rollOrbDrops(int tier, Random random) {
        int t = Math.max(0, Math.min(3, tier));
        int count = switch (t) {
            case 0 -> random.nextInt(2);     // 0..1 orb (100% I)
            case 1 -> 1;                     // 1 orb (90% I / 10% II)
            case 2 -> 1 + random.nextInt(2); // 1..2 orbs (35% I / 55% II / 10% III)
            default -> 2;                    // 2 orbs (65% II / 35% III)
        };
        List<String> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String type = pickOrbType(random);
            int p = random.nextInt(100);
            String lvl = switch (t) {
                case 0 -> "i";
                case 1 -> p < 90 ? "i" : "ii";
                case 2 -> p < 35 ? "i" : (p < 90 ? "ii" : "iii");
                default -> p < 65 ? "ii" : "iii";
            };
            out.add("towerofentropy:orb_" + type + "_" + lvl);
        }
        return out;
    }

    private static LootRoll pickWeighted(List<LootEntry> pool, int tier, Random random) {
        int total = 0;
        for (var e : pool) total += e.tierWeights()[tier];
        int r = random.nextInt(Math.max(1, total));
        int acc = 0;
        for (var e : pool) {
            acc += e.tierWeights()[tier];
            if (r < acc) {
                int count = e.minCount() + (e.maxCount() > e.minCount() ? random.nextInt(e.maxCount() - e.minCount() + 1) : 0);
                return new LootRoll(e.itemId(), count, e.rarityScore());
            }
        }
        var fallback = pool.get(0);
        return new LootRoll(fallback.itemId(), fallback.minCount(), fallback.rarityScore());
    }
}
