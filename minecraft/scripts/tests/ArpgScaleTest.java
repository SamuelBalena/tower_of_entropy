import com.towerofentropy.rpg.ArpgScale;

/** Headless verification of ARPG big-number rescaling (Commit B). */
public final class ArpgScaleTest {
    private static int checks;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    private static void approx(double actual, double expected, double tol, String msg) {
        if (Math.abs(actual - expected) > tol) {
            throw new AssertionError("FAIL: " + msg + " expected=" + expected + " actual=" + actual);
        }
        checks++;
    }

    public static void main(String[] args) {
        // 1. Player base HP curve (Lv 1, 15, 50, 100, 150) — bypasses 1024 ceiling
        approx(ArpgScale.playerBaseHp(1), 250.0, 1.0, "Lv1 player HP");
        approx(ArpgScale.playerBaseHp(15), 589.36, 1.0, "Lv15 player HP");
        approx(ArpgScale.playerBaseHp(50), 1712.16, 1.0, "Lv50 player HP");
        approx(ArpgScale.playerBaseHp(100), 3996.16, 1.0, "Lv100 player HP");
        approx(ArpgScale.playerBaseHp(150), 7080.16, 1.0, "Lv150 player HP");
        check(ArpgScale.playerBaseHp(150) > 1024.0, "Player HP must exceed vanilla 1024 cap");

        // 2. Mob HP & DMG curves + rarities + archetypes
        approx(ArpgScale.mobHpNormal(1), 180.0, 1.0, "Lv1 mob HP");
        approx(ArpgScale.mobHpNormal(15), 713.12, 1.0, "Lv15 mob HP");
        approx(ArpgScale.mobHpNormal(50), 3280.72, 1.0, "Lv50 mob HP");
        approx(ArpgScale.mobHpNormal(100), 10008.72, 1.0, "Lv100 mob HP");
        approx(ArpgScale.mobHpNormal(150), 20336.72, 1.0, "Lv150 mob HP");
        approx(ArpgScale.mobDmgNormal(1), 40.0, 1.0, "Lv1 mob DMG");
        approx(ArpgScale.mobDmgNormal(150), 1228.0, 1.0, "Lv150 mob DMG");

        double lv150Guardian = ArpgScale.mobHp(150, 4, 20.0);
        approx(lv150Guardian, 366060.96, 20.0, "Lv150 Guardian HP");
        check(ArpgScale.mobHp(50, 0, 10.0) < ArpgScale.mobHp(50, 0, 20.0), "Passive fauna has lower HP than normal");
        check(ArpgScale.mobHp(50, 0, 40.0) > ArpgScale.mobHp(50, 0, 20.0), "Heavy mob (Enderman) has higher HP than normal");

        // 3. Weapon families parity & fallback
        approx(ArpgScale.weaponBase(1), 40.0, 1.0, "Lv1 weaponBase");
        approx(ArpgScale.weaponBase(150), 1377.0, 1.0, "Lv150 weaponBase");
        for (ArpgScale.WeaponFamily f : ArpgScale.WeaponFamily.values()) {
            double dmg = ArpgScale.weaponDamage(100, f, 1.0, 1.0);
            check(dmg > 100.0, "Lv100 " + f + " must deal ARPG-scale damage");
        }
        check(ArpgScale.fallbackWeaponDamage(100, 7.0) > 700.0, "Fallback weapon scales with iLvl");

        // 4. Authoritative HP mirror & safe migration
        check(ArpgScale.vanillaMirrorHealth(0.0, 7080.0) == 0.0f, "Dead entity mirrors to 0");
        check(ArpgScale.vanillaMirrorHealth(1.0, 366066.0) >= 0.5f, "Alive low-HP entity never rounds to 0");
        check(ArpgScale.vanillaMirrorHealth(366066.0, 366066.0) == 20.0f, "Full HP mirrors to 20");
        approx(ArpgScale.migrateHpPreservingFraction(10.0, 20.0, 1000.0), 500.0, 1.0, "Migration preserves 50% fraction");

        // 5. Caps, hazards, enchants, formatting
        check(ArpgScale.armorMitigation(1_000_000.0, 100.0) <= 0.80, "Armor mitigation capped at 80%");
        check(ArpgScale.evasionChance(1_000_000.0, 1) <= 0.75, "Evasion capped at 75%");
        check(ArpgScale.capLifestealHeal(5000.0, 1000.0) <= 180.0, "Lifesteal capped at 18% max HP/s");
        check(ArpgScale.environmentalDamage(1000.0, 4.0) == 200.0, "Hazard scales proportionally to rpgMaxHp");
        approx(ArpgScale.enchantDamageMultiplier(5), 1.35, 1e-6, "Sharpness V = +35%");
        check(ArpgScale.formatBigInt(14500.0).equals("14.500"), "formatBigInt 14.500");
        check(ArpgScale.formatBigInt(366066.0).equals("366.066"), "formatBigInt 366.066");

        // 6. Total flat damage sum (50 phys + 50 ice + 50 lightning = 150; excludes crit/speed/pen; safe edge cases)
        approx(ArpgScale.totalFlatDamage(50.0, 0.0, 0.0, 50.0, 50.0, 0.0), 150.0, 1e-6, "50 phys + 50 ice + 50 lightning = 150");
        approx(ArpgScale.totalFlatDamage(0.0, -10.0, Double.NaN, 0.0, 0.0, 0.0), 0.0, 1e-6, "Negative/NaN inputs clamp to 0");
        double epicBowBase = ArpgScale.weaponDamage(1, ArpgScale.WeaponFamily.BOW_QUICK, 1.0, 1.45);
        check(epicBowBase > 45.0, "Lv1 Epic Bow base damage must be in ARPG scale (> 45, not 9)");
        double lv50PhysScale = ArpgScale.flatAffixScale("PHYSICAL", 50);
        check(lv50PhysScale > 50.0, "Lv50 PHYSICAL flatAffixScale produces real ARPG numbers");

        // 7. All mob temperaments (passive, neutral, hostile, boss) + idempotent reload without healing
        double lv1Chicken = ArpgScale.mobHp(1, 0, 4.0);
        double lv1Cow = ArpgScale.mobHp(1, 0, 10.0);
        double lv1Villager = ArpgScale.mobHp(1, 0, 20.0);
        double lv1Golem = ArpgScale.mobHp(1, 0, 100.0);
        check(lv1Chicken >= 60.0 && lv1Cow >= 85.0 && lv1Villager == 180.0 && lv1Golem > lv1Villager,
                "Passive & neutral mobs scale cleanly by vanilla base HP archetype");
        double wounded = ArpgScale.migrateHpPreservingFraction(500.0, 1000.0, 1000.0);
        approx(wounded, 500.0, 1e-6, "Idempotent reload does NOT heal wounded mob");
        check(ArpgScale.mobHp(0, 0, 20.0) == 180.0 && ArpgScale.mobHp(-5, 0, 20.0) == 180.0,
                "Extreme/non-positive levels clamp safely to Lv1");

        System.out.println("PASS: " + checks + " ArpgScale checks");
    }
}
