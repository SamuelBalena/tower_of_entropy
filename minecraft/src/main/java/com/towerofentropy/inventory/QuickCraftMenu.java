package com.towerofentropy.inventory;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Server-backed crafting menu for the Character UI "Craft" tab:
 * automatically opens as 2x2 away from a Crafting Table or 3x3 when within 5 blocks of one.
 * Always returns grid items safely on close or tab switch.
 */
public final class QuickCraftMenu extends AbstractContainerMenu {
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, "towerofentropy");
    public static final RegistryObject<MenuType<QuickCraftMenu>> TYPE =
            MENUS.register("quick_craft", () -> IForgeMenuType.create(QuickCraftMenu::new));

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    public final int gridSize;
    private final Player player;
    private final CraftingContainer craftSlots;
    private final ResultContainer resultSlots = new ResultContainer();

    public QuickCraftMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, buf.readVarInt());
    }

    public QuickCraftMenu(int id, Inventory inv, int gridSize) {
        super(TYPE.get(), id);
        this.player = inv.player;
        this.gridSize = gridSize == 3 ? 3 : 2;
        this.craftSlots = new TransientCraftingContainer(this, this.gridSize, this.gridSize);

        // Slot 0: Result
        int gridLeft = 24;
        int gridTop = 28;
        int resX = gridLeft + this.gridSize * 18 + 28;
        int resY = gridTop + (this.gridSize == 3 ? 18 : 9);
        this.addSlot(new ResultSlot(inv.player, this.craftSlots, this.resultSlots, 0, resX, resY));

        // Craft grid slots
        for (int r = 0; r < this.gridSize; r++) {
            for (int c = 0; c < this.gridSize; c++) {
                this.addSlot(new Slot(this.craftSlots, c + r * this.gridSize, gridLeft + c * 18, gridTop + r * 18));
            }
        }

        // Player inventory (3x9) + hotbar (1x9)
        int invTop = 104;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                this.addSlot(new Slot(inv, 9 + r * 9 + c, 12 + c * 18, invTop + r * 18));
            }
        }
        int hotbarTop = invTop + 58;
        for (int c = 0; c < 9; c++) {
            this.addSlot(new Slot(inv, c, 12 + c * 18, hotbarTop));
        }
    }

    public static boolean isNearCraftingTable(Player player) {
        Level level = player.level();
        BlockPos center = player.blockPosition();
        int r = (int) Math.ceil(QuickCraftRules.CRAFTING_TABLE_RADIUS);
        double maxDistSq = QuickCraftRules.CRAFTING_TABLE_RADIUS * QuickCraftRules.CRAFTING_TABLE_RADIUS;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (pos.distToCenterSqr(player.getX(), player.getY() + 0.5, player.getZ()) <= maxDistSq
                    && level.getBlockState(pos).is(Blocks.CRAFTING_TABLE)) {
                return true;
            }
        }
        return false;
    }

    public static void openFor(ServerPlayer player) {
        int size = QuickCraftRules.gridSize(isNearCraftingTable(player));
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inv, p) -> new QuickCraftMenu(id, inv, size),
                Component.translatable("toe.tab.craft")),
                buf -> buf.writeVarInt(size));
    }

    @Override
    public void slotsChanged(Container container) {
        if (player instanceof ServerPlayer sp) {
            updateResult(sp);
        }
    }

    private void updateResult(ServerPlayer sp) {
        ItemStack result = ItemStack.EMPTY;
        Optional<CraftingRecipe> opt = sp.serverLevel().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, this.craftSlots, sp.serverLevel());
        if (opt.isPresent()) {
            CraftingRecipe recipe = opt.get();
            if (this.resultSlots.setRecipeUsed(sp.serverLevel(), sp, recipe)) {
                result = recipe.assemble(this.craftSlots, sp.serverLevel().registryAccess());
            }
        }
        this.resultSlots.setItem(0, result);
        this.broadcastChanges();
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide) {
            this.clearContainer(p, this.craftSlots);
        }
    }

    @Override
    public boolean stillValid(Player p) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return copy;
        ItemStack stack = slot.getItem();
        copy = stack.copy();
        int gridEnd = 1 + gridSize * gridSize;
        int invEnd = gridEnd + 36;
        if (index == 0) {
            stack.getItem().onCraftedBy(stack, p.level(), p);
            if (!this.moveItemStackTo(stack, gridEnd, invEnd, true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, copy);
        } else if (index >= gridEnd && index < invEnd) {
            if (!this.moveItemStackTo(stack, 1, gridEnd, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, gridEnd, invEnd, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(p, stack);
        return copy;
    }

    /**
     * Server-authoritative quick-fill / instant-craft-1 handler.
     * Works on BOTH {@link QuickCraftMenu} (2x2 or 3x3) AND vanilla physical {@link CraftingMenu} (3x3).
     * Pulls ONLY from main inventory + hotbar (slots 0..35), NEVER from inside CoinPouch.
     */
    public static void handleQuickCraft(ServerPlayer player, ResourceLocation recipeId, boolean craftOne) {
        AbstractContainerMenu menu = player.containerMenu;
        int gridSize;
        int gridStart;
        boolean physicalTable = menu instanceof CraftingMenu;
        if (menu instanceof QuickCraftMenu qcm) {
            if (qcm.gridSize == 3 && !isNearCraftingTable(player)) {
                player.displayClientMessage(Component.translatable("toe.craft.table_lost"), true);
                openFor(player);
                return;
            }
            gridSize = qcm.gridSize;
            gridStart = 1;
        } else if (physicalTable) {
            gridSize = 3;
            gridStart = 1;
        } else {
            return;
        }

        var opt = player.serverLevel().getRecipeManager().byKey(recipeId);
        if (opt.isEmpty() || !(opt.get() instanceof CraftingRecipe recipe)) return;

        int rw = recipe instanceof ShapedRecipe sr ? sr.getWidth() : (recipe.getIngredients().size() <= 4 ? 2 : 3);
        int rh = recipe instanceof ShapedRecipe sr ? sr.getHeight() : (recipe.getIngredients().size() <= 4 ? 2 : 3);
        if (!QuickCraftRules.fitsInGrid(rw, rh, gridSize)) return;

        // Return any existing items in the craft grid safely to player inventory before refilling
        int gridTotal = gridSize * gridSize;
        for (int i = 0; i < gridTotal; i++) {
            Slot s = menu.slots.get(gridStart + i);
            if (s.hasItem()) {
                ItemStack existing = s.getItem().copy();
                s.set(ItemStack.EMPTY);
                if (!player.getInventory().add(existing)) player.drop(existing, false);
            }
        }

        // Map recipe ingredients to grid positions
        var ingredients = recipe.getIngredients();
        int[] targetGridIndex = new int[ingredients.size()];
        for (int i = 0; i < ingredients.size(); i++) {
            if (recipe instanceof ShapedRecipe sr) {
                int r = i / sr.getWidth();
                int c = i % sr.getWidth();
                targetGridIndex[i] = r * gridSize + c;
            } else {
                targetGridIndex[i] = i;
            }
        }

        // Verify all ingredients exist in main inventory + hotbar (indices 0..35, NEVER inside coin_pouch)
        int[] sourceInvSlot = new int[ingredients.size()];
        int[] reserved = new int[36];
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ing = ingredients.get(i);
            sourceInvSlot[i] = -1;
            if (ing.isEmpty()) continue;
            for (int invIdx = 0; invIdx < 36; invIdx++) {
                ItemStack candidate = player.getInventory().getItem(invIdx);
                if (candidate.isEmpty() || candidate.getCount() - reserved[invIdx] <= 0) continue;
                if (ing.test(candidate)) {
                    sourceInvSlot[i] = invIdx;
                    reserved[invIdx]++;
                    break;
                }
            }
            if (sourceInvSlot[i] < 0) {
                menu.broadcastChanges();
                return; // Missing ingredient — nothing consumed
            }
        }

        // Move 1 of each matched ingredient into the craft grid
        for (int i = 0; i < ingredients.size(); i++) {
            int invIdx = sourceInvSlot[i];
            if (invIdx < 0) continue;
            ItemStack src = player.getInventory().getItem(invIdx);
            ItemStack one = src.split(1);
            menu.slots.get(gridStart + targetGridIndex[i]).set(one);
        }
        menu.slotsChanged(menu.slots.get(gridStart).container);

        // If Shift+click (craftOne), craft 1 output directly into inventory
        if (craftOne) {
            Slot resultSlot = menu.slots.get(0);
            ItemStack out = resultSlot.getItem();
            if (!out.isEmpty()) {
                ItemStack crafted = out.copy();
                crafted.onCraftedBy(player.level(), player, crafted.getCount());
                ForgeEventFactory.firePlayerCraftingEvent(player, crafted, menu.slots.get(gridStart).container);
                resultSlot.onTake(player, crafted);
                if (!player.getInventory().add(crafted)) {
                    player.drop(crafted, false);
                }
            }
        }
        player.getInventory().setChanged();
        menu.broadcastChanges();
    }
}
