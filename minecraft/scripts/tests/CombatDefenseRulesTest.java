import com.towerofentropy.rpg.ArpgScale;
import com.towerofentropy.rpg.CombatDefenseRules;
import com.towerofentropy.rpg.GearOrbsRules;
import com.towerofentropy.rpg.GearRules;
import java.util.List;
import java.util.Random;

public final class CombatDefenseRulesTest {
    private static int checks = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    private static void approx(double actual, double expected, double eps, String msg) {
        if (Math.abs(actual - expected) > eps) {
            throw new AssertionError("FAIL: " + msg + " (expected " + expected + ", got " + actual + ")");
        }
        checks++;
    }

    public static void main(String[] args) {
        // 1. Armor formula: A / (A + 5 * D), hard cap 80%
        approx(CombatDefenseRules.armorMitigation(500.0, 100.0), 0.50, 1e-6, "500 armor vs 100 dmg = 50%");
        approx(CombatDefenseRules.armorMitigation(1000.0, 100.0), 1000.0 / 1500.0, 1e-6, "1000 armor vs 100 dmg = 66.67%");
        approx(CombatDefenseRules.armorMitigation(100000.0, 10.0), 0.80, 1e-6, "huge armor capped at 80%");
        approx(CombatDefenseRules.armorMitigation(500.0, 0.0), 0.80, 1e-6, "D = 0 yields cap 80%");
        approx(CombatDefenseRules.armorMitigation(0.0, 100.0), 0.0, 1e-6, "0 armor = 0%");
        approx(CombatDefenseRules.armorMitigation(-50.0, 100.0), 0.0, 1e-6, "negative armor = 0%");
        approx(CombatDefenseRules.armorMitigation(Double.NaN, 100.0), 0.0, 1e-6, "NaN armor = 0%");
        approx(CombatDefenseRules.armorMitigation(500.0, Double.NaN), 0.80, 1e-6, "NaN damage handled safely");
        approx(ArpgScale.armorMitigation(500.0, 100.0), 0.50, 1e-6, "ArpgScale delegates to CombatDefenseRules");

        // 2. Evasion cap 75% + deterministic entropy counter
        approx(CombatDefenseRules.clampEvasionChance(0.95), 0.75, 1e-6, "evasion capped at 75%");
        approx(CombatDefenseRules.clampEvasionChance(-0.2), 0.0, 1e-6, "negative evasion = 0%");
        double ent = 0.0;
        int evadedCount = 0;
        for (int i = 0; i < 4; i++) {
            var step = CombatDefenseRules.stepEvasionEntropy(ent, 0.75);
            if (step.evaded()) evadedCount++;
            ent = step.nextEntropy();
        }
        check(evadedCount == 3, "75% evasion entropy evades exactly 3 of 4 hits (got " + evadedCount + ")");

        // 3. Deflection (0..100% chance, fixed 40% mitigation) + 75% resist = 15% damage taken (85% mitigated)
        approx(CombatDefenseRules.clampDeflectChance(1.5), 1.0, 1e-6, "deflect chance capped at 100%");
        approx(CombatDefenseRules.applyDeflect(100.0, true), 60.0, 1e-6, "deflect mitigates 40%");
        approx(CombatDefenseRules.applyDeflect(100.0, false), 100.0, 1e-6, "no deflect = 100% damage");
        approx(CombatDefenseRules.applyElementalAndDeflect(100.0, 0.75, true), 15.0, 1e-6, "75% resist + 40% deflect = 15% taken");
        approx(CombatDefenseRules.applyElementalAndDeflect(100.0, 0.99, true), 15.0, 1e-6, "overcapped resist still capped at 75%");

        // 4. Elemental ailment avoidance (0%, 50%, 100%)
        check(!CombatDefenseRules.shouldAvoidAilment(0.0, 0.0), "0% avoid never blocks");
        check(CombatDefenseRules.shouldAvoidAilment(0.50, 0.25), "50% avoid blocks roll 0.25");
        check(!CombatDefenseRules.shouldAvoidAilment(0.50, 0.75), "50% avoid does not block roll 0.75");
        check(CombatDefenseRules.shouldAvoidAilment(1.0, 0.999), "100% avoid always blocks");

        // 5. Local defense scaling: flat * (1 + %increased)
        approx(CombatDefenseRules.localDefense(200.0, 1.05), 410.0, 1e-6, "200 flat * (1 + 105%) = 410");
        approx(CombatDefenseRules.localDefense(100.0, 0.0), 100.0, 1e-6, "0% increased = flat");
        approx(CombatDefenseRules.localDefense(-10.0, 0.5), 0.0, 1e-6, "negative flat clamped to 0");

        // 6. Elemental resistance T7 -> T1 curve (0%-baseline, 75% cap, NO penalty) + 21-orb compatibility
        double[][] expectedRes = {
                {0.00, 0.00},
                {0.24, 0.28}, // T1
                {0.20, 0.23}, // T2
                {0.16, 0.19}, // T3
                {0.13, 0.15}, // T4
                {0.10, 0.12}, // T5
                {0.07, 0.09}, // T6
                {0.04, 0.06}, // T7
        };
        for (int t = 1; t <= 7; t++) {
            approx(GearRules.elementalResistMin(t), expectedRes[t][0], 1e-6, "T" + t + " resist min");
            approx(GearRules.elementalResistMax(t), expectedRes[t][1], 1e-6, "T" + t + " resist max");
            double low = GearRules.rollElementalResist(t, 0.0);
            double high = GearRules.rollElementalResist(t, 1.0);
            approx(low, expectedRes[t][0], 1e-6, "T" + t + " roll(0)");
            approx(high, expectedRes[t][1], 1e-6, "T" + t + " roll(1)");
        }
        check(GearRules.isElementalResistStat("FIRE_RESIST"), "FIRE_RESIST recognized");
        check(GearRules.isElementalResistStat("ICE_RESIST"), "ICE_RESIST recognized");
        check(GearRules.isElementalResistStat("LIGHTNING_RESIST"), "LIGHTNING_RESIST recognized");
        check(GearRules.isElementalResistStat("NECROTIC_RESIST"), "NECROTIC_RESIST recognized");
        check(!GearRules.isElementalResistStat("ARMOR"), "ARMOR is not elemental resist");

        // Verify GearOrbsRules rolls elemental resist strictly inside T3..T1 bounds for Orb III
        var resPool = List.of(new GearOrbsRules.PoolStat("FIRE_RESIST", false, 0.066));
        var orbRes = GearOrbsRules.apply(GearOrbsRules.OrbType.TRANSMUTATION, GearOrbsRules.OrbLevel.III,
                0, List.of(), resPool, new Random(42L));
        check(orbRes.applied() && orbRes.newAffixes().size() == 1, "Orb III Transmutation applied");
        var rolledAffix = orbRes.newAffixes().get(0);
        check(rolledAffix.tier() >= 1 && rolledAffix.tier() <= 3, "Orb III tier in T1..T3");
        check(rolledAffix.value() >= GearRules.elementalResistMin(rolledAffix.tier()) - 1e-9
                && rolledAffix.value() <= GearRules.elementalResistMax(rolledAffix.tier()) + 1e-9,
                "Orb III elemental resist within exact tier bounds");
        check(GearRules.MAX_GEAR_ATTR_BONUS == 350, "MAX_GEAR_ATTR_BONUS supports 6+ T1 attribute rolls without cutting 4-piece builds");

        System.out.println("PASS: " + checks + " CombatDefenseRules PoE defense/cap/entropy/resist checks");
    }
}
