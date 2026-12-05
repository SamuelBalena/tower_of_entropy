package com.towerofentropy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class DragonElytraPack {
    private static final net.minecraft.resources.ResourceLocation WINGS =
            new net.minecraft.resources.ResourceLocation("minecraft","textures/entity/elytra.png");
    private DragonElytraPack() {}

    public static boolean usePlayerElytra(net.minecraft.client.player.AbstractClientPlayer player) {
        return !selected() && player.isElytraLoaded();
    }

    public static boolean usePlayerCape(net.minecraft.client.player.AbstractClientPlayer player) {
        return !selected() && player.isCapeLoaded();
    }

    private static boolean selected() {
        return Minecraft.getInstance().getResourceManager().getResource(WINGS)
                .map(resource->resource.sourcePackId().equals("towerofentropy:elytra_ender_dragon"))
                .orElse(false);
    }

    @SubscribeEvent
    public static void register(AddPackFindersEvent event) {
        if(event.getPackType()!=PackType.CLIENT_RESOURCES || Boolean.getBoolean("toe.elytra.vanilla")) return;
        var file=net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get()
                .resolve("config/towerofentropy/elytra_ender_dragon-1.0.1-mc1.20.1.zip").toFile();
        if(!file.isFile()) return;
        event.addRepositorySource(accept->{
            var pack=Pack.readMetaAndCreate("towerofentropy:elytra_ender_dragon",
                    Component.literal("Elytra (Ender Dragon)"),true,
                    id->new FilePackResources(id,file,false),PackType.CLIENT_RESOURCES,
                    Pack.Position.TOP,PackSource.BUILT_IN);
            if(pack!=null) accept.accept(pack);
        });
    }
}
