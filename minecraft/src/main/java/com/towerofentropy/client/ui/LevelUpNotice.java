package com.towerofentropy.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class LevelUpNotice {
    private static final int DURATION = 68;
    private static int level, points;

    public static void accept(int newLevel, int awarded) {
        level = newLevel;
        points = awarded;
        var title = Component.translatable("toe.rpg.level_up");
        var details = Component.translatable("toe.rpg.level_up_details", level, points);
        TopNotices.enqueue(new TopNotices.Notice(
                TopNotices.Kind.LEVEL_UP,
                title,
                details,
                DURATION,
                0xFFEAD2,
                0xE0D2B8,
                1.75f,
                1.25f,
                () -> {
                    var player = Minecraft.getInstance().player;
                    if (player != null) player.playSound(SoundEvents.PLAYER_LEVELUP, .25f, 1f);
                }));
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        level = points = 0;
    }

    static void render(ForgeGui forge, GuiGraphics gui, float partial, int width, int height) {
        // Rendered via TopNotices unified queue.
    }
}
