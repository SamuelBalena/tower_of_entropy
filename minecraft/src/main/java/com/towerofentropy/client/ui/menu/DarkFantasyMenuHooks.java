package com.towerofentropy.client.ui.menu;

import com.towerofentropy.TowerOfEntropy;
import com.towerofentropy.client.ui.HudConfigScreen;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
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
    private static final Field SLIDER_VALUE =
            ObfuscationReflectionHelper.findField(AbstractSliderButton.class, "f_93577_");

    private DarkFantasyMenuHooks() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        var mc = Minecraft.getInstance();
        MenuAudioPlayer.tick(mc);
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
        var gui = event.getGuiGraphics();
        if (screen instanceof JoinMultiplayerScreen) {
            MenuBackgroundRenderer.renderStatic(gui, screen.width, screen.height, 0x900B0806);
        } else if (GothicUiRenderer.isStyledMenuScreen(screen)
                && !(screen instanceof TowerPauseScreen)
                && !(screen instanceof HudConfigScreen)) {
            gui.fillGradient(0, 0, screen.width, screen.height, 0xA80B0B0E, 0xC8070709);
            boolean allowGarg = GothicUiRenderer.allowsGargoyles(screen);
            boolean fillCenter = !(screen instanceof AdvancementsScreen) && !(screen instanceof StatsScreen);
            int padX = allowGarg ? Math.max(46, screen.width / 8) : 10;
            int padTop = allowGarg ? Math.max(26, screen.height / 10) : 10;
            int padBot = allowGarg ? Math.max(40, screen.height / 10) : 10;
            int pw = Math.max(180, screen.width - padX * 2);
            int ph = Math.max(120, screen.height - padTop - padBot);
            int px = (screen.width - pw) / 2;
            int py = Math.max(padTop, (screen.height - ph) / 2 - (allowGarg ? 6 : 0));
            GothicUiRenderer.drawAdaptiveGothicFrame(gui, px, py, pw, ph, screen.width, screen.height, allowGarg, fillCenter);
        }
    }

    @SubscribeEvent
    public static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        var screen = event.getScreen();
        if (!GothicUiRenderer.isStyledMenuScreen(screen)
                || screen instanceof TowerPauseScreen
                || screen instanceof HudConfigScreen) {
            return;
        }
        var gui = event.getGuiGraphics();
        int mx = event.getMouseX();
        int my = event.getMouseY();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractSliderButton slider && slider.visible) {
                float val = readSliderValue(slider);
                boolean hov = slider.isHoveredOrFocused()
                        || (mx >= slider.getX() && mx < slider.getX() + slider.getWidth()
                            && my >= slider.getY() && my < slider.getY() + slider.getHeight());
                GothicUiRenderer.drawSlider(gui, slider.getX(), slider.getY(), slider.getWidth(), slider.getHeight(),
                        slider.getMessage(), val, slider.active, hov);
            } else if (child instanceof AbstractButton btn && btn.visible) {
                // Skip tiny icon-only buttons without text so vanilla icons remain intact
                if (btn.getWidth() <= 22 && btn.getMessage().getString().isEmpty()) continue;
                boolean hov = btn.isHoveredOrFocused()
                        || (mx >= btn.getX() && mx < btn.getX() + btn.getWidth()
                            && my >= btn.getY() && my < btn.getY() + btn.getHeight());
                GothicUiRenderer.drawButton(gui, btn.getX(), btn.getY(), btn.getWidth(), btn.getHeight(),
                        btn.getMessage(), btn.active, hov, GothicUiRenderer.ButtonStyle.NORMAL);
            }
        }
    }

    private static float readSliderValue(AbstractSliderButton slider) {
        try {
            return (float) SLIDER_VALUE.getDouble(slider);
        } catch (Exception ignored) {
            return 0.5f;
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
