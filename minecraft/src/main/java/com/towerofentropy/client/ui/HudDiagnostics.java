package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class HudDiagnostics {
    private static final long WARMUP = 2_000_000_000L, SAMPLE = 5_000_000_000L;
    private static final int PASSES = 6;
    private static Comparison comparison;
    private static Boolean preview;

    private static final class Comparison {
        final String scene;
        final Object world;
        final boolean isolateMap;
        final ArrayList<Long> frames = new ArrayList<>();
        int pass;
        long start, previous;

        Comparison(String scene, Object world, boolean isolateMap) {
            this.scene = scene;
            this.world = world;
            this.isolateMap = isolateMap;
            start = System.nanoTime();
        }
    }

    static boolean enabled(boolean configured) {
        return comparison != null ? comparison.isolateMap || comparison.pass % 2 != 0
                : preview == null ? configured : preview;
    }

    static boolean mapEnabled(boolean configured) {
        return comparison != null && comparison.isolateMap ? comparison.pass % 2 != 0 : configured;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        comparison = null;
        preview = null;
    }

    @SubscribeEvent
    public static void commands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe_ui_debug")
                .executes(context -> {
                    var mc = Minecraft.getInstance();
                    mc.tell(() -> mc.setScreen(new Gallery()));
                    return 1;
                })
                .then(Commands.literal("vanilla").executes(context -> { preview = false; return 1; }))
                .then(Commands.literal("arcane").executes(context -> { preview = true; return 1; }))
                .then(Commands.literal("restore").executes(context -> { preview = null; comparison = null; return 1; }))
                .then(Commands.literal("compare").then(Commands.argument("scene", StringArgumentType.word())
                        .executes(context -> {
                            var mc = Minecraft.getInstance();
                            if (mc.level == null) return 0;
                            comparison = new Comparison(StringArgumentType.getString(context, "scene"), mc.level, false);
                            return 1;
                        })))
                .then(Commands.literal("compare_map").then(Commands.argument("scene", StringArgumentType.word())
                        .executes(context -> {
                            var mc = Minecraft.getInstance();
                            if (mc.level == null) return 0;
                            comparison = new Comparison(StringArgumentType.getString(context, "scene"), mc.level, true);
                            return 1;
                        }))));
    }

    @SubscribeEvent
    public static void sample(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || comparison == null) return;
        Minecraft mc = Minecraft.getInstance();
        Comparison run = comparison;
        if (mc.level != run.world) {
            comparison = null;
            preview = null;
            return;
        }
        long now = System.nanoTime();
        long elapsed = now - run.start;
        if (elapsed < WARMUP) return;
        if (run.previous != 0) run.frames.add(now - run.previous);
        run.previous = now;
        if (elapsed < WARMUP + SAMPLE) return;

        run.frames.sort(null);
        int n = run.frames.size();
        if (n > 0) {
            double mean = run.frames.stream().mapToDouble(Long::doubleValue).average().orElseThrow() / 1e6;
            int tail = Math.max(1, (int)Math.ceil(n / 100d));
            double worst = 0;
            for (int i = n - tail; i < n; i++) worst += run.frames.get(i);
            long stutters = run.frames.stream().filter(frame -> frame >= 33_333_333L).count();
            double heapMiB = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576d;
            LogUtils.getLogger().info(String.format(Locale.ROOT,
                    "TOE_HUD scene=%s mode=%s pass=%d size=%dx%d gui=%dx%d hidden=%s n=%d fps=%.2f averageMs=%.3f p95=%.3f p99=%.3f low=%.2f stutters=%d heapMiB=%.1f",
                    run.scene, run.pass % 2 != 0 ? "arcane" : run.isolateMap ? "arcane_map_off" : "vanilla",
                    run.pass / 2 + 1,
                    mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getWindow().getGuiScaledWidth(),
                    mc.getWindow().getGuiScaledHeight(), mc.options.hideGui, n, 1000 / mean, mean,
                    percentile(run.frames, .95), percentile(run.frames, .99), 1e9 * tail / worst, stutters, heapMiB));
        }
        run.frames.clear();
        run.start = now;
        run.previous = 0;
        if (++run.pass == PASSES) comparison = null;
    }

    private static double percentile(ArrayList<Long> frames, double percentile) {
        return frames.get((int)Math.ceil(frames.size() * percentile) - 1) / 1e6;
    }

    private static final class Gallery extends Screen {
        private static final int[] SWATCHES = {ArcaneTheme.GOLD, ArcaneTheme.RUBY, ArcaneTheme.AMBER,
                ArcaneTheme.VIOLET, ArcaneTheme.SILVER, ArcaneTheme.AIR, ArcaneTheme.IVORY};

        Gallery() { super(Component.translatable("screen.towerofentropy.hud_diagnostic")); }

        @Override protected void init() { font = ArcaneFont.get(); }

        @Override
        public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
            renderBackground(gui);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            var art = new ArcaneGraphics(gui,1);
            int x = (width - 224) / 2;
            int y = (height - 142) / 2;
            art.panel(x, y, 224, 142);
            gui.drawCenteredString(font, title, width / 2, y + 12, ArcaneTheme.GOLD);
            for (int i = 0; i < 6; i++) {
                int iconX = x + 10 + i % 2 * 22;
                int iconY = y + 33 + i / 2 * 22;
                art.compactSlot(iconX, iconY, false);
                art.slotSymbol(i, iconX + 1, iconY + 1);
            }
            var pose = gui.pose();
            for (int row = 0; row < 3; row++) {
                int i = row;
                float scale = .75f + .25f * i;
                pose.pushPose();
                pose.translate(x + 68, y + 36 + i * 20, 0);
                pose.scale(scale, scale, 1);
                float motion = HudConfig.REDUCED.get() ? .5f
                        : .5f + .35f * (float)Math.sin(System.nanoTime() / 600_000_000d);
                art.icon(i, 0, 0, ArcaneTheme.GOLD);
                art.bar(14, 0, 74, i == 0 ? motion : i == 1 ? .2f : .8f, 0,
                        i == 0 ? ArcaneTheme.RUBY : i == 1 ? ArcaneTheme.CRITICAL : ArcaneTheme.VIOLET);
                art.label(i == 0 ? "75%" : i == 1 ? "100%" : "125%", 91, 1, ArcaneTheme.IVORY);
                pose.popPose();
            }
            art.slot(x + 68, y + 96, false, false);
            art.slot(x + 92, y + 96, true, false);
            art.slot(x + 116, y + 96, false, true);
            art.icon(ArcaneGraphics.ALERT, x + 144, y + 102, ArcaneTheme.CRITICAL);
            for (int i = 0; i < SWATCHES.length; i++) art.fillMeter(x + 13 + 28 * i, y + 125, 23, 1, SWATCHES[i]);
            int resourceX = x + 92;
            for (var kind : ClassResource.Kind.values()) {
                new ClassResource(kind, 3, 5).draw(art, resourceX, y + 119, 36);
                resourceX += 40;
            }
            RenderSystem.disableBlend();
        }
    }

    private HudDiagnostics() {}
}
