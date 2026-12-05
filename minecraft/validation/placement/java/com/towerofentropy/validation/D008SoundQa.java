package com.towerofentropy.validation;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlayStreamingSourceEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class D008SoundQa {
    private static final boolean ENABLED = Boolean.getBoolean("toe.d008.sound.qa");
    private static volatile boolean streamed;
    private static int ticks;
    private static boolean finished;

    private D008SoundQa() {}

    public static boolean ready() {
        return !ENABLED || finished;
    }

    @SubscribeEvent
    public static void stream(PlayStreamingSourceEvent event) {
        if (!ENABLED || event.getSound().getSource() != SoundSource.MUSIC) return;
        var id = event.getSound().getLocation();
        LogUtils.getLogger().info("TOE_D008_SOUND stream={}", id);
        if (id.getNamespace().equals("towerofentropy") && id.getPath().equals("music.menu")) streamed = true;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || finished || event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (!(mc.screen instanceof TitleScreen) || mc.getOverlay() != null) return;
        if (streamed || ++ticks >= 400) {
            finished = true;
            LogUtils.getLogger().info("TOE_D008_SOUND {}", streamed ? "PASS" : "FAIL");
            if (!Boolean.getBoolean("toe.d008.world.qa")) mc.stop();
        }
    }
}
