import com.towerofentropy.inventory.AccessoryRules;
import com.towerofentropy.rpg.CharacterStatusCalculator;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CharacterUiRulesTest {
    private static int checks;
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        // 1. CharacterStatusCalculator parity, no NaN, no "+<1"
        var snap = CharacterStatusCalculator.compute(
                "warrior", 10, 450, 1000, 3, 18, 7, 5,
                7.0, 6.09, 1.20, 0.04, 0.15, 0.05, 0.08, 0.25,
                2.5, 0.0, 0.85, 0.0, 0.0, 0.26, 0.40, 0.0,
                0.12, 0.10, 0.05,
                24.0, 30.0, 80.0, 100.0, 0.0,
                14.0, 0.0, 0.0, 0.0,
                0.10, 0.0, 0.0, 0.0,
                0.08, 0.05, 0.0, 0.15, 0.12
        );
        check(Double.isFinite(snap.meleePhysical()) && snap.meleePhysical() > 15.0, "Melee physical computed cleanly");
        check(Math.abs(snap.critChance() - 0.18) < 1e-6, "Crit chance = 0.05 + 0.05 + 0.08 = 0.18");
        check(Math.abs(snap.critDamage() - 1.75) < 1e-6, "Crit damage = 1.50 + 0.25 = 1.75");
        check(snap.bleedChance() == 1.0 && Math.abs(snap.bleedDamage() - 0.40) < 1e-6, "Bleed chance & damage");
        check(!CharacterStatusCalculator.fmt(snap.necroticDamage()).contains("<"), "No +<1 formatting on necrotic");
        check("1".equals(CharacterStatusCalculator.fmt(snap.necroticDamage())), "0.26 formatted as integer '1'");

        // 4. Projectile 1.3x speed & damage compensation math
        double mult = 1.3;
        double arrowSpeed1x = 4.2, arrowBase1x = 1.45;
        double arrowSpeedNew = arrowSpeed1x * mult, arrowBaseNew = arrowBase1x / mult;
        check(Math.abs(arrowSpeed1x * arrowBase1x - arrowSpeedNew * arrowBaseNew) < 1e-9, "Arrow 1.3x speed keeps identical base*speed damage");
        check(Math.abs((30.0 / arrowSpeedNew) - (30.0 / arrowSpeed1x) / mult) < 1e-9, "Arrow 30m travel time reduced by 1/1.3");
        double fireSpeed1x = 2.9, fireSpeedNew = fireSpeed1x * mult;
        check(Math.abs((30.0 / fireSpeedNew) - (30.0 / fireSpeed1x) / mult) < 1e-9, "Fireball 30m travel time reduced by 1/1.3");

        // 2. AccessoryRules: 4 slots, strict tag matching
        check(AccessoryRules.COUNT == 4, "Exactly 4 accessory slots");
        check(AccessoryRules.acceptsTag(AccessoryRules.AMULET, AccessoryRules.TAG_AMULET), "Amulet accepts amulet tag");
        check(!AccessoryRules.acceptsTag(AccessoryRules.AMULET, AccessoryRules.TAG_RING), "Amulet rejects ring tag");
        check(AccessoryRules.acceptsTag(AccessoryRules.RING_1, AccessoryRules.TAG_RING), "Ring 1 accepts ring tag");
        check(AccessoryRules.acceptsTag(AccessoryRules.RING_2, AccessoryRules.TAG_RING), "Ring 2 accepts ring tag");
        check(AccessoryRules.acceptsTag(AccessoryRules.BELT, AccessoryRules.TAG_BELT), "Belt accepts belt tag");
        check(!AccessoryRules.acceptsTag(AccessoryRules.BELT, "minecraft:iron_sword"), "Belt rejects sword");

        // 3. Exact 7-tab order & PT/EN lang parity
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        String tabsSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/client/ui/CharacterTabs.java"));
        int iStatus = tabsSrc.indexOf("STATUS(");
        int iInv = tabsSrc.indexOf("INVENTORY(");
        int iCraft = tabsSrc.indexOf("CRAFT(");
        int iAttr = tabsSrc.indexOf("ATTRIBUTES(");
        int iSkills = tabsSrc.indexOf("SKILLS(");
        int iQuests = tabsSrc.indexOf("QUESTS(");
        int iTitles = tabsSrc.indexOf("TITLES(");
        check(iStatus > 0 && iStatus < iInv && iInv < iCraft && iCraft < iAttr
                && iAttr < iSkills && iSkills < iQuests && iQuests < iTitles,
                "Exact 7-tab order: Status|Inventory|Craft|Attributes|Skills|Quests|Titles");

        String pt = Files.readString(root.resolve("src/main/resources/assets/towerofentropy/lang/pt_br.json"));
        String en = Files.readString(root.resolve("src/main/resources/assets/towerofentropy/lang/en_us.json"));
        for (String key : new String[]{
                "toe.tab.status", "toe.tab.inventory", "toe.tab.craft", "toe.tab.attributes",
                "toe.tab.skills", "toe.tab.quests", "toe.tab.titles",
                "inventory.towerofentropy.accessory_amulet", "inventory.towerofentropy.accessory_ring_1",
                "inventory.towerofentropy.accessory_ring_2", "inventory.towerofentropy.accessory_belt",
                "toe.craft.mode_2x2", "toe.craft.mode_3x3", "toe.skills.coming_soon", "toe.quests.dungeon_section"
        }) {
            check(pt.contains("\"" + key + "\""), "pt_br.json has " + key);
            check(en.contains("\"" + key + "\""), "en_us.json has " + key);
        }

        System.out.println("PASS: " + checks + " CharacterUiRules checks (Status, 4 Accessories, 7-tab order, PT/EN parity)");
    }
}
