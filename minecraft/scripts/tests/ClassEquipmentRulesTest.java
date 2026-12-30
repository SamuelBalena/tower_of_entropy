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

        System.out.println("PASS: " + checks + " ClassEquipment slot-restriction & off-hand checks");
    }
}
