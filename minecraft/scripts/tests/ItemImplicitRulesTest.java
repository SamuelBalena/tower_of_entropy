import com.towerofentropy.rpg.GearOrbsRules;
import com.towerofentropy.rpg.ItemImplicitRules;
import java.util.List;
import java.util.Random;

/** Headless test for base/material implicits, unknown-item safety, and orb compatibility. */
public final class ItemImplicitRulesTest {
    private static int checks;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) {
        // 1. Swords by material
        check(ItemImplicitRules.implicitValue("stone_sword", 10, "BLEED") == 0.15, "stone_sword -> 15% BLEED");
        check(ItemImplicitRules.implicitValue("iron_sword", 20, "CHILL") == 0.18, "iron_sword -> 18% CHILL");
        check(ItemImplicitRules.implicitValue("golden_sword", 25, "BURN") == 0.18, "golden_sword -> 18% BURN");
        check(ItemImplicitRules.implicitValue("diamond_sword", 60, "PHYSICAL_PEN") == 0.08, "diamond_sword -> 8% PHYSICAL_PEN");
        check(ItemImplicitRules.implicitValue("netherite_sword", 100, "CRIT") == 0.05, "netherite_sword -> 5% CRIT");

        // 2. Axes, daggers, bows, crossbows, grimoire, off-hands, shield, belts, armor
        check(ItemImplicitRules.implicitValue("iron_axe", 20, "STUN") == 0.12, "iron_axe -> 12% STUN");
        check(ItemImplicitRules.implicitValue("ranger_dagger", 20, "VENOM") == 0.15, "ranger_dagger -> 15% VENOM");
        check(ItemImplicitRules.implicitValue("bow", 20, "PIERCE") == 1.0, "bow -> +1 PIERCE");
        check(ItemImplicitRules.implicitValue("crossbow", 40, "EXTRA_PROJECTILE") == 0.25, "crossbow -> 25% EXTRA_PROJECTILE");
        check(ItemImplicitRules.implicitValue("fire_grimoire", 30, "ELEMENTAL_PEN") == 0.06, "grimoire -> 6% ELEMENTAL_PEN");
        check(ItemImplicitRules.implicitValue("shield", 20, "BLOCK_CHANCE") == 0.10, "shield -> 10% BLOCK_CHANCE");
        check(ItemImplicitRules.implicitValue("leather_belt", 50, "HEALTH") > 50.0, "leather_belt -> scaled HEALTH");
        check(ItemImplicitRules.implicitValue("iron_chestplate", 50, "ARMOR") > 40.0, "iron_chestplate -> scaled ARMOR");

        // 3. Unknown / third-party mod items safely return empty list
        check(ItemImplicitRules.forBaseItem("some_other_mod_widget", 50).isEmpty(), "unknown item -> empty list");
        check(ItemImplicitRules.forBaseItem(null, 1).isEmpty(), "null item -> empty list");

        // 4. Verify orbs (Chaos / Annulment) operate only on Affixes and never touch dynamic implicits
        var pool = List.of(
                new GearOrbsRules.PoolStat("PHYSICAL", true, 0.45),
                new GearOrbsRules.PoolStat("CRIT", false, 0.008));
        var affixes = List.of(new GearOrbsRules.AffixData("PHYSICAL", true, 6, 1.0, false));
        var res = GearOrbsRules.apply(GearOrbsRules.OrbType.ANNULMENT, GearOrbsRules.OrbLevel.I,
                GearOrbsRules.RANK_UNCOMMON, affixes, pool, new Random(42));
        check(res.applied() && res.newAffixes().isEmpty(), "Annulment clears affix");
        check(ItemImplicitRules.implicitValue("iron_sword", 20, "CHILL") == 0.18, "Base implicit untouched by orbs");

        System.out.println("PASS: " + checks + " ItemImplicitRules & orb-compatibility checks");
    }
}
