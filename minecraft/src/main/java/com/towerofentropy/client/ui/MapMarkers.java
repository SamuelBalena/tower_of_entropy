package com.towerofentropy.client.ui;

import com.mojang.math.Axis;
import java.util.List;
import com.towerofentropy.exploration.Waypoint;
import com.towerofentropy.exploration.WaypointNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
public final class MapMarkers {
    private static WaypointNetwork.Snapshot state=new WaypointNetwork.Snapshot("",List.of(),false);
    private static List<Waypoint> local=List.of();
    static {
        WaypointNetwork.registerClient(MapMarkers::receive,key -> {
            if(Minecraft.getInstance().screen instanceof WorldMapScreen map) map.notice(key);
            else if(Minecraft.getInstance().player!=null) Minecraft.getInstance().player.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable("toe.waypoint."+key),true);
        });
    }
    private static void receive(WaypointNetwork.Snapshot snapshot) {
        state=snapshot;
        local=snapshot.points().stream().filter(point -> point.dimension().isEmpty()
                || point.dimension().equals(snapshot.dimension())).toList();
        if(snapshot.traveled() && Minecraft.getInstance().screen instanceof WorldMapScreen map) map.recenter();
    }
    static List<Waypoint> points(Minecraft mc) {
        return mc.level!=null && state.dimension().equals(mc.level.dimension().location().toString())
                ? local : List.of();
    }
    static List<Waypoint> all() { return state.points(); }
    static final class VisiblePoints {
        private List<Waypoint> source=List.of(), visible=List.of();
        private int left,right,top,bottom;
        List<Waypoint> within(Minecraft mc,double x,double z,double halfWidth,double halfHeight) {
            var active=points(mc);
            int minX=net.minecraft.util.Mth.floor(x-halfWidth), maxX=net.minecraft.util.Mth.floor(x+halfWidth);
            int minZ=net.minecraft.util.Mth.floor(z-halfHeight), maxZ=net.minecraft.util.Mth.floor(z+halfHeight);
            if(active!=source || minX!=left || maxX!=right || minZ!=top || maxZ!=bottom) {
                source=active;
                left=minX;right=maxX;top=minZ;bottom=maxZ;
                visible=active.stream().filter(p->p.x()>=left && p.x()<=right && p.z()>=top && p.z()<=bottom).toList();
            }
            return visible;
        }
    }
    static void update() {
        WaypointNetwork.send(new WaypointNetwork.Request(WaypointNetwork.Operation.SYNC,WaypointNetwork.NONE,"",0,0,0));
    }
    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        state=new WaypointNetwork.Snapshot("",List.of(),false);
        local=List.of();
    }
    static void dot(GuiGraphics gui,int x,int y,int rgb) {
        gui.fill(x-2,y-3,x+2,y+3,ArcaneTheme.DEEP);
        gui.fill(x-3,y-2,x+3,y+2,ArcaneTheme.DEEP);
        gui.fill(x-1,y-2,x+1,y+2,0xFF000000|rgb);
        gui.fill(x-2,y-1,x+2,y+1,0xFF000000|rgb);
    }
    static void player(GuiGraphics gui,double x,double y,float yaw) {
        var pose=gui.pose();
        pose.pushPose();
        try {
            pose.translate(x,y,30);
            pose.mulPose(Axis.ZP.rotationDegrees(yaw+180));
            gui.fill(-1,-6,1,-4,0xFF2B090A);
            gui.fill(-2,-4,2,-2,0xFF2B090A);
            gui.fill(-3,-2,3,1,0xFF2B090A);
            gui.fill(-4,1,4,4,0xFF2B090A);
            gui.fill(-1,-4,1,-2,0xFFF76A56);
            gui.fill(-2,-2,2,1,0xFFF33D35);
            gui.fill(-3,1,3,3,0xFFEA292E);
        } finally {
            pose.popPose();
        }
    }
    private MapMarkers() {}
}
