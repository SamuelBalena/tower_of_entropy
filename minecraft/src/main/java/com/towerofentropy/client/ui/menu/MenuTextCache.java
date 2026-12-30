package com.towerofentropy.client.ui.menu;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Lightweight DynamicTexture cache that renders localized title-screen menu labels
 * (supporting full PT-BR accents ã, ç, õ, é, ê, á, í, ó, ú) in the same tall condensed
 * horror/gothic serif family as the title logo, using smooth GL_LINEAR filtering.
 * Generated strictly on screen init / language change — zero per-frame allocation.
 */
public final class MenuTextCache {
    public record Sprite(ResourceLocation id, int texW, int texH, int drawW, int drawH) {}

    private static final Map<String, CachedEntry> CACHE = new HashMap<>();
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

    /** Returns (or renders once and caches) a 2x-supersampled GL_LINEAR transparent text sprite. */
    public static Sprite getOrCreate(String text, boolean hovered, int targetHeightPx) {
        String key = text + "|" + (hovered ? "H" : "N") + "|" + targetHeightPx;
        var existing = CACHE.get(key);
        if (existing != null) return existing.sprite;

        int supersample = 2;
        int texH = Math.max(24, targetHeightPx * supersample);
        Font font = new Font(fontFamily(), Font.PLAIN, Math.max(16, (int) (texH * 0.56f)))
                .deriveFont(AffineTransform.getScaleInstance(0.95, 1.06));
        float tracking = hovered ? 2.0f : 1.6f;

        BufferedImage probe = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        pg.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        float textW = measureTracked(pg, font, text, tracking);
        pg.dispose();

        int padX = hovered ? 28 : 18;
        int texW = Math.max(32, (int) Math.ceil(textW) + padX * 2);

        BufferedImage img = new BufferedImage(texW, texH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        float startX = (texW - textW) / 2.0f;
        var fm = g.getFontMetrics(font);
        float baseY = (texH + fm.getAscent() - fm.getDescent()) / 2.0f;

        // Soft dark halo behind letters so text remains crisp even near the bright orange campfire
        g.setColor(new Color(8, 6, 6, hovered ? 195 : 175));
        int[][] halo = {{-3, 1}, {3, 1}, {0, 3}, {-2, -1}, {2, -1}, {-1, 2}, {1, 2}, {0, 1}};
        for (int[] o : halo) {
            drawTracked(g, font, text, startX + o[0], baseY + o[1], tracking);
        }

        // Main letter fill: aged parchment-silver normal -> warm ivory on hover
        g.setColor(new Color(hovered ? 0xFFF5EBDC : 0xFFB8AEA0, true));
        drawTracked(g, font, text, startX, baseY, tracking);

        // Subtle ethereal thin flourish lines on sides when hovered (NO box, NO border!)
        if (hovered) {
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
        dt.setFilter(true, false); // Smooth GL_LINEAR for sharp gothic serifs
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
        ResourceLocation id = Minecraft.getInstance().getTextureManager().register("toe_menu_lbl_" + CACHE.size(), dt);
        Sprite sp = new Sprite(id, texW, texH, Math.round(texW / (float) supersample), Math.round(texH / (float) supersample));
        CACHE.put(key, new CachedEntry(dt, sp));
        return sp;
    }

    public static void releaseAll() {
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
