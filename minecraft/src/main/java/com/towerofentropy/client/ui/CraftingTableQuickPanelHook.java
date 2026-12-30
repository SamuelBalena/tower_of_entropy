package com.towerofentropy.client.ui;

import com.towerofentropy.TowerOfEntropy;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Attaches the reusable JEI-style {@link QuickCraftPanel} (3x3) to the physical Crafting Table screen. */
@Mod.EventBusSubscriber(modid = TowerOfEntropy.MOD_ID, value = Dist.CLIENT)
public final class CraftingTableQuickPanelHook {
    private static QuickCraftPanel activePanel;

    private CraftingTableQuickPanelHook() {}

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof CraftingScreen screen)) {
            activePanel = null;
            return;
        }
        int panelX = screen.getGuiLeft() + screen.getXSize() + 6;
        int availW = screen.width - panelX - 8;
        if (availW < 110) {
            activePanel = null;
            return;
        }
        activePanel = new QuickCraftPanel();
        var search = activePanel.init(panelX, screen.getGuiTop(), Math.min(168, availW), screen.getYSize(), 3, ArcaneFont.get());
        event.addListener(search);
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        if (activePanel != null && event.getScreen() instanceof CraftingScreen) {
            activePanel.render(event.getGuiGraphics(), ArcaneFont.get(), event.getMouseX(), event.getMouseY());
        }
    }

    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (activePanel != null && event.getScreen() instanceof CraftingScreen) {
            if (activePanel.mouseClicked(event.getMouseX(), event.getMouseY(), event.getButton())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (activePanel != null && event.getScreen() instanceof CraftingScreen) {
            if (activePanel.mouseScrolled(event.getMouseX(), event.getMouseY(), event.getScrollDelta())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (activePanel != null && event.getScreen() instanceof CraftingScreen
                && event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE && activePanel.clearSearchFocus()) {
            event.setCanceled(true);
        }
    }
}
