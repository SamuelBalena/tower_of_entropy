package com.towerofentropy.client.ui;

import com.towerofentropy.combat.ClassArsenal;
import com.towerofentropy.rpg.RpgData.Role;
import com.towerofentropy.rpg.RpgNetwork;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

final class ClassSelectionScreen extends Screen {
    private static final int GAP=7, INSET=7, LINE=9, HEADER=18, WEAPONS=33;
    private static final int INK=0xff201713, IVORY=0xfff5e7cc, MUTED=0xffccb99c;
    private static final int METAL=0xff725644, LIGHT_METAL=0xffae8662, DARK_METAL=0xff37271f;

    private record Weapon(ItemStack icon, String key) {}
    private record ClassCard(Role role, String key, int color, int header, List<Weapon> weapons) {
        Component text(String part) { return Component.translatable("toe.rpg.selection."+key+"."+part); }
        ResourceLocation texture() { return new ResourceLocation("towerofentropy","textures/gui/classes/"+key+".png"); }
    }

    private final List<ClassCard> cards=List.of(
            new ClassCard(Role.WARRIOR,"warrior",0xffdb8c73,0xff542922,List.of(
                    new Weapon(new ItemStack(Items.IRON_SWORD),"sword_shield"),new Weapon(new ItemStack(Items.IRON_AXE),"axe"))),
            new ClassCard(Role.ARCHER,"archer",0xffa5c486,0xff34472b,List.of(
                    new Weapon(new ItemStack(Items.BOW),"bow"),new Weapon(item("ranger_dagger"),"daggers"))),
            new ClassCard(Role.MAGE,"mage",0xffcbb1ee,0xff49325f,List.of(
                    new Weapon(new ItemStack(ClassArsenal.GRIMOIRE.get()),"grimoire"),new Weapon(item("arcane_dagger"),"dagger"))));
    private final CardButton[] buttons=new CardButton[3];
    private int left, panelWidth, top, viewTop, viewBottom, cardWidth, cardHeight, artHeight, loreHeight, scroll;
    private int bodyLine;
    private float bodyScale;
    private Role selection;
    private boolean pending;
    private Button confirm;

    ClassSelectionScreen() { super(Component.translatable("toe.rpg.choose")); }

    private static ItemStack item(String path) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("towerofentropy",path)));
    }

    @Override protected void init() {
        font=ArcaneFont.get();
        cardWidth=Math.min(170,(width-36-2*GAP)/3);
        panelWidth=3*cardWidth+2*GAP+14;
        left=(width-panelWidth)/2;
        bodyScale=height<280?.84f:1f;
        bodyLine=Math.round(LINE*bodyScale);
        int textWidth=(int)((cardWidth-2*INSET)/bodyScale);
        var lore=cards.stream().map(card->font.split(card.text("lore"),textWidth)).toList();
        var play=cards.stream().map(card->font.split(card.text("playstyle"),textWidth)).toList();
        loreHeight=13+bodyLine*lore.stream().mapToInt(List::size).max().orElseThrow();
        int playHeight=13+bodyLine*play.stream().mapToInt(List::size).max().orElseThrow();
        int cardTextHeight=HEADER+loreHeight+WEAPONS+playHeight+9;
        artHeight=Mth.clamp(height-68-cardTextHeight,38,Math.min(102,Math.max(38,height/3)));
        cardHeight=cardTextHeight+artHeight;
        int panelHeight=Math.min(height-12,cardHeight+56);
        top=(height-panelHeight)/2;
        viewTop=top+23;
        viewBottom=top+panelHeight-31;
        scroll=Mth.clamp(scroll,0,maxScroll());
        for (int i=0;i<cards.size();i++) {
            var card=cards.get(i);
            buttons[i]=addRenderableWidget(new CardButton(left+7+i*(cardWidth+GAP),card,lore.get(i),play.get(i)));
        }
        confirm=addRenderableWidget(new Button(width/2-60,viewBottom+6,120,19,
                Component.translatable("toe.rpg.confirm"),ignored->submit(),label->label.get()) {
            @Override protected void renderWidget(GuiGraphics gui,int x,int y,float partial) {
                frame(gui,getX(),getY(),getWidth(),getHeight(),active&&isHoveredOrFocused()?0xffddb187:METAL,
                        active?0xff593826:0xff382c25);
                center(gui,getMessage(),getX()+getWidth()/2,getY()+5,active?IVORY:MUTED);
            }
        });
        updateButtons();
    }

    private void submit() {
        if (selection==null || pending) return;
        pending=true;
        updateButtons();
        RpgNetwork.choose(selection.ordinal());
    }

    private void updateButtons() {
        confirm.active=selection!=null&&!pending;
        for (var button:buttons) button.active=!pending;
    }

    private int maxScroll() { return Math.max(0,cardHeight-(viewBottom-viewTop)); }

    @Override public boolean mouseScrolled(double x,double y,double delta) {
        if (x<left || x>=left+panelWidth || y<viewTop || y>=viewBottom || maxScroll()==0) return false;
        scrollBy(-(int)Math.signum(delta)*LINE*2);
        return true;
    }

    private void scrollBy(int delta) {
        scroll=Mth.clamp(scroll+delta,0,maxScroll());
        for (var button:buttons) button.setY(viewTop-scroll);
    }

    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if (maxScroll()>0 && (key==org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN || key==org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_UP)) {
            scrollBy(key==org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN?LINE*3:-LINE*3);
            return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }

    @Override public void render(GuiGraphics gui,int x,int y,float partial) {
        gui.fill(0,0,width,height,0xc014100e);
        frame(gui,left,top,panelWidth,viewBottom+31-top,METAL,0xff291e18);
        center(gui,title,width/2,top+8,IVORY);
        gui.enableScissor(left+6,viewTop,left+panelWidth-6,viewBottom);
        for (var button:buttons) button.render(gui,x,y,partial);
        gui.disableScissor();
        if (maxScroll()>0) {
            int thumb=Math.max(8,(viewBottom-viewTop)*(viewBottom-viewTop)/cardHeight);
            int thumbY=viewTop+(viewBottom-viewTop-thumb)*scroll/maxScroll();
            gui.fill(left+panelWidth-5,viewTop,left+panelWidth-3,viewBottom,DARK_METAL);
            gui.fill(left+panelWidth-5,thumbY,left+panelWidth-3,thumbY+thumb,LIGHT_METAL);
        }
        confirm.render(gui,x,y,partial);
    }

    private static void frame(GuiGraphics gui,int x,int y,int w,int h,int border,int background) {
        gui.fill(x+2,y,x+w-2,y+h,DARK_METAL);
        gui.fill(x,y+2,x+w,y+h-2,DARK_METAL);
        gui.fill(x+1,y+2,x+w-1,y+h-2,border);
        gui.fill(x+2,y+1,x+w-2,y+2,border);
        gui.fill(x+2,y+2,x+w-2,y+h-2,background);
    }

    private void center(GuiGraphics gui,Component label,int x,int y,int color) {
        gui.drawString(font,label,x-font.width(label)/2,y,color,false);
    }

    private final class CardButton extends Button {
        private final ClassCard card;
        private final List<FormattedCharSequence> lore, play;
        private final ResourceLocation texture;

        CardButton(int x,ClassCard card,List<FormattedCharSequence> lore,List<FormattedCharSequence> play) {
            super(x,viewTop-scroll,cardWidth,cardHeight,ClientRpg.title(card.role()),ignored->{
                selection=card.role();
                updateButtons();
            },Button.DEFAULT_NARRATION);
            this.card=card;
            this.lore=lore;
            this.play=play;
            texture=card.texture();
        }

        @Override public boolean isMouseOver(double x,double y) {
            return y>=viewTop && y<viewBottom && super.isMouseOver(x,y);
        }

        @Override protected boolean clicked(double x,double y) { return isMouseOver(x,y); }

        @Override protected void renderWidget(GuiGraphics gui,int mouseX,int mouseY,float partial) {
            int x=getX(), y=getY();
            boolean selected=selection==card.role(), highlighted=isMouseOver(mouseX,mouseY)||isFocused();
            frame(gui,x,y,cardWidth,cardHeight,selected?card.color():highlighted?LIGHT_METAL:METAL,INK);
            gui.fill(x+2,y+2,x+cardWidth-2,y+HEADER,card.header());
            if (highlighted) gui.fill(x+2,y+2,x+cardWidth-2,y+HEADER,0x16ffffff);
            if (selected) {
                gui.fill(x+4,y+5,x+6,y+HEADER-4,card.color());
                gui.fill(x+cardWidth-6,y+5,x+cardWidth-4,y+HEADER-4,card.color());
            }
            center(gui,getMessage(),x+cardWidth/2,y+6,IVORY);
            // Crop around the faces when the portrait has less vertical space.
            int imageWidth=cardWidth-4, imageTop=y+HEADER;
            float sourceHeight=Math.min(256,384f*artHeight/imageWidth);
            float sourceWidth=Math.min(384,256f*imageWidth/artHeight);
            gui.blit(texture,x+2,imageTop,imageWidth,artHeight,
                    (384-sourceWidth)/2,(256-sourceHeight)*.16f,Math.round(sourceWidth),Math.round(sourceHeight),384,256);
            int textX=x+INSET;
            int row=imageTop+artHeight+5;
            section(gui,textX,row,"lore",lore);
            row+=loreHeight;
            divider(gui,textX,row-3);
            label(gui,textX,row,"weapons");
            int weaponY=row+10;
            for (var weapon:card.weapons()) {
                gui.pose().pushPose();
                gui.pose().translate(textX,weaponY-1,0);
                gui.pose().scale(.625f,.625f,1);
                gui.renderItem(weapon.icon(),0,0);
                gui.pose().popPose();
                gui.drawString(font,Component.translatable("toe.rpg.selection.weapon."+weapon.key()),
                        textX+14,weaponY,IVORY,false);
                weaponY+=11;
            }
            row+=WEAPONS;
            divider(gui,textX,row-3);
            section(gui,textX,row,"playstyle",play);
        }

        private void divider(GuiGraphics gui,int x,int y) {
            gui.fill(x,y,getX()+cardWidth-INSET,y+1,0xff51392c);
        }

        private void label(GuiGraphics gui,int x,int y,String key) {
            gui.drawString(font,Component.translatable("toe.rpg.selection."+key),x,y,card.color(),false);
        }

        private void section(GuiGraphics gui,int x,int y,String key,List<FormattedCharSequence> lines) {
            label(gui,x,y,key);
            gui.pose().pushPose();
            gui.pose().translate(x,y+10,0);
            gui.pose().scale(bodyScale,bodyScale,1);
            int row=0;
            for (var line:lines) {
                gui.drawString(font,line,0,row,IVORY,false);
                row+=LINE;
            }
            gui.pose().popPose();
        }
    }
}
