package com.towerofentropy.client.ui;

import com.towerofentropy.exploration.Waypoint;
import java.util.Comparator;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class WaypointListScreen extends Screen {
    private final WorldMapScreen map;
    private EditBox filter;
    private UUID selected;
    private int scroll, left, top, panel, rows;
    private boolean distanceOrder;
    private final java.util.List<Button> localActions = new java.util.ArrayList<>();
    private Button travel, marker, beam, edit, delete;

    WaypointListScreen(WorldMapScreen map) {
        super(text("list"));
        this.map = map;
    }

    @Override protected void init() {
        font = ArcaneFont.get();
        panel = Math.min(446, width - 20);
        rows = Math.max(1, (height - 98) / 27);
        left = (width - panel) / 2;
        top = (height - (rows * 27 + 88)) / 2;
        localActions.clear();
        button("map_tab", 0, 0, 65, this::onClose);
        filter = new EditBox(font, left + 8, top + 26, panel - 116, 17, text("search"));
        filter.setHint(text("search"));
        filter.setResponder(value -> scroll = 0);
        addRenderableWidget(filter);
        button("sort", panel - 102, 25, 94, () -> { distanceOrder = !distanceOrder; scroll = 0; });
        int y = 47 + rows * 27, part = (panel - 16) / 3;
        travel = button("travel", 8, y, part - 2, () -> open("travel"));
        localActions.add(button("view_map", 8 + part, y, part - 2, () -> open("center")));
        edit = button("edit", 8 + part * 2, y, part, () -> open("edit"));
        marker = button("map_marker", 8, y + 19, part - 2, () -> toggle(false));
        beam = button("map_beam", 8 + part, y + 19, part - 2, () -> toggle(true));
        delete = button("delete", 8 + part * 2, y + 19, part, () -> open("delete"));
    }

    private Button button(String key, int x, int y, int w, Runnable action) {
        return addRenderableWidget(new Button(left+x, top+y, w, 17, text(key),
                ignored -> action.run(), ignored -> text(key)) {
            @Override protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                ArcaneGraphics.surface(gui,getX(),getY(),getWidth(),getHeight(),PANEL,
                        active && isHoveredOrFocused() ? SELECTION : INNER_EDGE,1);
                ArcaneSkin.centerText(gui,font,font.plainSubstrByWidth(getMessage().getString(),getWidth()-6).isEmpty()
                        ? Component.empty() : Component.literal(font.plainSubstrByWidth(getMessage().getString(),getWidth()-6)),
                        getX()+getWidth()/2,getY()+4,active ? IVORY : MUTED);
            }
        });
    }

    private java.util.List<Waypoint> entries() {
        var name = filter.getValue().strip().toLowerCase(Locale.ROOT);
        Comparator<Waypoint> byName = Comparator.comparing(Waypoint::name, String.CASE_INSENSITIVE_ORDER).thenComparing(Waypoint::id);
        return MapMarkers.all().stream().filter(p -> p.name().toLowerCase(Locale.ROOT).contains(name))
                .sorted(distanceOrder ? Comparator.comparingDouble(this::distance).thenComparing(byName) : byName).toList();
    }
    private boolean local(Waypoint point) {
        return point != null && minecraft.level != null && (point.dimension().isEmpty()
                || point.dimension().equals(minecraft.level.dimension().location().toString()));
    }
    private double distance(Waypoint point) {
        if (!local(point) || minecraft.player == null) return Double.POSITIVE_INFINITY;
        return Math.sqrt(minecraft.player.distanceToSqr(point.x()+.5,
                point.y()==Integer.MIN_VALUE ? minecraft.player.getY() : point.y(),point.z()+.5));
    }
    private Waypoint current() {
        return MapMarkers.all().stream().filter(p -> p.id().equals(selected)).findFirst().orElse(null);
    }
    private void open(String action) {
        var point = current();
        if (point != null && (!(action.equals("travel") || action.equals("center")) || local(point))) map.openFromList(point,action);
    }
    private void toggle(boolean light) {
        var point = current();
        if (point != null) {
            if (light) WorldWaypointMarkers.toggleBeam(point);
            else WorldWaypointMarkers.toggle(point);
        }
    }
    @Override public void render(GuiGraphics gui, int mx, int my, float partial) {
        renderBackground(gui);
        ArcaneGraphics.surface(gui,left,top+20,panel,rows*27+68,BACKGROUND,OUTER_EDGE,1);
        ArcaneSkin.centerText(gui,font,title,left+panel/2,top+5,IVORY);
        var points = entries();
        scroll = Math.min(scroll, Math.max(0,points.size()-rows));
        if (points.isEmpty()) gui.drawString(font,text("empty_list"),left+10,top+56,MUTED,false);
        for (int i=0;i<rows && i+scroll<points.size();i++) {
            var p = points.get(i+scroll);
            int y = top+46+i*27;
            if (p.id().equals(selected)) gui.fill(left+6,y,left+panel-6,y+25,PANEL);
            MapMarkers.dot(gui,left+15,y+8,p.color());
            String details = p.x()+" / "+(p.y()==Integer.MIN_VALUE?"—":p.y())+" / "+p.z()
                    +(local(p)?"  ·  "+Math.round(distance(p))+" m":"");
            gui.drawString(font,font.plainSubstrByWidth(p.name()+"  ·  "+p.dimension(),panel-37),left+24,y+2,IVORY,false);
            gui.drawString(font,details,left+24,y+14,MUTED,false);
        }
        var point = current();
        travel.active = local(point) && point.available();
        localActions.forEach(button -> button.active=local(point));
        marker.active=beam.active=edit.active=delete.active=point!=null;
        if (point!=null) {
            marker.setMessage(text(WorldWaypointMarkers.visible(point)?"hide_world":"show_world"));
            beam.setMessage(text(WorldWaypointMarkers.beamVisible(point)?"hide_beam":"show_beam"));
        }
        super.render(gui,mx,my,partial);
    }
    @Override public boolean mouseClicked(double mx,double my,int button) {
        int row = (int)Math.floor((my-top-46)/27);
        var points = entries();
        if(button==0 && mx>=left && mx<left+panel && row>=0 && row<rows && scroll+row<points.size()) {
            selected=points.get(scroll+row).id();
            return true;
        }
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseScrolled(double mx,double my,double delta) {
        scroll=Math.max(0,Math.min(Math.max(0,entries().size()-rows),scroll-(int)Math.signum(delta)));
        return true;
    }
    @Override public void tick() { if (minecraft.player==null) minecraft.setScreen(null); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(map); }
    private static net.minecraft.network.chat.MutableComponent text(String key) { return Component.translatable("toe.waypoint."+key); }
}
