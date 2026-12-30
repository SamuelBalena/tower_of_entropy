package com.towerofentropy.client;

/**
 * Client-side toggles and tuning knobs for the soft player upgrade
 * (256x256 UV-isolated soft skin, per-skin GL_LINEAR filtering, beveled cube geometry,
 * and smooth client-side idle/turn/crouch animation transitions).
 */
public final class ToeSoftPlayerConfig {
    public static boolean ENABLE_SOFT_SKIN = false;
    public static boolean ENABLE_SKIN_LINEAR_FILTER = false;
    public static boolean ENABLE_BEVELED_BODY = true;
    public static float BEVEL_SIZE = 0.24f;
    public static boolean ENABLE_SMOOTH_ANIM = true;
    public static float ANIM_SMOOTH_STRENGTH = 1.0f;

    private ToeSoftPlayerConfig() {}
}
