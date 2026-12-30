package com.towerofentropy.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * Generates and caches a 256x256 (4x) softened version of the active player skin at runtime:
 * - Strictly isolates each 64x64 Minecraft UV island so colors never bleed across seams.
 * - Applies alpha-bleeding (RGB dilation into alpha==0 neighbors) on overlay layers so GL_LINEAR
 *   never creates dark/black halos around hair, sleeves, jacket, or pants.
 * - Applies GL_LINEAR exclusively to the cached player skin texture (never to blocks/UI/world).
 */
public final class SoftSkinCache {
    private static final int SCALE = 4;
    private static final Map<ResourceLocation, Entry> CACHE = new HashMap<>();
    private static int nextSeq = 0;

    private record Entry(DynamicTexture tex, ResourceLocation id, boolean linearApplied) {}

    // Standard 64x64 Minecraft skin UV islands {x, y, w, h}
    private static final int[][] UV_ISLANDS = {
            {0, 0, 32, 16},   // Head base
            {32, 0, 32, 16},  // Hat overlay
            {0, 16, 16, 16},  // Right leg base
            {16, 16, 24, 16}, // Torso base
            {40, 16, 16, 16}, // Right arm base
            {0, 32, 16, 16},  // Right leg overlay
            {16, 32, 24, 16}, // Jacket overlay
            {40, 32, 16, 16}, // Right arm overlay
            {0, 48, 16, 16},  // Left leg overlay
            {16, 48, 16, 16}, // Left leg base
            {32, 48, 16, 16}, // Left arm base
            {48, 48, 16, 16}  // Left arm overlay
    };

    private SoftSkinCache() {}

    public static ResourceLocation resolve(ResourceLocation original) {
        if (original == null || !ToeSoftPlayerConfig.ENABLE_SOFT_SKIN) return original;
        Entry cached = CACHE.get(original);
        if (cached != null) {
            if (cached.linearApplied != ToeSoftPlayerConfig.ENABLE_SKIN_LINEAR_FILTER) {
                cached.tex.setFilter(ToeSoftPlayerConfig.ENABLE_SKIN_LINEAR_FILTER, false);
                CACHE.put(original, new Entry(cached.tex, cached.id, ToeSoftPlayerConfig.ENABLE_SKIN_LINEAR_FILTER));
            }
            return cached.id;
        }
        try {
            var tm = Minecraft.getInstance().getTextureManager();
            var tex = tm.getTexture(original);
            if (tex == null) return original;
            tex.bind();
            int w = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
            int h = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            if (w <= 0 || h <= 0 || w > 1024 || h > 1024) return original;

            ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 4);
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);

            int[] src = new int[w * h];
            for (int i = 0; i < w * h; i++) {
                int r = buf.get(i * 4) & 0xFF;
                int g = buf.get(i * 4 + 1) & 0xFF;
                int b = buf.get(i * 4 + 2) & 0xFF;
                int a = buf.get(i * 4 + 3) & 0xFF;
                src[i] = (a << 24) | (r << 16) | (g << 8) | b;
            }

            // Upscale 64x64 -> 256x256 (or keep >= 256x256 and apply alpha-bleeding + subtle filter)
            int outW = w <= 64 ? w * SCALE : w;
            int outH = h <= 64 ? h * SCALE : h;
            int[] dst = (w == 64 && h == 64) ? upscaleIsolated64To256(src) : src.clone();
            applyAlphaBleeding(dst, outW, outH);

            DynamicTexture dt = new DynamicTexture(outW, outH, false);
            dt.setFilter(ToeSoftPlayerConfig.ENABLE_SKIN_LINEAR_FILTER, false);
            NativeImage ni = dt.getPixels();
            if (ni != null) {
                for (int y = 0; y < outH; y++) {
                    int row = y * outW;
                    for (int x = 0; x < outW; x++) {
                        int argb = dst[row + x];
                        int abgr = (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF);
                        ni.setPixelRGBA(x, y, abgr);
                    }
                }
                dt.upload();
            }
            ResourceLocation id = tm.register("toe_soft_skin_" + (nextSeq++), dt);
            CACHE.put(original, new Entry(dt, id, ToeSoftPlayerConfig.ENABLE_SKIN_LINEAR_FILTER));
            return id;
        } catch (Throwable ignored) {
            return original;
        }
    }

    private static int[] upscaleIsolated64To256(int[] src) {
        int outW = 256, outH = 256;
        int[] dst = new int[outW * outH];
        // Pre-bleed RGB on 64x64 inside each island before bilinear upscale
        int[] bled = src.clone();
        applyAlphaBleeding(bled, 64, 64);

        for (int[] rect : UV_ISLANDS) {
            int rx = rect[0], ry = rect[1], rw = rect[2], rh = rect[3];
            int minX = rx, maxX = rx + rw - 1;
            int minY = ry, maxY = ry + rh - 1;
            for (int oy = ry * SCALE; oy < (ry + rh) * SCALE; oy++) {
                float sy = (oy + 0.5f) / SCALE - 0.5f;
                int y0 = Math.max(minY, Math.min(maxY, (int) Math.floor(sy)));
                int y1 = Math.max(minY, Math.min(maxY, y0 + 1));
                float fy = Math.max(0f, Math.min(1f, sy - y0));
                // Keep crispness while softening harsh pixel steps (smoothstep blend)
                float sfy = fy * fy * (3f - 2f * fy) * 0.65f + (fy >= 0.5f ? 1f : 0f) * 0.35f;

                for (int ox = rx * SCALE; ox < (rx + rw) * SCALE; ox++) {
                    float sx = (ox + 0.5f) / SCALE - 0.5f;
                    int x0 = Math.max(minX, Math.min(maxX, (int) Math.floor(sx)));
                    int x1 = Math.max(minX, Math.min(maxX, x0 + 1));
                    float fx = Math.max(0f, Math.min(1f, sx - x0));
                    float sfx = fx * fx * (3f - 2f * fx) * 0.65f + (fx >= 0.5f ? 1f : 0f) * 0.35f;

                    int c00 = bled[y0 * 64 + x0], c10 = bled[y0 * 64 + x1];
                    int c01 = bled[y1 * 64 + x0], c11 = bled[y1 * 64 + x1];
                    int r = bilerp((c00 >> 16) & 255, (c10 >> 16) & 255, (c01 >> 16) & 255, (c11 >> 16) & 255, sfx, sfy);
                    int g = bilerp((c00 >> 8) & 255, (c10 >> 8) & 255, (c01 >> 8) & 255, (c11 >> 8) & 255, sfx, sfy);
                    int b = bilerp(c00 & 255, c10 & 255, c01 & 255, c11 & 255, sfx, sfy);
                    // Preserve clean crisp alpha mask from nearest source texel
                    int nx = Math.max(minX, Math.min(maxX, ox / SCALE));
                    int ny = Math.max(minY, Math.min(maxY, oy / SCALE));
                    int a = (src[ny * 64 + nx] >>> 24) & 255;
                    dst[oy * outW + ox] = (a << 24) | (r << 16) | (g << 8) | b;
                }
            }
        }
        return dst;
    }

    private static int bilerp(int c00, int c10, int c01, int c11, float fx, float fy) {
        float top = c00 + (c10 - c00) * fx;
        float bot = c01 + (c11 - c01) * fx;
        return Math.max(0, Math.min(255, Math.round(top + (bot - top) * fy)));
    }

    /** Dilates RGB from opaque pixels into adjacent alpha==0 pixels (preserving alpha==0) to eliminate linear-filter halos. */
    private static void applyAlphaBleeding(int[] pixels, int w, int h) {
        int[] copy = pixels.clone();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                if (((copy[idx] >>> 24) & 255) > 0) continue;
                int sumR = 0, sumG = 0, sumB = 0, count = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    int ny = y + dy;
                    if (ny < 0 || ny >= h) continue;
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx;
                        if (nx < 0 || nx >= w) continue;
                        int np = copy[ny * w + nx];
                        if (((np >>> 24) & 255) > 0) {
                            sumR += (np >> 16) & 255;
                            sumG += (np >> 8) & 255;
                            sumB += np & 255;
                            count++;
                        }
                    }
                }
                if (count > 0) {
                    pixels[idx] = ((sumR / count) << 16) | ((sumG / count) << 8) | (sumB / count);
                }
            }
        }
    }

    public static void clear() {
        for (Entry e : CACHE.values()) e.tex.close();
        CACHE.clear();
    }
}
