package com.towerofentropy.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Optional keybind to toggle numeric values on HUD resource bars. */
@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HudKeys {
    public static final KeyMapping TOGGLE_RESOURCE_NUMBERS = new KeyMapping(
            "key.towerofentropy.hud_numbers",
            InputConstants.UNKNOWN.getValue(),
            "key.categories.towerofentropy");
    public static final KeyMapping OPEN_HUD_CONFIG = new KeyMapping(
            "key.towerofentropy.hud_config",
            InputConstants.UNKNOWN.getValue(),
            "key.categories.towerofentropy");

    private HudKeys() {}

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_RESOURCE_NUMBERS);
        event.register(OPEN_HUD_CONFIG);
    }

    @Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
    public static final class Input {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            while (TOGGLE_RESOURCE_NUMBERS.consumeClick()) {
                boolean next = !HudConfig.NUMBERS.get();
                HudConfig.NUMBERS.set(next);
                HudConfig.NUMBERS.save();
            }
            while (OPEN_HUD_CONFIG.consumeClick()) {
                HudConfigScreen.open();
            }
        }
    }
}
