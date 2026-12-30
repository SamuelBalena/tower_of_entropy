package com.towerofentropy.client.ui.menu;

import com.towerofentropy.TowerOfEntropy;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * Intercepts TitleScreen, PauseScreen, SelectWorldScreen, CreateWorldScreen, secondary menus,
 * and ALL Minecraft loading screens (LoadingOverlay, LevelLoadingScreen, ReceivingLevelScreen,
 * GenericDirtMessageScreen, ProgressScreen, ConnectScreen) to apply the unified minimalist
 * Dark Fantasy aesthetic without breaking any vanilla callback, tab, or progress listener.
 *
 * Loading screens are canceled in {@link ScreenEvent.Render.Pre} so vanilla dirt backgrounds
 * and white vanilla loading messages ("Preparing for world creation...", "Loading terrain...",
 * etc.) never overlap the custom Tower of Entropy loading UI.
 */
@Mod.EventBusSubscriber(modid = TowerOfEntropy.MOD_ID, value = Dist.CLIENT)
public final class DarkFantasyMenuHooks {
    private static final Field LEVEL_LISTENER =
            ObfuscationReflectionHelper.findField(LevelLoadingScreen.class, "f_96140_");

    private DarkFantasyMenuHooks() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        var mc = Minecraft.getInstance();
        MenuAudioPlayer.tick(mc);
        if (mc.level != null && mc.screen == null) {
            MenuTextCache.releaseAll();
        }
        var overlay = mc.getOverlay();
        if (overlay != null && overlay.getClass() == LoadingOverlay.class) {
            var wrapped = TowerLoadingOverlay.wrapIfPossible(mc, (LoadingOverlay) overlay);
            if (wrapped != null) {
                mc.setOverlay(wrapped);
            }
        }
    }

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
    public static void onScreenInitPost(ScreenEvent.Init.Post event) {
        DarkFantasyWorldScreens.onInitPost(event.getScreen());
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
        if (screen instanceof JoinMultiplayerScreen) {
            MenuBackgroundRenderer.renderStatic(event.getGuiGraphics(), screen.width, screen.height, 0x900B0806);
        }
    }

    @SubscribeEvent
    public static void onScreenRenderPre(ScreenEvent.Render.Pre event) {
        var screen = event.getScreen();
        var gui = event.getGuiGraphics();

        if (screen instanceof SelectWorldScreen selectScreen) {
            event.setCanceled(true);
            DarkFantasyWorldScreens.renderSelectWorld(selectScreen, gui,
                    event.getMouseX(), event.getMouseY(), event.getPartialTick());
        } else if (screen instanceof CreateWorldScreen createScreen) {
            event.setCanceled(true);
            DarkFantasyWorldScreens.renderCreateWorld(createScreen, gui,
                    event.getMouseX(), event.getMouseY(), event.getPartialTick());
        } else if (screen instanceof LevelLoadingScreen levelScreen) {
            event.setCanceled(true);
            float progress = extractLevelProgress(levelScreen);
            TowerLoadingRenderer.render(gui, screen.width, screen.height,
                    Component.translatable("toe.loading.world"), progress);
        } else if (screen instanceof ReceivingLevelScreen) {
            event.setCanceled(true);
            TowerLoadingRenderer.render(gui, screen.width, screen.height,
                    Component.translatable("toe.loading.entering"), -1.0f);
        } else if (screen instanceof GenericDirtMessageScreen || screen instanceof ProgressScreen) {
            event.setCanceled(true);
            TowerLoadingRenderer.render(gui, screen.width, screen.height,
                    Component.translatable("toe.loading.saving"), -1.0f);
        } else if (screen instanceof ConnectScreen) {
            event.setCanceled(true);
            TowerLoadingRenderer.render(gui, screen.width, screen.height,
                    Component.translatable("toe.loading.connecting"), -1.0f);
        }
    }

    private static float extractLevelProgress(LevelLoadingScreen screen) {
        try {
            Object listener = LEVEL_LISTENER.get(screen);
            if (listener instanceof StoringChunkProgressListener chunk) {
                return chunk.getProgress() / 100.0f;
            }
        } catch (Exception ignored) {
        }
        return -1.0f;
    }
}
