package com.towerofentropy.client.ui;

import com.mojang.blaze3d.vertex.PoseStack;

enum GuiAnchor {
    TOP_LEFT(0, 0), TOP_CENTER(.5f, 0), TOP_RIGHT(1, 0),
    LEFT(0, .5f), CENTER(.5f, .5f), RIGHT(1, .5f),
    BOTTOM_LEFT(0, 1), BOTTOM_CENTER(.5f, 1), BOTTOM_RIGHT(1, 1);

    private final float x, y;

    GuiAnchor(float x, float y) {
        this.x = x;
        this.y = y;
    }

    void place(PoseStack pose, int guiWidth, int guiHeight, float width, float height, float scale, int margin) {
        pose.translate(
                Math.round(margin + (guiWidth - margin * 2 - width * scale) * x),
                Math.round(margin + (guiHeight - margin * 2 - height * scale) * y), 0);
        pose.scale(scale, scale, 1);
    }
}
