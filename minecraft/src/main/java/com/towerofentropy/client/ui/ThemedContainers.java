package com.towerofentropy.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.SmokerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class ThemedContainers {
    private ThemedContainers() {}

    @SubscribeEvent
    public static void opening(ScreenEvent.Opening event) {
        var player = Minecraft.getInstance().player;
        if (player == null || !HudConfig.ENABLED.get()) return;
        var next = event.getNewScreen();
        if (next == null) return;
        var type = next.getClass();
        if (type == CraftingScreen.class && next instanceof CraftingScreen crafting) {
            event.setNewScreen(new Crafting(crafting.getMenu(), player.getInventory(), crafting.getTitle()));
        } else if (type == ContainerScreen.class && next instanceof ContainerScreen chest) {
            event.setNewScreen(new Chest(chest.getMenu(), player.getInventory(), chest.getTitle()));
        } else if (type == FurnaceScreen.class && next instanceof FurnaceScreen furnace) {
            event.setNewScreen(new Furnace(furnace.getMenu(), player.getInventory(), furnace.getTitle()));
        } else if (type == BlastFurnaceScreen.class && next instanceof BlastFurnaceScreen furnace) {
            event.setNewScreen(new BlastFurnace(furnace.getMenu(), player.getInventory(), furnace.getTitle()));
        } else if (type == SmokerScreen.class && next instanceof SmokerScreen furnace) {
            event.setNewScreen(new Smoker(furnace.getMenu(), player.getInventory(), furnace.getTitle()));
        } else if ((type == DispenserScreen.class || type == HopperScreen.class || type == ShulkerBoxScreen.class)
                && next instanceof AbstractContainerScreen<?> container) {
            event.setNewScreen(new Storage<>(container.getMenu(), player.getInventory(), container.getTitle(),
                    container.getXSize(), container.getYSize()));
        }
    }

    private static final class Chest extends ContainerScreen {
        private final Inventory inventory;

        private Chest(ChestMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            this.inventory = inventory;
        }

        @Override protected void renderBg(GuiGraphics gui, float delta, int x, int y) {
            backdrop(gui, menu, leftPos, topPos, imageWidth, imageHeight);
        }

        @Override protected void renderLabels(GuiGraphics gui, int x, int y) {
            labels(gui, menu, inventory, title);
        }

        @Override public int getSlotColor(int index) {
            return ArcaneTheme.alpha(ArcaneTheme.SELECTION, .36f);
        }
    }

    private static void backdrop(GuiGraphics gui, AbstractContainerMenu menu, int x, int y, int w, int h) {
        ArcaneGraphics.surface(gui, x, y, w, h, ArcaneTheme.BACKGROUND, ArcaneTheme.OUTER_EDGE, 1);
        for (var slot : menu.slots) {
            if (slot.isActive()) ArcaneGraphics.surface(gui, x + slot.x - 1, y + slot.y - 1, 18, 18,
                    ArcaneTheme.SLOT_FILL, ArcaneTheme.INNER_EDGE, 1);
        }
    }

    private static void labels(GuiGraphics gui, AbstractContainerMenu menu, Inventory inventory, Component title) {
        var font = ArcaneFont.get();
        gui.drawString(font, title, 8, 6, ArcaneTheme.IVORY, false);
        for (var slot : menu.slots) {
            if (slot.container == inventory) {
                gui.drawString(font, inventory.getDisplayName(), 8, slot.y - 11, ArcaneTheme.MUTED, false);
                break;
            }
        }
    }

    private static void heat(GuiGraphics gui, AbstractFurnaceMenu menu, int x, int y, int w, int h) {
        backdrop(gui, menu, x, y, w, h);
        ArcaneGraphics.surface(gui, x + 60, y + 36, 6, 13, ArcaneTheme.DEEP, ArcaneTheme.INNER_EDGE, 1);
        if (menu.isLit()) {
            int lit = Math.min(11, menu.getLitProgress());
            gui.fill(x + 61, y + 48 - lit, x + 65, y + 48, ArcaneTheme.AMBER | 0xff000000);
        }
        ArcaneGraphics.surface(gui, x + 79, y + 36, 24, 10, ArcaneTheme.DEEP, ArcaneTheme.INNER_EDGE, 1);
        gui.fill(x + 80, y + 37, x + 80 + Math.min(22, menu.getBurnProgress()), y + 45, ArcaneTheme.SELECTION);
    }

    private static final class Furnace extends FurnaceScreen {
        private final Inventory inventory;
        private Furnace(FurnaceMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            this.inventory = inventory;
        }
        @Override protected void renderBg(GuiGraphics gui, float delta, int x, int y) {
            heat(gui, menu, leftPos, topPos, imageWidth, imageHeight);
        }
        @Override protected void renderLabels(GuiGraphics gui, int x, int y) {
            labels(gui, menu, inventory, title);
        }
    }

    private static final class BlastFurnace extends BlastFurnaceScreen {
        private final Inventory inventory;
        private BlastFurnace(BlastFurnaceMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            this.inventory = inventory;
        }
        @Override protected void renderBg(GuiGraphics gui, float delta, int x, int y) {
            heat(gui, menu, leftPos, topPos, imageWidth, imageHeight);
        }
        @Override protected void renderLabels(GuiGraphics gui, int x, int y) {
            labels(gui, menu, inventory, title);
        }
    }

    private static final class Smoker extends SmokerScreen {
        private final Inventory inventory;
        private Smoker(SmokerMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            this.inventory = inventory;
        }
        @Override protected void renderBg(GuiGraphics gui, float delta, int x, int y) {
            heat(gui, menu, leftPos, topPos, imageWidth, imageHeight);
        }
        @Override protected void renderLabels(GuiGraphics gui, int x, int y) {
            labels(gui, menu, inventory, title);
        }
    }

    private static final class Storage<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
        private final Inventory inventory;

        private Storage(T menu, Inventory inventory, Component title, int width, int height) {
            super(menu, inventory, title);
            this.inventory = inventory;
            imageWidth = width;
            imageHeight = height;
        }

        @Override public void render(GuiGraphics gui, int x, int y, float delta) {
            renderBackground(gui);
            super.render(gui, x, y, delta);
            renderTooltip(gui, x, y);
        }

        @Override protected void renderBg(GuiGraphics gui, float delta, int x, int y) {
            backdrop(gui, menu, leftPos, topPos, imageWidth, imageHeight);
        }

        @Override protected void renderLabels(GuiGraphics gui, int x, int y) {
            labels(gui, menu, inventory, title);
        }

        @Override public int getSlotColor(int index) {
            return ArcaneTheme.alpha(ArcaneTheme.SELECTION, .36f);
        }
    }

    private static final class Crafting extends CraftingScreen {
        private final Inventory inventory;

        private Crafting(CraftingMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            this.inventory = inventory;
        }

        @Override protected void renderBg(GuiGraphics gui, float delta, int x, int y) {
            backdrop(gui, menu, leftPos, topPos, imageWidth, imageHeight);
            ArcaneSkin.Sprite.CRAFT_ARROW.draw(gui, leftPos + 92, topPos + 33, 21, 17);
        }

        @Override protected void renderLabels(GuiGraphics gui, int x, int y) {
            labels(gui, menu, inventory, title);
        }

        @Override public int getSlotColor(int index) {
            return ArcaneTheme.alpha(ArcaneTheme.SELECTION, .36f);
        }
    }
}
