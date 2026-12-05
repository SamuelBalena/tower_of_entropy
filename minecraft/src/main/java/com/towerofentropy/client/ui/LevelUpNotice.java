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
    private static int level, points, remaining;

    public static void accept(int newLevel, int awarded) {
        if (remaining == 0) {
            points = 0;
            var player = Minecraft.getInstance().player;
            if (player != null) player.playSound(SoundEvents.PLAYER_LEVELUP, .25f, 1f);
        }
        level = newLevel;
        points += awarded;
        remaining = DURATION;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        remaining = points = 0;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && remaining > 0 && !Minecraft.getInstance().isPaused()) remaining--;
    }

    static void render(ForgeGui forge, GuiGraphics gui, float partial, int width, int height) {
        if (remaining == 0 || forge.getMinecraft().options.hideGui) return;
        float time = remaining - partial;
        int alpha = (int)(255 * Mth.clamp(Math.min((DURATION - time) / 8, time / 16), 0, 1));
        if (alpha < 8) return;
        var font = ArcaneFont.get();
        int x = width / 2, y = (int)(height * .37);
        var title = Component.translatable("toe.rpg.level_up");
        var details = Component.translatable("toe.rpg.level_up_details", level, points);
        int half = Math.max(font.width(title), font.width(details)) / 2 + 7;
        gui.fill(x - half, y - 4, x + half, y + 25, (int)(alpha * .86f) << 24 | 0x171310);
        ArcaneSkin.centerText(gui, font, title, x, y, alpha << 24 | 0xe0d2b8);
        ArcaneSkin.centerText(gui, font, details, x, y + 13, alpha << 24 | 0xe0d2b8);
    }
}
