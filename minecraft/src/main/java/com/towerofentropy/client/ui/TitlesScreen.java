package com.towerofentropy.client.ui;

import com.towerofentropy.rpg.RpgNetwork;
import com.towerofentropy.rpg.Titles.Title;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class TitlesScreen extends Screen {
    private static final String[] CATEGORIES={"all","combat","exploration","dungeons","gathering","crafting","progression"};
    private final Screen parent;
    private int mode, scroll, left, top, panel, rows;
    private Title selected;
    private Button equip, category;
    TitlesScreen(Screen parent) { super(Component.translatable("toe.title.menu"));this.parent=parent; }
    @Override protected void init() {
        font=ArcaneFont.get();
        panel=CharacterTabs.panelWidth(width); rows=Math.max(2,(height-124)/18);
        left=(width-panel)/2; top=Math.max(CharacterTabs.BAR_HEIGHT+8,(height-rows*18-94)/2+8);
        category=button(left+7,top+31,Math.min(100,panel/3),"toe.title.all",()->{
            mode=(mode+1)%CATEGORIES.length;scroll=0;
        });
        equip=button(left+panel-108,top+rows*18+70,100,"toe.title.equip",
                ()->{if(selected!=null){RpgNetwork.title(selected.ordinal());com.towerofentropy.rpg.CharacterUiNetwork.requestStatus();}});
        RpgNetwork.title(-1);
    }
    private Button button(int x,int y,int w,String key,Runnable action) {
        return addRenderableWidget(new Button(x,y,w,17,Component.translatable(key),ignored->action.run(),
                ignored->Component.translatable(key)) {
            @Override protected void renderWidget(GuiGraphics gui,int mouseX,int mouseY,float partial) {
                ArcaneGraphics.button(gui,getX(),getY(),getWidth(),getHeight(),active&&isHoveredOrFocused(),false,1);
                ArcaneSkin.centerText(gui,font,getMessage(),getX()+getWidth()/2,getY()+4,active?IVORY:MUTED);
            }
        });
    }
    private java.util.List<Title> entries() {
        return java.util.Arrays.stream(Title.values()).filter(t->mode==0||t.category.equals(CATEGORIES[mode])).toList();
    }
    @Override public void render(GuiGraphics gui,int mx,int my,float partial) {
        renderBackground(gui);
        CharacterTabs.renderBar(gui,this,CharacterTabs.Tab.TITLES,left,top,panel,mx,my);
        ArcaneGraphics.panel(gui,left,top,panel,rows*18+94,1);
        var data=ClientRpg.titles();
        long unlocked=data.getLong("unlocked"), wearing=data.getLong("equipped");
        ArcaneSkin.centerText(gui,font,title,width/2,top+5,IVORY);
        ArcaneSkin.centerText(gui,font,Component.translatable("toe.title.count",Long.bitCount(unlocked),Long.bitCount(wearing)),
                width/2,top+17,MUTED);
        category.setMessage(Component.translatable("toe.title."+CATEGORIES[mode]));
        int shown=0;
        int cell=Math.max(18,(panel-20)/5);
        for(var t:Title.values()) if((wearing&t.bit())!=0 && shown<5) {
            gui.drawString(font,font.plainSubstrByWidth(name(t).getString(),cell-4),left+10+shown++*cell,top+49,GOLD,false);
        }
        while(shown<5) gui.drawString(font,"—",left+10+shown++*cell,top+49,MUTED,false);
        var entries=entries();
        scroll=Math.min(scroll,Math.max(0,entries.size()-rows));
        for(int i=0;i<rows&&scroll+i<entries.size();i++) {
            var t=entries.get(scroll+i);
            int y=top+60+i*18;
            if(t==selected) ArcaneGraphics.sunkenSlot(gui,left+6,y,panel-12,17,true,1);
            int color=(wearing&t.bit())!=0?GOLD:(unlocked&t.bit())!=0?IVORY:MUTED;
            gui.drawString(font,font.plainSubstrByWidth(name(t).getString(),panel-94),left+10,y+4,color,false);
            String progress=Math.min(data.getInt(t.counter),t.target)+" / "+t.target;
            gui.drawString(font,progress,left+panel-12-font.width(progress),y+4,color,false);
        }
        equip.active=selected!=null&&(unlocked&selected.bit())!=0;
        equip.setMessage(Component.translatable(selected!=null&&(wearing&selected.bit())!=0?"toe.title.remove":"toe.title.equip"));
        if(selected!=null) {
            String key="toe.title."+selected.key()+".help";
            gui.drawString(font,font.plainSubstrByWidth(Component.translatable(key).getString(),panel-126),
                    left+9,top+rows*18+73,MUTED,false);
        }
        super.render(gui,mx,my,partial);
    }
    @Override public boolean mouseClicked(double mx,double my,int button) {
        if (CharacterTabs.handleClick(this,CharacterTabs.Tab.TITLES,left,top,panel,mx,my,button)) return true;
        var entries=entries();
        int index=(int)Math.floor((my-top-60)/18);
        if(button==0&&mx>=left&&mx<left+panel&&index>=0&&index<rows&&index+scroll<entries.size()) {
            selected=entries.get(index+scroll);return true;
        }
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseScrolled(double mx,double my,double delta) {
        scroll=Math.max(0,Math.min(Math.max(0,entries().size()-rows),scroll-(int)Math.signum(delta)));return true;
    }
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
    private static Component name(Title title){return Component.translatable("toe.title."+title.key());}
}
