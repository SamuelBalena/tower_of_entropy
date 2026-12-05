package com.towerofentropy.world;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DataPackRegistryEvent;
import net.minecraftforge.registries.DeferredRegister;

public final class ReforgedBiomes {
    private static final ResourceLocation EXCLUSIVE = id("exclusive_overworld");
    private static final ResourceLocation MACRO = id("macro_overworld");
    private static final ResourceLocation REINFORCED = id("biomes_reinforced");
    private static final net.minecraft.tags.TagKey<Biome> REDUCED_TREE_DENSITY =
            net.minecraft.tags.TagKey.create(Registries.BIOME,id("reduced_tree_density"));
    private static final String REINFORCED_PATH = "reinforced/";
    static final ResourceLocation SETTINGS = id("biomes_reforged");
    private static final ResourceKey<net.minecraft.core.Registry<Profile>> PROFILES =
            ResourceKey.createRegistryKey(id("environment_profile"));
    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, "towerofentropy");


    private static final DeferredRegister<Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier>> LOOT =
            DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
                    "towerofentropy");

    static {
        LOOT.register("reforged_leaf_loot", () -> ReforgedLeafLoot.CODEC);
        FEATURES.register("environment_composition", Composition::new);
    }

    private ReforgedBiomes() {}

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
        LOOT.register(bus);
        bus.addListener((DataPackRegistryEvent.NewRegistry event) -> event.dataPackRegistry(PROFILES, Profile.CODEC));
        MinecraftForge.EVENT_BUS.addListener(ReforgedBiomes::commands);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("towerofentropy", path);
    }

    static boolean active(Level level, ChunkGenerator generator) {
        return level.dimension() == Level.OVERWORLD && generator instanceof NoiseBasedChunkGenerator noise
                && noise.generatorSettings().unwrapKey().filter(key -> (key.location().equals(SETTINGS) || key.location().equals(REINFORCED) || key.location().equals(EXCLUSIVE) || key.location().equals(MACRO))).isPresent();
    }

    private static boolean reinforced(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise
                && noise.generatorSettings().unwrapKey().filter(key -> key.location().equals(REINFORCED) || key.location().equals(EXCLUSIVE) || key.location().equals(MACRO)).isPresent();
    }

    private static boolean exclusive(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise
                && noise.generatorSettings().unwrapKey().filter(key -> key.location().equals(EXCLUSIVE) || key.location().equals(MACRO)).isPresent();
    }

    static boolean macro(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise && noise.generatorSettings().is(
                ResourceKey.create(Registries.NOISE_SETTINGS, MACRO));
    }

    private static ResourceLocation profileId(ResourceLocation biome, boolean revised) {
        return revised && biome.getNamespace().equals("minecraft") ? id(REINFORCED_PATH + biome.getPath()) : biome;
    }

    private static Profile profile(net.minecraft.server.level.ServerLevel level, Holder<Biome> biome) {
        return biome.unwrapKey().map(key -> level.registryAccess().registryOrThrow(PROFILES)
                .get(profileId(key.location(), reinforced(level.getChunkSource().getGenerator())))).orElse(null);
    }

    static String leafColor(WorldGenRegion level, Holder<Biome> biome, BlockPos pos) {
        var profile = profile(level.getLevel(), biome);
        var generator = level.getLevel().getChunkSource().getGenerator();
        return profile == null ? null : macro(generator) ? profile.colors().get(0)
                : color(profile, level.getSeed(), pos, reinforced(generator));
    }

    private static String color(Profile profile, long seed, BlockPos pos, boolean revised) {
        int x = pos.getX(), z = pos.getZ();
        int size = revised ? 65 : 54;
        int cellX = Math.floorDiv(x + (int) (12 * Mth.sin(z * 0.031F)), size);
        int cellZ = Math.floorDiv(z + (int) (12 * Mth.sin(x * 0.029F)), size);
        long patch = RandomSupport.mixStafford13(seed ^ (cellX * 341873128712L) ^ (cellZ * 132897987541L));
        return profile.colors().get((int) Long.remainderUnsigned(patch, profile.colors().size()));
    }

    // Called before foliage placement in natural generation and sapling growth.
    public static FeaturePlaceContext<net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration> colorTree(
            FeaturePlaceContext<net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration> context) {
        var level = context.level();
        if (!active(level.getLevel(), context.chunkGenerator())) {
            return context;
        }
        boolean singlePalette = macro(context.chunkGenerator());
        var biome = level.getBiome(context.origin());
        var profile = profile(level.getLevel(), biome);
        if (profile == null && !singlePalette) return context;
        String selected = profile == null ? ForestPalette.primary(biome) : singlePalette ? profile.colors().get(0)
                : color(profile, level.getSeed(), context.origin(), reinforced(context.chunkGenerator()));
        return new FeaturePlaceContext<>(context.topFeature(), context.level(), context.chunkGenerator(),
                context.random(), context.origin(), coloredConfiguration(context.config(), selected, singlePalette));
    }

    private static net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration coloredConfiguration(
            net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration original, String color,
            boolean singlePalette) {
        var leaf = TreeFoundation.foliage(color).defaultBlockState();
        var leaves = net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(leaf);
        var builder = new net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration.TreeConfigurationBuilder(
                original.trunkProvider, original.trunkPlacer, leaves, original.foliagePlacer,
                original.rootPlacer, original.minimumSize).dirt(original.dirtProvider)
                .decorators(singlePalette ? original.decorators.stream()
                        .map(decorator -> TreeFoundation.recolorCrown(decorator,leaf)).toList() : original.decorators);
        if (original.forceDirt) builder.forceDirt();
        if (original.ignoreVines) builder.ignoreVines();
        return builder.build();
    }

    private record Detail(Holder<ConfiguredFeature<?, ?>> feature, int chance) {
        private static final Codec<Detail> CODEC = RecordCodecBuilder.create(i -> i.group(
                ConfiguredFeature.CODEC.fieldOf("feature").forGetter(Detail::feature),
                Codec.intRange(1, 64).fieldOf("chance").forGetter(Detail::chance)
        ).apply(i, Detail::new));
    }

    private record Profile(String identity, List<String> colors, List<Holder<ConfiguredFeature<?, ?>>> trees,
                           int treeAttempts, List<Detail> details, String atmosphere) {
        private static final Codec<Profile> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("identity").forGetter(Profile::identity),
                Codec.STRING.listOf().fieldOf("colors").forGetter(Profile::colors),
                ConfiguredFeature.CODEC.listOf().fieldOf("trees").forGetter(Profile::trees),
                Codec.intRange(0, 5).fieldOf("tree_attempts").forGetter(Profile::treeAttempts),
                Detail.CODEC.listOf().fieldOf("details").forGetter(Profile::details),
                Codec.STRING.fieldOf("atmosphere").forGetter(Profile::atmosphere)
        ).apply(i, Profile::new));

        private Profile {
            if (colors.isEmpty() || colors.stream().anyMatch(c -> !TreeFoundation.hasFoliage(c))
                    || (treeAttempts > 0 && trees.isEmpty())) {
                throw new IllegalArgumentException("Profile requires a canopy palette and trees for its density");
            }
        }
    }

    private static final class Composition extends Feature<NoneFeatureConfiguration> {
        private Composition() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            if (!(context.level() instanceof WorldGenRegion level) || !active(level.getLevel(), context.chunkGenerator())) {
                return false;
            }
            var origin = context.origin();
            int x = (origin.getX() & ~15) + 8, z = (origin.getZ() & ~15) + 8;
            var center = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            var biome = level.getBiome(center);
            var profile = profile(level.getLevel(), biome);
            boolean revised = reinforced(context.chunkGenerator());
            if (profile == null) return false;
            boolean structureReference = !level.getChunk(center).getAllReferences().isEmpty();
            if (structureReference && (!revised || surfaceStructure(level, center))) return false;
            var random = context.random().fork();
            var detailsRandom = context.random().fork();
            boolean placed = false;
            float density = Mth.sin(x * 0.028F + Mth.sin(z * 0.037F)) + Mth.sin(z * 0.039F);
            if (density > -0.6F && !structureReference) {
                boolean thinTrees = biome.is(REDUCED_TREE_DENSITY);
                var thinning = thinTrees ? random.fork() : null;
                for (int i = 0; i < profile.treeAttempts(); i++) {
                    if (thinTrees && thinning.nextFloat() >= .65F) continue;
                    var sample = surface(level, center, random);
                    if (!level.getBiome(sample).equals(biome) || !level.isEmptyBlock(sample)
                            || !level.getBlockState(sample.below()).is(BlockTags.DIRT)
                            || level.getHeight(Heightmap.Types.WORLD_SURFACE, sample.getX(), sample.getZ()) > sample.getY() + 1) continue;
                    var tree = profile.trees().get(random.nextInt(profile.trees().size())).value();
                    placed |= tree.place(level, context.chunkGenerator(), random, sample);
                }
            }
            for (Detail detail : profile.details()) {
                if (detailsRandom.nextInt(detail.chance()) != 0) continue;
                var sample = surface(level, center, detailsRandom);
                if (!level.getBiome(sample).equals(biome)) continue;
                placed |= detail.feature().value().place(level, context.chunkGenerator(), detailsRandom, sample);
            }
            return placed;
        }

        private static BlockPos surface(WorldGenRegion level, BlockPos center, RandomSource random) {
            return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    center.offset(random.nextInt(13) - 6, 0, random.nextInt(13) - 6));
        }

        private static boolean surfaceStructure(WorldGenRegion level, BlockPos center) {
            var margin = new net.minecraft.world.level.levelgen.structure.BoundingBox(
                    center.getX() - 16, center.getY() - 24, center.getZ() - 16,
                    center.getX() + 16, center.getY() + 20, center.getZ() + 16);
            return level.getLevel().structureManager().forWorldGenRegion(level)
                    .startsForStructure(new net.minecraft.world.level.ChunkPos(center), structure -> true)
                    .stream().flatMap(start -> start.getPieces().stream())
                    .anyMatch(piece -> piece.getBoundingBox().intersects(margin));
        }
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe_world_info").executes(c -> worldInfo(c.getSource())));
        var root = Commands.literal("toe_biome_gallery").requires(s -> s.hasPermission(2));
        root.executes(c -> {
            var source = c.getSource();
            var registry = source.getLevel().registryAccess().registryOrThrow(PROFILES);
            var ids = registry.keySet().stream().filter(key -> !key.getPath().startsWith(REINFORCED_PATH))
                    .sorted().map(ResourceLocation::getPath).toList();
            source.sendSuccess(() -> Component.translatable("commands.towerofentropy.biome_gallery.list",
                    String.join(", ", ids)), false);
            return ids.size();
        });
        root.then(Commands.argument("biome", StringArgumentType.word()).suggests((c, builder) ->
                net.minecraft.commands.SharedSuggestionProvider.suggest(c.getSource().getLevel().registryAccess()
                        .registryOrThrow(PROFILES).keySet().stream().map(ResourceLocation::getPath)
                        .filter(path -> !path.startsWith(REINFORCED_PATH)), builder))
                .executes(c -> showcase(c.getSource(), StringArgumentType.getString(c, "biome"))));
        root.then(Commands.literal("sample").then(Commands.argument("biome", StringArgumentType.word())
                .executes(c -> sample(c.getSource(), StringArgumentType.getString(c, "biome")))));
        event.getDispatcher().register(root);
    }

    private static int worldInfo(net.minecraft.commands.CommandSourceStack source) {
        var level = source.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var settings = generator instanceof NoiseBasedChunkGenerator noise
                ? noise.generatorSettings().unwrapKey().map(key -> key.location().toString()).orElse("inline")
                : generator.getClass().getSimpleName();
        boolean reforged = active(level, generator);
        boolean trees = TreeFoundation.isTreeWorld(level, generator) || reforged;
        boolean flora = reforged || level.dimension() == Level.OVERWORLD && settings.equals(FloraGeology.SETTINGS.toString());
        boolean terrain = trees || level.dimension() == Level.OVERWORLD && settings.equals("towerofentropy:world_expansion_refined");
        var profiles = level.registryAccess().registryOrThrow(PROFILES);
        var biome = level.getBiome(BlockPos.containing(source.getPosition()));
        var local = reforged ? profile(level, biome) : null;
        boolean revised = reinforced(generator);
        boolean hasExclusiveBiomes = exclusive(generator);
        long registeredProfiles = profiles.keySet().stream().filter(key -> {
            if (key.getNamespace().equals("minecraft")) return !revised;
            return revised && key.getPath().startsWith(REINFORCED_PATH)
                    || hasExclusiveBiomes && ExclusiveOverworld.isRegion(key.getPath())
                    || macro(generator) && CaveRegions.isBiome(key.getPath());
        }).count();
        var version = net.minecraftforge.fml.ModList.get().getModContainerById("towerofentropy")
                .map(container -> container.getModInfo().getVersion().toString()).orElse("?");
        source.sendSuccess(() -> Component.translatable("commands.towerofentropy.world_info", version,
                level.dimension().location(), net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get(), settings,
                status(terrain), status(trees), status(trees), status(flora), status(reforged),
                reforged ? registeredProfiles : 0, local == null ? "-" : local.identity()), false);
        return 1;
    }

    private static Component status(boolean active) {
        return Component.translatable("commands.towerofentropy.world_info." + (active ? "active" : "inactive"));
    }

    private static ResourceLocation biomeId(String name) {
        return ExclusiveOverworld.isRegion(name) || CaveRegions.isBiome(name)
                ? id(name) : ResourceLocation.withDefaultNamespace(name);
    }

    private static int sample(net.minecraft.commands.CommandSourceStack source, String name) {
        var level = source.getLevel();
        var profile = level.registryAccess().registryOrThrow(PROFILES).get(profileId(biomeId(name), reinforced(level.getChunkSource().getGenerator())));
        if (level.dimension() != Level.OVERWORLD || profile == null) return 0;
        var center = BlockPos.containing(source.getPosition()).offset(19, 5, 19);
        if (level.isOutsideBuildHeight(center.above(32)) || level.isOutsideBuildHeight(center.below(1))) return 0;
        for (var pos : BlockPos.betweenClosed(center.offset(-15, -1, -15), center.offset(15, 31, 15))) {
            if (!level.getWorldBorder().isWithinBounds(pos) || !level.isEmptyBlock(pos)) {
                source.sendFailure(Component.translatable("commands.towerofentropy.flora_gallery.space"));
                return 0;
            }
        }
        var blocks = net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState();
        for (var pos : BlockPos.betweenClosed(center.offset(-15, -1, -15), center.offset(15, -1, 15))) {
            level.setBlockAndUpdate(pos, blocks);
        }
        var generator = level.getChunkSource().getGenerator();
        var random = RandomSource.create(1227L);
        int placed = 0;
        var families = profile.trees().stream().distinct().limit(3).toList();
        var colors = profile.colors().stream().distinct().toList();
        for (int i = 0; i < families.size(); i++) {
            var tree = families.get(i).value();
            if (tree.config() instanceof net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration config
                    && Feature.TREE.place(coloredConfiguration(config, colors.get(i % colors.size()), false),
                            level, generator, random, center.offset((i - 1) * 8, 0, -5))) placed++;
        }
        for (int i = 0; i < profile.details().size(); i++) {
            var detail = profile.details().get(i);
            if (detail.feature().value().place(level, generator, random,
                    center.offset(-7 + 7 * (i % 3), 0, i < 3 ? 3 : 9))) placed++;
        }
        int result = placed;
        source.sendSuccess(() -> Component.translatable("commands.towerofentropy.biome_gallery.sample",
                Component.translatable("profile.towerofentropy." + profile.identity()), result,
                center.getX(), center.getY(), center.getZ()), false);
        return placed;
    }

    private static int showcase(net.minecraft.commands.CommandSourceStack source, String name) {
        var level = source.getLevel();
        var key = ResourceKey.create(Registries.BIOME, biomeId(name));
        var profile = level.registryAccess().registryOrThrow(PROFILES).get(profileId(key.location(), reinforced(level.getChunkSource().getGenerator())));
        if (level.dimension() != Level.OVERWORLD || profile == null) return 0;
        var found = level.findClosestBiome3d(biome -> biome.is(key), BlockPos.containing(source.getPosition()),
                4800, 32, 32);
        if (found == null) {
            source.sendFailure(Component.translatable("commands.towerofentropy.biome_gallery.missing", name));
            return 0;
        }
        var pos = found.getFirst();
        var chunk = level.getChunkAt(pos);
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX() & 15, pos.getZ() & 15) + 2;
        String command = "/tp @s " + pos.getX() + " " + y + " " + pos.getZ();
        source.sendSuccess(() -> Component.translatable("commands.towerofentropy.biome_gallery.visit",
                Component.translatable("profile.towerofentropy." + profile.identity()), name, command)
                .withStyle(style -> style.withClickEvent(new net.minecraft.network.chat.ClickEvent(
                        net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND, command))), false);
        return 1;
    }
}
