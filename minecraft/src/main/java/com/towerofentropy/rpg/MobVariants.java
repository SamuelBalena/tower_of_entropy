package com.towerofentropy.rpg;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class MobVariants {
    public enum Palette {
        ORIGINAL(0), ASH(0x957c70), WETLAND(0x799465), FUNGAL(0xb078a2), CRYSTAL(0x93a7e6),
        ARID(0xd2ab78), FOREST(0x8a986d), ICE(0xa9d2e6), SHADOW(0x797286),
        CRIMSON(0xb76262), COAST(0x83a9ad), CORRUPTED(0x537d81);

        public final int color;
        Palette(int color) { this.color = color; }
    }

    private static final String KEY = "TowerRegionalVariant";
    private static final java.util.List<String> THEMES = java.util.List.of("volcanic", "swamp", "fungal", "crystal",
            "putrid", "desert", "ancestral_forest", "glacial", "dark_forest", "crimson", "primordial_jungle",
            "drowned", "scarlet_canyons", "corrupted", "titan_peaks");
    private static final java.util.Set<String> SUPPORTED = java.util.Set.of("zombie", "husk", "drowned",
            "skeleton", "stray", "wither_skeleton", "creeper", "spider", "cave_spider", "enderman",
            "slime", "magma_cube", "witch", "iron_golem", "ravager", "hoglin", "warden", "polar_bear",
            "zombie_villager", "phantom", "silverfish", "endermite", "pillager", "vindicator", "evoker",
            "vex", "blaze", "ghast", "guardian", "elder_guardian", "piglin", "piglin_brute", "zombified_piglin",
            "zoglin", "shulker", "cow", "pig", "sheep", "chicken", "rabbit", "wolf", "cat", "fox",
            "horse", "donkey", "mule", "llama", "goat", "bee", "panda", "ocelot", "turtle", "frog", "tadpole",
            "axolotl", "camel", "sniffer", "cod", "salmon", "tropical_fish", "pufferfish", "squid", "glow_squid",
            "dolphin", "parrot");

    private MobVariants() {}

    public static boolean healthBarType(net.minecraft.world.entity.LivingEntity entity) {
        return !(entity instanceof net.minecraft.world.entity.player.Player
                || entity instanceof net.minecraft.world.entity.decoration.ArmorStand
                || entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
                || entity instanceof net.minecraft.world.entity.boss.wither.WitherBoss);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void joined(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)) return;
        var type = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (!type.getNamespace().equals("minecraft") || !SUPPORTED.contains(type.getPath())) return;
        if (mob.getPersistentData().contains(KEY)) return;
        level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount(), () -> {
            if (mob.isRemoved() || !level.hasChunkAt(mob.blockPosition()) || mob.getPersistentData().contains(KEY)) return;
            var biome = level.getBiome(mob.blockPosition()).unwrapKey();
            Palette palette = biome.map(key -> key.location())
                    .filter(id -> id.getNamespace().equals("minecraft") || id.getNamespace().equals("towerofentropy"))
                    .map(id -> paletteFor(id.getPath())).orElse(Palette.ORIGINAL);
            mob.getPersistentData().putString(KEY, palette.name());
            RpgNetwork.trackVariant(mob, palette);
        }));
    }

    static Palette paletteFor(String biome) {
        return switch (biome) {
            case "dungeon_volcanic", "volcanic_caverns", "basalt_deltas" -> Palette.ASH;
            case "dungeon_swamp", "swamp", "mangrove_swamp", "enchanted_lakes" -> Palette.WETLAND;
            case "dungeon_fungal", "mushroom_fields", "fungal_grove", "giant_fungal_valley" -> Palette.FUNGAL;
            case "dungeon_crystal", "amethyst_grove", "crystal_valley" -> Palette.CRYSTAL;
            case "dungeon_desert", "dungeon_scarlet_canyons", "desert", "badlands", "wooded_badlands",
                    "eroded_badlands" -> Palette.ARID;
            case "dungeon_ancestral_forest", "dungeon_primordial_jungle", "primordial_forest", "underground_forest",
                    "forest", "birch_forest", "old_growth_birch_forest", "jungle", "sparse_jungle", "bamboo_jungle",
                    "amber_forest", "silver_forest", "lush_caves" -> Palette.FOREST;
            case "dungeon_glacial", "glacial_caverns", "frozen_peaks", "snowy_plains", "ice_spikes",
                    "snowy_taiga", "frozen_ocean" -> Palette.ICE;
            case "dungeon_dark_forest", "dark_forest", "forgotten_abyss", "dungeon_putrid" -> Palette.SHADOW;
            case "dungeon_crimson", "crimson_forest" -> Palette.CRIMSON;
            case "dungeon_drowned", "drowned_grotto", "ocean", "deep_ocean", "beach" -> Palette.COAST;
            case "dungeon_corrupted", "deep_dark" -> Palette.CORRUPTED;
            case "dungeon_titan_peaks", "jagged_peaks", "stony_peaks" -> Palette.ASH;
            default -> Palette.ORIGINAL;
        };
    }

    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof Mob mob)) return;
        String name = mob.getPersistentData().getString(KEY);
        if (name.isEmpty()) return;
        try {
            RpgNetwork.variant(player, mob.getUUID(), Palette.valueOf(name));
        } catch (IllegalArgumentException ignored) {
            // A removed palette falls back to the base texture.
        }
    }

    @SubscribeEvent
    public static void registerCommands(net.minecraftforge.event.RegisterCommandsEvent event) {
        var listings = net.minecraft.commands.Commands.literal("variants")
                .executes(context -> list(context.getSource()))
                .then(entityArgument().executes(context -> {
                    var id = net.minecraft.commands.arguments.ResourceLocationArgument.getId(context, "entity");
                    return supported(id) ? list(context.getSource()) : unavailable(context.getSource());
                }));
        var spawn = net.minecraft.commands.Commands.literal("spawn").then(entityArgument()
                .then(net.minecraft.commands.Commands.argument("theme", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .suggests((context, builder) -> {
                            var id = net.minecraft.commands.arguments.ResourceLocationArgument.getId(context, "entity");
                            var choices = java.util.stream.Stream.concat(THEMES.stream(),
                                    java.util.Arrays.stream(MobRarity.values()).map(MobRarity::id)).toList();
                            return net.minecraft.commands.SharedSuggestionProvider.suggest(
                                    supported(id) ? choices : java.util.List.of(), builder);
                        }).executes(context -> spawn(context, null, false))
                        .then(net.minecraft.commands.Commands.argument("rarity", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((context, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(MobRarity.values()).map(MobRarity::id), builder))
                                .executes(context -> spawn(context,
                                        com.mojang.brigadier.arguments.StringArgumentType.getString(context, "rarity"), false))
                                .then(net.minecraft.commands.Commands.literal("explosive").executes(context -> spawn(context,
                                        com.mojang.brigadier.arguments.StringArgumentType.getString(context, "rarity"), true))))));
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("toe")
                .then(net.minecraft.commands.Commands.literal("mob").requires(source -> source.hasPermission(2))
                        .then(listings).then(spawn)
                        .then(net.minecraft.commands.Commands.literal("inspect").executes(context ->
                                inspect(context.getSource(), context.getSource().getPlayerOrException())))));
    }

    private static int inspect(net.minecraft.commands.CommandSourceStack source, ServerPlayer player) {
        var eye = player.getEyePosition();
        var end = eye.add(player.getLookAngle().scale(40));
        var candidates = source.getLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                player.getBoundingBox().inflate(40), entity -> entity != player && entity.isAlive());
        var target = candidates.stream().filter(entity -> entity.getBoundingBox().inflate(.15).clip(eye, end).isPresent())
                .min(java.util.Comparator.comparingDouble(player::distanceToSqr))
                .orElseGet(() -> candidates.stream().filter(entity -> player.distanceToSqr(entity) <= 144)
                        .min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null));
        if (target == null) return unavailable(source);
        var data = target.getPersistentData();
        String policy = !healthBarType(target) ? "excluded_type"
                : target.isInvisibleTo(player) ? "invisible"
                : source.getLevel().clip(new net.minecraft.world.level.ClipContext(eye,
                        target.position().add(0, target.getBbHeight() + .18, 0),
                        net.minecraft.world.level.ClipContext.Block.VISUAL,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getType()
                        != net.minecraft.world.phys.HitResult.Type.MISS ? "occluded_from_player" : "eligible";
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()) + " uuid=" + target.getUUID()
                        + " hp=" + (int)Math.ceil(target.getHealth()) + "/" + (int)Math.ceil(target.getMaxHealth())
                        + " level=" + Math.max(RpgMobs.level(target), data.getInt("TowerMobDisplayLevel"))
                        + " rarity=" + MobRarity.values()[Math.max(0, Math.min(3, MobRarity.id(target)))].id()
                        + " variant=" + (data.contains(KEY) ? data.getString(KEY) : "original") + " bar=" + policy), false);
        return 1;
    }

    private static int spawn(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> context,
                             String explicitRarity, boolean explosive) {
        var id = net.minecraft.commands.arguments.ResourceLocationArgument.getId(context, "entity");
        var choice = com.mojang.brigadier.arguments.StringArgumentType.getString(context, "theme");
        var source = context.getSource();
        boolean themed = THEMES.contains(choice);
        MobRarity rarity = MobRarity.named(themed ? explicitRarity : choice);
        if (!supported(id) || !themed && (explicitRarity != null || rarity == null)
                || explicitRarity != null && rarity == null) return unavailable(source);
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        if (type.isEmpty() || !(type.get().create(source.getLevel()) instanceof Mob mob)) return unavailable(source);
        if (rarity != null && !(mob instanceof net.minecraft.world.entity.monster.Enemy)) return unavailable(source);
        if (explosive && (!(mob instanceof net.minecraft.world.entity.monster.Zombie)
                || rarity == null || rarity.ordinal() < MobRarity.ELITE.ordinal())) return unavailable(source);
        var position = source.getPosition();
        mob.setPos(position.x, position.y, position.z);
        if (themed) mob.getPersistentData().putString(KEY, paletteFor("dungeon_" + choice).name());
        if (rarity != null) rarity.apply(mob, explosive);
        if (!source.getLevel().addFreshEntity(mob)) return unavailable(source);
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(id + " " + choice
                + (explicitRarity == null ? "" : " " + explicitRarity) + (explosive ? " explosive" : "")), false);
        return 1;
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<net.minecraft.commands.CommandSourceStack,
            net.minecraft.resources.ResourceLocation> entityArgument() {
        return net.minecraft.commands.Commands.argument("entity",
                        net.minecraft.commands.arguments.ResourceLocationArgument.id())
                .suggests((context, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggestResource(
                        SUPPORTED.stream().map(net.minecraft.resources.ResourceLocation::new), builder));
    }

    private static boolean supported(net.minecraft.resources.ResourceLocation id) {
        return id.getNamespace().equals("minecraft") && SUPPORTED.contains(id.getPath());
    }

    private static int list(net.minecraft.commands.CommandSourceStack source) {
        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(String.join(", ", THEMES)), false);
        return THEMES.size();
    }

    private static int unavailable(net.minecraft.commands.CommandSourceStack source) {
        source.sendFailure(net.minecraft.network.chat.Component.translatable("toe.mob.variant_unavailable"));
        return 0;
    }
}
