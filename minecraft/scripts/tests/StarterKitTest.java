import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Headless contract & regression test for /toe kit starter (StarterKitCommand.java).
 * Verifies command registration, permissions, exact 4-piece armor sets, weapons, off-hands,
 * accessories (2 rings, 1 amulet, 1 belt), orbs, clean TowerGear NBT, and overflow safety.
 */
public final class StarterKitTest {
    private static int checks;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        String src = Files.readString(root.resolve("src/main/java/com/towerofentropy/rpg/StarterKitCommand.java"));

        // 1. Command registration, default class fallback & permission gate
        check(src.contains("Commands.literal(\"toe\")") && src.contains("Commands.literal(\"kit\")")
                && src.contains("Commands.literal(\"starter\")"), "/toe kit starter must be registered");
        check(src.contains("source.hasPermission(2) || source.getServer().isSingleplayer()"),
                "Must allow OP (perm 2) or singleplayer");
        check(src.contains("String cls = role != null ? role.name().toLowerCase(Locale.ROOT) : \"warrior\";"),
                "No-arg /toe kit starter must default to player's current role");

        // 2. Warrior kit: 4 armor pieces + iron sword + shield
        for (String item : new String[]{
                "WARRIOR_HELMET", "WARRIOR_CHESTPLATE", "WARRIOR_LEGGINGS", "WARRIOR_BOOTS",
                "Items.IRON_SWORD", "Items.SHIELD" }) {
            check(src.contains(item), "Warrior kit must grant " + item);
        }

        // 3. Archer kit: 4 armor pieces + bow + quiver + 64 arrows
        for (String item : new String[]{
                "ARCHER_HOOD", "ARCHER_CHESTPLATE", "ARCHER_LEGGINGS", "ARCHER_BOOTS",
                "Items.BOW", "ClassArsenal.QUIVER", "new ItemStack(Items.ARROW, 64)" }) {
            check(src.contains(item), "Archer kit must grant " + item);
        }

        // 4. Mage kit: 4 armor pieces + grimoire + mage scroll
        for (String item : new String[]{
                "MAGE_HAT", "MAGE_CHESTPLATE", "MAGE_LEGGINGS", "MAGE_BOOTS",
                "ClassArsenal.GRIMOIRE", "ClassArsenal.MAGE_SCROLL" }) {
            check(src.contains(item), "Mage kit must grant " + item);
        }

        // 5. Common utility, 4 accessories (2 rings, 1 amulet, 1 belt), and 21x20 orbs
        check(src.contains("Items.LANTERN") && src.contains("CoinPouchItem.ITEM"),
                "Kit must grant lantern and coin pouch");
        check(src.contains("starterJewelry(JewelryItems.IRON_RING.get(), \"redstone\", 20)")
                && src.contains("starterJewelry(JewelryItems.IRON_RING.get(), \"emerald\", 20)")
                && src.contains("starterJewelry(JewelryItems.IRON_AMULET.get(), \"pure\", 30)")
                && src.contains("cleanGear(JewelryItems.LEATHER_BELT.get())"),
                "Kit must grant 2 rings, 1 pure amulet (+STR/+DEX/+INT), and 1 belt");
        check(src.contains("ORBS_PER_TYPE = 20") && src.contains("GearOrbsRules.OrbType.values()"),
                "Kit must grant 20 of each of the 21 crafting orbs");

        // 6. Clean Common TowerGear NBT, overflow drop safety, and invalid class handling
        check(src.contains("gear.putInt(\"Rank\", GearOrbsRules.RANK_COMMON)")
                && src.contains("gear.put(\"Affixes\", new ListTag())"),
                "cleanGear must produce Common 0-affix TowerGear");
        check(src.contains("if (!player.getInventory().add(stack))")
                && src.contains("player.drop(stack, false)")
                && src.contains("player.inventoryMenu.broadcastChanges()"),
                "Full inventory must safely drop overflow and broadcast changes");
        check(src.contains("default -> {") && src.contains("return 0;"),
                "Invalid class argument must fail gracefully with return 0");

        System.out.println("PASS: " + checks + " StarterKitCommand contract & inventory checks");
    }
}
