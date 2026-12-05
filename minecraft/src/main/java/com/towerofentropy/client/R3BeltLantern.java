package com.towerofentropy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.towerofentropy.inventory.BeltLantern;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.ModList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import org.joml.Matrix4f;

/** Reuses the native Curios renderer on the animated pelvis when R3 replaces the vanilla layers. */
final class R3BeltLantern {
    private record Adapter(Object renderer,Constructor<?> context,Method render) {}
    private static Adapter adapter;
    private static boolean failed;

    private R3BeltLantern() {}

    static void render(RenderPlayerEvent.Pre event,Matrix4f pelvis) {
        if(failed) return;
        var player=event.getEntity();
        var lantern=BeltLantern.equipped(player);
        if(lantern==null || !lantern.visible()) return;
        if(!ModList.get().isLoaded("immersivelanterns")) {
            var pose=event.getPoseStack();
            pose.pushPose();
            try {
                pose.mulPoseMatrix(pelvis);
                vanillaModel(event);
            } finally { pose.popPose(); }
            return;
        }
        try {
            if(adapter==null) {
                var renderer=Class.forName("toni.immersivelanterns.LanternCurioRenderer");
                var slot=Class.forName("top.theillusivec4.curios.api.SlotContext");
                adapter=new Adapter(renderer.getConstructor().newInstance(),
                        slot.getConstructor(String.class,LivingEntity.class,int.class,boolean.class,boolean.class),
                        renderer.getMethod("render",ItemStack.class,slot,PoseStack.class,RenderLayerParent.class,
                                MultiBufferSource.class,int.class,float.class,float.class,float.class,float.class,float.class,float.class));
            }
            var slot=adapter.context.newInstance("belt",player,lantern.slot(),false,lantern.visible());
            var pose=event.getPoseStack();
            var body=event.getRenderer().getModel().body;
            var previous=body.storePose();
            pose.pushPose();
            try {
                pose.mulPoseMatrix(pelvis);
                pose.translate(0,.60,0);
                pose.scale(-1,-1,-1);
                pose.last().pose().normal(pose.last().normal());
                body.resetPose();
                float partial=event.getPartialTick();
                adapter.render.invoke(adapter.renderer,lantern.stack(),slot,pose,event.getRenderer(),
                        event.getMultiBufferSource(),event.getPackedLight(),player.walkAnimation.position(partial),
                        player.walkAnimation.speed(partial),partial,player.tickCount+partial,0f,player.getXRot());
            } finally {
                body.loadPose(previous);
                pose.popPose();
            }
        } catch(ReflectiveOperationException | LinkageError error) {
            failed=true;
            LogUtils.getLogger().warn("Native lantern renderer could not be attached to R3",error);
        }
    }

    static void vanillaFallback(RenderPlayerEvent.Post event) {
        if(ModList.get().isLoaded("immersivelanterns")) return;
        var lantern=BeltLantern.equipped(event.getEntity());
        if(lantern==null || !lantern.visible()) return;
        var player=event.getEntity();
        var pose=event.getPoseStack();
        pose.pushPose();
        try {
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180-net.minecraft.util.Mth.rotLerp(
                    event.getPartialTick(),player.yBodyRotO,player.yBodyRot)));
            pose.scale(-.9375f,.9375f,.9375f);
            pose.translate(0,player.isCrouching()?.78:.91,0);
            vanillaModel(event);
        } finally { pose.popPose(); }
    }

    private static void vanillaModel(RenderPlayerEvent event) {
        var pose=event.getPoseStack();
        var player=event.getEntity();
        float partial=event.getPartialTick();
        pose.translate(-.34,0,-.05);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(net.minecraft.util.Mth.sin(
                player.walkAnimation.position(partial)) * Math.min(16,player.walkAnimation.speed(partial)*20)));
        pose.translate(0,-.12,0);
        pose.scale(-.60f,.60f,.60f);
        pose.last().pose().normal(pose.last().normal());
        pose.translate(-.5,-.5,-.5);
        var hanging=Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(hanging,pose,event.getMultiBufferSource(),
                event.getPackedLight(),OverlayTexture.NO_OVERLAY);
    }
}
