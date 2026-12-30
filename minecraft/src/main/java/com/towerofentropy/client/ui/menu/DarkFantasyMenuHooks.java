package com.towerofentropy.client.ui.menu;

import com.towerofentropy.TowerOfEntropy;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Intercepts TitleScreen, PauseScreen, and secondary menus to apply the unified Dark Fantasy theme. */
@Mod.EventBusSubscriber(modid = TowerOfEntropy.MOD_ID, value = Dist.CLIENT)
public final class DarkFantasyMenuHooks {
    private DarkFantasyMenuHooks() {}

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        var next = event.getNewScreen();
        if (next == null) return;
        // Exact class check guarantees zero infinite redirect loop
        if (next.getClass() == TitleScreen.class) {
            event.setNewScreen(new TowerTitleScreen());
        } else if (next.getClass() == PauseScreen.class) {
            event.setNewScreen(new TowerPauseScreen());
        }
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        if (event.getScreen() instanceof TowerTitleScreen) {
            MenuBackgroundRenderer.release();
        }
    }

    @SubscribeEvent
    public static void onBackgroundRendered(ScreenEvent.BackgroundRendered event) {
        var screen = event.getScreen();
        if (screen instanceof SelectWorldScreen || screen instanceof JoinMultiplayerScreen) {
            MenuBackgroundRenderer.renderStatic(event.getGuiGraphics(), screen.width, screen.height);
        }
    }
}
