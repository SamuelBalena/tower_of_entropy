package com.towerofentropy.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import java.util.ArrayDeque;
import java.util.LinkedHashSet;

final class CaveDecoration extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, "towerofentropy");
    private static final CaveRegions[] PROFILES = CaveRegions.values();
    static { FEATURES.register("themed_cave_decoration", CaveDecoration::new); }
    static void register(IEventBus bus) { FEATURES.register(bus); }

    private CaveDecoration() { super(NoneFeatureConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var random = context.random();
        int x = context.origin().getX() & ~15, z = context.origin().getZ() & ~15;
        if (!level.getChunk(x >> 4, z >> 4).getAllReferences().isEmpty()) return false;
        boolean changed = placeReservoir(level, x, z);
        for (int attempt = 0; attempt < 9; attempt++) {
            var cursor = new BlockPos.MutableBlockPos(x + random.nextInt(16), 30, z + random.nextInt(16));
            for (int y = 30; y > -54; y--) {
                cursor.setY(y);
                var below = cursor.below();
                if (!stone(level, below) || !level.isEmptyBlock(cursor)) continue;
                var profile = profile(level, cursor);
                if (profile == null) continue;
                Block material = switch (profile) {
                    case UNDERGROUND_FOREST -> random.nextBoolean() ? Blocks.MOSS_BLOCK : Blocks.ROOTED_DIRT;
                    case FUNGAL_GROVE -> random.nextBoolean() ? Blocks.MYCELIUM : Blocks.ROOTED_DIRT;
                    case FORGOTTEN_ABYSS -> random.nextBoolean() ? Blocks.DEEPSLATE : Blocks.TUFF;
                    case GLACIAL_CAVERNS -> random.nextInt(4) == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE;
                    case VOLCANIC_CAVERNS -> random.nextBoolean() ? Blocks.BASALT : Blocks.BLACKSTONE;
                    case DROWNED_GROTTO -> random.nextBoolean() ? Blocks.MOSS_BLOCK : Blocks.CLAY;
                };
                changed |= set(level, below, material);
                if (random.nextInt(5) == 0) {
                    decorate(context, cursor.immutable(), profile);
                }
                break;
            }
        }
        return changed;
    }

    private static boolean placeReservoir(WorldGenLevel level, int x, int z) {
        if (!(level instanceof net.minecraft.server.level.WorldGenRegion region)) return false;
        var climate = region.getLevel().getChunkSource().randomState().sampler().temperature();
        boolean found = false;
        for (int dx = 0; dx <= 16 && !found; dx += 8) for (int dz = 0; dz <= 16 && !found; dz += 8)
            for (int y = -44; y <= 0; y += 8) {
                var sample = CaveRegions.sample(x + dx, y, z + dz, climate);
                if (sample != null && sample.basin() < 2) { found = true; break; }
            }
        if (!found) return false;
        boolean changed = false;
        var cursor = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
            var column = CaveRegions.sample(x + dx, -24, z + dz, climate);
            if (column == null) column = CaveRegions.sample(x + dx, -16, z + dz, climate);
            if (column == null || column.basin() >= 1.23) continue;
            for (int y = column.liquidLevel() - 5; y <= column.liquidLevel(); y++) {
                var sample = CaveRegions.sample(x + dx, y, z + dz, climate);
                if (sample == null) continue;
                cursor.set(x + dx, y, z + dz);
                boolean volcanic = sample.biome() == CaveRegions.VOLCANIC_CAVERNS;
                boolean bedOrRim = y == sample.liquidLevel() - 5 || sample.basin() >= 1;
                var current = level.getBlockState(cursor);
                if (!current.isAir() && !(volcanic && (current.getFluidState().is(net.minecraft.tags.FluidTags.WATER)
                        || !bedOrRim && stone(level, cursor)))) continue;
                Block material = bedOrRim ? (volcanic ? Blocks.BASALT : Blocks.CLAY)
                        : (volcanic ? Blocks.LAVA : Blocks.WATER);
                changed |= set(level, cursor, material);
            }
        }
        return changed;
    }

    private static void decorate(FeaturePlaceContext<NoneFeatureConfiguration> context, BlockPos pos, CaveRegions profile) {
        var level = context.level();
        var random = context.random();
        switch (profile) {
            case UNDERGROUND_FOREST -> {
                if (random.nextInt(3) == 0) {
                    var registry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
                    var tree = registry.get(new ResourceLocation("minecraft", "oak"));
                    if (tree != null) tree.place(level, context.chunkGenerator(), random, pos);
                } else if (random.nextBoolean()) {
                    set(level, pos, Blocks.MOSS_CARPET);
                } else {
                    set(level, pos, Blocks.SHROOMLIGHT);
                    for (var side : Direction.Plane.HORIZONTAL) {
                        var grass = pos.relative(side);
                        if (level.isEmptyBlock(grass) && stone(level, grass.below())
                                && set(level, grass.below(), Blocks.GRASS_BLOCK)) {
                            set(level, grass, random.nextBoolean() ? Blocks.FERN : Blocks.GRASS);
                            break;
                        }
                    }
                }
            }
            case FUNGAL_GROVE -> {
                if (random.nextInt(3) == 0) {
                    var registry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
                    var fungus = registry.get(new ResourceLocation("minecraft", random.nextBoolean()
                            ? "huge_brown_mushroom" : "huge_red_mushroom"));
                    if (fungus != null) fungus.place(level, context.chunkGenerator(), random, pos);
                } else set(level, pos, random.nextBoolean() ? Blocks.BROWN_MUSHROOM : Blocks.SHROOMLIGHT);
            }
            case FORGOTTEN_ABYSS -> {
                if (random.nextInt(5) == 0) set(level, pos, Blocks.SHROOMLIGHT);
            }
            case GLACIAL_CAVERNS -> column(level, pos, Blocks.PACKED_ICE, 2 + random.nextInt(5));
            case VOLCANIC_CAVERNS -> {
                if (pool(level, pos, Blocks.LAVA) || basin(level, pos, Blocks.LAVA, 2)) return;
                else if (random.nextBoolean()) column(level, pos, Blocks.BASALT, 1 + random.nextInt(4));
                else set(level, pos.below(), Blocks.MAGMA_BLOCK);
            }
            case DROWNED_GROTTO -> {
                if (pool(level, pos, Blocks.WATER) || basin(level, pos, Blocks.WATER, 3)) return;
                else if (random.nextInt(4) == 0) set(level, pos, Blocks.SEA_LANTERN);
            }
        }
    }

    private static boolean stone(WorldGenLevel level, BlockPos pos) {
        var block = level.getBlockState(pos);
        return block.is(Blocks.STONE) || block.is(Blocks.DEEPSLATE) || block.is(Blocks.TUFF);
    }

    private static CaveRegions profile(WorldGenLevel level, BlockPos pos) {
        var key = level.getBiome(pos).unwrapKey().orElse(null);
        if (key == null || !key.location().getNamespace().equals("towerofentropy")) return null;
        for (var profile : PROFILES) if (profile.id.equals(key.location().getPath())) return profile;
        return null;
    }

    private static boolean pool(WorldGenLevel level, BlockPos pos, Block fluid) {
        var cells = new LinkedHashSet<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        cells.add(pos);
        queue.add(pos);
        while (!queue.isEmpty()) {
            var current = queue.removeFirst();
            if ((current.getX() >> 4) != (pos.getX() >> 4) || (current.getZ() >> 4) != (pos.getZ() >> 4)
                    || !stone(level, current.below()) || cells.size() > 28) return false;
            for (var direction : Direction.Plane.HORIZONTAL) {
                var next = current.relative(direction);
                if (stone(level,next)) continue;
                if (!level.isEmptyBlock(next)) return false;
                if (cells.add(next)) queue.addLast(next);
            }
        }
        for (var cell : cells) set(level, cell, fluid);
        return true;
    }

    /** A one-block-deep rocky basin. The ring and bed must pre-exist before any water or lava is written. */
    private static boolean basin(WorldGenLevel level, BlockPos pos, Block fluid, int radius) {
        int localX = pos.getX() & 15, localZ = pos.getZ() & 15;
        if (localX <= radius || localZ <= radius || localX + radius >= 15 || localZ + radius >= 15) return false;
        var cells = new java.util.ArrayList<BlockPos>();
        for (int dx = -radius - 1; dx <= radius + 1; dx++) for (int dz = -radius - 1; dz <= radius + 1; dz++) {
            int distance = dx * dx + dz * dz;
            if (distance > (radius + 1) * (radius + 1)) continue;
            var bed = pos.offset(dx, -1, dz);
            if (dx != 0 || dz != 0) {
                if (!stone(level, bed)) return false;
            }
            if (distance > radius * radius) continue;
            if (!stone(level, bed.below()) || !level.isEmptyBlock(bed.above())) return false;
            cells.add(bed);
        }
        for (var cell : cells) set(level, cell, fluid);
        return true;
    }

    private static void column(WorldGenLevel level, BlockPos pos, Block block, int height) {
        for (int y = 0; y < height && level.isEmptyBlock(pos.above(y)); y++) set(level, pos.above(y), block);
    }

    private static boolean set(WorldGenLevel level, BlockPos pos, Block block) {
        return level.ensureCanWrite(pos) && level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
