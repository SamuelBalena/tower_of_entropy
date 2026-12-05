package com.towerofentropy.rpg;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class RpgCommands {
    private RpgCommands() {}

    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe").then(Commands.literal("item")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("inspect").executes(context -> {
                    var stack=context.getSource().getPlayerOrException().getMainHandItem();
                    if (!GearRolls.eligible(stack)) return 0;
                    context.getSource().sendSuccess(() -> Component.literal(
                            stack.getHoverName().getString()+" "+(stack.hasTag()?stack.getTag().getCompound("TowerGear"):"{}")),false);
                    return 1;
                }))
                .then(Commands.literal("give").then(Commands.argument("item",ItemArgument.item(event.getBuildContext()))
                        .then(Commands.argument("rarity",StringArgumentType.word())
                                .suggests((context,builder)->SharedSuggestionProvider.suggest(java.util.Arrays.stream(GearRolls.Rank.values())
                                        .map(GearRolls.Rank::key),builder))
                                .executes(context -> {
                                    var player=context.getSource().getPlayerOrException();
                                    var stack=ItemArgument.getItem(context,"item").createItemStack(1,true);
                                    String requested=StringArgumentType.getString(context,"rarity");
                                    for (var rank:GearRolls.Rank.values()) {
                                        if (!rank.key().equalsIgnoreCase(requested) || !GearRolls.eligible(stack)) continue;
                                        GearRolls.generate(stack,player.getRandom(),GearRolls.Source.CRAFT,rank);
                                        if (!player.addItem(stack)) player.drop(stack,false);
                                        return 1;
                                    }
                                    context.getSource().sendFailure(Component.literal("Invalid equipment or rarity"));
                                    return 0;
                                }))))));
        event.getDispatcher().register(Commands.literal("toe").then(Commands.literal("rpg")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("level").then(Commands.argument("value", IntegerArgumentType.integer(1, 150))
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            var data = RpgData.data(player);
                            if (RpgData.role(data) == null) return 0;
                            data.putInt("level", Math.min(RpgData.levelCap(), IntegerArgumentType.getInteger(context, "value")));
                            data.putInt("xp", 0);
                            data.putBoolean("adminLevel",true);
                            RpgNetwork.sync(player);
                            return RpgData.level(data);
                        })))
                .then(Commands.literal("points").then(Commands.argument("value", IntegerArgumentType.integer(0, 1000))
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            RpgData.data(player).putInt("points", IntegerArgumentType.getInteger(context, "value"));
                            RpgNetwork.sync(player);
                            return 1;
                        })))
                .then(Commands.literal("xp").then(Commands.argument("value", IntegerArgumentType.integer(1, 100_000))
                        .executes(context -> {
                            RpgData.grantXp(context.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(context, "value"));
                            return 1;
                        })))
                .then(Commands.literal("class").then(Commands.argument("name", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(new String[] {"warrior", "archer", "mage"}, builder))
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            if (RpgData.role(RpgData.data(player)) != null) {
                                context.getSource().sendFailure(Component.translatable("toe.rpg.class_selected"));
                                return 0;
                            }
                            String name = StringArgumentType.getString(context, "name");
                            for (var role : RpgData.Role.values()) {
                                if (!role.name().equalsIgnoreCase(name)) continue;
                                RpgData.select(player, role.ordinal());
                                return 1;
                            }
                            return 0;
                        })))
                .then(Commands.literal("resource").then(Commands.literal("refill").executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    var data = RpgData.data(player);
                    if (RpgData.role(data) == null) return 0;
                    data.putFloat("resource", RpgData.capacity(data));
                    RpgNetwork.sync(player);
                    return 1;
                })))));
    }
}
