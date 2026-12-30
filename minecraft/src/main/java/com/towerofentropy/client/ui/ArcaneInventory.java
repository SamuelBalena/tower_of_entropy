package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.towerofentropy.inventory.BackpackSlot;
import com.towerofentropy.inventory.ExtraStorage;
import com.towerofentropy.inventory.EquipmentSlots;
import com.towerofentropy.inventory.QuickSlots;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import static com.towerofentropy.client.ui.ArcaneSkin.Sprite.*;
import static com.towerofentropy.client.ui.ArcaneTheme.*;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class ArcaneInventory extends InventoryScreen {
    private static final int WIDTH = 348, HEIGHT = 194;
    private static final int WIDE_RECIPE_LAYOUT = 678;
    private static final Field SLOT_X = ObfuscationReflectionHelper.findField(Slot.class,"f_40220_");
    private static final Field SLOT_Y = ObfuscationReflectionHelper.findField(Slot.class,"f_40221_");
    private int[][] original;
    private int quickX, quickY;
    private float viewScale, originX, originY;

    private ArcaneInventory(Player player) {
        super(player);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
    }

    @SubscribeEvent
    public static void opening(ScreenEvent.Opening event) {
        var mc = Minecraft.getInstance();
        if (event.getNewScreen() != null && event.getNewScreen().getClass() == InventoryScreen.class
                && mc.player != null && mc.gameMode != null && !mc.gameMode.hasInfiniteItems()) {
            event.setNewScreen(new ArcaneInventory(mc.player));
        }
    }

    @SubscribeEvent
    public static void tooltipColor(RenderTooltipEvent.Color event) {
        if (HudConfig.TOOLTIPS.get()) {
            event.setBackgroundStart(ArcaneTheme.alpha(ArcaneTheme.BACKGROUND, .96f));
            event.setBackgroundEnd(ArcaneTheme.alpha(ArcaneTheme.DEEP, .96f));
            event.setBorderStart(ArcaneTheme.OUTER_EDGE);
            event.setBorderEnd(ArcaneTheme.INNER_EDGE);
        }
    }

    @Override
    protected void init() {
        font = ArcaneFont.get();
        super.init();
        com.towerofentropy.rpg.CharacterUiNetwork.requestStatus();
        // Remove vanilla green RecipeBook ImageButton completely from the Inventory tab
        var toRemove = new java.util.ArrayList<ImageButton>();
        for (var child : children()) {
            if (child instanceof ImageButton btn) toRemove.add(btn);
        }
        for (var btn : toRemove) removeWidget(btn);

        if (original == null) {
            original = new int[menu.slots.size()][2];
            for (Slot slot : menu.slots) {
                original[slot.index][0] = slot.x;
                original[slot.index][1] = slot.y;
            }
        }

        // Disable vanilla 2x2 crafting slots (0..4) while in Inventory tab (moved to Craft tab)
        for (int i = 0; i <= 4; i++) move(i, -10000, -10000);

        // Left column: 4 armor slots (5..8) cleanly inside left subpanel
        for (int i = 0; i < 4; i++) move(5 + i, 18, 22 + i * 22);

        // Left column bottom: 8 dedicated equipment & tool slots
        int[] special = {EquipmentSlots.WEAPON, EquipmentSlots.OFFHAND, BackpackSlot.INDEX, EquipmentSlots.WINGS,
                36 + QuickSlots.PICKAXE, 36 + QuickSlots.AXE, 9, 36 + QuickSlots.HOE};
        for (int i = 0; i < special.length; i++) move(special[i], 24 + (i % 4) * 26, 128 + (i / 4) * 24);

        // Right column: full main inventory grid (28 slots = 4 rows x 7 cols)
        for (int i = 0; i < 25; i++) storage(i, 10 + i);
        for (int id = ExtraStorage.FIRST_MENU_SLOT; id < EquipmentSlots.WINGS; id++) {
            storage(25 + id - ExtraStorage.FIRST_MENU_SLOT, id);
        }
        layout();
    }

    private void storage(int i, int id) {
        move(id, 168 + (i % 7) * 22, 30 + (i / 7) * 22);
    }

    public static int recipeThreshold(InventoryScreen screen) {
        return screen instanceof ArcaneInventory ? WIDE_RECIPE_LAYOUT : 379;
    }

    private void layout() {
        leftPos = (width - imageWidth) / 2;
        viewScale = Math.min(1.25f, Math.min(width * .622f / WIDTH, height * .61f / HEIGHT));
        originX = (width - width * viewScale) * .5f;
        originY = (height - height * viewScale) * .5f - height * .018f;
        // Hotbar (QuickSlots) neatly centered inside right column below main inventory
        quickX = 188;
        quickY = 136;
        for (int i = 0; i < QuickSlots.COUNT; i++) move(36 + i, quickX + i * 22, quickY);
    }

    private double logicalX(double x) { return (x-originX)/viewScale; }
    private double logicalY(double y) { return (y-originY)/viewScale; }

    /** Returns the visual screen-space rectangle {x, y, w, h} of a slot after ArcaneInventory's origin/scale transform. */
    public int[] getSlotScreenRect(Slot slot) {
        int x = Math.round(originX + (leftPos + slot.x) * viewScale);
        int y = Math.round(originY + (topPos + slot.y) * viewScale);
        int size = Math.round(16f * viewScale);
        return new int[]{x, y, size, size};
    }

    @Override
    public boolean mouseClicked(double x,double y,int button) {
        int tabLeft = Math.round(originX + leftPos * viewScale);
        int tabTop = Math.round(originY + topPos * viewScale);
        int tabW = Math.round(WIDTH * viewScale);
        if (CharacterTabs.handleClick(this, CharacterTabs.Tab.INVENTORY, tabLeft, tabTop, tabW, x, y, button)) return true;

        double panelX = logicalX(x) - leftPos, panelY = logicalY(y) - topPos;
        if (button == 0) {
            for (int i = 0; i < com.towerofentropy.inventory.AccessoryRules.COUNT; i++) {
                int ax = 116, ay = 22 + i * 22;
                if (panelX >= ax && panelX < ax + 18 && panelY >= ay && panelY < ay + 18) {
                    com.towerofentropy.rpg.CharacterUiNetwork.swapAccessory(i);
                    return true;
                }
            }
        }
        var backpack = menu.getSlot(BackpackSlot.INDEX);
        if (button == 1
                && isHovering(backpack.x, backpack.y, 16, 16, logicalX(x), logicalY(y))
                && BackpackSlot.functional(backpack.getItem())) {
            boolean attached = !BackpackSlot.lantern(backpack.getItem()).isEmpty();
            var carried = menu.getCarried();
            if (attached && carried.isEmpty()) {
                com.towerofentropy.rpg.RpgNetwork.toggleBackpackLantern();
                return true;
            }
        }
        return super.mouseClicked(logicalX(x), logicalY(y), button);
    }

    @Override public boolean mouseReleased(double x,double y,int button) {
        return super.mouseReleased(logicalX(x),logicalY(y),button);
    }

    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        return super.mouseDragged(logicalX(x),logicalY(y),button,dx/viewScale,dy/viewScale);
    }

    @Override public boolean mouseScrolled(double x,double y,double delta) {
        return super.mouseScrolled(logicalX(x),logicalY(y),delta);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && getRecipeBookComponent().isVisible()) {
            getRecipeBookComponent().toggleVisibility();
            layout();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics gui,int x,int y,float partialTick) {
        gui.fillGradient(0,0,width,height,ArcaneTheme.alpha(ArcaneTheme.DEEP, .2f),
                ArcaneTheme.alpha(ArcaneTheme.DEEP, .4f));
        var pose = gui.pose();
        pose.pushPose();
        try {
            pose.translate(originX,originY,0);
            pose.scale(viewScale,viewScale,1);
            super.render(gui,(int)logicalX(x),(int)logicalY(y),partialTick);
        } finally {
            pose.popPose();
        }
        int tabLeft = Math.round(originX + leftPos * viewScale);
        int tabTop = Math.round(originY + topPos * viewScale);
        int tabW = Math.round(WIDTH * viewScale);
        CharacterTabs.renderBar(gui, this, CharacterTabs.Tab.INVENTORY, tabLeft, tabTop, tabW, x, y);
    }

    @Override public void renderBackground(GuiGraphics gui) {}

    private void move(int id,int x,int y) {
        Slot slot = menu.getSlot(id);
        try {
            SLOT_X.setInt(slot,x);
            SLOT_Y.setInt(slot,y);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not place inventory slot "+id,e);
        }
    }

    @Override
    public void removed() {
        if (original != null) {
            for (int i=0;i<original.length;i++) move(i,original[i][0],original[i][1]);
            original = null;
        }
        super.removed();
    }

    @Override
    protected void renderBg(GuiGraphics gui,float partialTick,int mouseX,int mouseY) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        // Gothic dark-slate inventory panel with double forged-iron frame, corner brackets & top runic heraldry
        ArcaneGraphics.gothicPanel(gui, leftPos + 1, topPos + 1, WIDTH - 2, HEIGHT - 2, 1);

        // Left & right dark-slate subpanels separated by a forged-iron vertical divider
        ArcaneGraphics.surface(gui, leftPos + 10, topPos + 10, 136, 175, SLATE_DARK, IRON_DARK, 1);
        ArcaneGraphics.surface(gui, leftPos + 150, topPos + 10, 188, 175, SLATE_DARK, IRON_DARK, 1);
        // Central forged-iron vertical bar + diamond medallion
        gui.fill(leftPos + 147, topPos + 10, leftPos + 149, topPos + 185, IRON_MID);
        gui.fill(leftPos + 146, topPos + 96, leftPos + 150, topPos + 100, BRONZE_RIVET);
        gui.fill(leftPos + 147, topPos + 97, leftPos + 149, topPos + 99, SILVER_ACCENT);

        // Arched gothic stone & iron niche for the 3D player model
        ArcaneGraphics.gothicNiche(gui, leftPos + 44, topPos + 16, 64, 94, 1);
        line(gui, 18, 138, 118);
        line(gui, 160, 328, 124);
        var player = minecraft.player;
        int selected = player == null ? -1 : 36+player.getInventory().selected;
        for (Slot slot : menu.slots) {
            if (slot.index <= 4) continue; // Crafting 2x2 disabled on Inventory tab
            int x=leftPos+slot.x;
            int y=topPos+slot.y;
            int frame = switch (slot.index) {
                case 41, 45, BackpackSlot.INDEX, EquipmentSlots.WINGS -> 22;
                case 5, 6, 7, 8, 9, 42, 43, 44 -> 22;
                default -> 18;
            };
            int inset = (frame - 16) / 2;
            (slot.index==selected ? SELECTED : ArcaneSkin.Sprite.SLOT).draw(gui,x-inset,y-inset,frame,frame);
            ArcaneSkin.Sprite symbol = switch (slot.index) {
                case 41 -> SWORD;
                case 45 -> SHIELD;
                case BackpackSlot.INDEX -> BACKPACK;
                case EquipmentSlots.WINGS -> WINGS;
                case 42 -> PICKAXE;
                case 43 -> AXE;
                case 44 -> HOE;
                case 9 -> SHOVEL;
                default -> null;
            };
            if (symbol != null && !slot.hasItem()) symbol.draw(gui,x+1,y+1,14,14);
        }
        // 4 Accessory slots (Amulet, Ring 1, Ring 2, Belt) cleanly aligned to the right of the 3D portrait
        String[] accGlyphs = {"◈", "○", "○", "▬"};
        for (int i = 0; i < com.towerofentropy.inventory.AccessoryRules.COUNT; i++) {
            int ax = leftPos + 116, ay = topPos + 22 + i * 22;
            ArcaneSkin.Sprite.SLOT.draw(gui, ax, ay, 18, 18);
            var acc = CharacterUiClient.accessory(i);
            if (!acc.isEmpty()) {
                gui.renderItem(acc, ax + 1, ay + 1);
                gui.renderItemDecorations(font, acc, ax + 1, ay + 1);
            } else {
                ArcaneSkin.centerText(gui, font, Component.literal(accGlyphs[i]), ax + 9, ay + 5, MUTED);
            }
        }
        if (player != null) {
            renderEntityInInventoryFollowsMouse(gui,leftPos+76,topPos+102,30,
                    leftPos+76-mouseX,topPos+62-mouseY,player);
        }
    }

    private void line(GuiGraphics gui,int x,int end,int y) {
        gui.hLine(leftPos+x,leftPos+end,topPos+y,IRON_MID);
        int mid = leftPos + (x + end) / 2;
        gui.fill(mid - 2, topPos + y - 2, mid + 3, topPos + y + 3, IRON_DARK);
        gui.fill(mid - 1, topPos + y - 1, mid + 2, topPos + y + 2, BRONZE_RIVET);
        gui.fill(mid, topPos + y, mid + 1, topPos + y + 1, SILVER_ACCENT);
    }

    @Override
    protected void renderLabels(GuiGraphics gui,int mouseX,int mouseY) {
        heading(gui, Component.translatable("toe.tab.inventory"), 244, 15);
    }

    @Override public int getSlotColor(int index) { return 0; }

    @Override
    protected void renderTooltip(GuiGraphics gui,int x,int y) {
        super.renderTooltip(gui,x,y);
        if (!menu.getCarried().isEmpty() || hoveredSlot==null || hoveredSlot.hasItem()) return;
        String key = switch (hoveredSlot.index) {
            case 41 -> "weapon";
            case 42 -> "pickaxe";
            case 43 -> "axe";
            case 44 -> "hoe";
            case 9 -> "shovel";
            case 45 -> "shield";
            case BackpackSlot.INDEX -> "backpack";
            case EquipmentSlots.WINGS -> "wings";
            default -> null;
        };
        if (key == null) return;
        if (!HudConfig.TOOLTIPS.get()) {
            gui.renderTooltip(font,text(key),x,y);
            return;
        }
        var hint=text(key);
        int length=font.width(hint);
        int tx=Math.max(4,Math.min(x+12,width-length-12));
        int ty=Math.max(4,y-13);
        gui.pose().pushPose();
        try {
            gui.pose().translate(0,0,400);
            ArcaneSkin.inset(gui,tx-4,ty-3,length+8,15);
            gui.drawString(font,hint,tx,ty,IVORY,false);
        } finally {
            gui.pose().popPose();
        }
    }

    private void heading(GuiGraphics gui,Component text,int x,int y) {
        ArcaneSkin.centerText(gui,font,text,x,y,IVORY);
    }

    private void stat(GuiGraphics gui,ArcaneSkin.Sprite icon,String key,String value,int y) {
        icon.draw(gui,255,y,10,10);
        var label=text(key);
        var number=Component.literal(value);
        gui.drawString(font,label,268,y,IVORY,false);
        int w=font.width(number);
        float scale=Math.min(1,(331f-270-font.width(label))/Math.max(1,w));
        var pose=gui.pose();
        pose.pushPose();
        try {
            pose.translate(331-w*scale,y,0);
            pose.scale(scale,scale,1);
            gui.drawString(font,number,0,0,IVORY,false);
        } finally {
            pose.popPose();
        }

    }

    private static Component text(String key) { return Component.translatable("inventory.towerofentropy."+key); }

}
