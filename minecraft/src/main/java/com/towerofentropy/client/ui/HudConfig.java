package com.towerofentropy.client.ui;

import net.minecraftforge.common.ForgeConfigSpec;

public final class HudConfig {
    public static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.BooleanValue ENABLED, NUMBERS, KEYS, REDUCED;
    static final ForgeConfigSpec.DoubleValue SCALE, OPACITY, MOTION, ORNAMENT;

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
        SPEC = builder.build();
    }

    private HudConfig() {}
}
