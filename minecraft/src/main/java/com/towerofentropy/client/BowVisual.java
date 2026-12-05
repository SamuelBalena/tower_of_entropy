package com.towerofentropy.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy", value=Dist.CLIENT)
public final class BowVisual {
    private BowVisual() {}

    @Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Models {
        @SubscribeEvent public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
            event.enqueueWork(()->{
                net.minecraft.client.renderer.item.ItemProperties.register(net.minecraft.world.item.Items.BOW,
                        new net.minecraft.resources.ResourceLocation("pulling"),(stack,level,entity,seed)->{
                            if (posePull(stack,entity)>=0) return 1;
                            return entity!=null && entity.isUsingItem() && entity.getUseItem()==stack ? 1 : 0;
                        });
                net.minecraft.client.renderer.item.ItemProperties.register(net.minecraft.world.item.Items.BOW,
                        new net.minecraft.resources.ResourceLocation("pull"),(stack,level,entity,seed)->{
                            float pull=posePull(stack,entity);
                            if (pull>=0) return pull;
                            return entity!=null && entity.getUseItem()==stack
                                    ? (stack.getUseDuration()-entity.getUseItemRemainingTicks())/20f : 0;
                        });
            });
        }

        private static float posePull(ItemStack stack,net.minecraft.world.entity.LivingEntity entity) {
            var player=net.minecraft.client.Minecraft.getInstance().player;
            if (player==null || player!=entity || player.getMainHandItem()!=stack) return -1;
            return switch(ClientCombatState.clip()) {
                case "bow_load" -> net.minecraft.util.Mth.clamp(ClientCombatState.time(0)*20
                        /Math.max(1,ClientCombatState.durationTicks()),0,1);
                case "bow_hold" -> 1;
                default -> -1;
            };
        }
    }

    static InteractionHand hand(AbstractClientPlayer player) {
        if (player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem)
            return player.getUsedItemHand();
        if (player.getMainHandItem().getItem() instanceof BowItem) return InteractionHand.MAIN_HAND;
        return player.getOffhandItem().getItem() instanceof BowItem ? InteractionHand.OFF_HAND : null;
    }

    static boolean obstructed(AbstractClientPlayer player, InteractionHand hand, ItemStack stack, InteractionHand bow) {
        if (hand==InteractionHand.OFF_HAND && player.getMainHandItem().is(com.towerofentropy.combat.ClassArsenal.GRIMOIRE.get()))
            return true;
        return bow != null && hand != bow && (stack.getItem() instanceof net.minecraft.world.item.ShieldItem
                || stack.getItem() instanceof BowItem || player.isUsingItem() && player.getUsedItemHand() == bow);
    }

    public static HumanoidArm firstPersonMainArm(AbstractClientPlayer player) {
        var bow = hand(player);
        if (bow == null) return player.getMainHandItem().is(com.towerofentropy.combat.ClassArsenal.GRIMOIRE.get())
                ? HumanoidArm.LEFT : player.getMainArm();
        return bow == InteractionHand.MAIN_HAND ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
    }

    public static HumanoidArm layerMainArm(net.minecraft.world.entity.LivingEntity entity) {
        return entity instanceof AbstractClientPlayer player ? firstPersonMainArm(player) : entity.getMainArm();
    }

    public static boolean hideLayer(net.minecraft.world.entity.LivingEntity entity, ItemStack stack, HumanoidArm arm) {
        if (!(entity instanceof AbstractClientPlayer player)) return false;
        var bow = hand(player);
        var logical = firstPersonMainArm(player) == arm ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        return obstructed(player,logical,stack,bow);
    }

    @SubscribeEvent public static void firstPerson(RenderHandEvent event) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null && obstructed(player, event.getHand(), event.getItemStack(), hand(player)))
            event.setCanceled(true);
    }
}
