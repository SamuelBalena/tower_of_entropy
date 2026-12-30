package com.towerofentropy.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.towerofentropy.exploration.Waypoint;
import com.towerofentropy.exploration.WaypointNetwork;
import com.towerofentropy.exploration.WaypointNetwork.Operation;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import static com.towerofentropy.client.ui.ArcaneSkin.Sprite.*;
import static com.towerofentropy.client.ui.ArcaneTheme.*;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class WorldMapScreen extends Screen {
    private static final KeyMapping KEY=new KeyMapping("key.towerofentropy.world_map",
            InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_M,"key.categories.towerofentropy");
    private static final KeyMapping ZOOM_IN=new KeyMapping("key.towerofentropy.minimap_in",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_I,"key.categories.towerofentropy");
    private static final KeyMapping ZOOM_OUT=new KeyMapping("key.towerofentropy.minimap_out",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_U,"key.categories.towerofentropy");
    private static final ResourceLocation ID=new ResourceLocation("towerofentropy","world_map");
    private static final int PIXELS_X=256, PIXELS_Y=160;
    private final MapMarkers.VisiblePoints waypoints=new MapMarkers.VisiblePoints();
    private DynamicTexture texture;
    private int left, top, panelWidth, panelHeight, mapX, mapY, mapWidth, mapHeight;
    private double x,z,zoom=1;
    private boolean panPressed, panning;
    private double pressX, pressY;
    private int zoomKey = GLFW.GLFW_KEY_UNKNOWN;
    private long nextZoomAt;
    private double drawnX,drawnZ,drawnZoom, textureX,textureZ,textureZoom;
    private long previousTick=Long.MIN_VALUE;
    private long revision=-1;
    private int row;
    private boolean ready;
    private final Object level;
    private enum Dialog { NONE, CREATE, EDIT, POINT, DELETE, TRAVEL }
    private Dialog dialog=Dialog.NONE;
    private Waypoint selected;
    private java.util.List<Waypoint> overlapping=java.util.List.of();
    private EditBox name;
    private int pointX,pointZ,color;
    private boolean here;
    private boolean openingShortcut;
    private String notice;
    private long noticeUntil;
    private int dialogX,dialogY;
    private static final int DIALOG_WIDTH=198, DIALOG_HEIGHT=112;

    private WorldMapScreen(Minecraft mc) {
        super(Component.translatable("map.towerofentropy.title"));
        level=mc.level;
        MapMarkers.update();
        x=mc.player.getX();
        z=mc.player.getZ();
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) { event.register(KEY); event.register(ZOOM_IN); event.register(ZOOM_OUT); }

    @Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
    public static final class Input {
        @SubscribeEvent
        public static void key(net.minecraftforge.client.event.InputEvent.Key event) {
            if (event.getAction()!=GLFW.GLFW_PRESS || !KEY.matches(event.getKey(),event.getScanCode())) return;
            Minecraft mc=Minecraft.getInstance();
            if (mc.player!=null && mc.screen==null && mc.getOverlay()==null) {
                while (KEY.consumeClick()) {}
                mc.setScreen(new WorldMapScreen(mc));
            }
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase!=TickEvent.Phase.END) return;
            Minecraft mc=Minecraft.getInstance();
            int change=0;
            while (ZOOM_IN.consumeClick()) change--;
            while (ZOOM_OUT.consumeClick()) change++;
            if(change!=0 && mc.player!=null && mc.screen==null) {
                HudConfig.MAP_ZOOM.set(net.minecraft.util.Mth.clamp(HudConfig.zoom()+change,0,4));
                HudConfig.SPEC.save();
            }
            while (KEY.consumeClick()) {
                if (mc.player!=null && mc.screen==null && mc.getOverlay()==null) {
                    mc.setScreen(new WorldMapScreen(mc));
                }
            }
        }
    }

    @Override protected void init() {
        font = ArcaneFont.get();
        panelWidth=(int)(width*.67);
        panelHeight=(int)(height*.69);
        left=(width-panelWidth)/2-Math.round(width*.016f);
        top=(height-panelHeight)/2-4;

        mapX=left+10;
        mapY=top+29;
        mapWidth=panelWidth-20;
        mapHeight=panelHeight-39;
        if (texture==null) {
            texture=new DynamicTexture(PIXELS_X,PIXELS_Y,true);
            minecraft.getTextureManager().register(ID,texture);
            texture.setFilter(true,false);
        }
        widgets();
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void tick() {
        if (minecraft.level!=level || minecraft.player==null) {
            onClose();
            return;
        }
        var atlas=Cartography.INSTANCE;
        atlas.prepare(minecraft);
        long tick=minecraft.level.getGameTime();
        if (previousTick==tick) return;
        previousTick=tick;
        if (row==0) {
            if (ready && revision==atlas.revision() && drawnX==x && drawnZ==z && drawnZoom==zoom && tick%20!=0) return;
            drawnX=x;
            drawnZ=z;
            drawnZoom=zoom;
            revision=atlas.revision();
        }
        var pixels=texture.getPixels();
        double north=drawnZ-mapHeight*drawnZoom/2, west=drawnX-mapWidth*drawnZoom/2;
        for (int end=Math.min(PIXELS_Y,row+40);row<end;row++) {
            int wz=Mth.floor(north+row*mapHeight*drawnZoom/PIXELS_Y);
            for (int i=0;i<PIXELS_X;i++) {
                int wx=Mth.floor(west+i*mapWidth*drawnZoom/PIXELS_X);
                pixels.setPixelRGBA(i,row,atlas.pixel(wx,wz));
            }
        }
        if (row==PIXELS_Y) {
            texture.upload();
            textureX=drawnX;
            textureZ=drawnZ;
            textureZoom=drawnZoom;
            row=0;
            ready=true;
        }
    }

    @Override public void removed() {
        if (texture!=null) {
            minecraft.getTextureManager().release(ID);
            texture=null;
        }
        super.removed();
    }

    @Override public boolean keyPressed(int key,int scancode,int modifiers) {
        if(dialog!=Dialog.NONE) {
            if(key==GLFW.GLFW_KEY_ESCAPE) {
                show(Dialog.NONE);
                return true;
            }
            return super.keyPressed(key,scancode,modifiers);
        }
        if (KEY.matches(key,scancode)) {
            onClose();
            return true;
        }
        if (key==GLFW.GLFW_KEY_R && minecraft.player!=null) {
            recenter();
            return true;
        }
        if (key==GLFW.GLFW_KEY_KP_ADD || key==GLFW.GLFW_KEY_KP_SUBTRACT) {
            long now=net.minecraft.Util.getMillis();
            if (key!=zoomKey || now>=nextZoomAt) {
                zoomAt(mapX+mapWidth/2d,mapY+mapHeight/2d,key==GLFW.GLFW_KEY_KP_ADD?1:-1);
                nextZoomAt=now+(key==zoomKey?100:300);
                zoomKey=key;
            }
            return true;
        }
        if(key==GLFW.GLFW_KEY_W) {
            openingShortcut=true;
            openCreate(minecraft.player.getBlockX(),minecraft.player.getBlockZ(),true);
            return true;
        }
        return super.keyPressed(key,scancode,modifiers);
    }

    @Override public boolean charTyped(char character,int modifiers) {
        if(openingShortcut) {
            openingShortcut=false;
            if(character=='w' || character=='W') return true;
        }
        return super.charTyped(character,modifiers);
    }

    void recenter() {
        if(minecraft.player==null) return;
        x=minecraft.player.getX();
        z=minecraft.player.getZ();
        show(Dialog.NONE);
    }

    void notice(String key) {
        notice=key;
        noticeUntil=net.minecraft.Util.getMillis()+3500;
    }

    private boolean inMap(double mx,double my) {
        return mx>=mapX && mx<mapX+mapWidth && my>=mapY && my<mapY+mapHeight;
    }

    @Override public boolean mouseClicked(double mx,double my,int button) {
        if(dialog!=Dialog.NONE) { super.mouseClicked(mx,my,button); return true; }
        if(!inMap(mx,my)) return super.mouseClicked(mx,my,button);
        if (button==0) {
            pressX=mx;
            pressY=my;
            panPressed=true;
            panning=false;
            return true;
        }
        if (button!=1 || panPressed) return false;
        if (!selectMarker(mx,my)) {
            openCreate(Mth.floor(x+(mx-mapX-mapWidth/2d)*zoom),
                    Mth.floor(z+(my-mapY-mapHeight/2d)*zoom),false);
        }
        return true;
    }

    private boolean selectMarker(double mx,double my) {
        var hits=hits(mx,my);
        if (hits.isEmpty()) return false;
        overlapping=hits;
        selected=hits.get(0);
        show(Dialog.POINT);
        return true;
    }

    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy) {
        if (button!=0 || !panPressed) return super.mouseDragged(mx,my,button,dx,dy);
        if (!panning) {
            dx=mx-pressX;
            dy=my-pressY;
            if (dx*dx+dy*dy<9) return true;
            panning=true;
        }
        x=Mth.clamp(x-dx*zoom,-29999984,29999984);
        z=Mth.clamp(z-dy*zoom,-29999984,29999984);
        return true;
    }

    @Override public boolean mouseReleased(double mx,double my,int button) {
        if (button!=0 || !panPressed) return super.mouseReleased(mx,my,button);
        panPressed=false;
        if (!panning && inMap(mx,my) && Math.hypot(mx-pressX,my-pressY)<3) selectMarker(mx,my);
        panning=false;
        return true;
    }

    @Override public boolean keyReleased(int key,int scancode,int modifiers) {
        if (key==zoomKey) zoomKey=GLFW.GLFW_KEY_UNKNOWN;
        return super.keyReleased(key,scancode,modifiers);
    }

    @Override public boolean mouseScrolled(double mx,double my,double delta) {
        if (dialog!=Dialog.NONE || !inMap(mx,my)) return false;
        zoomAt(mx,my,delta);
        return true;
    }

    private void zoomAt(double mx,double my,double delta) {
        double next=Mth.clamp(zoom*Math.pow(.8,delta),.25,12);
        x=Mth.clamp(x+(mx-mapX-mapWidth/2d)*(zoom-next),-29999984,29999984);
        z=Mth.clamp(z+(my-mapY-mapHeight/2d)*(zoom-next),-29999984,29999984);
        zoom=next;
    }

    @Override public void render(GuiGraphics gui,int mx,int my,float partialTick) {
        gui.fillGradient(0,0,width,height,ArcaneTheme.alpha(ArcaneTheme.DEEP, .14f),
                ArcaneTheme.alpha(ArcaneTheme.DEEP, .32f));
        var art=new ArcaneGraphics(gui,1);
        art.panel(left,top,panelWidth,panelHeight);
        INVENTORY_RAIL.draw(gui,left-1,top-6,panelWidth+2,panelHeight+7);
        ArcaneSkin.centerText(gui,font,title,left+panelWidth/2,top+11,GOLD);
        ArcaneSkin.inset(gui,mapX-2,mapY-2,mapWidth+4,mapHeight+4);
        if (ready) {
            gui.enableScissor(mapX,mapY,mapX+mapWidth,mapY+mapHeight);
            double scale=textureZoom/zoom;
            int w=Math.max(1,(int)Math.round(mapWidth*scale)),h=Math.max(1,(int)Math.round(mapHeight*scale));
            int atX=(int)Math.round(mapX+mapWidth/2d+(textureX-x)/zoom-w/2d);
            int atY=(int)Math.round(mapY+mapHeight/2d+(textureZ-z)/zoom-h/2d);
            gui.blit(ID,atX,atY,w,h,0,0,PIXELS_X,PIXELS_Y,PIXELS_X,PIXELS_Y);

            gui.disableScissor();
        }
        int span=Math.min(42,mapWidth/3);
        int end=mapX+mapWidth-7, base=mapY+mapHeight-8;
        art.panel(end-span-5,base-12,span+8,16);
        gui.hLine(end-span,end,base,IVORY);
        gui.vLine(end-span,base-3,base,IVORY);
        gui.vLine(end,base-3,base,IVORY);
        ArcaneSkin.centerText(gui,font,Component.literal(Math.max(1,(int)Math.round(span*zoom))+" m"),
                end-span/2,base-10,IVORY);
        gui.enableScissor(mapX,mapY,mapX+mapWidth,mapY+mapHeight);
        for(var point:visiblePoints()) {
            int px=screenX(point.x()+.5),py=screenY(point.z()+.5);
            if(inMap(px,py)) MapMarkers.dot(gui,px,py,point.color());
        }
        var player=minecraft.player;
        if(player!=null) {
            int px=screenX(player.getX()),py=screenY(player.getZ());
            if(inMap(px,py)) MapMarkers.player(gui,px,py,player.getViewYRot(partialTick));
        }
        gui.disableScissor();
        if(dialog!=Dialog.NONE) {
            gui.pose().pushPose();
            try {
                gui.pose().translate(0,0,80);
                renderDialog(gui);
                super.render(gui,mx,my,partialTick);
            } finally {
                gui.pose().popPose();
            }
            return;
        }
        if(notice!=null && net.minecraft.Util.getMillis()<noticeUntil) {
            var message=text(notice);
            int w=font.width(message)+16,y=top+panelHeight+7;
            new ArcaneGraphics(gui,1).panel((width-w)/2,y,w,16);
            ArcaneSkin.centerText(gui,font,message,width/2,y+4,IVORY);
        }
        var hover=inMap(mx,my)?hovered(mx,my):null;
        if(hover!=null) {
            var text=Component.literal(hover.name());
            int tx=Math.max(4,Math.min(mx+7,width-font.width(text)-10)),ty=Math.max(2,my-13);
            gui.fill(tx-3,ty-2,tx+font.width(text)+4,ty+10,ArcaneTheme.alpha(ArcaneTheme.BACKGROUND, .93f));
            gui.drawString(font,text,tx,ty,IVORY,false);
        }
        super.render(gui,mx,my,partialTick);
    }

    private int screenX(double wx) { return (int)Math.round(mapX+mapWidth/2d+(wx-x)/zoom); }
    private int screenY(double wz) { return (int)Math.round(mapY+mapHeight/2d+(wz-z)/zoom); }

    private java.util.List<Waypoint> visiblePoints() {
        return waypoints.within(minecraft,x,z,mapWidth*zoom/2,mapHeight*zoom/2);
    }

    private Waypoint hovered(double mx,double my) {
        Waypoint nearest=null;
        double minimum=36;
        for(var point:visiblePoints()) {
            double distance=distanceTo(point,mx,my);
            if(distance<=minimum && inMap(screenX(point.x()+.5),screenY(point.z()+.5))) {
                minimum=distance;
                nearest=point;
            }
        }
        return nearest;
    }

    private java.util.List<Waypoint> hits(double mx,double my) {
        return visiblePoints().stream().filter(point -> inMap(screenX(point.x()+.5),screenY(point.z()+.5))
                        && distanceTo(point,mx,my)<=36)
                .sorted(java.util.Comparator.comparingDouble((Waypoint point)->distanceTo(point,mx,my))
                        .thenComparing(Waypoint::id)).toList();
    }

    private double distanceTo(Waypoint point,double mx,double my) {
        double dx=mx-screenX(point.x()+.5),dy=my-screenY(point.z()+.5);
        return dx*dx+dy*dy;
    }

    private void openCreate(int x,int z,boolean atPlayer) {
        pointX=x;
        pointZ=z;
        color=0;
        here=atPlayer;
        show(Dialog.CREATE);
    }

    private void show(Dialog state) {
        panPressed=panning=false;
        zoomKey=GLFW.GLFW_KEY_UNKNOWN;
        dialog=state;
        widgets();
    }

    private void widgets() {
        clearWidgets();
        name=null;
        if(dialog==Dialog.NONE) {
            addRenderableWidget(new MapButton(left+10,top+5,67,19,text("list"),
                    () -> minecraft.setScreen(new WaypointListScreen(this)), -1));
            return;
        }
        dialogX=(width-DIALOG_WIDTH)/2;
        dialogY=(height-DIALOG_HEIGHT)/2;
        if(dialog==Dialog.CREATE || dialog==Dialog.EDIT) {
            name=new EditBox(font,dialogX+10,dialogY+26,DIALOG_WIDTH-20,19,text("name_label"));
            name.setMaxLength(32);
            name.setHint(text("name_label"));
            if(dialog==Dialog.EDIT) name.setValue(selected.name());
            addRenderableWidget(name);
            setInitialFocus(name);
            for(int i=0;i<Waypoint.COLORS.length;i++) {
                final int index=i;
                addRenderableWidget(new MapButton(dialogX+12+i*16,dialogY+52,13,13,text("color"),
                        () -> color=index,index));
            }
            button("save",10,83,63,()->{
                String value=name.getValue().strip();
                if(value.isEmpty()) return;
                if(dialog==Dialog.EDIT) send(Operation.EDIT,selected,value);
                else send(here?Operation.HERE:Operation.CREATE,null,value);
            });
            if(dialog==Dialog.CREATE) button("position",76,83,53,()->here=!here);
            button("cancel",132,83,56,()->show(Dialog.NONE));
        } else if(dialog==Dialog.POINT) {
            var travel=button("travel",10,72,52,()->show(Dialog.TRAVEL));
            travel.active=selected.available();
            button("edit",65,72,38,()->{
                color=0;
                for(int i=0;i<Waypoint.COLORS.length;i++) if(Waypoint.COLORS[i]==selected.color()) color=i;
                show(Dialog.EDIT);
            });
            button("delete",106,72,40,()->show(Dialog.DELETE));
            button("cancel",149,72,40,()->show(Dialog.NONE));
            button(WorldWaypointMarkers.visible(selected)?"hide_world":"show_world",10,92,60,()->{
                WorldWaypointMarkers.toggle(selected);
                show(Dialog.POINT);
            });
            button("track_world",72,92,60,()->WorldWaypointMarkers.select(selected));
            if(overlapping.size()>1) button("next",134,92,54,()->{
                selected=overlapping.get((overlapping.indexOf(selected)+1)%overlapping.size());
                show(Dialog.POINT);
            });
        } else {
            boolean travel=dialog==Dialog.TRAVEL;
            button(travel?"travel":"delete",10,78,83,()->send(travel?Operation.TRAVEL:Operation.DELETE,selected,""));
            button("cancel",103,78,85,()->show(Dialog.POINT));
        }
    }

    void openFromList(Waypoint point, String action) {
        minecraft.setScreen(this);
        selected = point;
        overlapping = java.util.List.of(point);
        if (action.equals("center")) {
            x = point.x() + .5;
            z = point.z() + .5;
            show(Dialog.NONE);
        } else if (action.equals("edit")) {
            color = 0;
            for (int i = 0; i < Waypoint.COLORS.length; i++) if (point.color() == Waypoint.COLORS[i]) color = i;
            show(Dialog.EDIT);
        } else {
            show(action.equals("travel") ? Dialog.TRAVEL : Dialog.DELETE);
        }
    }

    private void send(Operation operation,Waypoint point,String value) {
        WaypointNetwork.send(new WaypointNetwork.Request(operation,
                point==null?WaypointNetwork.NONE:point.id(),value,color,pointX,pointZ));
        show(Dialog.NONE);
    }

    private Button button(String key,int x,int y,int width,Runnable press) {
        return addRenderableWidget(new MapButton(dialogX+x,dialogY+y,width,18,text(key),press,-1));
    }

    private final class MapButton extends Button {
        private final int swatch;
        MapButton(int x,int y,int w,int h,Component text,Runnable press,int swatch) {
            super(x,y,w,h,text,button -> press.run(),DEFAULT_NARRATION);
            this.swatch=swatch;
        }
        @Override protected void renderWidget(GuiGraphics gui,int mx,int my,float partialTick) {
            if(swatch>=0) {
                ArcaneGraphics.sunkenSlot(gui,getX(),getY(),getWidth(),getHeight(),color==swatch,1);
                MapMarkers.dot(gui,getX()+getWidth()/2,getY()+getHeight()/2,Waypoint.COLORS[swatch]);
            } else {
                ArcaneGraphics.button(gui,getX(),getY(),getWidth(),getHeight(),active&&isHoveredOrFocused(),false,1);
                var caption=getMessage();
                if(font.width(caption)>getWidth()-4) caption=getMessage();
                ArcaneSkin.centerText(gui,font,caption,getX()+getWidth()/2,getY()+5,!active?MUTED:isHoveredOrFocused()?GOLD:IVORY);
            }
        }
    }

    private void renderDialog(GuiGraphics gui) {
        gui.fill(0,0,width,height,ArcaneTheme.alpha(ArcaneTheme.DEEP, .67f));
        new ArcaneGraphics(gui,1).panel(dialogX,dialogY,DIALOG_WIDTH,DIALOG_HEIGHT);
        Component heading=switch(dialog) {
            case CREATE -> text("new");
            case EDIT -> text("edit");
            case POINT -> Component.literal(selected.name());
            case DELETE -> text("confirm_delete");
            case TRAVEL -> text("confirm_travel");
            default -> Component.empty();
        };
        ArcaneSkin.centerText(gui,font,heading,width/2,dialogY+10,GOLD);
        if(dialog==Dialog.CREATE) {
            var pos=here?minecraft.player.blockPosition():new net.minecraft.core.BlockPos(pointX,0,pointZ);
            ArcaneSkin.centerText(gui,font,text("coordinates",pos.getX(),pos.getZ()),width/2,dialogY+68,IVORY);
        }
        if(dialog==Dialog.POINT || dialog==Dialog.TRAVEL || dialog==Dialog.DELETE) {
            String altitude=selected.y()==Integer.MIN_VALUE?"?":Integer.toString(selected.y());
            var location=Component.literal(selected.x()+" / "+altitude+" / "+selected.z());
            var distance=(int)Math.round(Math.hypot(selected.x()-minecraft.player.getX(),selected.z()-minecraft.player.getZ()));
            ArcaneSkin.centerText(gui,font,location,width/2,dialogY+30,IVORY);
            ArcaneSkin.centerText(gui,font,text("distance",distance),width/2,dialogY+43,IVORY);
            MapMarkers.dot(gui,dialogX+18,dialogY+34,selected.color());
            if(dialog==Dialog.POINT) ArcaneSkin.centerText(gui,font,text(selected.available()?"ready":"unavailable"),
                    width/2,dialogY+56,IVORY);
        }
    }

    private static Component text(String key,Object... arguments) {
        return Component.translatable("toe.waypoint."+key,arguments);
    }
}
