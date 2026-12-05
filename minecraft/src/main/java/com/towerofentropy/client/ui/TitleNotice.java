package com.towerofentropy.client.ui;

import com.towerofentropy.rpg.Titles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
public final class TitleNotice {
    private static final java.util.ArrayDeque<Titles.Title> QUEUE=new java.util.ArrayDeque<>();
    private static Titles.Title active;
    private static int ticks;
    private TitleNotice() {}
    public static void accept(int index) {
        var choices=Titles.Title.values();
        if(index>=0 && index<choices.length && QUEUE.size()<40) QUEUE.add(choices[index]);
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.getInstance();
        if(mc.player==null) {QUEUE.clear();active=null;ticks=0;return;}
        if(mc.isPaused())return;
        if(ticks>0) --ticks;
        if(ticks==0) {
            active=QUEUE.poll();
            if(active!=null) {
                ticks=76;
                mc.player.playSound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,.18f,.8f);
            }
        }
    }
    static void render(ForgeGui forge,GuiGraphics gui,float partial,int width,int height) {
        if(active==null || forge.getMinecraft().options.hideGui) return;
        int alpha=(int)(255*Math.min(1,Math.min((76-ticks+partial)/8f,(ticks-partial)/14f)));
        if(alpha<8)return;
        var font=ArcaneFont.get();
        var name=Component.translatable("toe.title."+active.key());
        int y=(int)(height*.55);
        ArcaneSkin.centerText(gui,font,Component.translatable("toe.title.unlocked"),width/2,y,alpha<<24|0xe0d2b8);
        ArcaneSkin.centerText(gui,font,name,width/2,y+13,alpha<<24|0xe0d2b8);
    }
}
