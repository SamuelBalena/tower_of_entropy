package com.towerofentropy.client.ui.menu;

import java.lang.reflect.Field;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * Replaces vanilla Mojang's red {@link LoadingOverlay} during resource reloads while preserving
 * the exact {@link ReloadInstance} lifecycle and completion callback.
 */
public final class TowerLoadingOverlay extends LoadingOverlay {
    private static final Field F_RELOAD = ObfuscationReflectionHelper.findField(LoadingOverlay.class, "f_96164_");
    private static final Field F_ON_FINISH = ObfuscationReflectionHelper.findField(LoadingOverlay.class, "f_96165_");
    private static final Field F_FADE_IN = ObfuscationReflectionHelper.findField(LoadingOverlay.class, "f_96166_");

    private final Minecraft mc;
    private final ReloadInstance reload;
    private final Consumer<Optional<Throwable>> onFinish;
    private float smoothProgress;
    private long fadeOutStart = -1L;

    private TowerLoadingOverlay(Minecraft mc, ReloadInstance reload, Consumer<Optional<Throwable>> onFinish, boolean fadeIn) {
        super(mc, reload, onFinish, fadeIn);
        this.mc = mc;
        this.reload = reload;
        this.onFinish = onFinish;
    }

    @SuppressWarnings("unchecked")
    public static TowerLoadingOverlay wrapIfPossible(Minecraft mc, LoadingOverlay original) {
        try {
            ReloadInstance reload = (ReloadInstance) F_RELOAD.get(original);
            Consumer<Optional<Throwable>> finish = (Consumer<Optional<Throwable>>) F_ON_FINISH.get(original);
            boolean fadeIn = F_FADE_IN.getBoolean(original);
            if (reload != null && finish != null) {
                return new TowerLoadingOverlay(mc, reload, finish, fadeIn);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        int w = gui.guiWidth();
        int h = gui.guiHeight();
        long now = Util.getMillis();

        float raw = reload.getActualProgress();
        smoothProgress = Mth.clamp(smoothProgress * 0.90f + raw * 0.10f, 0.0f, 1.0f);
        if (reload.isDone()) smoothProgress = 1.0f;

        TowerLoadingRenderer.render(gui, w, h, Component.translatable("toe.loading.resources"), smoothProgress, true);

        if (fadeOutStart == -1L && reload.isDone()) {
            fadeOutStart = now;
            try {
                reload.checkExceptions();
                onFinish.accept(Optional.empty());
            } catch (Throwable t) {
                onFinish.accept(Optional.of(t));
            }
            if (mc.screen != null) {
                mc.screen.init(mc, w, h);
            }
        }
        if (fadeOutStart != -1L && (now - fadeOutStart) >= 350L) {
            mc.setOverlay(null);
        }
    }
}
