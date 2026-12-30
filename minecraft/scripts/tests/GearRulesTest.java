import com.towerofentropy.rpg.GearRules;
import java.util.List;
import java.util.Random;

public final class GearRulesTest {
    private static int checks;

    private static void check(boolean ok, String msg) {
        checks++;
        if (!ok) throw new AssertionError("FAIL: " + msg);
    }

    public static void main(String[] args) {
        // 1. Physical penetration clamps & never negative mitigation
        check(Math.abs(GearRules.applyPhysicalPenetration(0.40, 0.25) - 0.30) < 1e-6, "25% pen reduces 40% mit to 30%");
        check(Math.abs(GearRules.applyPhysicalPenetration(0.40, 0.90) - 0.40 * (1.0 - 0.35)) < 1e-6, "physical pen capped at 35%");
        check(GearRules.applyPhysicalPenetration(0.0, 0.35) >= 0.0, "physical mitigation never negative");

        // 2. Elemental penetration clamps & never negative resist
        check(Math.abs(GearRules.applyElementalPenetration(0.50, 0.20) - 0.30) < 1e-6, "20% elem pen reduces 50% resist to 30%");
        check(Math.abs(GearRules.applyElementalPenetration(0.50, 0.80) - 0.15) < 1e-6, "elem pen capped at 35%");
        check(GearRules.applyElementalPenetration(0.10, 0.35) == 0.0, "elem resist clamped at 0");

        // 3. Luck clamp [0..0.30]
        check(GearRules.clampLuck(-0.10) == 0.0, "luck floor 0");
        check(Math.abs(GearRules.clampLuck(0.18) - 0.18) < 1e-6, "luck pass-through");
        check(Math.abs(GearRules.clampLuck(0.75) - 0.30) < 1e-6, "luck cap 30%");

        // 4. Melee ATTACK_SPEED cap (+30%) & minimum 4 ticks
        int base = 13;
        int at0 = GearRules.meleeDurationTicks(base, 0.0);
        int at30 = GearRules.meleeDurationTicks(base, 0.30);
        int at90 = GearRules.meleeDurationTicks(base, 0.90);
        check(at0 == 13, "base duration unchanged at 0%");
        check(at30 == 10, "13 / 1.30 rounds to 10 ticks");
        check(at90 == at30, "melee attack speed capped at +30%");
        check(GearRules.meleeDurationTicks(3, 0.30) >= 4, "minimum 4 ticks floor");

        // 5. 70/30 elemental vs ailment prefix weighting
        List<String> prefixes = List.of("FIRE", "ICE", "LIGHTNING", "NECROTIC", "VENOM", "BLEED");
        Random rng = new Random(987654L);
        int elem = 0, ail = 0;
        for (int i = 0; i < 20000; i++) {
            String picked = prefixes.get(GearRules.pickPrefixIndex(prefixes, rng));
            if (picked.equals("VENOM") || picked.equals("BLEED")) ail++;
            else elem++;
        }
        double elemRatio = elem / 20000.0;
        check(elemRatio >= 0.68 && elemRatio <= 0.72, "70/30 elemental ratio: " + elemRatio);

        // 6. PoE 7-tier scale: T1=5.00 > T2 > T3 > T4 > T5 > T6 > T7=1.00
        check(GearRules.CURRENT_VERSION == 2, "Version bumped to 2");
        check(Math.abs(GearRules.tierMultiplier(7) - 1.00) < 1e-6, "T7 = 1.00x");
        check(Math.abs(GearRules.tierMultiplier(4) - 3.00) < 1e-6, "T4 = 3.00x");
        check(Math.abs(GearRules.tierMultiplier(1) - 5.00) < 1e-6, "T1 = 5.00x");
        for (int t = 1; t < 7; t++) {
            check(GearRules.tierMultiplier(t) > GearRules.tierMultiplier(t + 1), "T" + t + " > T" + (t + 1));
        }

        // 7. Rarity tier ranges respected across 500 rolls per rank
        int[][] expectedRanges = {{7, 7}, {5, 7}, {3, 7}, {2, 5}, {1, 2}};
        for (int r = 0; r < expectedRanges.length; r++) {
            var range = GearRules.rangeForRank(r);
            check(range.strongestTier() == expectedRanges[r][0] && range.weakestTier() == expectedRanges[r][1], "rank range " + r);
            for (int n = 0; n < 500; n++) {
                int rolled = GearRules.rollTierInRange(range, rng);
                check(rolled >= range.strongestTier() && rolled <= range.weakestTier(), "rolled tier in rank bounds");
            }
        }

        // 8. Future orb ranges (ORB_I: T7..T5, ORB_II: T5..T3, ORB_III: T3..T1)
        for (var orb : List.of(GearRules.ORB_I, GearRules.ORB_II, GearRules.ORB_III)) {
            for (int n = 0; n < 300; n++) {
                int rolled = GearRules.rollTierInRange(orb, rng);
                check(rolled >= orb.strongestTier() && rolled <= orb.weakestTier(), "orb roll in bounds");
            }
        }

        // 9. Legacy V1 -> V2 tier migration mapping + idempotence check
        check(GearRules.migrateLegacyTierV1ToV2(1) == 7, "V1 1 -> T7");
        check(GearRules.migrateLegacyTierV1ToV2(2) == 5, "V1 2 -> T5");
        check(GearRules.migrateLegacyTierV1ToV2(3) == 4, "V1 3 -> T4");
        check(GearRules.migrateLegacyTierV1ToV2(4) == 2, "V1 4 -> T2");
        check(GearRules.migrateLegacyTierV1ToV2(5) == 1, "V1 5 -> T1");
        // Idempotence: once Version == CURRENT_VERSION (2), migration is skipped so T7 stays T7 and T1 stays T1
        int version = 1;
        int tierA = 1, tierB = 5;
        if (version < GearRules.CURRENT_VERSION) {
            tierA = GearRules.migrateLegacyTierV1ToV2(tierA);
            tierB = GearRules.migrateLegacyTierV1ToV2(tierB);
            version = GearRules.CURRENT_VERSION;
        }
        // Second pass must be a no-op
        if (version < GearRules.CURRENT_VERSION) {
            tierA = GearRules.migrateLegacyTierV1ToV2(tierA);
            tierB = GearRules.migrateLegacyTierV1ToV2(tierB);
        }
        check(tierA == 7 && tierB == 1 && version == 2, "idempotent double migration");

        System.out.printf("PASS: %d GearRules checks (elemRatio=%.3f, melee30=%dt, PoE T7=1.00x..T1=5.00x)%n", checks, elemRatio, at30);
    }
}
