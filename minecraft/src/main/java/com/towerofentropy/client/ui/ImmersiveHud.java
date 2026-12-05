package com.towerofentropy.client.ui;

import com.towerofentropy.client.ClientWeaponState;
import com.towerofentropy.inventory.QuickSlots;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

final class ImmersiveHud {
    private Object owner;
    private float lastHealth, lastAbsorption;
    private int lastFood, lastSlot, lastTick;
    private boolean armed, used;
    private long healthAt, foodAt, hotbarAt;
    private final ItemStack[] previous=new ItemStack[QuickSlots.COUNT];

    void update(HudData data) {
        var p=data.player;
        if(owner==p && lastTick==p.tickCount) return;
        lastTick=p.tickCount;
        long now=System.nanoTime();
        boolean newPlayer=owner!=p;
        boolean combat=ClientWeaponState.drawn();
        boolean using=p.isUsingItem() || p.swinging;
        if(newPlayer || data.health!=lastHealth || data.absorption!=lastAbsorption || combat!=armed) healthAt=now;
        if(newPlayer || data.food!=lastFood || combat!=armed || p.isUsingItem() && p.getUseItem().isEdible()) foodAt=now;
        var inventory=p.getInventory();
        if(newPlayer || inventory.selected!=lastSlot || using || used || combat!=armed) hotbarAt=now;
        for(int i=0;i<previous.length;i++) {
            var stack=inventory.getItem(i);
            if(!ItemStack.matches(stack,previous[i]==null?ItemStack.EMPTY:previous[i])) {
                previous[i]=stack.copy();
                hotbarAt=now;
            }
        }
        owner=p; lastHealth=data.health; lastAbsorption=data.absorption; lastFood=data.food;
        lastSlot=inventory.selected; armed=combat; used=using;
    }

    float health(HudData data) {
        return HudConfig.DYNAMIC_BARS.get() ? alpha(healthAt,data.healthFraction()<=HudConfig.CRITICAL.get()) : 1;
    }
    float food(HudData data) {
        return HudConfig.DYNAMIC_BARS.get() ? alpha(foodAt,data.food<=20*HudConfig.CRITICAL.get()) : 1;
    }
    float hotbar() { return HudConfig.DYNAMIC_HOTBAR.get() ? alpha(hotbarAt,false) : 1; }

    private float alpha(long last,boolean critical) {
        if(!HudConfig.IMMERSIVE.get() || armed || critical) return 1;
        double after=(System.nanoTime()-last)/1e6-HudConfig.IDLE_SECONDS.get()*1000;
        return after<=0 ? 1 : (float)Mth.clamp(1-after/Math.max(1,HudConfig.FADE_MS.get()),0,1);
    }
}
