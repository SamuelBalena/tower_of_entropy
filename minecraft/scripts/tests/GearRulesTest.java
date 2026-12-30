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

        System.out.printf("PASS: %d GearRules checks (elemRatio=%.3f, melee30=%dt)%n", checks, elemRatio, at30);
    }
}
