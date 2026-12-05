package com.towerofentropy.client;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

public final class HostileDamageOverlay {
    private HostileDamageOverlay() {}

    /** The vanilla hurt interval is synchronized by damage, independently of attack animation. */
    public static int apply(int vanilla, LivingEntity entity, float white) {
        if (!(entity instanceof Enemy)) return vanilla;
        boolean flash=entity.hurtTime>0 && entity.hurtDuration-entity.hurtTime<3;
        return OverlayTexture.pack(OverlayTexture.u(white),OverlayTexture.v(flash));
    }
}
