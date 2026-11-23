package com.towerofentropy.client.studio;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class StudioAccess {
    private static AnimationStudioScreen suspended;
    private static net.minecraft.client.player.LocalPlayer owner;
    private static final KeyMapping OPEN = new KeyMapping("key.towerofentropy.animation_studio",
            KeyConflictContext.IN_GAME, com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F8, "key.categories.towerofentropy");

    @Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) { event.register(OPEN); }
    }

    @SubscribeEvent public static void commands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe_animstudio").executes(context -> {
            Minecraft.getInstance().tell(StudioAccess::open);
            return 1;
        }));
        event.getDispatcher().register(Commands.literal("toe_studio_play")
                .then(Commands.argument("animação", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                        .executes(context -> execute(() -> StudioWorld.play(com.mojang.brigadier.arguments.StringArgumentType.getString(context, "animação"))))));
        event.getDispatcher().register(Commands.literal("toe_studio_stop").executes(context -> execute(StudioWorld::stop)));
        event.getDispatcher().register(Commands.literal("toe_studio_pause").executes(context -> execute(StudioWorld::pause)));
        event.getDispatcher().register(Commands.literal("toe_studio_restart").executes(context -> execute(StudioWorld::restart)));
        event.getDispatcher().register(Commands.literal("toe_studio_loop").executes(context -> execute(StudioWorld::loop)));
        event.getDispatcher().register(Commands.literal("toe_studio_reload").executes(context -> execute(StudioWorld::reload)));
        event.getDispatcher().register(Commands.literal("toe_studio_speed")
                .then(Commands.argument("velocidade", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(.25, 3))
                        .executes(context -> execute(() -> StudioWorld.speed(
                                com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(context, "velocidade"))))));
    }

    private interface Action { void run() throws java.io.IOException; }
    private static int execute(Action action) {
        var mc = Minecraft.getInstance();
        mc.tell(() -> {
            try { action.run(); }
            catch (java.io.IOException | RuntimeException failure) {
                if (mc.player != null) mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        failure.getMessage() == null ? "Animação indisponível" : failure.getMessage()), false);
            }
        });
        return 1;
    }

    static void testing(AnimationStudioScreen screen) {
        var mc = Minecraft.getInstance();
        suspended = screen;
        owner = mc.player;
        mc.setScreen(null);
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && owner != Minecraft.getInstance().player) {
            owner = null;
            suspended = null;
        }
        if (event.phase == TickEvent.Phase.END && OPEN.consumeClick()) {
            if (Minecraft.getInstance().screen == null) open();
        }
    }

    static void open() {
        var client = Minecraft.getInstance();
        StudioWorld.stop();
        if (suspended != null && owner == client.player) {
            var screen = suspended;
            suspended = null;
            client.setScreen(screen);
            return;
        }
        if (!(client.screen instanceof AnimationStudioScreen))
            client.setScreen(new AnimationStudioScreen(client.screen instanceof net.minecraft.client.gui.screens.ChatScreen ? null : client.screen));
    }
}
