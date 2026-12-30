package com.towerofentropy.client.ui.menu;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Lightweight animated menu background renderer:
 * - When extracted frames exist in {@code textures/gui/menu/frames/manifest.json}, streams them
 *   through a single reused {@link DynamicTexture} with GL_NEAREST (zero VRAM bloat).
 * - When no frames are extracted yet, renders {@code menu_bg_static.png} with cover aspect-ratio
 *   plus real-time procedural pixel-art rain, subtle campfire flicker, and occasional lightning.
 */
public final class MenuBackgroundRenderer {
    public static final ResourceLocation STATIC_BG =
            new ResourceLocation("towerofentropy", "textures/gui/menu/menu_bg_static.png");
    private static final ResourceLocation MANIFEST =
            new ResourceLocation("towerofentropy", "textures/gui/menu/frames/manifest.json");

    private static boolean initialized;
    private static int frameCount;
    private static int fps = 12;
    private static int srcW = 480;
    private static int srcH = 270;
    private static String extension = "png";
    private static float scrimAlpha = MenuVideoRules.DEFAULT_SCRIM_ALPHA;

    private static DynamicTexture streamTex;
    private static ResourceLocation streamId;
    private static int loadedFrame = -1;
    private static long startMs = Util.getMillis();

    private MenuBackgroundRenderer() {}

    public static void ensureInitialized() {
        if (initialized) return;
        initialized = true;
        startMs = Util.getMillis();
        try {
            var rm = Minecraft.getInstance().getResourceManager();
            var opt = rm.getResource(MANIFEST);
            if (opt.isPresent()) {
                try (var reader = new InputStreamReader(opt.get().open(), StandardCharsets.UTF_8)) {
                    var json = JsonParser.parseReader(reader).getAsJsonObject();
                    frameCount = json.has("frameCount") ? json.get("frameCount").getAsInt() : 0;
                    fps = json.has("fps") ? Math.max(1, json.get("fps").getAsInt()) : 12;
                    srcW = json.has("width") ? Math.max(1, json.get("width").getAsInt()) : 480;
                    srcH = json.has("height") ? Math.max(1, json.get("height").getAsInt()) : 270;
                    extension = json.has("extension") ? json.get("extension").getAsString() : "png";
                    scrimAlpha = json.has("recommendedScrimAlpha")
                            ? MenuVideoRules.clampScrimAlpha(json.get("recommendedScrimAlpha").getAsFloat())
                            : MenuVideoRules.DEFAULT_SCRIM_ALPHA;
                }
            }
        } catch (Exception ignored) {
            frameCount = 0;
        }
    }

    public static void release() {
        if (streamTex != null) {
            streamTex.close();
            streamTex = null;
        }
        streamId = null;
        loadedFrame = -1;
    }

    /** Renders animated video (or procedural atmospheric fallback) for the main TitleScreen. */
    public static void renderAnimated(GuiGraphics gui, int screenW, int screenH) {
        ensureInitialized();
        long elapsed = Util.getMillis() - startMs;
        int idx = MenuVideoRules.frameIndex(elapsed, frameCount, fps);
        var rect = MenuVideoRules.coverRect(screenW, screenH, srcW, srcH);

        ResourceLocation tex = STATIC_BG;
        if (idx >= 0) {
            ResourceLocation frameTex = loadStreamFrame(idx);
            if (frameTex != null) tex = frameTex;
        }

        RenderSystem.enableBlend();
        gui.blit(tex, rect.x(), rect.y(), rect.width(), rect.height(), 0, 0, srcW, srcH, srcW, srcH);

        if (idx < 0) {
            renderProceduralAtmosphere(gui, screenW, screenH, elapsed);
        }

        // Subtle dark vignette / scrim for crisp text legibility
        int scrim = ((int) (scrimAlpha * 255) << 24) | 0x0E0B09;
        gui.fillGradient(0, 0, screenW, screenH, scrim, ((int) (Math.min(0.68f, scrimAlpha + 0.16f) * 255) << 24) | 0x0E0B09);
    }

    /** Renders static dark fantasy background + scrim for secondary screens (SelectWorld, Multiplayer). */
    public static void renderStatic(GuiGraphics gui, int screenW, int screenH) {
        ensureInitialized();
        var rect = MenuVideoRules.coverRect(screenW, screenH, 480, 270);
        RenderSystem.enableBlend();
        gui.blit(STATIC_BG, rect.x(), rect.y(), rect.width(), rect.height(), 0, 0, 480, 270, 480, 270);
        gui.fillGradient(0, 0, screenW, screenH, 0xA8120E0B, 0xCC0D0A08);
    }

    private static ResourceLocation loadStreamFrame(int index) {
        if (index == loadedFrame && streamId != null) return streamId;
        String name = String.format("textures/gui/menu/frames/frame_%03d.%s", index, extension);
        ResourceLocation loc = new ResourceLocation("towerofentropy", name);
        try {
            var opt = Minecraft.getInstance().getResourceManager().getResource(loc);
            if (opt.isEmpty()) return null;
            try (var in = opt.get().open(); NativeImage img = NativeImage.read(in)) {
                if (streamTex == null || streamTex.getPixels() == null
                        || streamTex.getPixels().getWidth() != img.getWidth()
                        || streamTex.getPixels().getHeight() != img.getHeight()) {
                    release();
                    streamTex = new DynamicTexture(img.getWidth(), img.getHeight(), false);
                    streamTex.setFilter(false, false); // GL_NEAREST crisp pixel art
                    streamId = Minecraft.getInstance().getTextureManager().register("toe_menu_video", streamTex);
                }
                streamTex.getPixels().copyFrom(img);
                streamTex.upload();
                loadedFrame = index;
                return streamId;
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void renderProceduralAtmosphere(GuiGraphics gui, int w, int h, long elapsedMs) {
        // 1. Subtle campfire warm flicker at bottom-left
        float flicker = 0.5f + 0.5f * (float) Math.sin(elapsedMs * 0.009);
        int fx = (int) (w * 0.20f);
        int fy = (int) (h * 0.83f);
        int rad = (int) (36 + flicker * 14);
        int glowAlpha = (int) (26 + flicker * 24);
        gui.fill(fx - rad, fy - rad / 2, fx + rad, fy + rad / 2, (glowAlpha << 24) | 0xE07A22);

        // 2. Crisp pixel-art rain streaks
        int drops = 38;
        int t = (int) (elapsedMs / 28L);
        for (int i = 0; i < drops; i++) {
            int rx = (i * 73 + t * 2) % Math.max(1, w);
            int ry = (i * 41 + t * 9) % Math.max(1, h);
            gui.fill(rx, ry, rx + 1, ry + 7, 0x389AA8BE);
        }

        // 3. Occasional subtle lightning flash (~every 9s for 140ms)
        long cycle = elapsedMs % 9200L;
        if (cycle < 140L) {
            int flashA = (int) ((1.0f - cycle / 140f) * 42f);
            gui.fill(0, 0, w, h, (flashA << 24) | 0xD8E2F2);
        }
    }
}
