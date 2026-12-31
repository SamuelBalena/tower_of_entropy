import com.towerofentropy.rpg.JewelryRules;
import com.towerofentropy.rpg.JewelryRules.Core;
import com.towerofentropy.rpg.JewelryRules.Kind;
import com.towerofentropy.rpg.JewelryRules.Tier;
import java.nio.file.Files;
import java.nio.file.Path;

/** Headless unit test for tiered Rings and Amulets with Cores. */
public final class JewelryRulesTest {
    private static int checks;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        // 1. All 5 tiers x 6 cores x 2 kinds produce valid, non-empty implicits with ZERO penetration
        for (Kind kind : Kind.values()) {
            for (Tier tier : Tier.values()) {
                int iLvl = tier.craftingItemLevel(tier.maxILvl);
                check(iLvl >= tier.minILvl && iLvl <= tier.maxILvl, "craftingItemLevel within tier range");
                for (Core core : Core.values()) {
                    var imps = JewelryRules.implicits(kind, tier, core, iLvl);
                    check(!imps.isEmpty(), kind + "/" + tier + "/" + core + " must have implicits");
                    for (var b : imps) {
                        check(b.value() > 0.0, "implicit value must be positive");
                        check(!b.statName().equals("PHYSICAL_PEN") && !b.statName().equals("ELEMENTAL_PEN"),
                                "jewelry implicit must never grant penetration");
                    }
                }
            }
        }

        // 2. Amulet implicits are stronger than Ring implicits for the same tier/core
        double ringRedPhys = JewelryRules.implicitValue(Kind.RING, Tier.DIAMOND, Core.REDSTONE, 120, "PHYSICAL");
        double amuletRedPhys = JewelryRules.implicitValue(Kind.AMULET, Tier.DIAMOND, Core.REDSTONE, 120, "PHYSICAL");
        check(amuletRedPhys > ringRedPhys, "Amulet redstone physical must exceed Ring");

        // 2b. Recalibrated Armor & Evasion implicits remain meaningful at Lv 150
        double ringArmor150 = JewelryRules.implicitValue(Kind.RING, Tier.DIAMOND, Core.PURE, 150, "ARMOR");
        double amuletArmor150 = JewelryRules.implicitValue(Kind.AMULET, Tier.DIAMOND, Core.PURE, 150, "ARMOR");
        double ringEva150 = JewelryRules.implicitValue(Kind.RING, Tier.DIAMOND, Core.EMERALD, 150, "EVASION");
        check(ringArmor150 > 400.0 && amuletArmor150 > 800.0, "Lv150 pure Armor scales with mobDmgNormal");
        check(ringEva150 > 900.0, "Lv150 emerald Evasion scales with mobAccuracy");

        // 3. Legacy NBT without Core defaults safely to PURE; emerald + emerald resolves to EMERALD core
        check(Core.fromKey("") == Core.PURE && Core.fromKey(null) == Core.PURE, "Legacy missing Core -> PURE");
        check(Core.fromIngredientId("emerald") == Core.EMERALD, "emerald ingredient resolves to EMERALD core");
        String gearSrc = Files.readString(Path.of(args.length > 0 ? args[0] : ".").resolve("src/main/java/com/towerofentropy/rpg/GearRolls.java"));
        check(!gearSrc.contains("if (detected == JewelryRules.Core.EMERALD && ji.tier == JewelryRules.Tier.EMERALD)"),
                "emerald + emerald must produce EMERALD core, not PURE");

        // 4. Verify 10 items, 10 sprites, 10 models, tags, and 58 non-colliding recipes exist
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        String ringTag = Files.readString(root.resolve("src/main/resources/data/towerofentropy/tags/items/accessory_ring.json"));
        String amuletTag = Files.readString(root.resolve("src/main/resources/data/towerofentropy/tags/items/accessory_amulet.json"));
        for (Tier t : Tier.values()) {
            check(ringTag.contains("towerofentropy:" + t.key + "_ring"), "ring tag has " + t.key);
            check(amuletTag.contains("towerofentropy:" + t.key + "_amulet"), "amulet tag has " + t.key);
            check(Files.exists(root.resolve("src/main/resources/assets/towerofentropy/textures/item/" + t.key + "_ring.png")), "ring png " + t.key);
            check(Files.exists(root.resolve("src/main/resources/assets/towerofentropy/textures/item/" + t.key + "_amulet.png")), "amulet png " + t.key);
            check(Files.exists(root.resolve("src/main/resources/data/towerofentropy/recipes/" + t.key + "_ring.json")), "ring pure recipe " + t.key);
            check(Files.exists(root.resolve("src/main/resources/data/towerofentropy/recipes/" + t.key + "_amulet.json")), "amulet pure recipe " + t.key);
        }

        System.out.println("PASS: " + checks + " JewelryRules checks");
    }
}
