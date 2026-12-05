package com.towerofentropy.client.ui;

import com.mojang.blaze3d.vertex.PoseStack;
import com.towerofentropy.exploration.Waypoint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
public final class WorldWaypointMarkers {
    private static UUID selected;
    private WorldWaypointMarkers() {}

    static void select(Waypoint point) { selected=point.id(); }
    static boolean selected(Waypoint point) { return point.id().equals(selected); }
    static boolean visible(Waypoint point) { return !HudConfig.HIDDEN_POINTS.get().contains(point.id().toString()); }
    static boolean beamVisible(Waypoint point) { return !HudConfig.HIDDEN_BEAMS.get().contains(point.id().toString()); }
    static void toggleBeam(Waypoint point) {
        var ids = new ArrayList<String>(HudConfig.HIDDEN_BEAMS.get());
        String id = point.id().toString();
        if (!ids.remove(id)) ids.add(id);
        HudConfig.HIDDEN_BEAMS.set(ids);
        HudConfig.SPEC.save();
    }
    static void toggle(Waypoint point) {
        var ids=new ArrayList<String>(HudConfig.HIDDEN_POINTS.get());
        String id=point.id().toString();
        if(!ids.remove(id)) ids.add(id);
        HudConfig.HIDDEN_POINTS.set(ids);
        HudConfig.SPEC.save();
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { selected=null; }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES || !HudConfig.WORLD_POINTS.get()) return;
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.options.hideGui) return;
        Vec3 eye=event.getCamera().getPosition(), player=mc.player.position();
        double limit=HudConfig.WORLD_POINT_RANGE.get();
        var points=MapMarkers.points(mc).stream().filter(p -> visible(p) || beamVisible(p))
                .filter(p -> p.y()!=Integer.MIN_VALUE && player.distanceToSqr(position(p))<=limit*limit)
                .sorted(Comparator.<Waypoint>comparingInt(p -> selected(p)?0:1)
                        .thenComparingDouble(p -> player.distanceToSqr(position(p)))).limit(8).toList();
        if(points.isEmpty()) return;
        var buffers=mc.renderBuffers().bufferSource();
        PoseStack pose=event.getPoseStack();
        var type=RenderType.debugFilledBox();
        for(var point:points) {
            var offset=position(point).subtract(eye);
            var distance=player.distanceTo(position(point));
            if(beamVisible(point) && HudConfig.BEAM_OPACITY.get()>0) {
                float r=(point.color()>>16&255)/255f,g=(point.color()>>8&255)/255f,b=(point.color()&255)/255f;
                LevelRenderer.addChainedFilledBoxVertices(pose,buffers.getBuffer(type),
                        offset.x-.105,offset.y,offset.z-.105,offset.x+.105,
                        Math.max(point.y()+256,mc.level.getMaxBuildHeight()+48)-eye.y,offset.z+.105,
                        r,g,b,HudConfig.BEAM_OPACITY.get().floatValue());
                buffers.endBatch(type);
            }
            if(!visible(point) || distance>120 && !selected(point)) continue;
            Vec3 delta=offset.add(0,3.4,0);
            if(delta.lengthSqr()>96*96) delta=delta.normalize().scale(96);
            pose.pushPose();
            try {
                pose.translate(delta.x,delta.y,delta.z);
                pose.mulPose(event.getCamera().rotation());
                float scale=(float)Math.max(.018,delta.length()*.0021);
                pose.scale(-scale,-scale,scale);
                var mode=selected(point)?Font.DisplayMode.SEE_THROUGH:Font.DisplayMode.NORMAL;
                if(HudConfig.POINT_NAMES.get()) label(mc,pose,buffers,Component.literal(point.name()),0,point.color(),mode);
                if(HudConfig.POINT_DISTANCE.get()) label(mc,pose,buffers,Component.literal(Math.round(distance)+" m"),10,0xf1e4cf,mode);
            } finally { pose.popPose(); }
        }
        buffers.endBatch();
    }

    private static Vec3 position(Waypoint p) { return new Vec3(p.x()+.5,p.y(),p.z()+.5); }

    private static void label(Minecraft mc,PoseStack pose,net.minecraft.client.renderer.MultiBufferSource buffers,
                              Component text,int y,int color,Font.DisplayMode mode) {
        var font=ArcaneFont.get();
        font.drawInBatch(text,-font.width(text)/2f,y,0xff000000|color,false,pose.last().pose(),
                buffers,mode,0x70211a20,15728880);
    }
}
