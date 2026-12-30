package com.towerofentropy.client.ui;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Unified top-of-screen notification queue so Level Up, Title unlocks, and Region titles
 * share the same upper screen band and never overlap.
 * Priority: LEVEL_UP > TITLE > REGION.
 */
@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
final class TopNotices {
    enum Kind { LEVEL_UP, TITLE, REGION }

    record Notice(Kind kind, Component title, Component subtitle, int duration, int titleColor, int subtitleColor,
                  float titleScale, float subtitleScale, Runnable onShow) {}

    private static final ArrayDeque<Notice> LEVEL_QUEUE = new ArrayDeque<>();
    private static final ArrayDeque<Notice> TITLE_QUEUE = new ArrayDeque<>();
    private static final ArrayDeque<Notice> REGION_QUEUE = new ArrayDeque<>();
    private static Notice active;
    private static int remaining;

    private TopNotices() {}

    static void enqueue(Notice notice) {
        ArrayDeque<Notice> target = switch (notice.kind) {
            case LEVEL_UP -> LEVEL_QUEUE;
            case TITLE -> TITLE_QUEUE;
            case REGION -> REGION_QUEUE;
        };
        if (target.size() < 40) target.add(notice);
    }

    static boolean isIdle() {
        return active == null && LEVEL_QUEUE.isEmpty() && TITLE_QUEUE.isEmpty() && REGION_QUEUE.isEmpty();
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        LEVEL_QUEUE.clear();
        TITLE_QUEUE.clear();
        REGION_QUEUE.clear();
        active = null;
        remaining = 0;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null) {
            LEVEL_QUEUE.clear();
            TITLE_QUEUE.clear();
            REGION_QUEUE.clear();
            active = null;
            remaining = 0;
            return;
        }
        if (mc.isPaused()) return;
        if (remaining > 0) {
            remaining--;
            if (remaining == 0) active = null;
        }
        if (active == null) {
            Notice next = !LEVEL_QUEUE.isEmpty() ? LEVEL_QUEUE.poll()
                    : !TITLE_QUEUE.isEmpty() ? TITLE_QUEUE.poll()
                    : REGION_QUEUE.poll();
            if (next != null) {
                active = next;
                remaining = next.duration;
                if (next.onShow != null) next.onShow.run();
            }
        }
    }

    static void render(ForgeGui forge, GuiGraphics gui, float partialTick, int width, int height) {
        var mc = forge.getMinecraft();
        if (active == null || remaining <= 0 || mc.options.hideGui || mc.screen != null) return;
        float time = remaining - partialTick;
        int alpha = (int) (255 * Mth.clamp(Math.min((active.duration - time) / 10f, time / 20f), 0f, 1f));
        if (alpha < 8) return;
        var font = ArcaneFont.get();
        var pose = gui.pose();
        float topY = height * .23f;

        float scale = Math.min(active.titleScale, (width - 24f) / Math.max(1, font.width(active.title)));
        pose.pushPose();
        pose.translate(width / 2f, topY, 0);
        pose.scale(scale, scale, 1);
        font.drawRegionTitle(gui, active.title, -font.width(active.title) / 2f, 0, alpha << 24 | active.titleColor);
        pose.popPose();

        if (active.subtitle != null) {
            float subScale = Math.min(active.subtitleScale, (width - 24f) / Math.max(1, font.width(active.subtitle)));
            pose.pushPose();
            pose.translate(width / 2f, topY + 14 * scale, 0);
            pose.scale(subScale, subScale, 1);
            font.drawRegionTitle(gui, active.subtitle, -font.width(active.subtitle) / 2f, 0,
                    alpha << 24 | active.subtitleColor);
            pose.popPose();
        }
    }
}
