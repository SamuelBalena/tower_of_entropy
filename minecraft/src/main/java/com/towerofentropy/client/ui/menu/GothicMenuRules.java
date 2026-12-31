package com.towerofentropy.client.ui.menu;

import java.util.Set;

/**
 * Pure-Java layout and eligibility rules for the Gothic Riveted Iron UI theme.
 * Zero Minecraft/LWJGL dependencies so it can be unit-tested headless.
 */
public final class GothicMenuRules {
    // Measured normalized inner dark rectangle (#141418) inside pause_menu_frame.png (2048x2048)
    public static final float INNER_LEFT_NORM = 311f / 2048f;   // 0.152
    public static final float INNER_RIGHT_NORM = 1736f / 2048f; // 0.848
    public static final float INNER_TOP_NORM = 441f / 2048f;    // 0.215
    public static final float INNER_BOTTOM_NORM = 1617f / 2048f;// 0.790

    // Minimum screen clearance required around a panel to render 1:1 cropped gargoyles/crest/chains
    public static final int GARGOYLE_SIDE_CLEARANCE = 42;
    public static final int GARGOYLE_TOP_CLEARANCE = 24;
    public static final int GARGOYLE_BOTTOM_CLEARANCE = 38; // keeps chains/diamond above hotbar

    private static final Set<String> GARGOYLE_ELIGIBLE_SCREENS = Set.of(
            "OptionsScreen",
            "SoundOptionsScreen",
            "SkinCustomizationScreen",
            "MouseSettingsScreen",
            "ChatOptionsScreen",
            "AccessibilityOptionsScreen",
            "OnlineOptionsScreen",
            "ShareToLanScreen",
            "ConfirmScreen",
            "ControlsScreen"
    );

    private static final Set<String> CLEAN_FRAME_ONLY_SCREENS = Set.of(
            "AdvancementsScreen",
            "StatsScreen",
            "KeyBindsScreen",
            "LanguageSelectScreen",
            "PackSelectionScreen",
            "VideoSettingsScreen",
            "HudConfigScreen"
    );

    public record PauseFrameLayout(int frameX, int frameY, int frameSize,
                                   int innerX, int innerY, int innerW, int innerH) {}

    private GothicMenuRules() {}

    /**
     * Computes the centered square draw box for pause_menu_frame.png and its usable inner #141417 rect,
     * guaranteeing the bottom chains & diamond remain safely above the hotbar across resolutions.
     */
    public static PauseFrameLayout computePauseLayout(int screenW, int screenH) {
        int hotbarSafeBottom = Math.max(120, screenH - 36);
        int maxH = Math.max(116, hotbarSafeBottom - 6);
        int maxW = Math.max(116, screenW - 12);
        int frameSize = Math.min(248, Math.min(maxW, maxH));
        int frameX = (screenW - frameSize) / 2;
        // Center on the real screen vertical midpoint; only nudge upward if bottom chains would touch hotbarSafeBottom
        int centeredY = (screenH - frameSize) / 2;
        int frameY = Math.max(4, Math.min(centeredY, hotbarSafeBottom - frameSize));

        int innerX = frameX + Math.round(frameSize * INNER_LEFT_NORM);
        int innerY = frameY + Math.round(frameSize * INNER_TOP_NORM);
        int innerW = Math.round(frameSize * (INNER_RIGHT_NORM - INNER_LEFT_NORM));
        int innerH = Math.round(frameSize * (INNER_BOTTOM_NORM - INNER_TOP_NORM));
        return new PauseFrameLayout(frameX, frameY, frameSize, innerX, innerY, innerW, innerH);
    }

    /**
     * Returns true only when there is enough space around the panel for 1:1 cropped gargoyles,
     * top crest, and bottom chains/diamond without clipping screen edges or overlapping the hotbar.
     */
    public static boolean hasSpaceForGargoyles(int panelX, int panelY, int panelW, int panelH,
                                               int screenW, int screenH) {
        if (panelW <= 0 || panelH <= 0 || screenW <= 0 || screenH <= 0) return false;
        int leftMargin = panelX;
        int rightMargin = screenW - (panelX + panelW);
        int topMargin = panelY;
        int bottomMargin = screenH - (panelY + panelH);
        return leftMargin >= GARGOYLE_SIDE_CLEARANCE
                && rightMargin >= GARGOYLE_SIDE_CLEARANCE
                && topMargin >= GARGOYLE_TOP_CLEARANCE
                && bottomMargin >= GARGOYLE_BOTTOM_CLEARANCE;
    }

    /** Returns true if a screen simple class name is a styled vanilla/mod menu (never containers/inventories). */
    public static boolean isStyledMenuClassName(String simpleName, boolean isContainerScreen) {
        if (isContainerScreen || simpleName == null) return false;
        return simpleName.equals("TowerPauseScreen")
                || GARGOYLE_ELIGIBLE_SCREENS.contains(simpleName)
                || CLEAN_FRAME_ONLY_SCREENS.contains(simpleName);
    }

    /** Returns true if this menu screen is allowed to display adaptive gargoyles when space permits. */
    public static boolean allowsGargoylesByClassName(String simpleName, boolean isContainerScreen) {
        if (isContainerScreen || simpleName == null) return false;
        return GARGOYLE_ELIGIBLE_SCREENS.contains(simpleName);
    }
}
