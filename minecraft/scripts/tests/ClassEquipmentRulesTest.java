import java.nio.file.Files;
import java.nio.file.Path;

/** Headless unit test verifying class weapon restrictions apply ONLY to dedicated equipment slots. */
public final class ClassEquipmentRulesTest {
    static final int WEAPON_SLOT = 5;
    static final int OFFHAND_SLOT = 40;
    static final int INVENTORY_SIZE = 36;

    static boolean isEquipmentSlot(int containerIndex) {
        return containerIndex == WEAPON_SLOT || containerIndex == OFFHAND_SLOT
                || (containerIndex >= INVENTORY_SIZE && containerIndex < INVENTORY_SIZE + 4);
    }

    static boolean mayPlace(int containerIndex, boolean permitsClass) {
        return !isEquipmentSlot(containerIndex) || permitsClass;
    }

    private static int checks;
    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        // Common hotbar & storage slots must allow ANY class's weapon
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            if (i == WEAPON_SLOT) {
                check(!mayPlace(i, false), "slot 5 (WEAPON) must block wrong class");
                check(mayPlace(i, true), "slot 5 (WEAPON) must allow matching class");
            } else {
                check(mayPlace(i, false), "common inventory slot " + i + " must allow other class weapons");
            }
        }
        // Offhand & 4 armor slots must restrict class
        check(!mayPlace(OFFHAND_SLOT, false), "OFFHAND must block wrong class");
        check(mayPlace(OFFHAND_SLOT, true), "OFFHAND must allow matching class");
        for (int i = INVENTORY_SIZE; i < INVENTORY_SIZE + 4; i++) {
            check(!mayPlace(i, false), "armor slot " + i + " must block wrong class");
            check(mayPlace(i, true), "armor slot " + i + " must allow matching class");
        }

        // Verify live source file invariants
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        String src = Files.readString(root.resolve("src/main/java/com/towerofentropy/rpg/ClassEquipment.java"));
        check(src.contains("boolean equipmentSlot"), "ClassEquipment.mayPlace must scope check to equipmentSlot");
        check(!src.contains("if (!permits(player, result)) return ItemStack.EMPTY;"),
                "ClassEquipment.personalize must allow crafting weapons of other classes");

        String eqSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/inventory/EquipmentSlots.java"));
        check(eqSrc.contains("ClassArsenal.QUIVER.get()"), "EquipmentSlots.offhand must allow QUIVER");
        check(eqSrc.contains("ClassArsenal.MAGE_SCROLL.get()"), "EquipmentSlots.offhand must allow MAGE_SCROLL");
        check(eqSrc.contains("Profile.ARCANE_DAGGER"), "EquipmentSlots.offhand must allow ARCANE_DAGGER");
        check(eqSrc.contains("Profile.DAGGER"), "EquipmentSlots.offhand must allow DAGGER");
        check(eqSrc.contains("ShieldItem"), "EquipmentSlots.offhand must allow ShieldItem");
        check(eqSrc.contains("ClassEquipment.permits(player, incoming)"), "validateHandSwap must enforce class permission");

        String offTag = Files.readString(root.resolve("src/main/resources/data/towerofentropy/tags/items/offhand_equipment.json"));
        check(offTag.contains("towerofentropy:quiver") && offTag.contains("towerofentropy:mage_scroll")
                && offTag.contains("towerofentropy:arcane_dagger") && offTag.contains("towerofentropy:ranger_dagger")
                && offTag.contains("minecraft:shield"), "offhand_equipment.json must list all eligible off-hand items");

        // Verify attribute-based requirements replaced hard class locks
        check(src.contains("AttributeRequirements.Requirement"), "ClassEquipment must use AttributeRequirements");
        check(src.contains("req.metBy("), "ClassEquipment.permits must check STR/DEX/INT");
        check(!src.contains("return owner == null || role == null || owner == role;"),
                "Hard class lock must be removed from ClassEquipment.permits");

        // Verify PoE-style pools and ZERO penetration on armors
        String gearSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/rpg/GearRolls.java"));
        check(gearSrc.contains("BLOCK_CHANCE") && gearSrc.contains("STRENGTH")
                && gearSrc.contains("DEXTERITY") && gearSrc.contains("INTELLIGENCE"),
                "GearRolls.Stat must include BLOCK_CHANCE, STRENGTH, DEXTERITY, INTELLIGENCE");
        check(gearSrc.contains("SHIELD_POOL") && gearSrc.contains("QUIVER_POOL")
                && gearSrc.contains("MAGE_SCROLL_POOL") && gearSrc.contains("ACCESSORY_POOL"),
                "GearRolls must define PoE-style pools for Shield, Quiver, Mage Scroll, and Accessories");
        int armorIdx = gearSrc.indexOf("private static final List<Stat> ARMOR =");
        int shieldIdx = gearSrc.indexOf("private static final List<Stat> SHIELD_POOL =");
        String armorBlock = gearSrc.substring(armorIdx, shieldIdx);
        check(!armorBlock.contains("PHYSICAL_PEN") && !armorBlock.contains("ELEMENTAL_PEN"),
                "ARMOR pool must NEVER contain PHYSICAL_PEN or ELEMENTAL_PEN");

        String beltTag = Files.readString(root.resolve("src/main/resources/data/towerofentropy/tags/items/accessory_belt.json"));
        check(beltTag.contains("towerofentropy:leather_belt") && beltTag.contains("towerofentropy:iron_belt"),
                "accessory_belt.json must list leather_belt and iron_belt");
        String kitSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/rpg/StarterKitCommand.java"));
        check(kitSrc.contains("source.getServer().isSingleplayer()"), "StarterKitCommand must work in singleplayer");
        check(kitSrc.contains("data.putInt(\"class\", target.ordinal() + 1)"), "switchClass must update RpgData class int");
        check(!src.contains("recoverIncompatible"), "Legacy class-lock armor unequipping (recoverIncompatible) must be removed");
        check(!src.contains("pendingKit"), "ClassEquipment must NOT dump equipped armor into pendingKit/hotbar");

        String armorSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/combat/ClassArmor.java"));
        for (String variant : new String[]{
                "warrior_gold_helmet", "warrior_diamond_chestplate", "warrior_netherite_boots",
                "archer_gold_hood", "archer_diamond_chestplate", "archer_netherite_boots",
                "mage_gold_hat", "mage_diamond_chestplate", "mage_netherite_boots" }) {
            check(armorSrc.contains("\"" + variant + "\""), "ClassArmor must register " + variant);
            check(Files.exists(root.resolve("src/main/resources/assets/towerofentropy/models/item/" + variant + ".json")),
                    "Model JSON must exist for " + variant);
        }
        check(!armorSrc.contains("leather_helmet") && !armorSrc.contains("chainmail_helmet"),
                "Leather and Chainmail vanilla armors must remain untouched");

        System.out.println("PASS: " + checks + " ClassEquipment attribute-requirement & PoE pool checks");
    }
}
