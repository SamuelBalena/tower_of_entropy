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
     * tierWeights = { weightT0, weightT1, weightT2, weightT3 }.
     */
    public static final List<LootEntry> ORE_POOL = List.of(
            new LootEntry("minecraft:coal",             6, 14, 1, new int[]{36, 18,  8,  2}),
            new LootEntry("minecraft:iron_ingot",       4, 10, 2, new int[]{34, 28, 16,  8}),
            new LootEntry("minecraft:redstone",         6, 14, 2, new int[]{24, 20, 12,  6}),
            new LootEntry("minecraft:lapis_lazuli",     5, 12, 2, new int[]{22, 20, 14,  8}),
            new LootEntry("minecraft:gold_ingot",       3,  8, 3, new int[]{16, 24, 22, 16}),
            new LootEntry("minecraft:emerald",          2,  5, 4, new int[]{ 4, 14, 20, 22}),
            new LootEntry("minecraft:diamond",          1,  4, 5, new int[]{ 2, 14, 26, 36}),
            new LootEntry("minecraft:ancient_debris",   1,  2, 6, new int[]{ 0,  3, 10, 22}),
            new LootEntry("minecraft:netherite_scrap",  1,  2, 6, new int[]{ 0,  2,  8, 18}),
            new LootEntry("minecraft:netherite_ingot",  1,  1, 7, new int[]{ 0,  0,  3, 12})
    );

    public static final List<LootEntry> GEAR_POOL = List.of(
            // Iron tier (common, dominant at Tier 0)
            new LootEntry("minecraft:iron_sword",               1, 1, 2, new int[]{28, 16,  6,  2}),
            new LootEntry("minecraft:iron_axe",                 1, 1, 2, new int[]{22, 12,  5,  2}),
            new LootEntry("minecraft:iron_pickaxe",             1, 1, 2, new int[]{18, 10,  4,  1}),
            new LootEntry("minecraft:iron_chestplate",          1, 1, 2, new int[]{18, 10,  4,  1}),
            new LootEntry("minecraft:iron_leggings",            1, 1, 2, new int[]{16,  8,  4,  1}),
            new LootEntry("minecraft:shield",                   1, 1, 2, new int[]{12,  8,  4,  2}),
            // Verified Tower of Entropy custom weapons & offhand gear (quiver/mage_scroll removed from T2/T3)
            new LootEntry("towerofentropy:greataxe",            1, 1, 4, new int[]{ 4, 12, 16, 16}),
            new LootEntry("towerofentropy:ranger_dagger",       1, 1, 4, new int[]{ 4, 12, 16, 16}),
            new LootEntry("towerofentropy:arcane_dagger",       1, 1, 4, new int[]{ 4, 12, 16, 16}),
            new LootEntry("towerofentropy:fire_grimoire",       1, 1, 5, new int[]{ 2,  8, 14, 16}),
            new LootEntry("towerofentropy:quiver",              1, 1, 3, new int[]{ 4,  2,  0,  0}),
            new LootEntry("towerofentropy:mage_scroll",         1, 1, 3, new int[]{ 4,  2,  0,  0}),
            // Verified Tower of Entropy 3D class armor sets (all 12 pieces: helmet/hood/hat, chestplate, leggings, boots)
            new LootEntry("towerofentropy:warrior_helmet",      1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:warrior_chestplate",  1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:warrior_leggings",    1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:warrior_boots",       1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:archer_hood",         1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:archer_chestplate",   1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:archer_leggings",     1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:archer_boots",        1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:mage_hat",            1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:mage_chestplate",     1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:mage_leggings",       1, 1, 5, new int[]{ 0,  4,  8, 10}),
            new LootEntry("towerofentropy:mage_boots",          1, 1, 5, new int[]{ 0,  4,  8, 10}),
            // Diamond tier (moderate at Tier 1, strong at Tier 2/3)
            new LootEntry("minecraft:diamond_sword",            1, 1, 5, new int[]{ 1, 12, 20, 22}),
            new LootEntry("minecraft:diamond_axe",              1, 1, 5, new int[]{ 1, 10, 16, 18}),
            new LootEntry("minecraft:diamond_pickaxe",          1, 1, 5, new int[]{ 1,  8, 14, 16}),
            new LootEntry("minecraft:diamond_chestplate",       1, 1, 5, new int[]{ 0,  8, 16, 18}),
            new LootEntry("minecraft:diamond_leggings",         1, 1, 5, new int[]{ 0,  8, 14, 16}),
            // Netherite tier (rare at Tier 2, high chance at Tier 3)
            new LootEntry("minecraft:netherite_sword",          1, 1, 7, new int[]{ 0,  0,  4, 16}),
            new LootEntry("minecraft:netherite_axe",            1, 1, 7, new int[]{ 0,  0,  3, 12}),
            new LootEntry("minecraft:netherite_chestplate",     1, 1, 7, new int[]{ 0,  0,  3, 14}),
            new LootEntry("minecraft:netherite_leggings",       1, 1, 7, new int[]{ 0,  0,  2, 12})
    );

    public static List<LootRoll> rollChestLoot(int tier, Random random) {
        int t = Math.max(0, Math.min(3, tier));
        int oreRolls = switch (t) {
            case 0 -> 4;
            case 1 -> 5;
            case 2 -> 6;
            default -> 7;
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

    /** Bonus orb drops per boss chest tier (separate from ore/gear rolls, easy to tune). */
    public static final String[] ORB_TYPES = {
            "transmutation", "augmentation", "regal", "alchemy", "exalted", "chaos", "annulment"
    };

    public static List<String> rollOrbDrops(int tier, Random random) {
        int t = Math.max(0, Math.min(3, tier));
        int count = switch (t) {
            case 0 -> random.nextInt(2);     // 0..1 orb (Level I)
            case 1 -> 1 + random.nextInt(2); // 1..2 orbs (80% I, 20% II)
            case 2 -> 2;                     // 2 orbs (70% II, 30% III)
            default -> 2 + random.nextInt(2);// 2..3 orbs (55% II, 45% III)
        };
        List<String> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String type = ORB_TYPES[random.nextInt(ORB_TYPES.length)];
            String lvl = switch (t) {
                case 0 -> "i";
                case 1 -> random.nextDouble() < 0.80 ? "i" : "ii";
                case 2 -> random.nextDouble() < 0.70 ? "ii" : "iii";
                default -> random.nextDouble() < 0.55 ? "ii" : "iii";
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
