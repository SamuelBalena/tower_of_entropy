package com.towerofentropy.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class DimensionAtmospheres {
    private static final List<String> THEMES = List.of("original", "volcanic", "swamp", "fungal", "crystal",
            "putrid", "desert", "ancestral_forest", "glacial", "dark_forest", "crimson", "primordial_jungle",
            "drowned", "scarlet_canyons", "corrupted", "titan_peaks");
    private static ClientLevel world;
    private static ClientLevel previewWorld;
    private static int automatic;
    private static int preview = -1;
    private static volatile boolean uniformRegistered;

    private DimensionAtmospheres() {}

    // Oculus is runtime-only, so resolve its public uniform interface from its own loader.
    public static void registerUniform(Object holder) throws ReflectiveOperationException {
        var loader = holder.getClass().getClassLoader();
        String prefix = "net.irisshaders.iris.gl.uniform.";
        var api = Class.forName(prefix + "UniformHolder", false, loader);
        var frequency = Class.forName(prefix + "UniformUpdateFrequency", false, loader);
        api.getMethod("uniform1i", frequency, String.class, IntSupplier.class)
                .invoke(holder, frequency.getField("PER_FRAME").get(null), "toeDungeonAtmosphere",
                        (IntSupplier) DimensionAtmospheres::active);
        uniformRegistered = true;
    }

    private static int active() {
        var level = Minecraft.getInstance().level;
        if (preview >= 0 && previewWorld == level) return preview;
        return level == world ? automatic : 0;
    }

    public static String profile() {
        return THEMES.get(active());
    }

    public static boolean bridgeRegistered() {
        return uniformRegistered;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        if (world != level) {
            world = level;
            automatic = 0;
            preview = -1;
            previewWorld = null;
        }
        if (automatic != 0 || level == null || minecraft.player == null) return;
        var dimension = level.dimension().location();
        if (!dimension.getNamespace().equals("towerofentropy") || !dimension.getPath().startsWith("temporary/")
                || !level.hasChunkAt(minecraft.player.blockPosition())) return;
        var biome = level.getBiome(minecraft.player.blockPosition()).unwrapKey();
        if (biome.isEmpty() || !biome.get().location().getNamespace().equals("towerofentropy")) return;
        String path = biome.get().location().getPath();
        if (path.startsWith("dungeon_")) automatic = Math.max(0, THEMES.indexOf(path.substring(8)));
        else if (List.of("basalt_mountains", "ash_plains", "magma_valleys", "volcanic_caves").contains(path))
            automatic = THEMES.indexOf("volcanic");
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        world = null;
        previewWorld = null;
        automatic = 0;
        preview = -1;
    }

    @SubscribeEvent
    public static void commands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe").then(Commands.literal("atmosphere")
                .then(Commands.literal("info").executes(context -> {
                    var level = Minecraft.getInstance().level;
                    context.getSource().sendSystemMessage(Component.literal("Atmosphere " + profile()
                            + " | " + (level == null ? "offline" : level.dimension().location())
                            + " | Oculus uniform registered: " + bridgeRegistered()));
                    return 1;
                }))
                .then(Commands.literal("list").executes(context -> {
                    context.getSource().sendSystemMessage(Component.literal(String.join(", ", THEMES)));
                    return 1;
                }))
                .then(Commands.literal("preview").then(Commands.argument("theme", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(THEMES, builder))
                        .executes(context -> {
                            int choice = THEMES.indexOf(StringArgumentType.getString(context, "theme"));
                            var client = Minecraft.getInstance();
                            if (choice < 0 || client.level == null) return 0;
                            previewWorld = client.level;
                            preview = choice;
                            return 1;
                        })))
                .then(Commands.literal("reset").executes(context -> {
                    preview = -1;
                    previewWorld = null;
                    return 1;
                }))));
    }
}
