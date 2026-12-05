package com.towerofentropy.dimensions;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;

record DimensionTheme(String id, int width, int centerX, int centerZ, int fluidLevel,
                      int abandonTicks, int bossSize, float bossHealth, double bossDamage,
                      EntityType<?> guardian, ResourceKey<Biome> biome, Block surface, Block cave,
                      Block fluid, boolean amplified, List<EntityType<?>> creatures) {
    static final List<String> BUILT_INS = List.of("volcanic", "swamp", "fungal", "crystal", "putrid", "desert",
            "ancestral_forest", "glacial", "dark_forest", "crimson", "primordial_jungle", "drowned",
            "scarlet_canyons", "corrupted", "titan_peaks");

    static List<String> available(MinecraftServer server) {
        String prefix = "temporary_dimension_themes/";
        return server.getResourceManager().listResources("temporary_dimension_themes",
                id -> id.getNamespace().equals("towerofentropy") && id.getPath().endsWith(".json"))
                .keySet().stream().map(id -> id.getPath().substring(prefix.length(), id.getPath().length() - 5))
                .filter(id -> id.matches("[a-z][a-z0-9_]{0,31}")).sorted().toList();
    }

    static DimensionTheme read(MinecraftServer server, String id) throws IOException {
        if (!id.matches("[a-z][a-z0-9_]{0,31}")) throw new IOException("Invalid theme identifier");
        var path = new ResourceLocation("towerofentropy", "temporary_dimension_themes/" + id + ".json");
        try (var reader = server.getResourceManager().getResourceOrThrow(path).openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            var biome = ResourceKey.create(Registries.BIOME, new ResourceLocation(json.get("biome").getAsString()));
            server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biome);
            var creatures = new ArrayList<EntityType<?>>();
            for (var value : json.getAsJsonArray("allowed_mobs")) {
                creatures.add(entity(value.getAsString()));
            }
            var boss = json.getAsJsonObject("boss");
            Block fluid = block(json, "fluid");
            if (fluid != Blocks.WATER && fluid != Blocks.LAVA) throw new IllegalArgumentException("Unsupported fluid");
            return new DimensionTheme(id, bounded(json, "width", 128, 4096),
                    bounded(json, "center_x", -1000000, 1000000), bounded(json, "center_z", -1000000, 1000000),
                    bounded(json, "fluid_level", -32, 96), bounded(json, "abandon_seconds", 15, 86400) * 20,
                    bounded(boss, "size", 1, 12), bounded(boss, "health", 24, 1024), bounded(boss, "damage", 1, 40),
                    entity(boss.get("type").getAsString()), biome, block(json, "surface"), block(json, "cave"),
                    fluid, json.get("amplified").getAsBoolean(), List.copyOf(creatures));
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid temporary dimension theme " + id, invalid);
        }
    }

    LevelStem stem(MinecraftServer server) {
        var registries = server.registryAccess();
        var source = new FixedBiomeSource(registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(biome));
        var rules = SurfaceRules.sequence(
                SurfaceRules.ifTrue(SurfaceRules.verticalGradient("temporary_bedrock", VerticalAnchor.bottom(),
                        VerticalAnchor.aboveBottom(5)), SurfaceRules.state(Blocks.BEDROCK.defaultBlockState())),
                SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(),
                        SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.state(surface.defaultBlockState()))),
                SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.state(cave.defaultBlockState())),
                SurfaceRules.ifTrue(SurfaceRules.verticalGradient("temporary_deepslate", VerticalAnchor.absolute(0),
                        VerticalAnchor.absolute(8)), SurfaceRules.state(Blocks.DEEPSLATE.defaultBlockState())));
        var preset = amplified ? NoiseGeneratorSettings.AMPLIFIED : NoiseGeneratorSettings.OVERWORLD;
        var base = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(preset).value();
        var settings = new NoiseGeneratorSettings(base.noiseSettings(), Blocks.STONE.defaultBlockState(),
                fluid.defaultBlockState(), base.noiseRouter(), rules, base.spawnTarget(), fluidLevel, true, false, false, false);
        var type = ResourceKey.create(Registries.DIMENSION_TYPE,
                new ResourceLocation("towerofentropy", fluid == Blocks.LAVA ? "volcanic" : "temporary_temperate"));
        return new LevelStem(registries.registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(type),
                new NoiseBasedChunkGenerator(source, Holder.direct(settings)));
    }

    private static EntityType<?> entity(String name) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(name)).orElseThrow();
    }

    private static Block block(JsonObject object, String name) {
        return BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(object.get(name).getAsString())).orElseThrow();
    }

    private static int bounded(JsonObject object, String name, int min, int max) {
        int value = object.get(name).getAsInt();
        if (value < min || value > max) throw new IllegalArgumentException("Out of range: " + name);
        return value;
    }
}
