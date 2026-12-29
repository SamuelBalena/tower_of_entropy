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
        String[] armorParts = {
            "warrior_helmet_head",
            "warrior_chestplate_body", "warrior_chestplate_right_arm", "warrior_chestplate_left_arm",
            "warrior_leggings_waist", "warrior_leggings_right_leg", "warrior_leggings_left_leg",
            "warrior_boots_right_leg", "warrior_boots_left_leg",
            "archer_hood_head",
            "archer_chestplate_body", "archer_chestplate_right_arm", "archer_chestplate_left_arm",
            "archer_leggings_waist", "archer_leggings_right_leg", "archer_leggings_left_leg",
            "archer_boots_right_leg", "archer_boots_left_leg",
            "mage_hat_head",
            "mage_chestplate_body", "mage_chestplate_right_arm", "mage_chestplate_left_arm",
            "mage_leggings_waist", "mage_leggings_right_leg", "mage_leggings_left_leg",
            "mage_boots_right_leg", "mage_boots_left_leg"
        };
        for (String part : armorParts) {
            event.register(new ResourceLocation("towerofentropy", "item/armor/" + part));
        }
    }
}
