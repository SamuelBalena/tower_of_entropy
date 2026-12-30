package com.towerofentropy.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Registers standalone 3D item models rendered directly in code (e.g., closed grimoire on the player's back). */
@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ExtraItemModels {
    private ExtraItemModels() {}

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        event.register(new ResourceLocation("towerofentropy", "item/grimoire_closed_3d_proto"));
        event.register(new ResourceLocation("towerofentropy", "item/coin_pouch_3d_proto"));
        event.register(new ResourceLocation("towerofentropy", "item/quiver_3d_proto"));
        event.register(new ResourceLocation("towerofentropy", "item/mage_scroll_3d_proto"));
    }
}
