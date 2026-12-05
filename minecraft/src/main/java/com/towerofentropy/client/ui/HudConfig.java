package com.towerofentropy.client.ui;

import net.minecraftforge.common.ForgeConfigSpec;

public final class HudConfig {
    public static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.BooleanValue ENABLED, NUMBERS, KEYS, REDUCED;
    static final ForgeConfigSpec.DoubleValue SCALE, OPACITY, MOTION, ORNAMENT;
    static final ForgeConfigSpec.BooleanValue COMPASS, MINIMAP, TOOLTIPS;
    static final ForgeConfigSpec.DoubleValue MAP_SCALE, COMPASS_SCALE;
    static final ForgeConfigSpec.IntValue MAP_ZOOM, LEGACY_MAP_STEP;
    static final ForgeConfigSpec.BooleanValue MOB_BARS, RADAR, RADAR_HOSTILE, RADAR_PASSIVE, RADAR_NEUTRAL;
    static final ForgeConfigSpec.IntValue MOB_BAR_RANGE, RADAR_RADIUS, RADAR_HEIGHT, RADAR_SIZE, RADAR_PERIOD;
    static final ForgeConfigSpec.BooleanValue DAMAGE_NUMBERS, REGION_TITLES;
    static final ForgeConfigSpec.BooleanValue CONTEXT_MUSIC;
    static final ForgeConfigSpec.IntValue DAMAGE_TICKS;
    static final ForgeConfigSpec.DoubleValue DAMAGE_SCALE;
    static final ForgeConfigSpec.BooleanValue IMMERSIVE, DYNAMIC_BARS, DYNAMIC_HOTBAR, WORLD_POINTS, POINT_NAMES, POINT_DISTANCE;
    static final ForgeConfigSpec.IntValue IDLE_SECONDS, FADE_MS, WORLD_POINT_RANGE;
    static final ForgeConfigSpec.DoubleValue CRITICAL, BEAM_OPACITY;
    static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> HIDDEN_POINTS;
    static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> HIDDEN_BEAMS;

    static {
        var builder = new ForgeConfigSpec.Builder();
        ENABLED = builder.define("enabled", true);
        SCALE = builder.defineInRange("scale", 1.0, 0.75, 1.35);
        OPACITY = builder.defineInRange("opacity", 1.0, 0.55, 1.0);
        NUMBERS = builder.define("resourceNumbers", true);
        KEYS = builder.define("slotKeys", false);
        MOTION = builder.defineInRange("animation", 1.0, 0.0, 1.0);
        ORNAMENT = builder.defineInRange("ornament", 1.0, 0.0, 1.0);
        REDUCED = builder.define("reducedEffects", false);
        COMPASS = builder.define("compass", true);
        MINIMAP = builder.define("minimap", true);
        TOOLTIPS = builder.define("themedTooltips", true);
        MAP_SCALE = builder.defineInRange("minimapScale", 1.0, 0.6, 1.3);
        COMPASS_SCALE = builder.defineInRange("compassScale", 1.0, 0.6, 1.3);
        MAP_ZOOM = builder.defineInRange("minimapZoomLevel", -1, -1, 4);
        LEGACY_MAP_STEP = builder.defineInRange("minimapBlocksPerPixel",1,1,4);
        MOB_BARS = builder.define("mobHealthBars",true);
        MOB_BAR_RANGE = builder.defineInRange("mobHealthBarRange",40,4,64);
        REGION_TITLES = builder.define("regionTitles",true);
        CONTEXT_MUSIC = builder.define("contextualMusic",true);
        builder.push("damageNumbers");
        DAMAGE_NUMBERS = builder.define("enabled",true);
        DAMAGE_TICKS = builder.defineInRange("durationTicks",20,8,60);
        DAMAGE_SCALE = builder.defineInRange("scale",1.0,.65,1.85);
        builder.pop();
        builder.push("entityRadar");
        RADAR = builder.define("enabled",true);
        RADAR_RADIUS = builder.defineInRange("horizontalRange",64,4,128);
        RADAR_HEIGHT = builder.defineInRange("verticalRange",5,0,64);
        RADAR_SIZE = builder.defineInRange("iconSize",8,5,12);
        RADAR_PERIOD = builder.defineInRange("updateTicks",5,1,40);
        RADAR_HOSTILE = builder.define("hostile",true);
        RADAR_PASSIVE = builder.define("passive",true);
        RADAR_NEUTRAL = builder.define("neutral",true);
        builder.pop();
        IMMERSIVE = builder.define("immersiveHud",false);
        DYNAMIC_BARS = builder.define("dynamicResourceBars",true);
        DYNAMIC_HOTBAR = builder.define("dynamicHotbar",true);
        IDLE_SECONDS = builder.defineInRange("immersiveHudIdleSeconds",8,1,120);
        FADE_MS = builder.defineInRange("immersiveHudFadeMilliseconds",375,0,2000);
        CRITICAL = builder.defineInRange("immersiveCriticalFraction",.30,0,1);
        WORLD_POINTS = builder.define("worldWaypointMarkers",true);
        POINT_NAMES = builder.define("worldWaypointNames",true);
        POINT_DISTANCE = builder.define("worldWaypointDistance",true);
        WORLD_POINT_RANGE = builder.defineInRange("worldWaypointRange",4096,32,30000);
        BEAM_OPACITY = builder.defineInRange("worldWaypointBeamOpacity",.38,0,1);
        HIDDEN_POINTS = builder.defineListAllowEmpty("hiddenWorldWaypoints",java.util.List::of,
                value -> value instanceof String id && id.length()==36);
        HIDDEN_BEAMS = builder.defineListAllowEmpty("hiddenWaypointBeams",java.util.List::of,
                value -> value instanceof String id && id.length()==36);
        SPEC = builder.build();
    }

    static int zoom() {
        if(MAP_ZOOM.get()>=0) return MAP_ZOOM.get();
        return switch(LEGACY_MAP_STEP.get()) { case 1 -> 1; case 4 -> 3; default -> 2; };
    }

    private HudConfig() {}
}
