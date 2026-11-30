package com.towerofentropy.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

public final class ExclusiveOverworld extends BiomeSource {
    private static final List<String> REGIONS = List.of("silver_forest", "crystal_valley",
            "primordial_forest", "amethyst_grove", "enchanted_lakes", "amber_forest", "giant_fungal_valley");
    private static final Codec<Map<String, Holder<Biome>>> REGISTRY = Codec.unboundedMap(Codec.STRING, Biome.CODEC)
            .flatXmap(ExclusiveOverworld::validateRegions, ExclusiveOverworld::validateRegions);
    private static final Codec<ExclusiveOverworld> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("base").forGetter(source -> source.base),
            REGISTRY.fieldOf("regions").forGetter(source -> source.regions)).apply(instance, ExclusiveOverworld::new));
    private static final DeferredRegister<Codec<? extends BiomeSource>> SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, "towerofentropy");

    static {
        SOURCES.register("exclusive_overworld", () -> CODEC);
    }

    private static com.mojang.serialization.DataResult<Map<String, Holder<Biome>>> validateRegions(
            Map<String, Holder<Biome>> map) {
        return map.keySet().containsAll(REGIONS)
                ? com.mojang.serialization.DataResult.success(map)
                : com.mojang.serialization.DataResult.error(() -> "Missing exclusive Overworld biome");
    }

    private final BiomeSource base;
    private final Map<String, Holder<Biome>> regions;

    private ExclusiveOverworld(BiomeSource base, Map<String, Holder<Biome>> regions) {
        this.base = base;
        this.regions = Map.copyOf(regions);
    }

    static boolean isRegion(String name) { return REGIONS.contains(name); }

    public static void register(IEventBus bus) {
        SOURCES.register(bus);
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(base.possibleBiomes().stream(), REGIONS.stream().map(regions::get)).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Holder<Biome> original = base.getNoiseBiome(x, y, z, sampler);
        if (y < 12) return original;
        ResourceLocation key = original.unwrapKey().map(net.minecraft.resources.ResourceKey::location).orElse(null);
        if (key == null || !key.getNamespace().equals("minecraft")) return original;
        // Quart coordinates. The smooth warp keeps coherent stands across chunk seams.
        int patchX = Math.floorDiv(x + (int) (11 * Mth.sin(z * 0.061F)), 54);
        int patchZ = Math.floorDiv(z + (int) (11 * Mth.sin(x * 0.054F)), 54);
        long patch = RandomSupport.mixStafford13(patchX * 341873128712L ^ patchZ * 132897987541L);
        int share = (int) Long.remainderUnsigned(patch, 100);
        String replacement = switch (key.getPath()) {
            case "birch_forest", "snowy_taiga", "grove" -> share < 32 ? "silver_forest" : null;
            case "meadow", "windswept_hills", "windswept_gravelly_hills", "stony_peaks" -> share < 28 ? "crystal_valley" : null;
            case "old_growth_pine_taiga", "old_growth_spruce_taiga", "jungle" -> share < 33 ? "primordial_forest" : null;
            case "flower_forest", "cherry_grove" -> share < 32 ? "amethyst_grove" : null;
            case "dark_forest" -> share < 22 ? "giant_fungal_valley" : share < 34 ? "amethyst_grove" : null;
            case "swamp", "mangrove_swamp" -> share < 42 ? "enchanted_lakes" : null;
            case "forest" -> share < 15 ? "amber_forest" : share < 21 ? "silver_forest" : null;
            case "savanna", "wooded_badlands" -> share < 25 ? "amber_forest" : null;
            case "mushroom_fields" -> share < 48 ? "giant_fungal_valley" : null;
            default -> null;
        };
        return replacement == null ? original : regions.get(replacement);
    }
}
