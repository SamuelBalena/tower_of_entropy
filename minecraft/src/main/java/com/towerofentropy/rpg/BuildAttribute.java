package com.towerofentropy.rpg;

import java.util.Locale;
import net.minecraft.nbt.CompoundTag;

public enum BuildAttribute {
    VIGOR(100, 35), POWER(100, .01), VITALITY(60, .005), PRECISION(60, .005),
    FEROCITY(50, .02), AGILITY(50, .003), CAPACITY(100, 2), RECOVERY(50, .01);

    final int defaultCap;
    final double defaultEffect;

    BuildAttribute(int defaultCap, double defaultEffect) {
        this.defaultCap = defaultCap;
        this.defaultEffect = defaultEffect;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    int cap() {
        return RpgConfig.BUILD_CAPS.get(this).get();
    }

    double effect(CompoundTag data) {
        int allocated = Math.min(cap(), Math.max(0, data.getInt(key())));
        return allocated * RpgConfig.BUILD_EFFECTS.get(this).get();
    }
}
