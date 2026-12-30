import com.towerofentropy.rpg.DurabilityRules;

/** Headless unit test for DurabilityRules non-breaking clamp, efficiency curve, and universal repair. */
public final class DurabilityRulesTest {
    private static int checks;
    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) {
        // Above 50% -> 100% efficiency
        check(DurabilityRules.efficiency(100, 100) == 1.0, "full durability must be 100%");
        check(DurabilityRules.efficiency(51, 100) == 1.0, "51% durability must be 100%");

        // Between 50% and 1% -> gradual reduction strictly between WORN and 1.0
        double mid = DurabilityRules.efficiency(25, 100);
        check(mid > DurabilityRules.WORN_EFFICIENCY && mid < 1.0, "25% must degrade gradually: " + mid);
        double low = DurabilityRules.efficiency(5, 100);
        check(low < mid && low > DurabilityRules.WORN_EFFICIENCY, "5% must be lower than 25%: " + low);

        // Worn state (1 or 0 remaining) -> heavy penalty (45% efficiency = 55% loss)
        check(DurabilityRules.isWorn(1, 100), "1/100 must be worn");
        check(DurabilityRules.isWorn(0, 100), "0/100 must be worn");
        check(!DurabilityRules.isWorn(2, 100), "2/100 must not be worn");
        check(DurabilityRules.efficiency(1, 100) == DurabilityRules.WORN_EFFICIENCY, "worn must be 45%");
        check(DurabilityRules.efficiency(0, 100) == DurabilityRules.WORN_EFFICIENCY, "0 remaining must be 45%");

        // Non-breaking clamp
        check(DurabilityRules.clampDamage(150, 100) == 99, "damage must clamp to max-1");
        check(DurabilityRules.clampDamage(99, 100) == 99, "max-1 stays max-1");
        check(DurabilityRules.clampDamage(-5, 100) == 0, "negative damage clamps to 0");

        // Proportional universal repair
        check(DurabilityRules.repairCost(100, 100, 10) == 4, "full repair costs 4 materials");
        check(DurabilityRules.repairCost(25, 100, 10) == 1, "25% repair costs 1 material");
        check(DurabilityRules.repairAmount(100, 2) == 50, "2 materials repair 50%");

        // Universal non-breaking across all item categories (bow 384, sword 250, armor 240, shield 336, tool 1561)
        int[] maxDurabilities = {384, 250, 240, 336, 1561};
        for (int max : maxDurabilities) {
            int dmg = max - 1;
            int afterExtraHit = DurabilityRules.clampDamage(dmg + 1, max);
            check(afterExtraHit == max - 1, "Item max=" + max + " never exceeds max-1 (never breaks)");
            check(DurabilityRules.isWorn(max - afterExtraHit, max), "Clamped item max=" + max + " is marked worn");
            check(DurabilityRules.efficiency(max - afterExtraHit, max) == DurabilityRules.WORN_EFFICIENCY,
                    "Worn item max=" + max + " has 45% efficiency");
            int repairedDmg = Math.max(0, afterExtraHit - DurabilityRules.repairAmount(max, 2));
            check(DurabilityRules.efficiency(max - repairedDmg, max) > DurabilityRules.WORN_EFFICIENCY,
                    "Repaired item max=" + max + " recovers efficiency");
        }

        System.out.println("PASS: " + checks + " DurabilityRules checks");
    }
}
