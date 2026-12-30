package com.towerofentropy.rpg;

/**
 * Pure, headless-testable character status consolidation calculator.
 * Sums class base + attributes (STR/DEX/INT) + build passives + armor + main weapon + offhand + 4 accessories
 * using the exact same combat formulas as RpgEvents / RpgBow / GearRules (no double-counting, no NaN).
 */
public final class CharacterStatusCalculator {
    private CharacterStatusCalculator() {}

    public record StatusSnapshot(
            // Identity & Base
            String roleKey,
            int level,
            int xp,
            int nextXp,
            int freePoints,
            int str,
            int dex,
            int intel,
            // Attack
            double meleePhysical,
            double rangedPhysical,
            double magicDamage,
            double fireDamage,
            double iceDamage,
            double lightningDamage,
            double necroticDamage,
            double bleedChance,
            double bleedDamage,
            double venomChance,
            double venomDamage,
            double critChance,
            double critDamage,
            double meleeAttackSpeed,
            double bowAttackSpeed,
            double physicalPen,
            double elementalPen,
            // Defense & Utility
            double health,
            double maxHealth,
            double resource,
            double maxResource,
            double resourceRegen,
            double armor,
            double shield,
            double maxShield,
            double evasion,
            double fireResist,
            double iceResist,
            double lightningResist,
            double necroticResist,
            double moveSpeedBonus,
            double harvestBonus,
            double xpBonus,
            double durabilitySave,
            double luck
    ) {
        public static StatusSnapshot empty() {
            return new StatusSnapshot("", 1, 0, 100, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0.05, 1.50, 0, 0, 0, 0,
                    20, 20, 0, 100, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
    }

    /** Pure formula helper so headless tests can validate exact combat parity without ServerPlayer. */
    public static StatusSnapshot compute(
            String roleKey, int level, int xp, int nextXp, int freePoints, int str, int dex, int intel,
            double baseWeaponMelee, double baseWeaponBow, double gearBaseMult,
            double offensePerAttr, double powerBonus, double precisionBonus, double gearCritChance, double gearCritDamage,
            double flatPhysical, double flatMagic,
            double fire, double ice, double lightning, double necrotic,
            double bleed, double venom,
            double gearAttackSpeed, double physicalPen, double elementalPen,
            double health, double maxHealth, double resource, double maxResource, double resourceRegen,
            double armor, double shield, double maxShield, double evasion,
            double fireRes, double iceRes, double lightningRes, double necroticRes,
            double moveSpeedBonus, double harvestBonus, double xpBonus, double durabilitySave, double luck
    ) {
        double safeBaseMult = finite(gearBaseMult, 1.0);
        double powerMult = 1.0 + Math.max(0.0, finite(powerBonus, 0.0));
        double meleeAttrMult = 1.0 + Math.max(0, str) * finite(offensePerAttr, 0.04);
        double bowAttrMult = 1.0 + Math.max(0, dex) * finite(offensePerAttr, 0.04);
        double magicAttrMult = 1.0 + Math.max(0, intel) * finite(offensePerAttr, 0.04);

        double meleePhys = Math.max(0.0, (finite(baseWeaponMelee, 1.0) * meleeAttrMult * safeBaseMult + finite(flatPhysical, 0.0)) * powerMult);
        double rangedPhys = Math.max(0.0, (finite(baseWeaponBow, 6.09) * bowAttrMult * safeBaseMult + finite(flatPhysical, 0.0)) * powerMult);
        double magicDmg = Math.max(0.0, (6.0 * magicAttrMult * safeBaseMult + finite(flatMagic, 0.0)) * powerMult);

        double critCh = Math.min(0.35, Math.max(0.0, 0.05 + finite(precisionBonus, 0.0) + finite(gearCritChance, 0.0)));
        double critDmg = 1.50 + Math.max(0.0, finite(gearCritDamage, 0.0));
        double atkSpd = Math.min(0.30, Math.max(0.0, finite(gearAttackSpeed, 0.0)));

        // Bleed / Venom: real chance is 100% on hit when flat > 0 in GearAilments; damage = flat affix value
        double bleedVal = Math.max(0.0, finite(bleed, 0.0));
        double venomVal = Math.max(0.0, finite(venom, 0.0));

        return new StatusSnapshot(
                roleKey == null ? "" : roleKey,
                Math.max(1, level), Math.max(0, xp), Math.max(0, nextXp), Math.max(0, freePoints),
                Math.max(0, str), Math.max(0, dex), Math.max(0, intel),
                meleePhys, rangedPhys, magicDmg,
                Math.max(0.0, finite(fire, 0.0)),
                Math.max(0.0, finite(ice, 0.0)),
                Math.max(0.0, finite(lightning, 0.0)),
                Math.max(0.0, finite(necrotic, 0.0)),
                bleedVal > 0 ? 1.0 : 0.0, bleedVal,
                venomVal > 0 ? 1.0 : 0.0, venomVal,
                critCh, critDmg, atkSpd, atkSpd,
                Math.max(0.0, finite(physicalPen, 0.0)),
                Math.max(0.0, finite(elementalPen, 0.0)),
                Math.max(0.0, finite(health, 0.0)), Math.max(1.0, finite(maxHealth, 20.0)),
                Math.max(0.0, finite(resource, 0.0)), Math.max(0.0, finite(maxResource, 0.0)),
                Math.max(0.0, finite(resourceRegen, 0.0)),
                Math.max(0.0, finite(armor, 0.0)),
                Math.max(0.0, finite(shield, 0.0)), Math.max(0.0, finite(maxShield, 0.0)),
                Math.max(0.0, finite(evasion, 0.0)),
                Math.max(0.0, finite(fireRes, 0.0)),
                Math.max(0.0, finite(iceRes, 0.0)),
                Math.max(0.0, finite(lightningRes, 0.0)),
                Math.max(0.0, finite(necroticRes, 0.0)),
                Math.max(0.0, finite(moveSpeedBonus, 0.0)),
                Math.max(0.0, finite(harvestBonus, 0.0)),
                Math.max(0.0, finite(xpBonus, 0.0)),
                Math.min(0.35, Math.max(0.0, finite(durabilitySave, 0.0))),
                GearRules.clampLuck(finite(luck, 0.0))
        );
    }

    private static double finite(double v, double fallback) {
        return Double.isFinite(v) ? v : fallback;
    }

    public static String fmt(double v) {
        return GearRules.formatAffixAmount(v);
    }

    public static String fmtPct(double fraction) {
        return GearRules.formatAffixAmount(Math.max(0.0, fraction) * 100.0) + "%";
    }
}
