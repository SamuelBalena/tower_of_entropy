package com.towerofentropy.client.ui;

import net.minecraft.util.Mth;

final class HudMotion {
    private long time;
    private float health, trail, recovery, selection, criticalTime;
    private int playerId;
    private Object world;

    void update(HudData data, long now, float strength, boolean paused) {
        float target = data.healthFraction();
        float slot = data.player.getInventory().selected;
        if (world != data.player.level() || playerId != data.player.getId() || time == 0
                || now - time > 500_000_000L || strength == 0 || target <= 0 || health <= 0) {
            world = data.player.level();
            playerId = data.player.getId();
            health = trail = target;
            recovery = 0;
            criticalTime = 0;
            selection = slot;
        } else if (!paused) {
            float dt = Math.min(.08f, (now - time) * 1e-9f);
            if (target > health) recovery = 1;
            if (target < health) trail = Math.max(trail, health);
            health = target;
            trail = approach(trail, target, dt, .28f * strength);
            selection = approach(selection, slot, dt, .065f * strength);
            recovery = Math.max(0, recovery - dt * 2);
            criticalTime = target <= ArcaneTheme.CRITICAL_THRESHOLD
                    ? (criticalTime + dt * strength) % 1.8f : 0;
        }
        time = now;
    }

    void reset() {
        time = 0;
        world = null;
    }

    float trail() { return trail; }
    float recovery() { return recovery; }
    float selection() { return selection; }

    int criticalGlow() {
        if (criticalTime == 0) return 0;
        return Math.round(26 + 36 * (1 - Mth.cos(criticalTime * Mth.TWO_PI / 1.8f)) * .5f);
    }

    private static float approach(float value, float target, float dt, float duration) {
        return Mth.lerp((float) -Math.expm1(-dt / duration), value, target);
    }
}
