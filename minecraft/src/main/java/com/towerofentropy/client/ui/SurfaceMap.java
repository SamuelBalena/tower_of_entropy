package com.towerofentropy.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class SurfaceMap {
    static final int PIXELS=144, VIEW=128;
    private static final int BORDER=(PIXELS-VIEW)/2;
    private static final ResourceLocation ID=new ResourceLocation("towerofentropy","surface_minimap");
    private ClientLevel level;
    private DynamicTexture texture;
    private long lastTick=Long.MIN_VALUE;
    private int step=1, row=PIXELS, sampleX, sampleZ, textureX, textureZ;
    private boolean ready;

    ResourceLocation texture() { return ready ? ID : null; }
    int centerX() { return textureX; }
    int centerZ() { return textureZ; }
    static int diameter(int zoom) { return 64 << zoom; }

    void clear() {
        level=null;
        ready=false;
        row=PIXELS;
    }

    void refresh(Minecraft mc,int x,int z,int zoom) {
        long tick=mc.level.getGameTime();
        if (level!=mc.level || step!=zoom) {
            clear();
            level=mc.level;
            step=zoom;
            lastTick=Long.MIN_VALUE;
        }
        if (lastTick==tick) return;
        lastTick=tick;
        if (texture==null) {
            texture=new DynamicTexture(PIXELS,PIXELS,true);
            mc.getTextureManager().register(ID,texture);
            texture.setFilter(true,false);
        }
        if (row==PIXELS) {
            sampleX=x;
            sampleZ=z;
            row=0;
        }
        var atlas=Cartography.INSTANCE;
        atlas.prepare(mc);
        var image=texture.getPixels();
        for (int end=Math.min(PIXELS,row+18);row<end;row++) {
            int dy=row-PIXELS/2;
            int span=diameter(step);
            int worldZ=sampleZ+Math.floorDiv(dy*span,VIEW);
            for (int column=0;column<PIXELS;column++) {
                int dx=column-PIXELS/2;
                int r2=dx*dx+dy*dy;
                int color;
                if(r2>=64*64) color=0;
                else if(r2>=62*62) color=ArcaneTheme.DEEP;
                else if(r2>=59*59) color=dy<6 ? ArcaneTheme.ACCENT : ArcaneTheme.OUTER_EDGE;
                else if(r2>=57*57) color=ArcaneTheme.INNER_EDGE;
                else color=atlas.pixel(sampleX+Math.floorDiv(dx*span,VIEW),worldZ);
                // Cartography and NativeImage use ABGR.
                if(r2>=57*57) color=(color&0xff00ff00)|((color&255)<<16)|((color>>>16)&255);
                image.setPixelRGBA(column,row,color);
            }
        }
        if (row==PIXELS) {
            texture.upload();
            textureX=sampleX;
            textureZ=sampleZ;
            ready=true;
        }
    }
}
