package com.towerofentropy.client.ui;

import com.towerofentropy.inventory.QuickCraftRules;
import com.towerofentropy.rpg.CharacterUiNetwork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.registries.ForgeRegistries;
import static com.towerofentropy.client.ui.ArcaneTheme.*;

/**
 * Reusable JEI-style Quick Craft side panel shared by both {@link QuickCraftScreen} (Craft tab)
 * and the physical vanilla {@code CraftingScreen}.
 * Caches and indexes recipes; never scans all recipes per frame.
 */
public final class QuickCraftPanel {
    private record RecipeEntry(
            CraftingRecipe recipe,
            ItemStack output,
            String displayName,
            String itemId,
            int width,
            int height,
            boolean craftable
    ) {}

    private int x, y, w, h, gridSize;
    private int cols, rows, page;
    private boolean craftableOnly = true;
    private String lastQuery = "";
    private int lastInvSignature = Integer.MIN_VALUE;
    private final List<RecipeEntry> cached = new ArrayList<>();
    private EditBox searchBox;
    private CraftingRecipe ghostRecipe;

    public QuickCraftPanel() {}

    public EditBox init(int x, int y, int w, int h, int gridSize, Font font) {
        this.x = x;
        this.y = y;
        this.w = Math.max(116, w);
        this.h = Math.max(120, h);
        this.gridSize = gridSize == 3 ? 3 : 2;
        this.cols = Math.max(4, (this.w - 14) / 18);
        this.rows = Math.max(3, (this.h - 54) / 18);
        this.searchBox = new EditBox(font, x + 6, y + 20, this.w - 12, 13, Component.translatable("toe.craft.search"));
        this.searchBox.setBordered(true);
        this.searchBox.setValue(lastQuery);
        this.searchBox.setResponder(q -> {
            if (!q.equals(lastQuery)) {
                lastQuery = q;
                page = 0;
                rebuildCache();
            }
        });
        this.lastInvSignature = Integer.MIN_VALUE;
        rebuildCache();
        return this.searchBox;
    }

    public boolean clearSearchFocus() {
        if (searchBox != null && searchBox.isFocused()) {
            searchBox.setFocused(false);
            return true;
        }
        return false;
    }

    public CraftingRecipe ghostRecipe() { return ghostRecipe; }

    private void ensureFresh() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int sig = inventorySignature(mc.player.getInventory());
        if (sig != lastInvSignature) {
            lastInvSignature = sig;
            rebuildCache();
        }
    }

    private static int inventorySignature(Inventory inv) {
        int h = 1;
        for (int i = 0; i < 36; i++) {
            ItemStack st = inv.getItem(i);
            h = 31 * h + (st.isEmpty() ? 0 : (st.getItem().hashCode() * 17 + st.getCount()));
        }
        return h;
    }

    private void rebuildCache() {
        cached.clear();
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        var regAccess = mc.level.registryAccess();
        var inv = mc.player.getInventory();
        var recipes = mc.level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);

        for (CraftingRecipe recipe : recipes) {
            ItemStack out = recipe.getResultItem(regAccess);
            if (out.isEmpty()) continue;
            String name = out.getHoverName().getString();
            var key = ForgeRegistries.ITEMS.getKey(out.getItem());
            String id = key == null ? "" : key.toString();
            if (!QuickCraftRules.matchesSearch(name, id, lastQuery)) continue;

            int rw = recipe instanceof ShapedRecipe sr ? sr.getWidth() : (recipe.getIngredients().size() <= 4 ? 2 : 3);
            int rh = recipe instanceof ShapedRecipe sr ? sr.getHeight() : (recipe.getIngredients().size() <= 4 ? 2 : 3);
            boolean fits = QuickCraftRules.fitsInGrid(rw, rh, gridSize);
            boolean craftable = fits && hasAllIngredients(recipe, inv);
            if (craftableOnly && !craftable) continue;
            cached.add(new RecipeEntry(recipe, out, name, id, rw, rh, craftable));
        }
        cached.sort(Comparator.comparing((RecipeEntry e) -> !e.craftable).thenComparing(e -> e.displayName));
        int maxPage = Math.max(0, (cached.size() - 1) / Math.max(1, cols * rows));
        if (page > maxPage) page = maxPage;
    }

    private static boolean hasAllIngredients(CraftingRecipe recipe, Inventory inv) {
        int[] reserved = new int[36];
        for (Ingredient ing : recipe.getIngredients()) {
            if (ing.isEmpty()) continue;
            boolean found = false;
            for (int i = 0; i < 36; i++) {
                ItemStack st = inv.getItem(i);
                if (st.isEmpty() || st.getCount() - reserved[i] <= 0) continue;
                if (ing.test(st)) {
                    reserved[i]++;
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }

    public void render(GuiGraphics gui, Font font, int mouseX, int mouseY) {
        ensureFresh();
        ArcaneGraphics.panel(gui, x, y, w, h, 1);

        // Filter toggle button at top
        Component filterLabel = Component.translatable(craftableOnly ? "toe.craft.filter_craftable" : "toe.craft.filter_all");
        int btnX = x + 6, btnY = y + 5, btnW = w - 12, btnH = 12;
        boolean fHover = mouseX >= btnX && mouseX < btnX + btnW && mouseY >= btnY && mouseY < btnY + btnH;
        ArcaneGraphics.button(gui, btnX, btnY, btnW, btnH, fHover, false, 1);
        ArcaneSkin.centerText(gui, font, filterLabel, btnX + btnW / 2, btnY + 2, IVORY);

        // Recipe grid
        int gridX = x + 7;
        int gridY = y + 36;
        int perPage = Math.max(1, cols * rows);
        int start = page * perPage;
        RecipeEntry hovered = null;

        for (int i = 0; i < perPage && start + i < cached.size(); i++) {
            RecipeEntry entry = cached.get(start + i);
            int cx = gridX + (i % cols) * 18;
            int cy = gridY + (i / cols) * 18;
            boolean hov = mouseX >= cx && mouseX < cx + 18 && mouseY >= cy && mouseY < cy + 18;
            int bg = entry.craftable ? (hov ? 0x664CD964 : 0x332A4A2E) : (hov ? 0x55E5534B : 0x331E1814);
            gui.fill(cx, cy, cx + 17, cy + 17, bg);
            gui.renderItem(entry.output, cx + 1, cy + 1);
            gui.renderItemDecorations(font, entry.output, cx + 1, cy + 1);
            if (hov) hovered = entry;
        }

        // Pagination footer
        int totalPages = Math.max(1, (cached.size() + perPage - 1) / perPage);
        String pageStr = (page + 1) + " / " + totalPages;
        ArcaneSkin.centerText(gui, font, Component.literal("<  " + pageStr + "  >"), x + w / 2, y + h - 13, MUTED);

        // Tooltip for hovered recipe
        if (hovered != null) {
            List<Component> tip = new ArrayList<>();
            tip.add(hovered.output.getHoverName());
            if (!QuickCraftRules.fitsInGrid(hovered.width, hovered.height, gridSize)) {
                tip.add(Component.translatable("toe.craft.requires_3x3").withStyle(s -> s.withColor(0xFFE5534B)));
            } else if (hovered.craftable) {
                tip.add(Component.translatable("toe.craft.click_hint").withStyle(s -> s.withColor(0xFF66FF88)));
            } else {
                tip.add(Component.translatable("toe.craft.missing_hint").withStyle(s -> s.withColor(0xFFE5534B)));
            }
            gui.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }

    public boolean mouseClicked(double mx, double my, int button) {
        // Filter toggle
        if (button == 0 && mx >= x + 6 && mx < x + w - 6 && my >= y + 5 && my < y + 17) {
            craftableOnly = !craftableOnly;
            page = 0;
            rebuildCache();
            return true;
        }
        // Pagination click
        int perPage = Math.max(1, cols * rows);
        int totalPages = Math.max(1, (cached.size() + perPage - 1) / perPage);
        if (button == 0 && my >= y + h - 16 && my < y + h && mx >= x && mx < x + w) {
            if (mx < x + w / 2.0) page = Math.max(0, page - 1);
            else page = Math.min(totalPages - 1, page + 1);
            return true;
        }
        // Recipe click
        int gridX = x + 7;
        int gridY = y + 36;
        int start = page * perPage;
        for (int i = 0; i < perPage && start + i < cached.size(); i++) {
            int cx = gridX + (i % cols) * 18;
            int cy = gridY + (i / cols) * 18;
            if (mx >= cx && mx < cx + 18 && my >= cy && my < cy + 18) {
                RecipeEntry entry = cached.get(start + i);
                if (button == 1 || !entry.craftable) {
                    ghostRecipe = entry.recipe;
                } else if (button == 0) {
                    ghostRecipe = null;
                    CharacterUiNetwork.sendQuickCraft(entry.recipe.getId(), Screen.hasShiftDown());
                }
                return true;
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx < x || mx >= x + w || my < y || my >= y + h) return false;
        int perPage = Math.max(1, cols * rows);
        int totalPages = Math.max(1, (cached.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(totalPages - 1, page - (int) Math.signum(delta)));
        return true;
    }
}
