package com.towerofentropy.client.ui;

import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ItemStack;

final class EntityRadar {
    private record Face(int u,int v,int w,int h,int sheetW,int sheetH) {}
    private static final Face HUMANOID=new Face(8,8,8,8,64,64);
    private static final Face CREEPER=new Face(8,8,8,8,64,32);
    private static final Face COW=new Face(6,6,8,8,64,32);
    private static final Face PIG=new Face(8,8,8,8,64,32);
    private static final Face CHICKEN=new Face(2,3,4,6,64,32);
    private static final Face SPIDER=new Face(6,6,8,8,64,32);
    private static final Face SHEEP=new Face(6,6,6,6,64,32);
    private static final Face WOLF=new Face(6,6,6,6,64,32);
    private static final Face VILLAGER=new Face(8,8,8,10,64,64);
    private static final ResourceLocation EGG=new ResourceLocation("textures/item/egg.png");

    private record Icon(Mob mob, Face face, ResourceLocation texture, ItemStack egg) {}
    private ClientLevel level;
    private List<Icon> icons=List.of();
    private long nextRefresh;

    void clear() {
        level=null;
        icons=List.of();
        nextRefresh=0;
    }

    void draw(Minecraft mc,GuiGraphics gui,int x,int y,double centerX,double centerZ,double factor,double radius,float partial) {
        if (!HudConfig.RADAR.get()) { clear(); return; }
        if (mc.level!=level) { clear(); level=mc.level; }
        var player=mc.player;
        int range=HudConfig.RADAR_RADIUS.get(), vertical=HudConfig.RADAR_HEIGHT.get();
        long now=level.getGameTime();
        if (now>=nextRefresh) {
            nextRefresh=now+HudConfig.RADAR_PERIOD.get();
            icons=level.getEntitiesOfClass(Mob.class,player.getBoundingBox().inflate(range,vertical+1,range),
                            mob -> eligible(mc,mob,range,vertical))
                    .stream().sorted(Comparator.<Mob>comparingDouble(mob -> mob.distanceToSqr(player)).reversed()
                            .thenComparingInt(Mob::getId)).map(mob -> icon(mc,mob)).toList();
        }
        int size=HudConfig.RADAR_SIZE.get();
        double usable=radius-size*Math.sqrt(.5)-1;
        if (usable<=0) return;
        for (var icon:icons) {
            var mob=icon.mob;
            if (!eligible(mc,mob,range,vertical)) continue;
            double dx=(Mth.lerp(partial,mob.xOld,mob.getX())-centerX)*factor;
            double dz=(Mth.lerp(partial,mob.zOld,mob.getZ())-centerZ)*factor;
            if (dx*dx+dz*dz>usable*usable) continue;
            int left=x+(int)Math.round(dx)-size/2, top=y+(int)Math.round(dz)-size/2;
            if (icon.face!=null) {
                var face=icon.face;
                gui.blit(icon.texture,left,top,size,size,face.u,face.v,face.w,face.h,face.sheetW,face.sheetH);
            } else if (!icon.egg.isEmpty()) {
                gui.pose().pushPose();
                gui.pose().translate(left,top,0);
                gui.pose().scale(size/16f,size/16f,1);
                gui.renderItem(icon.egg,0,0);
                gui.pose().popPose();
            } else gui.blit(EGG,left,top,size,size,0,0,16,16,16,16);
        }
    }

    private static boolean eligible(Minecraft mc,Mob mob,int range,int vertical) {
        var player=mc.player;
        double dx=mob.getX()-player.getX(), dz=mob.getZ()-player.getZ();
        if (!mob.isAlive() || mob.isRemoved() || mob.isInvisibleTo(player)
                || dx*dx+dz*dz>range*range || Math.abs(mob.getY()-player.getY())>vertical) return false;
        if (mob instanceof NeutralMob) return HudConfig.RADAR_NEUTRAL.get();
        if (mob instanceof Enemy) return HudConfig.RADAR_HOSTILE.get();
        if (mob instanceof Animal || mob instanceof WaterAnimal || mob instanceof net.minecraft.world.entity.npc.Villager)
            return HudConfig.RADAR_PASSIVE.get();
        return HudConfig.RADAR_NEUTRAL.get();
    }

    private static Icon icon(Minecraft mc,Mob mob) {
        var type=mob.getType();
        Face face=null;
        if (type==EntityType.ZOMBIE || type==EntityType.HUSK || type==EntityType.DROWNED) face=HUMANOID;
        else if (type==EntityType.SKELETON || type==EntityType.STRAY || type==EntityType.WITHER_SKELETON
                || type==EntityType.CREEPER || type==EntityType.ENDERMAN) face=CREEPER;
        else if (type==EntityType.COW || type==EntityType.MOOSHROOM) face=COW;
        else if (type==EntityType.PIG) face=PIG;
        else if (type==EntityType.CHICKEN) face=CHICKEN;
        else if (type==EntityType.SPIDER || type==EntityType.CAVE_SPIDER) face=SPIDER;
        else if (type==EntityType.SHEEP) face=SHEEP;
        else if (type==EntityType.WOLF) face=WOLF;
        else if (type==EntityType.VILLAGER) face=VILLAGER;
        if (face!=null) return new Icon(mob,face,mc.getEntityRenderDispatcher().getRenderer(mob).getTextureLocation(mob),ItemStack.EMPTY);
        var egg=SpawnEggItem.byId(type);
        return new Icon(mob,null,null,egg==null?ItemStack.EMPTY:egg.getDefaultInstance());
    }
}
