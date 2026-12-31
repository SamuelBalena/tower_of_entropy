package com.towerofentropy.client.ui;


import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;


final class ExplorationHud {
    private final SurfaceMap map=new SurfaceMap();
    private final EntityRadar radar=new EntityRadar();
    private final MapMarkers.VisiblePoints waypoints=new MapMarkers.VisiblePoints();

    int render(Minecraft mc,ArcaneGraphics art,int width,int height,float partialTick) {
        if (!HudDiagnostics.mapEnabled(HudConfig.MINIMAP.get())) {
            clear();
            return 0;
        }
        HudLayoutConfig.ElementLayout ml = HudLayoutConfig.current().minimap;
        int size=Math.round(Math.min(width*.17f,height*.255f)*HudConfig.MAP_SCALE.get().floatValue()*ml.scale);
        size=Mth.clamp(size,32,Math.min(width/3,height/2));
        int x = Math.round(HudLayoutConfig.clampScreenX(width - size - 9 + ml.offsetX, size, width));
        int y = Math.round(HudLayoutConfig.clampScreenY(10 + ml.offsetY, size, height));
        terrain(mc,art,x,y,size,partialTick);
        return y+size+9;
    }

    void clear() { map.clear(); radar.clear(); }

    private void terrain(Minecraft mc,ArcaneGraphics art,int x,int y,int size,float partialTick) {
        GuiGraphics gui=art.gui;
        var player=mc.player;
        int blockX=player.getBlockX(), blockZ=player.getBlockZ();
        int zoom=HudConfig.zoom();
        map.refresh(mc,blockX,blockZ,zoom);
        var texture=map.texture();
        if (texture!=null) gui.blit(texture,x,y,size,size,8,8,
                SurfaceMap.VIEW,SurfaceMap.VIEW,SurfaceMap.PIXELS,SurfaceMap.PIXELS);
        int midX=x+size/2, midY=y+size/2;
        double span=SurfaceMap.diameter(zoom);
        double factor=size/span;
        double radius=size*(57.0/128)-4;
        double centerX=map.centerX(), centerZ=map.centerZ();
        if (texture!=null) radar.draw(mc,gui,midX,midY,centerX,centerZ,factor,radius,partialTick);
        if(texture!=null) for (var point:waypoints.within(mc,centerX,centerZ,span*.5,span*.5)) {
            double dx=(point.x()+.5-centerX)*factor, dz=(point.z()+.5-centerZ)*factor;
            if (dx*dx+dz*dz<=radius*radius) MapMarkers.dot(gui,midX+(int)Math.round(dx),midY+(int)Math.round(dz),point.color());
        }
        if(texture!=null) {
            for(var point:MapMarkers.points(mc)) {
                if(!WorldWaypointMarkers.selected(point) || !WorldWaypointMarkers.visible(point)) continue;
                double px=(point.x()+.5-centerX)*factor, pz=(point.z()+.5-centerZ)*factor;
                double length=Math.hypot(px,pz);
                if(length>radius && radius>0) MapMarkers.dot(gui,
                        midX+(int)Math.round(px*radius/length),midY+(int)Math.round(pz*radius/length),point.color());
                break;
            }
        }
        if(texture!=null && com.towerofentropy.client.TowerRunClient.showBossSignal()) {
            var bossState = com.towerofentropy.client.TowerRunClient.state();
            double bx = (bossState.bossX() + .5 - centerX) * factor;
            double bz = (bossState.bossZ() + .5 - centerZ) * factor;
            double blen = Math.hypot(bx, bz);
            double clampedX = blen > radius && radius > 0 ? bx * radius / blen : bx;
            double clampedZ = blen > radius && radius > 0 ? bz * radius / blen : bz;
            int bossColor = com.towerofentropy.dimensions.TowerRunRules.specForTier(bossState.tier()).mapMarkerColor();
            MapMarkers.dot(gui, midX + (int) Math.round(clampedX), midY + (int) Math.round(clampedZ), bossColor);
        }
        double dx=(player.getX()-centerX)*factor, dz=(player.getZ()-centerZ)*factor;
        double length=Math.hypot(dx,dz);
        double limit=Math.min(1,Math.max(0,radius-4)/Math.max(1,length));
        MapMarkers.player(gui,texture==null?midX:midX+dx*limit,texture==null?midY:midY+dz*limit,player.getViewYRot(partialTick));
    }
}
