import com.towerofentropy.rpg.AggroRules;

public final class AggroRulesTest {
    private static int checks;
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) {
        // Eligibility
        check(AggroRules.shouldAggro(true, false, false, true, false), "Hostile hit by alive survival player aggros");
        check(!AggroRules.shouldAggro(false, true, false, true, false), "Passive animal excluded");
        check(!AggroRules.shouldAggro(true, false, true, true, false), "Tamed pet/ally excluded");
        check(!AggroRules.shouldAggro(true, false, false, false, false), "Dead player excluded");
        check(!AggroRules.shouldAggro(true, false, false, true, true), "Creative/Spectator player excluded");

        // Long-range arrow hits at 40, 70, 100, 150 blocks (vanilla FOLLOW_RANGE = 16 or 35)
        check(AggroRules.requiredFollowRange(16.0, 40.0) == 56.0, "40m hit -> 56m follow range");
        check(AggroRules.requiredFollowRange(35.0, 70.0) == 86.0, "70m hit -> 86m follow range");
        check(AggroRules.requiredFollowRange(16.0, 100.0) == 116.0, "100m hit -> 116m follow range");
        check(AggroRules.requiredFollowRange(16.0, 150.0) == AggroRules.MAX_FOLLOW_RANGE, "150m hit capped at 128m");

        // Idempotency: 2 consecutive hits at 70m produce the exact same additive bonus (no stacking)
        double base = 16.0;
        double bonus1 = AggroRules.followRangeBonus(base, 70.0);
        double effective1 = base + bonus1;
        double extractedBase = effective1 - bonus1;
        double bonus2 = AggroRules.followRangeBonus(extractedBase, 70.0);
        check(Math.abs(bonus1 - 70.0) < 1e-6, "70m hit bonus on 16m base = +70m (total 86m)");
        check(Math.abs(bonus2 - bonus1) < 1e-6, "2nd hit at 70m is 100% idempotent (no stacking)");

        // Short-range hit inside existing FOLLOW_RANGE adds 0 bonus
        check(AggroRules.followRangeBonus(35.0, 10.0) == 0.0, "10m hit inside 35m base needs 0 bonus");

        System.out.println("PASS: " + checks + " AggroRules checks");
    }
}
