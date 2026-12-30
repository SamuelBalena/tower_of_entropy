package com.towerofentropy.client.ui.menu;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Lightweight bounded DynamicTexture cache that renders localized menu labels, screen headers,
 * tabs, and buttons (with full PT-BR accents) in the exact unified Dark Fantasy serif family
 * ({@code Palatino Linotype}, 0.95x1.06) matching {@code tower_of_entropy_logo.png}, using smooth
 * {@code GL_LINEAR} filtering. Zero per-frame allocation once cached.
 */
public final class MenuTextCache {
    public record Sprite(ResourceLocation id, int texW, int texH, int drawW, int drawH) {}

    private static final int MAX_ENTRIES = 128;
    private static final Map<String, CachedEntry> CACHE = new LinkedHashMap<>(32, 0.75f, true);
    private static int nextSeq = 0;
    private static String resolvedFont;

    private record CachedEntry(DynamicTexture tex, Sprite sprite) {}

    private MenuTextCache() {}

    public static String fontFamily() {
        if (resolvedFont == null) {
            var installed = Set.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            for (String pref : new String[]{"Palatino Linotype", "Constantia", "Sylfaen", "Georgia", "Times New Roman"}) {
                if (installed.contains(pref)) {
                    resolvedFont = pref;
                    break;
                }
            }
            if (resolvedFont == null) resolvedFont = Font.SERIF;
        }
        return resolvedFont;
    }

    /** Title-screen floating option sprite (parchment-silver normal -> ivory + subtle flourish on hover). */
    public static Sprite getOrCreate(String text, boolean hovered, int targetHeightPx) {
        int color = hovered ? 0xFFF5EBDC : 0xFFB8AEA0;
        float tracking = hovered ? 2.0f : 1.6f;
        return getOrCreateStyled(text, color, targetHeightPx, tracking, hovered);
    }

    /** Generalized unified Dark Fantasy text sprite (headers, tabs, refined buttons) with GL_LINEAR filtering. */
    public static Sprite getOrCreateStyled(String text, int colorArgb, int targetHeightPx, float tracking, boolean flourish) {
        String safe = text == null ? "" : text;
        String key = safe + "|" + Integer.toHexString(colorArgb) + "|" + targetHeightPx + "|" + Math.round(tracking * 10) + "|" + (flourish ? 1 : 0);
        var existing = CACHE.get(key);
        if (existing != null) return existing.sprite;

        int supersample = 2;
        int texH = Math.max(22, targetHeightPx * supersample);
        Font font = new Font(fontFamily(), Font.PLAIN, Math.max(15, (int) (texH * 0.58f)))
                .deriveFont(AffineTransform.getScaleInstance(0.95, 1.06));

        BufferedImage probe = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        pg.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        float textW = measureTracked(pg, font, safe, tracking);
        pg.dispose();

        int padX = flourish ? 28 : 10;
        int texW = Math.max(24, (int) Math.ceil(textW) + padX * 2);

        BufferedImage img = new BufferedImage(texW, texH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        float startX = (texW - textW) / 2.0f;
        var fm = g.getFontMetrics(font);
        float baseY = (texH + fm.getAscent() - fm.getDescent()) / 2.0f;

        // Soft dark halo for crisp readability over dark obsidian panels and the campfire sky
        g.setColor(new Color(8, 6, 6, flourish ? 195 : 170));
        int[][] halo = {{-2, 1}, {2, 1}, {0, 2}, {-1, -1}, {1, -1}, {0, 1}};
        for (int[] o : halo) {
            drawTracked(g, font, safe, startX + o[0], baseY + o[1], tracking);
        }

        // Main letter fill
        g.setColor(new Color(colorArgb, true));
        drawTracked(g, font, safe, startX, baseY, tracking);

        // Optional subtle side flourish lines for floating title-screen hover
        if (flourish) {
            int cy = texH / 2 + 1;
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.72f));
            g.setColor(new Color(0xFFE3C89E, true));
            int leftEnd = Math.max(6, (int) startX - 8);
            int rightStart = Math.min(texW - 6, (int) (startX + textW) + 8);
            g.fillRect(Math.max(4, leftEnd - 12), cy, 10, 2);
            g.fillRect(rightStart + 2, cy, 10, 2);
        }
        g.dispose();

        DynamicTexture dt = new DynamicTexture(texW, texH, false);
        dt.setFilter(true, false); // Smooth GL_LINEAR
        var nativeImg = dt.getPixels();
        if (nativeImg != null) {
            for (int y = 0; y < texH; y++) {
                for (int x = 0; x < texW; x++) {
                    int p = img.getRGB(x, y);
                    int abgr = (p & 0xFF00FF00) | ((p & 0xFF) << 16) | ((p >> 16) & 0xFF);
                    nativeImg.setPixelRGBA(x, y, abgr);
                }
            }
            dt.upload();
        }
        ResourceLocation id = Minecraft.getInstance().getTextureManager().register("toe_menu_lbl_" + (nextSeq++), dt);
        Sprite sp = new Sprite(id, texW, texH, Math.round(texW / (float) supersample), Math.round(texH / (float) supersample));
        CACHE.put(key, new CachedEntry(dt, sp));
        evictIfNeeded();
        return sp;
    }

    private static void evictIfNeeded() {
        while (CACHE.size() > MAX_ENTRIES) {
            Iterator<Map.Entry<String, CachedEntry>> it = CACHE.entrySet().iterator();
            if (it.hasNext()) {
                it.next().getValue().tex.close();
                it.remove();
            }
        }
    }

    public static void releaseAll() {
        if (CACHE.isEmpty()) return;
        for (var e : CACHE.values()) {
            e.tex.close();
        }
        CACHE.clear();
    }

    private static float measureTracked(Graphics2D g, Font f, String s, float tracking) {
        var fm = g.getFontMetrics(f);
        float total = 0;
        for (int i = 0; i < s.length(); i++) {
            total += fm.charWidth(s.charAt(i));
            if (i + 1 < s.length()) total += tracking;
        }
        return total;
    }

    private static void drawTracked(Graphics2D g, Font f, String s, float x, float y, float tracking) {
        g.setFont(f);
        var fm = g.getFontMetrics(f);
        float cx = x;
        for (int i = 0; i < s.length(); i++) {
            g.drawString(String.valueOf(s.charAt(i)), cx, y);
            cx += fm.charWidth(s.charAt(i)) + tracking;
        }
    }
}
