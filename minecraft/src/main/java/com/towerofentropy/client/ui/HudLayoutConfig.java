package com.towerofentropy.client.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Persistent client-side HUD layout configuration (pure Java, headless-testable).
 * Stores anchor-relative offsets, scales, opacities, and bar display toggles in JSON.
 */
public final class HudLayoutConfig {
    public static final float MIN_SCALE = 0.50f;
    public static final float MAX_SCALE = 1.50f;
    public static final float MIN_OPACITY = 0.30f;
    public static final float MAX_OPACITY = 1.00f;
    public static final int MAX_OFFSET = 2000;

    public static final class ElementLayout {
        public float offsetX;
        public float offsetY;
        public float scale;
        public float opacity;

        public ElementLayout(float offsetX, float offsetY, float scale, float opacity) {
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.scale = scale;
            this.opacity = opacity;
            clampSelf();
        }

        public ElementLayout copy() {
            return new ElementLayout(offsetX, offsetY, scale, opacity);
        }

        public void clampSelf() {
            offsetX = clampFloat(offsetX, -MAX_OFFSET, MAX_OFFSET);
            offsetY = clampFloat(offsetY, -MAX_OFFSET, MAX_OFFSET);
            scale = clampFloat(scale, MIN_SCALE, MAX_SCALE);
            opacity = clampFloat(opacity, MIN_OPACITY, MAX_OPACITY);
        }
    }

    public ElementLayout status = defaultStatus();
    public ElementLayout hotbar = defaultHotbar();
    public ElementLayout minimap = defaultMinimap();

    public boolean showHealthNumbers = true;
    public boolean showFoodNumbers = true;
    public boolean showResourceNumbers = true;
    public boolean showBarFrame = true;
    public boolean animateBars = true;

    private static HudLayoutConfig active;
    private static HudLayoutConfig previewDraft;
    private static Path configPath;

    public static ElementLayout defaultStatus() {
        return new ElementLayout(0f, 0f, 1.00f, 1.00f);
    }

    public static ElementLayout defaultHotbar() {
        return new ElementLayout(0f, 0f, 1.00f, 1.00f);
    }

    public static ElementLayout defaultMinimap() {
        return new ElementLayout(0f, 0f, 1.00f, 1.00f);
    }

    public static HudLayoutConfig defaults() {
        return new HudLayoutConfig();
    }

    public HudLayoutConfig copy() {
        HudLayoutConfig c = new HudLayoutConfig();
        c.status = status.copy();
        c.hotbar = hotbar.copy();
        c.minimap = minimap.copy();
        c.showHealthNumbers = showHealthNumbers;
        c.showFoodNumbers = showFoodNumbers;
        c.showResourceNumbers = showResourceNumbers;
        c.showBarFrame = showBarFrame;
        c.animateBars = animateBars;
        return c;
    }

    public void clampAll() {
        if (status == null) status = defaultStatus();
        if (hotbar == null) hotbar = defaultHotbar();
        if (minimap == null) minimap = defaultMinimap();
        status.clampSelf();
        hotbar.clampSelf();
        minimap.clampSelf();
    }

    public static HudLayoutConfig current() {
        if (previewDraft != null) return previewDraft;
        if (active == null) {
            active = loadFromDisk(resolveConfigPath());
        }
        return active;
    }

    public static HudLayoutConfig saved() {
        if (active == null) {
            active = loadFromDisk(resolveConfigPath());
        }
        return active;
    }

    public static void setPreviewDraft(HudLayoutConfig draft) {
        previewDraft = draft;
    }

    public static void applyAndSave(HudLayoutConfig updated) {
        updated.clampAll();
        active = updated.copy();
        previewDraft = null;
        saveToDisk(resolveConfigPath(), active);
    }

    private static Path resolveConfigPath() {
        if (configPath == null) {
            try {
                Class<?> cls = Class.forName("net.minecraftforge.fml.loading.FMLPaths");
                Object cfgDirEnum = cls.getField("CONFIGDIR").get(null);
                Path dir = (Path) cfgDirEnum.getClass().getMethod("get").invoke(cfgDirEnum);
                configPath = dir.resolve("towerofentropy_hud.json");
            } catch (Throwable ignored) {
                configPath = Path.of("config", "towerofentropy_hud.json");
            }
        }
        return configPath;
    }

    /** Clamps a positioned element's top-left corner so it can never leave the visible screen. */
    public static float clampScreenX(float x, float elementWidth, int screenWidth) {
        float maxX = Math.max(0f, screenWidth - elementWidth);
        return clampFloat(x, 0f, maxX);
    }

    public static float clampScreenY(float y, float elementHeight, int screenHeight) {
        float maxY = Math.max(0f, screenHeight - elementHeight);
        return clampFloat(y, 0f, maxY);
    }

    public static float clampFloat(float v, float min, float max) {
        if (Float.isNaN(v) || Float.isInfinite(v)) return min;
        return Math.max(min, Math.min(max, v));
    }

    public String toJson() {
        clampAll();
        return String.format(Locale.ROOT,
                "{\n" +
                "  \"status\": {\"offsetX\": %.2f, \"offsetY\": %.2f, \"scale\": %.2f, \"opacity\": %.2f},\n" +
                "  \"hotbar\": {\"offsetX\": %.2f, \"offsetY\": %.2f, \"scale\": %.2f, \"opacity\": %.2f},\n" +
                "  \"minimap\": {\"offsetX\": %.2f, \"offsetY\": %.2f, \"scale\": %.2f, \"opacity\": %.2f},\n" +
                "  \"showHealthNumbers\": %s,\n" +
                "  \"showFoodNumbers\": %s,\n" +
                "  \"showResourceNumbers\": %s,\n" +
                "  \"showBarFrame\": %s,\n" +
                "  \"animateBars\": %s\n" +
                "}\n",
                status.offsetX, status.offsetY, status.scale, status.opacity,
                hotbar.offsetX, hotbar.offsetY, hotbar.scale, hotbar.opacity,
                minimap.offsetX, minimap.offsetY, minimap.scale, minimap.opacity,
                showHealthNumbers, showFoodNumbers, showResourceNumbers, showBarFrame, animateBars);
    }

    public static HudLayoutConfig fromJson(String json) {
        HudLayoutConfig cfg = defaults();
        if (json == null || json.isBlank()) return cfg;
        cfg.status = parseElement(json, "status", defaultStatus());
        cfg.hotbar = parseElement(json, "hotbar", defaultHotbar());
        cfg.minimap = parseElement(json, "minimap", defaultMinimap());
        cfg.showHealthNumbers = parseBool(json, "showHealthNumbers", true);
        cfg.showFoodNumbers = parseBool(json, "showFoodNumbers", true);
        cfg.showResourceNumbers = parseBool(json, "showResourceNumbers", true);
        cfg.showBarFrame = parseBool(json, "showBarFrame", true);
        cfg.animateBars = parseBool(json, "animateBars", true);
        cfg.clampAll();
        return cfg;
    }

    private static ElementLayout parseElement(String json, String key, ElementLayout fallback) {
        Pattern block = Pattern.compile("\"" + key + "\"\\s*:\\s*\\{([^}]*)\\}");
        Matcher m = block.matcher(json);
        if (!m.find()) return fallback;
        String body = m.group(1);
        return new ElementLayout(
                parseFloat(body, "offsetX", fallback.offsetX),
                parseFloat(body, "offsetY", fallback.offsetY),
                parseFloat(body, "scale", fallback.scale),
                parseFloat(body, "opacity", fallback.opacity));
    }

    private static float parseFloat(String body, String field, float fallback) {
        Matcher m = Pattern.compile("\"" + field + "\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?)").matcher(body);
        if (!m.find()) return fallback;
        try {
            return Float.parseFloat(m.group(1));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean parseBool(String json, String field, boolean fallback) {
        Matcher m = Pattern.compile("\"" + field + "\"\\s*:\\s*(true|false)").matcher(json);
        if (!m.find()) return fallback;
        return Boolean.parseBoolean(m.group(1));
    }

    public static HudLayoutConfig loadFromDisk(Path path) {
        try {
            if (Files.isRegularFile(path)) {
                return fromJson(Files.readString(path, StandardCharsets.UTF_8));
            }
        } catch (IOException ignored) {
        }
        return defaults();
    }

    public static void saveToDisk(Path path, HudLayoutConfig cfg) {
        try {
            if (path.getParent() != null) Files.createDirectories(path.getParent());
            Files.writeString(path, cfg.toJson(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
}
