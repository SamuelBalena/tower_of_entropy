package com.towerofentropy.horizonqa;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class PlayableMenuCheck {
    private static boolean checked;

    @SubscribeEvent
    public static void checkMenu(TickEvent.ClientTickEvent event) {
        if (checked || event.phase != TickEvent.Phase.END) return;
        Minecraft game = Minecraft.getInstance();
        if (!(game.screen instanceof TitleScreen title) || game.getOverlay() != null) return;
        checked = true;

        for (String id : new String[]{"forge", "towerofentropy", "polymesh", "cpm", "embeddium", "oculus", "distanthorizons"}) {
            var mod = ModList.get().getModContainerById(id)
                    .orElseThrow(() -> new IllegalStateException("Missing playable mod " + id));
            LogUtils.getLogger().info("TOE_HORIZON_PLAYABLE mod={} version={}", id, mod.getModInfo().getVersion());
        }
        var options = new OptionsScreen(title, game.options);
        game.setScreen(options);
        var button = options.children().stream()
                .filter(Button.class::isInstance)
                .map(Button.class::cast)
                .filter(widget -> widget.getClass().getName().startsWith("com.seibel.distanthorizons."))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Distant Horizons options button missing"));
        button.onPress();
        if (game.screen == null || !game.screen.getClass().getName().startsWith("com.seibel.distanthorizons.")) {
            throw new IllegalStateException("Distant Horizons options screen did not open");
        }
        LogUtils.getLogger().info("TOE_HORIZON_PLAYABLE options=PASS screen={}", game.screen.getClass().getName());
        game.stop();
    }
}
