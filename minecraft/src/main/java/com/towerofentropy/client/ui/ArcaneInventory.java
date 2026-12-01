package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.towerofentropy.inventory.QuickSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class ArcaneInventory extends InventoryScreen {
    private static final int MAIN_WIDTH = 198, SIDE_X = MAIN_WIDTH + 4, SIDE_WIDTH = 100;
    private static final int MAIN_HEIGHT = 168, QUICKBAR_Y = 174, QUICKBAR_HEIGHT = 26;
    private static final int GRID_COLUMNS = 8, GRID_Y = 113, EQUIPMENT_Y = 81;
    private static final int WIDE_RECIPE_LAYOUT = 2 * (SIDE_X + SIDE_WIDTH - 3);
    private final List<Slot> original = new ArrayList<>();

    private ArcaneInventory(Player player) {
        super(player);
        imageWidth = SIDE_X + SIDE_WIDTH;
        imageHeight = QUICKBAR_Y + QUICKBAR_HEIGHT;
    }

    @SubscribeEvent
    public static void opening(ScreenEvent.Opening event) {
        var mc = Minecraft.getInstance();
        if (event.getNewScreen() != null && event.getNewScreen().getClass() == InventoryScreen.class
                && mc.player != null && mc.gameMode != null && !mc.gameMode.hasInfiniteItems()) {
            event.setNewScreen(new ArcaneInventory(mc.player));
        }
    }

    @Override
    protected void init() {
        super.init();
        layoutRecipe();
        if (!original.isEmpty()) return;
        original.addAll(menu.slots);
        for (int id = 10; id < 10 + GRID_COLUMNS * 3; id++) {
            int i = id - 10;
            move(id, 28 + i % GRID_COLUMNS * 18, GRID_Y + i / GRID_COLUMNS * 18);
        }
        move(34, 174, 28);
        move(35, 174, 49);
        for (int i = 0; i < QuickSlots.COUNT; i++) move(36 + i, imageWidth / 2 - 48 + i * 20, QUICKBAR_Y + 5);
        move(36 + QuickSlots.WEAPON, 30, EQUIPMENT_Y);
        move(45, 58, EQUIPMENT_Y);
        for (int i = 0; i < 3; i++) move(36 + QuickSlots.PICKAXE + i, 98 + i * 21, EQUIPMENT_Y);
        move(9, 161, EQUIPMENT_Y);
    }

    public static int recipeThreshold(InventoryScreen screen) {
        return screen instanceof ArcaneInventory ? WIDE_RECIPE_LAYOUT : 379;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean wasVisible = getRecipeBookComponent().isVisible();
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (wasVisible != getRecipeBookComponent().isVisible()) layoutRecipe();
        return handled;
    }

    private void layoutRecipe() {
        boolean besideBook = getRecipeBookComponent().isVisible() && width >= WIDE_RECIPE_LAYOUT;
        leftPos = besideBook ? width / 2 - 11 : (width - imageWidth) / 2;
        for (var child : children()) {
            if (child instanceof ImageButton button) button.setPosition(leftPos + 104, topPos + 54);
        }
    }

    private void move(int id, int x, int y) {
        Slot old = original.get(id);
        Slot moved = new Slot(old.container, old.getSlotIndex(), x, y) {
            @Override
            public void setByPlayer(ItemStack stack) {
                old.setByPlayer(stack);
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                old.onTake(player, stack);
            }
        };
        moved.index = old.index;
        menu.slots.set(id, moved);
    }

    @Override
    public void removed() {
        for (int i = 0; i < original.size(); i++) menu.slots.set(i, original.get(i));
        original.clear();
        super.removed();
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        if (getRecipeBookComponent().isVisible() && width < WIDE_RECIPE_LAYOUT) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        var art = new ArcaneGraphics(gui, font, 1, 1);
        art.panel(leftPos, topPos, MAIN_WIDTH, MAIN_HEIGHT);
        art.panel(leftPos + SIDE_X, topPos, SIDE_WIDTH, 78);
        art.panel(leftPos + imageWidth / 2 - 54, topPos + QUICKBAR_Y, 108, QUICKBAR_HEIGHT);
        art.panel(leftPos + 27, topPos + 7, 56, 69);
        art.crystal(leftPos + 49, topPos + 5);
        var player = minecraft.player;
        int selected = player == null ? -1 : 36 + player.getInventory().selected;
        for (Slot slot : menu.slots) {
            art.compactSlot(leftPos + slot.x - 1, topPos + slot.y - 1, slot.index == selected);
        }
        for (int i = 0; i < 4; i++) {
            Slot armor = menu.getSlot(5 + i);
            if (armor.hasItem()) continue;
            var icon = armor.getNoItemIcon();
            if (icon != null) gui.blit(leftPos + armor.x, topPos + armor.y, 0, 16, 16,
                    minecraft.getTextureAtlas(icon.getFirst()).apply(icon.getSecond()));
        }
        if (player != null) {
            renderEntityInInventoryFollowsMouse(gui, leftPos + 54, topPos + 71, 27,
                    leftPos + 54 - mouseX, topPos + 32 - mouseY, player);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        var player = minecraft.player;
        if (player == null) return;
        var art = new ArcaneGraphics(gui, font, 1, 1);
        gui.drawString(font, title, 97, 7, GOLD, false);
        art.label("›", 138, 32, GOLD);
        heading(gui, "character", 9);
        stat(gui, "health", number(player.getHealth()) + " / " + number(player.getMaxHealth()), 23);
        stat(gui, "armor", Integer.toString(player.getArmorValue()), 35);
        stat(gui, "level", Integer.toString(player.experienceLevel), 47);
        stat(gui, "xp", Integer.toString(Math.round(player.experienceProgress * player.getXpNeededForNextLevel()))
                + " / " + player.getXpNeededForNextLevel(), 59);
        labelBelow(gui, "equipment", 52, 100);
        labelBelow(gui, "tools", 138, 100);
        labelBelow(gui, "reserve_short", 176, 68);
    }

    @Override
    protected void renderTooltip(GuiGraphics gui, int mouseX, int mouseY) {
        super.renderTooltip(gui, mouseX, mouseY);
        if (hoveredSlot == null || hoveredSlot.hasItem() || !menu.getCarried().isEmpty()) return;
        String key = switch (hoveredSlot.index) {
            case 41 -> "weapon";
            case 42 -> "pickaxe";
            case 43 -> "axe";
            case 44 -> "hoe";
            case 9 -> "shovel";
            case 45 -> "shield";
            case 34, 35 -> "reserve";
            default -> null;
        };
        if (key != null) gui.renderTooltip(font, text(key), mouseX, mouseY);
    }

    private void heading(GuiGraphics gui, String key, int y) {
        gui.drawString(font, text(key), SIDE_X + 6, y, GOLD, false);
    }

    private void stat(GuiGraphics gui, String key, String value, int y) {
        Component label = text(key);
        gui.drawString(font, label, SIDE_X + 6, y, MUTED, false);
        int valueWidth = font.width(value);
        float valueScale = Math.min(1, (SIDE_WIDTH - 16f - font.width(label)) / valueWidth);
        gui.pose().pushPose();
        try {
            gui.pose().translate(imageWidth - 6 - valueWidth * valueScale, y, 0);
            gui.pose().scale(valueScale, valueScale, 1);
            gui.drawString(font, value, 0, 0, IVORY, true);
        } finally {
            gui.pose().popPose();
        }
    }

    private void labelBelow(GuiGraphics gui, String key, int x, int y) {
        Component label = text(key);
        gui.drawString(font, label, x - font.width(label) / 2, y, MUTED, false);
    }

    private static Component text(String key) {
        return Component.translatable("inventory.towerofentropy." + key);
    }

    private static String number(float value) {
        int rounded = Math.round(value * 10);
        return rounded % 10 == 0 ? Integer.toString(rounded / 10) : (rounded / 10) + "." + rounded % 10;
    }
}
