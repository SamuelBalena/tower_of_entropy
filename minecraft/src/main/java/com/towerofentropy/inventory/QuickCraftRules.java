package com.towerofentropy.inventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Pure, headless-testable rules for JEI-style Quick Crafting (2x2 away from table, 3x3 near Crafting Table). */
public final class QuickCraftRules {
    public static final double CRAFTING_TABLE_RADIUS = 5.0;

    private QuickCraftRules() {}

    public static int gridSize(boolean nearCraftingTable) {
        return nearCraftingTable ? 3 : 2;
    }

    public static boolean fitsInGrid(int recipeWidth, int recipeHeight, int gridSize) {
        return recipeWidth > 0 && recipeHeight > 0 && recipeWidth <= gridSize && recipeHeight <= gridSize;
    }

    public static boolean matchesSearch(String displayName, String itemId, String query) {
        if (query == null || query.isBlank()) return true;
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (displayName != null && displayName.toLowerCase(Locale.ROOT).contains(q)) return true;
        return itemId != null && itemId.toLowerCase(Locale.ROOT).contains(q);
    }

    /**
     * Checks whether all required ingredient keys are available in {@code mainAndHotbarCounts}
     * (never pulling from inside {@code coin_pouch}) and whether the recipe fits the active grid.
     */
    public static boolean canCraft(List<String> requiredItems, Map<String, Integer> mainAndHotbarCounts,
                                   int recipeWidth, int recipeHeight, int gridSize) {
        if (!fitsInGrid(recipeWidth, recipeHeight, gridSize)) return false;
        return missingIngredients(requiredItems, mainAndHotbarCounts).isEmpty();
    }

    public static List<String> missingIngredients(List<String> requiredItems, Map<String, Integer> availableCounts) {
        Map<String, Integer> remaining = new HashMap<>(availableCounts);
        List<String> missing = new ArrayList<>();
        for (String req : requiredItems) {
            if (req == null || req.isEmpty()) continue;
            int have = remaining.getOrDefault(req, 0);
            if (have > 0) {
                remaining.put(req, have - 1);
            } else {
                missing.add(req);
            }
        }
        return missing;
    }
}
