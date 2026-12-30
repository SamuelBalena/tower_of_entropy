package com.towerofentropy.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

/**
 * Lightweight client-side animation smoothing controller:
 * - Subtle idle breathing (torso/shoulder micro-lift)
 * - Exponentially damped body-yaw inertia when turning
 * - Smooth crouch & movement acceleration/deceleration transitions
 * - Automatically yields during active combat swings, rolls, or external action clips.
 */
public final class SmoothPlayerAnim {
    public record MotionOffset(float yaw, float breathY, float leanPitchDeg) {}

    private static final class State {
        double lastSec = Double.NaN;
        float smoothYaw;
        float smoothCrouch;
        float smoothSpeed;
        float prevSpeed;
        boolean initialized;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private SmoothPlayerAnim() {}

    public static MotionOffset sample(AbstractClientPlayer player, float targetYaw, double timeSec, boolean combatBusy) {
        if (!ToeSoftPlayerConfig.ENABLE_SMOOTH_ANIM || ToeSoftPlayerConfig.ANIM_SMOOTH_STRENGTH <= 0.001f) {
            return new MotionOffset(targetYaw, 0f, 0f);
        }
        State st = STATES.computeIfAbsent(player.getUUID(), k -> new State());
        float strength = Mth.clamp(ToeSoftPlayerConfig.ANIM_SMOOTH_STRENGTH, 0f, 1.5f);

        float dt = Double.isFinite(st.lastSec) ? (float) Math.max(0.0, Math.min(0.10, timeSec - st.lastSec)) : 0.016f;
        st.lastSec = timeSec;

        float horizSpeed = (float) Math.hypot(player.getX() - player.xo, player.getZ() - player.zo);
        float targetCrouch = player.isCrouching() ? 1.0f : 0.0f;

        if (!st.initialized) {
            st.smoothYaw = targetYaw;
            st.smoothCrouch = targetCrouch;
            st.smoothSpeed = horizSpeed;
            st.prevSpeed = horizSpeed;
            st.initialized = true;
        }

        // Exponentially damped rotation inertia (instant snap during combat/roll)
        float yawRate = combatBusy ? 30.0f : (11.0f / Math.max(0.5f, strength));
        float yawAlpha = 1.0f - (float) Math.exp(-yawRate * dt);
        float yawDelta = Mth.wrapDegrees(targetYaw - st.smoothYaw);
        st.smoothYaw += yawDelta * yawAlpha;

        // Smooth crouch & speed transitions
        float moveAlpha = 1.0f - (float) Math.exp(-10.0f * dt);
        st.smoothCrouch += (targetCrouch - st.smoothCrouch) * moveAlpha;
        st.prevSpeed = st.smoothSpeed;
        st.smoothSpeed += (horizSpeed - st.smoothSpeed) * moveAlpha;

        if (combatBusy || player.swingTime > 0) {
            return new MotionOffset(targetYaw, 0f, 0f);
        }

        // Subtle idle breathing (~0.016 block lift, attenuated while moving)
        float idleWeight = 1.0f - Mth.clamp(st.smoothSpeed * 18.0f, 0f, 1f);
        float breathY = (float) Math.sin(timeSec * 2.15) * 0.014f * idleWeight * strength;

        // Subtle acceleration/deceleration & crouch lean follow-through
        float accel = Mth.clamp((st.smoothSpeed - st.prevSpeed) * 28.0f, -1.5f, 1.5f);
        float leanPitchDeg = (accel * 2.2f + st.smoothCrouch * 1.4f) * strength;

        return new MotionOffset(st.smoothYaw, breathY, leanPitchDeg);
    }
}
