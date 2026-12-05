package com.towerofentropy.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class ArcaneSkin {
    enum Sprite {
        INVENTORY_RAIL(1042,598), PORTRAIT_RAIL(180,283), CHARACTER_LANDSCAPE(226,94), CHARACTER_HEADER(270,65),
        SLOT(54,55), SELECTED(60,60), HOTBAR_RAIL(405,85), COMPASS_FINIAL(35,37),
        COMPASS_FINIAL_RIGHT(35,37), COMPASS_RAIL(647,43), MAP_RAIL(240,222), CARDINAL_RAIL(40,36),
        COMPASS_CENTER(19,20), MAP_ARROW(29,29), CRAFT_ARROW(33,38),
        STAT_HEALTH(34,33), STAT_ARMOR(34,34), STAT_LEVEL(34,35), STAT_XP(34,34), HUNGER(40,35),
        SWORD(47,45), SHIELD(47,45), BACKPACK(47,45), PICKAXE(47,45), AXE(47,45),
        SHOVEL(47,45), WINGS(54,48), HOE(47,45);

        private final ResourceLocation asset;
        private final int width, height;

        Sprite(int width, int height) {
            this.width = width;
            this.height = height;
            asset = new ResourceLocation("towerofentropy",
                    "textures/gui/reference/" + name().toLowerCase(java.util.Locale.ROOT) + ".png");
        }

        void draw(GuiGraphics gui, int x, int y, int w, int h) {
            switch (this) {
                case INVENTORY_RAIL, PORTRAIT_RAIL, CHARACTER_HEADER, HOTBAR_RAIL, MAP_RAIL, CARDINAL_RAIL ->
                        ArcaneGraphics.surface(gui, x, y, w, h, BACKGROUND, OUTER_EDGE, 1);
                case SLOT -> ArcaneGraphics.surface(gui, x, y, w, h, SLOT_FILL, INNER_EDGE, 1);
                case SELECTED -> ArcaneGraphics.surface(gui, x, y, w, h, PANEL, SELECTION, 1);
                case COMPASS_RAIL -> ArcaneGraphics.surface(gui, x, y, w, h, BACKGROUND, INNER_EDGE, 1);
                case COMPASS_FINIAL, COMPASS_FINIAL_RIGHT -> { }
                default -> gui.blit(asset, x, y, w, h, 0, 0, width, height, width, height);
            }
        }
    }

    static void inset(GuiGraphics gui, int x, int y, int w, int h) {
        ArcaneGraphics.surface(gui, x, y, w, h, SLOT_FILL, INNER_EDGE, 1);
    }

    static void centerText(GuiGraphics gui,net.minecraft.client.gui.Font font,Component text,int x,int y,int color) {
        gui.drawString(font,text,x-font.width(text)/2,y,color,false);
    }

    private ArcaneSkin() {}
}
