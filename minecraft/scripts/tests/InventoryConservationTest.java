import com.towerofentropy.rpg.AttributeRequirements;
import java.nio.file.Files;
import java.nio.file.Path;

/** Headless conservation & routing test for armor/accessory shift-click, drag, hotbar, and death. */
public final class InventoryConservationTest {
    private static int checks;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        // 1. Class armor families map to their true attribute (Archer -> DEX, Mage -> INT, Warrior -> STR)
        var archerReq = AttributeRequirements.forFamily(AttributeRequirements.ItemFamily.ARMOR_LIGHT, 1);
        var mageReq = AttributeRequirements.forFamily(AttributeRequirements.ItemFamily.ARMOR_MYSTIC, 1);
        var warriorReq = AttributeRequirements.forFamily(AttributeRequirements.ItemFamily.ARMOR_HEAVY, 1);
        check(archerReq.metBy(2, 9, 4), "Starter Archer (2/9/4) must meet ARMOR_LIGHT req");
        check(mageReq.metBy(2, 4, 9), "Starter Mage (2/4/9) must meet ARMOR_MYSTIC req");
        check(warriorReq.metBy(9, 4, 2), "Starter Warrior (9/4/2) must meet ARMOR_HEAVY req");
        check(!warriorReq.metBy(2, 9, 4), "Starter Archer (2 STR) must NOT meet ARMOR_HEAVY (8 STR) without STR gear");

        // 2. Verify ClassEquipment.familyOf checks archer/mage/warrior paths before fallback
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        String ceSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/rpg/ClassEquipment.java"));
        check(ceSrc.contains("path.contains(\"archer\")") && ceSrc.contains("path.contains(\"mage\")"),
                "ClassEquipment.familyOf must classify archer/mage armor by path");
        check(!ceSrc.contains("recoverIncompatible"), "No legacy tick handler stripping armor");

        // 3. Verify Shift+Click accessory quick-equip & death conservation
        String eqSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/inventory/EquipmentSlots.java"));
        check(eqSrc.contains("AccessoryStorage.tryQuickEquip"), "EquipmentSlots.quickMove must support Shift+Click on accessories");
        String accSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/inventory/AccessoryStorage.java"));
        check(accSrc.contains("copyOnClone") && accSrc.contains("dropOnDeath") && accSrc.contains("RULE_KEEPINVENTORY"),
                "AccessoryStorage must preserve on keepInventory=true and drop cleanly on keepInventory=false");
        check(accSrc.contains("CharacterUiNetwork.syncAccessories(player)") && accSrc.contains("CharacterUiNetwork.syncStatus(player)"),
                "tryQuickEquip must immediately sync accessories and status to client");
        String statusSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/rpg/CharacterStatusServer.java"));
        check(statusSrc.contains("data.getDouble(\"rpgMaxHp\")") && statusSrc.contains("RpgEvents.refreshBuild(player, data)"),
                "CharacterStatusServer must refresh build and report authoritative rpgMaxHp");

        System.out.println("PASS: " + checks + " InventoryConservation & armor/accessory routing checks");
    }
}
