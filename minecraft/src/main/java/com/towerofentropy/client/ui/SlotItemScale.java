package com.towerofentropy.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

public final class SlotItemScale {
    public static void begin(AbstractContainerScreen<?> screen, GuiGraphics gui, Slot slot) {
        if (!(screen instanceof ArcaneInventory)) return;
        gui.pose().pushPose();
        shrink(gui, slot.x, slot.y);
    }

    public static void end(AbstractContainerScreen<?> screen, GuiGraphics gui) {
        if (screen instanceof ArcaneInventory) gui.pose().popPose();
    }

    static void shrink(GuiGraphics gui, int x, int y) {
        gui.pose().translate(x + 8, y + 8, 0);
        gui.pose().scale(.78f, .78f, 1);
        gui.pose().translate(-x - 8, -y - 8, 0);
    }

    private SlotItemScale() {}
}
