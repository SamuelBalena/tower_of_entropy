package com.towerofentropy;

import net.minecraftforge.fml.common.Mod;

@Mod(TowerOfEntropy.MOD_ID)
public final class TowerOfEntropy {
    public static final String MOD_ID = "towerofentropy";

    public TowerOfEntropy() {
        com.towerofentropy.dimensions.NaturalScatterFeature.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.dimensions.DungeonLandmarkFeature.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.dimensions.DungeonCaveFeature.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.dimensions.DimensionPortals.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.dimensions.DungeonEntryMenu.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.combat.ClassArsenal.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.combat.ClassArmor.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.rpg.GearOrbs.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.rpg.JewelryItems.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.rpg.GearLoot.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.inventory.BackpackSlot.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.inventory.CoinPouchItem.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.inventory.CoinPouchMenu.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.inventory.QuickCraftMenu.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.world.TreeFoundation.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.world.VineFoundation.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.world.FloraGeology.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.world.ReforgedBiomes.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.world.ExclusiveOverworld.register(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.towerofentropy.animation.ActionNetwork.register();
        com.towerofentropy.exploration.WaypointNetwork.register();
        com.towerofentropy.rpg.RpgNetwork.register();
        com.towerofentropy.rpg.PassiveTreeNetwork.register();
        com.towerofentropy.rpg.GearOrbsNetwork.register();
        com.towerofentropy.rpg.CharacterUiNetwork.register();
        com.towerofentropy.inventory.CoinPouchNetwork.register();
        com.towerofentropy.dimensions.TowerRunNetwork.register();
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER,
            com.towerofentropy.rpg.RpgConfig.SPEC,"towerofentropy-rpg-server.toml");
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER,
            com.towerofentropy.inventory.DeathEquipment.SPEC, "towerofentropy-death-server.toml");
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER,
            com.towerofentropy.exploration.Waypoints.SPEC, "towerofentropy-waypoints-server.toml");
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.CLIENT,
            com.towerofentropy.client.ui.HudConfig.SPEC, "towerofentropy-hud-client.toml");
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.CLIENT,
            com.towerofentropy.client.camera.CameraSettings.SPEC, "towerofentropy-camera-client.toml");
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER,
            com.towerofentropy.movement.SprintJump.SPEC, "towerofentropy-jump-server.toml");
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER,
            com.towerofentropy.movement.WallSlide.SPEC, "towerofentropy-wall-server.toml");
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.CLIENT,
            com.towerofentropy.animation.VisualTuning.SPEC,"towerofentropy-visual-client.toml");
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER,
            com.towerofentropy.combat.CombatConfig.SPEC, "towerofentropy-combat-server.toml");
    }
}
