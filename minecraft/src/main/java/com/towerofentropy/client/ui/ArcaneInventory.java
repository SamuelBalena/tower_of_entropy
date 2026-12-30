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
        if (original == null) {
            original = new int[menu.slots.size()][2];
            for (Slot slot : menu.slots) {
                original[slot.index][0] = slot.x;
                original[slot.index][1] = slot.y;
            }
        }

        move(0, 204, 42);
        for (int i=0;i<4;i++) {
            move(1+i,136+i%2*23,31+i/2*23);
            move(5+i,22,21+i*23);
        }
        int[] special = {EquipmentSlots.WEAPON, EquipmentSlots.OFFHAND, BackpackSlot.INDEX, EquipmentSlots.WINGS,
                36+QuickSlots.PICKAXE, 36+QuickSlots.AXE, 9, 36+QuickSlots.HOE};
        for (int i=0;i<special.length;i++) move(special[i],19+i%4*22,133+i/4*24);
        for (int i=0;i<25;i++) storage(i,10+i);
        for (int id=ExtraStorage.FIRST_MENU_SLOT;id<EquipmentSlots.WINGS;id++) {
            storage(25+id-ExtraStorage.FIRST_MENU_SLOT,id);
        }
        layout();
    }

    private void storage(int i,int id) {
        move(id,118+i%7*17,104+i/7*18);
    }

    public static int recipeThreshold(InventoryScreen screen) {
        return screen instanceof ArcaneInventory ? WIDE_RECIPE_LAYOUT : 379;
    }

    private void layout() {
        boolean wide = getRecipeBookComponent().isVisible() && width >= WIDE_RECIPE_LAYOUT;
        leftPos = wide ? width / 2 - 11 : (width - imageWidth) / 2;
        viewScale = Math.min(1.25f, Math.min(width*.622f/WIDTH,height*.61f/HEIGHT));
        originX = (width-width*viewScale)*.5f;
        originY = (height-height*viewScale)*.5f-height*.026f;
        for (var child : children()) {
            if (child instanceof ImageButton button) button.setPosition(leftPos + 119, topPos + 77);
        }
        quickX = width/2 - leftPos - 48;
        quickY = (int)((height-7-originY)/viewScale)-topPos-29;
        for (int i=0;i<QuickSlots.COUNT;i++) move(36+i,quickX+i*20,quickY+5);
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

        boolean visible = getRecipeBookComponent().isVisible();
        double panelX = logicalX(x) - leftPos, panelY = logicalY(y) - topPos;
        if (button == 0 && (!visible || width >= WIDE_RECIPE_LAYOUT)) {
            for (int i = 0; i < com.towerofentropy.inventory.AccessoryRules.COUNT; i++) {
                int ax = 114, ay = 18 + i * 20;
                if (panelX >= ax && panelX < ax + 18 && panelY >= ay && panelY < ay + 18) {
                    com.towerofentropy.rpg.CharacterUiNetwork.swapAccessory(i);
                    return true;
                }
            }
        }
        var backpack=menu.getSlot(BackpackSlot.INDEX);
        if(button==1 && (!visible || width>=WIDE_RECIPE_LAYOUT)
                && isHovering(backpack.x,backpack.y,16,16,logicalX(x),logicalY(y))
                && BackpackSlot.functional(backpack.getItem())) {
            boolean attached=!BackpackSlot.lantern(backpack.getItem()).isEmpty();
            var carried=menu.getCarried();
            if(attached && carried.isEmpty()) {
                com.towerofentropy.rpg.RpgNetwork.toggleBackpackLantern();
                return true;
            }
        }
        if (button==0 && (!visible || width>=WIDE_RECIPE_LAYOUT)
                && panelX>=270 && panelX<316 && panelY>=6 && panelY<21) {
            CharacterTabs.switchTo(CharacterTabs.Tab.TITLES);
            return true;
        }
        if (button == 0 && (!visible || width >= WIDE_RECIPE_LAYOUT) && ClientRpg.role() != null
                && panelX >= 253 && panelX < 334 && panelY >= 164 && panelY < 179) {
            CharacterTabs.switchTo(CharacterTabs.Tab.ATTRIBUTES);
            return true;
        }
        boolean result = super.mouseClicked(logicalX(x),logicalY(y),button);
        if (visible != getRecipeBookComponent().isVisible()) layout();
        return result;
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
        if (getRecipeBookComponent().isVisible() && width < WIDE_RECIPE_LAYOUT) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        var art = new ArcaneGraphics(gui,1);
        art.panel(leftPos+1,topPos+1,WIDTH-2,HEIGHT-2);
        INVENTORY_RAIL.draw(gui,leftPos-1,topPos-6,WIDTH+2,HEIGHT+7);
        ArcaneSkin.inset(gui,leftPos+10,topPos+10,101,175);
        ArcaneSkin.inset(gui,leftPos+112,topPos+10,132,175);
        ArcaneSkin.inset(gui,leftPos+245,topPos+10,94,175);
        ArcaneSkin.inset(gui,leftPos+46,topPos+17,60,94);
        PORTRAIT_RAIL.draw(gui,leftPos+46,topPos+17,60,94);
        ArcaneSkin.inset(gui,leftPos+250,topPos+22,86,154);
        CHARACTER_HEADER.draw(gui,leftPos+248,topPos+21,90,22);
        line(gui,20,101,120);
        line(gui,119,239,97);
        art.panel(leftPos+quickX-13,topPos+quickY,122,27);
        HOTBAR_RAIL.draw(gui,leftPos+quickX-18,topPos+quickY-1,132,29);
        var player = minecraft.player;
        int selected = player == null ? -1 : 36+player.getInventory().selected;
        for (Slot slot : menu.slots) {
            int x=leftPos+slot.x;
            int y=topPos+slot.y;
            int frame = switch (slot.index) {
                case 41, 45, BackpackSlot.INDEX, EquipmentSlots.WINGS -> 22;
                case 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 42, 43, 44 -> 22;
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
        CRAFT_ARROW.draw(gui,leftPos+184,topPos+45,12,13);
        // 4 Accessory slots (Amulet, Ring 1, Ring 2, Belt) beside the armor/portrait area
        String[] accGlyphs = {"◈", "○", "○", "▬"};
        for (int i = 0; i < com.towerofentropy.inventory.AccessoryRules.COUNT; i++) {
            int ax = leftPos + 114, ay = topPos + 18 + i * 20;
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
            renderEntityInInventoryFollowsMouse(gui,leftPos+76,topPos+104,31,
                    leftPos+76-mouseX,topPos+64-mouseY,player);
        }
    }

    private void line(GuiGraphics gui,int x,int end,int y) {
        gui.hLine(leftPos+x,leftPos+end,topPos+y,ArcaneTheme.SEPARATOR);
        COMPASS_CENTER.draw(gui,leftPos+(x+end)/2-3,topPos+y-3,6,6);
    }

    @Override
    protected void renderLabels(GuiGraphics gui,int mouseX,int mouseY) {
        var player = minecraft.player;
        if (player == null) return;
        heading(gui,title,176,14);
        boolean titlesHover = mouseX >= leftPos + 270 && mouseX < leftPos + 316
                && mouseY >= topPos + 6 && mouseY < topPos + 21;
        ArcaneGraphics.button(gui,270,6,46,15,titlesHover,false,1);
        heading(gui,Component.translatable("toe.title.menu"),293,10);
        heading(gui,text("character"),293,26);
        var role = ClientRpg.role();
        if (role != null) {
            heading(gui,ClientRpg.title(role),293,51);
            stat(gui,STAT_HEALTH,"health",AttributeDisplay.integer(player.getHealth())+" / "+AttributeDisplay.integer(player.getMaxHealth()),61);
            switch (role) {
                case WARRIOR -> stat(gui,STAT_ARMOR,"armor",Integer.toString(player.getArmorValue()),72);
                case ARCHER -> stat(gui,STAT_ARMOR,"rpg_evasion",ClientRpg.value("evasionPercent")+"%",72);
                case MAGE -> stat(gui,STAT_ARMOR,"rpg_shield",AttributeDisplay.integer(ClientRpg.amount("shield"))
                        +"/"+AttributeDisplay.integer(ClientRpg.amount("shieldMax")),72);
            }
            stat(gui,STAT_LEVEL,"level",Integer.toString(ClientRpg.value("level")),83);
            int required = ClientRpg.nextXp();
            stat(gui,STAT_XP,"xp",required > 0 ? ClientRpg.value("xp")+" / "+required : "MAX",94);
            if (required > 0) new ArcaneGraphics(gui,1).fillMeter(258,105,72,2,
                    HudData.fraction(ClientRpg.value("xp"), required),GOLD);
            for (int i=0;i<com.towerofentropy.rpg.RpgData.ATTRIBUTES.length;i++) {
                String key = com.towerofentropy.rpg.RpgData.ATTRIBUTES[i];
                int row = 112 + 10*i;
                int color = switch (i) { case 0 -> 0xD2A067; case 1 -> 0x91BB72; default -> 0x82A9DB; };
                gui.drawString(font,Component.literal(key.toUpperCase(java.util.Locale.ROOT)),257,row,color,false);
                String value = String.valueOf(ClientRpg.value(key));
                gui.drawString(font,value,316-font.width(value),row,IVORY,false);
            }

            gui.fill(254,142,333,179,ArcaneTheme.alpha(ArcaneTheme.DEEP, .92f));
            heading(gui,Component.translatable("toe.rpg.points",ClientRpg.value("points")),293,143);
            String resource = "toe.rpg.resource."+role.name().toLowerCase(java.util.Locale.ROOT);
            heading(gui,Component.translatable(resource,AttributeDisplay.integer(ClientRpg.amount("resource")),
                    ClientRpg.capacity()),293,154);
            boolean hover = mouseX >= leftPos + 253 && mouseX < leftPos + 334
                    && mouseY >= topPos + 164 && mouseY < topPos + 179;
            ArcaneGraphics.button(gui, 254, 164, 79, 14, hover, false, 1);
            heading(gui, Component.translatable("toe.rpg.attributes"), 293, 167);
            return;
        }
        stat(gui,STAT_HEALTH,"health",AttributeDisplay.integer(player.getHealth())+" / "+AttributeDisplay.integer(player.getMaxHealth()),52);
        stat(gui,STAT_ARMOR,"armor",Integer.toString(player.getArmorValue()),70);
        stat(gui,STAT_LEVEL,"level","—",88);
        stat(gui,STAT_XP,"xp","—",106);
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
        ArcaneSkin.centerText(gui,font,text,x,y,GOLD);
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
