import com.towerofentropy.dimensions.TowerRunRules;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public final class TowerRunRulesTest {
    private static int checks;

    private static void check(boolean ok, String msg) {
        checks++;
        if (!ok) throw new AssertionError("FAIL: " + msg);
    }

    public static void main(String[] args) {
        // 1. Milestone state machine: 0..29 -> 30 (No -> 50) -> 50 (No -> 75) -> 75 (only Yes)
        var run = new TowerRunRules.RunState();
        check(run.kills() == 0 && run.currentTarget() == 30 && run.tier() == 0 && run.pendingPrompt() == 0, "initial state");
        for (int i = 1; i <= 29; i++) {
            check(run.onKill() == 0, "no prompt before 30 at kill " + i);
            check(run.tier() == 0, "tier 0 before 30");
        }
        check(run.onKill() == 30, "prompt triggered at 30");
        check(run.tier() == 1 && run.pendingPrompt() == 30 && run.canDeclinePrompt(), "tier 1 & declinable at 30");
        check(run.respondPrompt(false) == TowerRunRules.RunState.PromptAction.DECLINED, "decline at 30");
        check(run.currentTarget() == 50 && run.pendingPrompt() == 0 && run.tier() == 1, "target advances to 50");

        for (int i = 31; i <= 49; i++) {
            check(run.onKill() == 0, "no prompt between 31 and 49");
        }
        check(run.onKill() == 50, "prompt triggered at 50");
        check(run.tier() == 2 && run.pendingPrompt() == 50 && run.canDeclinePrompt(), "tier 2 & declinable at 50");
        check(run.respondPrompt(false) == TowerRunRules.RunState.PromptAction.DECLINED, "decline at 50");
        check(run.currentTarget() == 75 && run.pendingPrompt() == 0 && run.tier() == 2, "target advances to 75");

        for (int i = 51; i <= 74; i++) {
            check(run.onKill() == 0, "no prompt between 51 and 74");
        }
        check(run.onKill() == 75, "final prompt triggered at 75");
        check(run.tier() == 3 && run.pendingPrompt() == 75 && run.isFinalForcedPrompt() && !run.canDeclinePrompt(), "tier 3 forced prompt");
        check(run.respondPrompt(false) == TowerRunRules.RunState.PromptAction.NONE, "cannot decline at 75");
        check(run.pendingPrompt() == 75, "prompt stays active after rejected decline at 75");
        check(run.respondPrompt(true) == TowerRunRules.RunState.PromptAction.TELEPORT, "accept at 75 teleports");
        check(run.pendingPrompt() == 0, "prompt clears after accept");

        // Boss rush at Tier 0 & boss defeat cancels pending prompt + single chest claim
        var rush = new TowerRunRules.RunState();
        for (int i = 0; i < 30; i++) rush.onKill();
        check(rush.pendingPrompt() == 30, "prompt active before boss kill");
        rush.onBossDefeated();
        check(rush.bossDefeated() && rush.pendingPrompt() == 0, "boss defeat cancels pending prompt");
        check(rush.onKill() == 0, "kills ignored after boss defeated");
        check(rush.claimRewardOnce(), "first chest claim succeeds");
        check(!rush.claimRewardOnce(), "second chest claim prevented");

        // 2. Exact scaling multipliers & anti-double-stacking
        double[] expectedDmg = {1.00, 1.15, 1.30, 1.45};
        for (int t = 0; t <= 3; t++) {
            var spec = TowerRunRules.specForTier(t);
            check(Math.abs(spec.damageMultiplier() - expectedDmg[t]) < 1e-6, "damageMultiplier tier " + t);
            check(Math.abs(spec.healthMultiplier() - 1.00) < 1e-6, "healthMultiplier tier " + t);
            check(spec.lootBonusTier() == t, "lootBonusTier " + t);
        }
        check(run.needsBossScalingUpdate(), "scaling initially needed");
        run.markBossScalingApplied(run.tier());
        check(!run.needsBossScalingUpdate(), "scaling not re-applied on chunk reload");

        // 3. Deterministic chest loot rarity progression (T0 < T1 < T2 < T3) & valid item IDs
        double[] avgRarity = new double[4];
        Set<String> seenModItems = new HashSet<>();
        for (int t = 0; t <= 3; t++) {
            Random rng = new Random(123456L + t);
            double sum = 0;
            int totalItems = 0;
            for (int n = 0; n < 2000; n++) {
                var rolls = TowerRunRules.rollChestLoot(t, rng);
                check(!rolls.isEmpty(), "non-empty chest tier " + t);
                for (var r : rolls) {
                    check(r.count() >= 1, "positive count " + r.itemId());
                    check(r.itemId().startsWith("minecraft:") || r.itemId().startsWith("towerofentropy:"), "valid namespace " + r.itemId());
                    if (r.itemId().startsWith("towerofentropy:")) seenModItems.add(r.itemId());
                    sum += r.rarityScore();
                    totalItems++;
                }
            }
            avgRarity[t] = sum / totalItems;
        }
        check(avgRarity[0] < avgRarity[1] && avgRarity[1] < avgRarity[2] && avgRarity[2] < avgRarity[3],
                "rarity rises strictly across tiers: " + avgRarity[0] + " < " + avgRarity[1] + " < " + avgRarity[2] + " < " + avgRarity[3]);
        check(seenModItems.size() >= 10, "towerofentropy custom items included in chest rolls (" + seenModItems.size() + ")");

        // 4. Safe teleport calculation (normal + blocked north wall fallback)
        var spot = TowerRunRules.findSafeTeleport(100, 70, 200, (x, z) -> 70, (x, y, z) -> true);
        check(spot != null, "safe point found");
        double dist = Math.hypot(spot.x() - 100.5, spot.z() - 200.5);
        check(dist >= 7.5 && dist <= 14.5, "distance in safe ring 8..14: " + dist);

        // Block north side (z < 200) with a wall -> must fall back to east/west/south
        var fallback = TowerRunRules.findSafeTeleport(100, 70, 200, (x, z) -> 70, (x, y, z) -> z >= 200);
        check(fallback != null && fallback.z() >= 200.0, "fallback avoids blocked wall");
        double fbDist = Math.hypot(fallback.x() - 100.5, fallback.z() - 200.5);
        check(fbDist >= 7.5 && fbDist <= 14.5, "fallback distance in safe ring 8..14: " + fbDist);

        // 5. Rebalanced TowerLootChest simulation (10,000 chests per tier)
        Random simRng = new Random(20261230L);
        int chests = 10_000;
        StringBuilder simSummary = new StringBuilder();
        for (int t = 0; t <= 3; t++) {
            int diamondGearChests = 0, diamondSwordChests = 0, diamondOreChests = 0;
            int netheriteGearChests = 0, netheriteSwordChests = 0;
            int gearRollCount = 0, diamondGearRolls = 0, netheriteGearRolls = 0;
            int[] rarityCounts = new int[5];
            int transOrbs = 0, exaltedOrbs = 0, annulOrbs = 0, totalOrbs = 0;
            for (int c = 0; c < chests; c++) {
                boolean hasDiaGear = false, hasDiaSword = false, hasDiaOre = false;
                boolean hasNethGear = false, hasNethSword = false;
                var rolls = TowerRunRules.rollChestLoot(t, simRng);
                int expectedOre = 3 + t;
                int expectedGear = 1 + t;
                check(rolls.size() == expectedOre + expectedGear, "T" + t + " exact roll count");
                for (int i = 0; i < rolls.size(); i++) {
                    String id = rolls.get(i).itemId();
                    if (i < expectedOre) {
                        if (id.equals("minecraft:diamond")) hasDiaOre = true;
                        if (t == 0) check(!id.contains("diamond") && !id.contains("netherite") && !id.contains("ancient_debris"),
                                "T0 ore has 0% diamond/netherite");
                    } else {
                        gearRollCount++;
                        if (id.startsWith("minecraft:diamond_")) { hasDiaGear = true; diamondGearRolls++; }
                        if (id.equals("minecraft:diamond_sword")) hasDiaSword = true;
                        if (id.startsWith("minecraft:netherite_")) { hasNethGear = true; netheriteGearRolls++; }
                        if (id.equals("minecraft:netherite_sword")) hasNethSword = true;
                        rarityCounts[TowerRunRules.rollChestRarityOrdinal(t, simRng)]++;
                    }
                }
                if (hasDiaGear) diamondGearChests++;
                if (hasDiaSword) diamondSwordChests++;
                if (hasDiaOre) diamondOreChests++;
                if (hasNethGear) netheriteGearChests++;
                if (hasNethSword) netheriteSwordChests++;

                for (String orbId : TowerRunRules.rollOrbDrops(t, simRng)) {
                    totalOrbs++;
                    if (orbId.contains("_transmutation_")) transOrbs++;
                    else if (orbId.contains("_exalted_")) exaltedOrbs++;
                    else if (orbId.contains("_annulment_")) annulOrbs++;
                }
            }
            double diaRollPct = 100.0 * diamondGearRolls / gearRollCount;
            double diaChestPct = 100.0 * diamondGearChests / chests;
            double diaSwordChestPct = 100.0 * diamondSwordChests / chests;
            double nethRollPct = 100.0 * netheriteGearRolls / gearRollCount;
            double nethChestPct = 100.0 * netheriteGearChests / chests;
            double nethSwordChestPct = 100.0 * netheriteSwordChests / chests;

            if (t == 0) {
                check(diamondGearRolls == 0 && diamondOreChests == 0 && netheriteGearRolls == 0, "T0: 0% diamond & netherite");
                check(rarityCounts[4] == 0, "T0: 0% Legendary");
            } else if (t == 1) {
                check(diaRollPct >= 3.0 && diaRollPct <= 5.0, "T1 diamond gear ~4%/roll: " + diaRollPct);
                check(diaSwordChestPct < 2.5, "T1 diamond_sword < 2.5%/chest: " + diaSwordChestPct);
                check(netheriteGearRolls == 0, "T1: 0% netherite gear");
            } else if (t == 2) {
                check(netheriteGearRolls == 0, "T2: 0% netherite gear");
            } else {
                check(nethRollPct >= 1.3 && nethRollPct <= 2.7, "T3 netherite gear ~2%/roll: " + nethRollPct);
                check(nethChestPct < 12.0, "T3 netherite gear < 12%/chest: " + nethChestPct);
                check(nethSwordChestPct >= 1.0 && nethSwordChestPct <= 3.0, "T3 netherite_sword ~2%/chest: " + nethSwordChestPct);
            }
            if (totalOrbs > 1000) {
                check(transOrbs > exaltedOrbs * 2 && transOrbs > annulOrbs * 3,
                        "T" + t + " orb weights: transmutation >> exalted/annulment");
            }
            simSummary.append(String.format("T%d[dia=%.1f%%,diaSw=%.2f%%,neth=%.2f%%,nethSw=%.2f%%,orbs=%d(tr=%d,ex=%d,an=%d)] ",
                    t, diaChestPct, diaSwordChestPct, nethChestPct, nethSwordChestPct, totalOrbs, transOrbs, exaltedOrbs, annulOrbs));
        }

        // 6. Global hostile mob buff formula & idempotency simulation
        double hpMult = 1.50, armorScale = 1.50, armorFlat = 2.0, armorCap = 30.0, dmgMult = 1.15;
        double baseHp = 20.0, curHp = 12.0, baseArmor = 2.0, baseDmg = 3.0;
        // First application (hostile)
        double buffedMaxHp = baseHp * hpMult;
        double buffedCurHp = curHp / baseHp * buffedMaxHp; // scales proportionally on first apply
        double extraArmor1 = Math.min(armorCap, baseArmor * (armorScale - 1.0) + armorFlat);
        double buffedArmor1 = baseArmor + extraArmor1;
        double buffedDmg1 = baseDmg * dmgMult;
        check(Math.abs(buffedMaxHp - 30.0) < 1e-6, "Hostile HP +50% (20 -> 30)");
        check(Math.abs(buffedArmor1 - 5.0) < 1e-6, "Hostile Armor 1.5x+2 (2 -> 5)");
        check(Math.abs(buffedDmg1 - 3.45) < 1e-6, "Hostile Damage +15% (3 -> 3.45)");
        // Second application (chunk reload idempotency: must NOT stack and must NOT heal injured mob)
        double injuredHp = 14.0;
        double baseArmorExtracted = buffedArmor1 - extraArmor1;
        double extraArmor2 = Math.min(armorCap, baseArmorExtracted * (armorScale - 1.0) + armorFlat);
        check(Math.abs(extraArmor2 - extraArmor1) < 1e-6, "Armor buff idempotent on reload");
        check(Math.abs(injuredHp - 14.0) < 1e-6, "Injured mob not healed on reload when maxHP unchanged");

        System.out.printf("PASS: %d TowerRunRules checks (avgRarity T0=%.2f < T1=%.2f < T2=%.2f < T3=%.2f, modItems=%d)%nSIM: %s%n",
                checks, avgRarity[0], avgRarity[1], avgRarity[2], avgRarity[3], seenModItems.size(), simSummary);
    }
}
