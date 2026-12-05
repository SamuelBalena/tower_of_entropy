package com.towerofentropy.dimensions;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class DungeonTowerCommands {
    private DungeonTowerCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe").then(Commands.literal("tower")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("list").executes(context -> {
                    context.getSource().sendSuccess(() -> Component.literal(String.join(", ", DimensionTheme.BUILT_INS)), false);
                    return DimensionTheme.BUILT_INS.size();
                }))
                .then(Commands.literal("locate").then(themeArgument().executes(context -> {
                    var source = context.getSource();
                    String theme = StringArgumentType.getString(context, "theme");
                    if (!valid(source, theme)) return 0;
                    return source.getServer().getCommands().performPrefixedCommand(source,
                            "locate structure towerofentropy:dungeon_tower_" + theme);
                })))
                .then(Commands.literal("place").then(themeArgument().executes(context -> place(
                        context.getSource(), StringArgumentType.getString(context, "theme")))))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> themeArgument() {
        return Commands.argument("theme", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(DimensionTheme.BUILT_INS, builder));
    }

    private static boolean valid(CommandSourceStack source, String theme) {
        if (source.getLevel().dimension() == Level.OVERWORLD && DimensionTheme.BUILT_INS.contains(theme)) return true;
        source.sendFailure(Component.translatable("toe.tower.invalid"));
        return false;
    }

    private static int place(CommandSourceStack source, String theme) {
        if (!valid(source, theme)) return 0;
        var level = source.getLevel();
        var origin = BlockPos.containing(source.getPosition());
        var template = level.getStructureManager().get(new ResourceLocation("towerofentropy", "dungeon_towers/" + theme));
        if (template.isEmpty()) return 0;
        var size = template.get().getSize();
        var last = origin.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1);
        if (level.isOutsideBuildHeight(origin) || level.isOutsideBuildHeight(last)) {
            source.sendFailure(Component.translatable("toe.tower.space"));
            return 0;
        }
        for (var pos : BlockPos.betweenClosed(origin, last)) {
            if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.isEmptyBlock(pos)) {
                source.sendFailure(Component.translatable("toe.tower.space"));
                return 0;
            }
        }
        boolean placed = template.get().placeInWorld(level, origin, origin,
                new StructurePlaceSettings(), level.getRandom(), 3);
        if (placed) source.sendSuccess(() -> Component.translatable("toe.tower.placed", Component.translatable("toe.dungeon." + theme)), true);
        return placed ? 1 : 0;
    }
}
