package com.towerofentropy.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.towerofentropy.inventory.CoinPouchMenu;
import com.towerofentropy.inventory.CoinPouchNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class CoinPouchKeys {
    private static final KeyMapping OPEN = new KeyMapping("key.towerofentropy.coin_pouch",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.towerofentropy");

    @Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(OPEN);
        }

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> MenuScreens.register(CoinPouchMenu.TYPE.get(), CoinPouchScreen::new));
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (OPEN.consumeClick()) {
            var mc = Minecraft.getInstance();
            if (mc.player != null && mc.screen == null) {
                CoinPouchNetwork.openFromKeybind();
            }
        }
    }

    private CoinPouchKeys() {}
}
