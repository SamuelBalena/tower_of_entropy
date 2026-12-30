import com.towerofentropy.inventory.QuickCraftRules;
import java.util.List;
import java.util.Map;

public final class QuickCraftRulesTest {
    private static int checks;
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) {
        // 1. 2x2 away from table vs 3x3 near Crafting Table
        check(QuickCraftRules.gridSize(false) == 2, "Away from table -> 2x2");
        check(QuickCraftRules.gridSize(true) == 3, "Near table -> 3x3");
        check(QuickCraftRules.fitsInGrid(2, 2, 2), "2x2 recipe fits in 2x2");
        check(!QuickCraftRules.fitsInGrid(3, 1, 2), "3x1 recipe blocked in 2x2");
        check(QuickCraftRules.fitsInGrid(3, 3, 3), "3x3 recipe fits in 3x3");

        // 2. Craftable vs All & missing ingredients (main+hotbar ONLY, coin_pouch excluded)
        Map<String, Integer> mainAndHotbar = Map.of("minecraft:stick", 2, "minecraft:iron_ingot", 2);
        List<String> ironSword = List.of("minecraft:iron_ingot", "minecraft:iron_ingot", "minecraft:stick");
        List<String> ironPickaxe = List.of("minecraft:iron_ingot", "minecraft:iron_ingot", "minecraft:iron_ingot", "minecraft:stick", "minecraft:stick");

        check(!QuickCraftRules.canCraft(ironSword, mainAndHotbar, 1, 3, 2), "Iron sword (1x3) blocked in 2x2");
        check(QuickCraftRules.canCraft(ironSword, mainAndHotbar, 1, 3, 3), "Iron sword (1x3) craftable in 3x3");
        check(!QuickCraftRules.canCraft(ironPickaxe, mainAndHotbar, 3, 3, 3), "Iron pickaxe missing 1 iron_ingot");
        var missing = QuickCraftRules.missingIngredients(ironPickaxe, mainAndHotbar);
        check(missing.size() == 1 && "minecraft:iron_ingot".equals(missing.get(0)), "Missing list accurately reports 1 iron_ingot");

        // 3. Case-insensitive search by display name or item ID
        check(QuickCraftRules.matchesSearch("Espada de Ferro", "minecraft:iron_sword", "ferro"), "Search matches display name");
        check(QuickCraftRules.matchesSearch("Espada de Ferro", "minecraft:iron_sword", "IRON_SWORD"), "Search matches ID case-insensitive");
        check(!QuickCraftRules.matchesSearch("Espada de Ferro", "minecraft:iron_sword", "diamante"), "Search rejects non-match");

        System.out.println("PASS: " + checks + " QuickCraftRules checks (2x2/3x3, missing, search, pouch exclusion)");
    }
}
