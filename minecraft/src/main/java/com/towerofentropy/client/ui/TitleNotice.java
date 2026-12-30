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
    private TitleNotice() {}
    public static void accept(int index) {
        var choices=Titles.Title.values();
        if(index<0 || index>=choices.length) return;
        var name=Component.translatable("toe.title."+choices[index].key());
        TopNotices.enqueue(new TopNotices.Notice(
                TopNotices.Kind.TITLE,
                Component.translatable("toe.title.unlocked"),
                name,
                76,
                0xFFEAD2,
                0xE0D2B8,
                1.65f,
                1.25f,
                () -> {
                    var player=Minecraft.getInstance().player;
                    if(player!=null) player.playSound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,.18f,.8f);
                }));
    }
    static void render(ForgeGui forge,GuiGraphics gui,float partial,int width,int height) {
        // Rendered via TopNotices unified queue.
    }
}
