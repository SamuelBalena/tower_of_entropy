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
            "warrior_chestplate_body_upper", "warrior_chestplate_body_lower",
            "warrior_chestplate_right_arm_upper", "warrior_chestplate_right_arm_lower",
            "warrior_chestplate_left_arm_upper", "warrior_chestplate_left_arm_lower",
            "warrior_leggings_waist", "warrior_leggings_right_leg_upper", "warrior_leggings_right_leg_lower", "warrior_leggings_left_leg_upper", "warrior_leggings_left_leg_lower",
            "warrior_boots_right_leg_lower", "warrior_boots_left_leg_lower",
            "archer_hood_head",
            "archer_chestplate_body_upper", "archer_chestplate_body_lower",
            "archer_chestplate_right_arm_upper", "archer_chestplate_right_arm_lower",
            "archer_chestplate_left_arm_upper", "archer_chestplate_left_arm_lower",
            "archer_leggings_waist", "archer_leggings_right_leg_upper", "archer_leggings_right_leg_lower", "archer_leggings_left_leg_upper", "archer_leggings_left_leg_lower",
            "archer_boots_right_leg_lower", "archer_boots_left_leg_lower",
            "mage_hat_head",
            "mage_chestplate_body_upper", "mage_chestplate_body_lower",
            "mage_chestplate_right_arm_upper", "mage_chestplate_right_arm_lower",
            "mage_chestplate_left_arm_upper", "mage_chestplate_left_arm_lower",
            "mage_leggings_waist", "mage_leggings_right_leg_upper", "mage_leggings_right_leg_lower", "mage_leggings_left_leg_upper", "mage_leggings_left_leg_lower",
            "mage_boots_right_leg_lower", "mage_boots_left_leg_lower"
        };
        for (String part : armorParts) {
            event.register(new ResourceLocation("towerofentropy", "item/armor/" + part));
        }
    }
}
