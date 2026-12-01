package com.towerofentropy.client.ui;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;

final class HudData {
    LocalPlayer player;
    float health, maxHealth, absorption;
    int food, air, maxAir;
    boolean showAir, showFood;
    int healthColor;
    ClassResource classResource;

    void read(LocalPlayer player) {
        this.player = player;
        classResource = ClassResource.from(player);
        health = player.getHealth();
        maxHealth = player.getMaxHealth();
        absorption = player.getAbsorptionAmount();
        food = player.getFoodData().getFoodLevel();
        air = player.getAirSupply();
        maxAir = player.getMaxAirSupply();
        showAir = player.isEyeInFluidType(net.minecraftforge.common.ForgeMod.WATER_TYPE.get()) || air < maxAir;
        var mount = player.getVehicle();
        showFood = mount == null || !mount.showVehicleHealth();
        healthColor = player.hasEffect(MobEffects.POISON) ? ArcaneTheme.POISON
                : player.hasEffect(MobEffects.WITHER) ? ArcaneTheme.WITHER
                : player.isFullyFrozen() ? ArcaneTheme.FROST : ArcaneTheme.RUBY;
    }

    float healthFraction() {
        return fraction(health, maxHealth);
    }

    static float fraction(float value, float max) {
        return max > 0 ? Mth.clamp(value / max, 0, 1) : 0;
    }
}
