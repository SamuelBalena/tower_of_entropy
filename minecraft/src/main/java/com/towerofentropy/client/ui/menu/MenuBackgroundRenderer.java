package com.towerofentropy.client.ui.menu;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.image.BufferedImage;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Full-quality animated menu video player with bounded-RAM background streaming.
 * - Reads native-resolution frames (e.g. 1280x720 @ 24 FPS) from textures/gui/menu/frames/.
 * - Keeps at most 4 decoded frames in RAM (~14 MB total, completely safe for 3040 MB heap)
 *   using a background prefetch thread and a single reused DynamicTexture.
 * - ZERO procedural rectangle fallback: falls back strictly to the real extracted menu_bg_static.png.
 */
public final class MenuBackgroundRenderer {
    public static final ResourceLocation STATIC_BG =
            new ResourceLocation("towerofentropy", "textures/gui/menu/menu_bg_static.png");
    private static final ResourceLocation MANIFEST =
            new ResourceLocation("towerofentropy", "textures/gui/menu/frames/manifest.json");

    private static final int MAX_BUFFERED_FRAMES = 4;

    private static boolean initialized;
    private static int frameCount;
    private static int fps = 24;
    private static int srcW = 1280;
    private static int srcH = 720;
    private static String extension = "jpg";

    private static DynamicTexture streamTex;
    private static ResourceLocation streamId;
    private static int uploadedFrame = -1;
    private static long startMs = Util.getMillis();

    // Bounded LRU buffer of decoded ABGR pixel arrays (max 4 frames in RAM)
    private static final Map<Integer, int[]> FRAME_BUFFER = new LinkedHashMap<>(8, 0.75f, true);
    private static final AtomicInteger REQUESTED_UP_TO = new AtomicInteger(-1);
    private static ExecutorService decoderPool;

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
                    fps = json.has("fps") ? Math.max(1, json.get("fps").getAsInt()) : 24;
                    srcW = json.has("width") ? Math.max(1, json.get("width").getAsInt()) : 1280;
                    srcH = json.has("height") ? Math.max(1, json.get("height").getAsInt()) : 720;
                    extension = json.has("extension") ? json.get("extension").getAsString() : "jpg";
                }
            }
        } catch (Exception ignored) {
            frameCount = 0;
        }
        if (frameCount > 0 && decoderPool == null) {
            decoderPool = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "toe-menu-video-stream");
                t.setDaemon(true);
                return t;
            });
            prefetchAround(0);
        }
    }

    public static void release() {
        synchronized (FRAME_BUFFER) {
            FRAME_BUFFER.clear();
        }
        REQUESTED_UP_TO.set(-1);
        if (streamTex != null) {
            streamTex.close();
            streamTex = null;
        }
        streamId = null;
        uploadedFrame = -1;
    }

    /** Renders the real animated MP4 video at full native quality (zero darkening scrim over the scene). */
    public static void renderAnimated(GuiGraphics gui, int screenW, int screenH) {
        ensureInitialized();
        long elapsed = Util.getMillis() - startMs;
        int idx = MenuVideoRules.frameIndex(elapsed, frameCount, fps);
        var rect = MenuVideoRules.coverRect(screenW, screenH, srcW, srcH);

        ResourceLocation tex = STATIC_BG;
        if (idx >= 0) {
            prefetchAround(idx);
            ResourceLocation frameTex = uploadBufferedFrame(idx);
            if (frameTex != null) tex = frameTex;
        }

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        gui.blit(tex, rect.x(), rect.y(), rect.width(), rect.height(), 0, 0, srcW, srcH, srcW, srcH);
    }

    /** Renders the real high-resolution static frame for secondary menus and loading screens. */
    public static void renderStatic(GuiGraphics gui, int screenW, int screenH, int overlayTintArgb) {
        ensureInitialized();
        var rect = MenuVideoRules.coverRect(screenW, screenH, srcW, srcH);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        gui.blit(STATIC_BG, rect.x(), rect.y(), rect.width(), rect.height(), 0, 0, srcW, srcH, srcW, srcH);
        if ((overlayTintArgb >>> 24) > 0) {
            gui.fill(0, 0, screenW, screenH, overlayTintArgb);
        }
    }

    private static void prefetchAround(int currentIdx) {
        if (decoderPool == null || frameCount <= 0) return;
        for (int offset = 0; offset < MAX_BUFFERED_FRAMES; offset++) {
            int target = (currentIdx + offset) % frameCount;
            synchronized (FRAME_BUFFER) {
                if (FRAME_BUFFER.containsKey(target)) continue;
            }
            if (REQUESTED_UP_TO.get() == target) continue;
            REQUESTED_UP_TO.set(target);
            final int frameToLoad = target;
            decoderPool.execute(() -> decodeFrameIntoBuffer(frameToLoad));
        }
    }

    private static void decodeFrameIntoBuffer(int index) {
        synchronized (FRAME_BUFFER) {
            if (FRAME_BUFFER.containsKey(index)) return;
        }
        String name = String.format("textures/gui/menu/frames/frame_%03d.%s", index, extension);
        ResourceLocation loc = new ResourceLocation("towerofentropy", name);
        try {
            var opt = Minecraft.getInstance().getResourceManager().getResource(loc);
            if (opt.isEmpty()) return;
            BufferedImage bi;
            try (var in = opt.get().open()) {
                bi = ImageIO.read(in);
            }
            if (bi == null) return;
            int w = bi.getWidth(), h = bi.getHeight();
            int[] argb = bi.getRGB(0, 0, w, h, null, 0, w);
            // Convert ARGB -> ABGR for Minecraft NativeImage.setPixelRGBA
            for (int i = 0; i < argb.length; i++) {
                int p = argb[i];
                argb[i] = 0xFF000000 | ((p & 0xFF) << 16) | (p & 0xFF00) | ((p >> 16) & 0xFF);
            }
            synchronized (FRAME_BUFFER) {
                FRAME_BUFFER.put(index, argb);
                while (FRAME_BUFFER.size() > MAX_BUFFERED_FRAMES) {
                    Iterator<Integer> it = FRAME_BUFFER.keySet().iterator();
                    if (it.hasNext()) {
                        it.next();
                        it.remove();
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static ResourceLocation uploadBufferedFrame(int index) {
        if (index == uploadedFrame && streamId != null) return streamId;
        int[] pixels;
        synchronized (FRAME_BUFFER) {
            pixels = FRAME_BUFFER.get(index);
        }
        if (pixels == null) {
            // Keep showing last uploaded frame smoothly while background thread finishes decoding
            return streamId;
        }
        if (streamTex == null || streamTex.getPixels() == null
                || streamTex.getPixels().getWidth() != srcW
                || streamTex.getPixels().getHeight() != srcH) {
            if (streamTex != null) streamTex.close();
            streamTex = new DynamicTexture(srcW, srcH, false);
            streamTex.setFilter(false, false); // Crisp GL_NEAREST for pixel-art video
            streamId = Minecraft.getInstance().getTextureManager().register("toe_menu_video", streamTex);
        }
        var nativeImg = streamTex.getPixels();
        if (nativeImg != null && pixels.length == srcW * srcH) {
            for (int y = 0; y < srcH; y++) {
                int row = y * srcW;
                for (int x = 0; x < srcW; x++) {
                    nativeImg.setPixelRGBA(x, y, pixels[row + x]);
                }
            }
            streamTex.upload();
            uploadedFrame = index;
        }
        return streamId;
    }
}
