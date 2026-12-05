package com.towerofentropy.dimensions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

public final class DungeonCaveFeature extends Feature<BlockStateConfiguration> {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, "towerofentropy");

    static {
        FEATURES.register("dungeon_cave_formation", DungeonCaveFeature::new);
    }

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
    }

    private DungeonCaveFeature() {
        super(BlockStateConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var block = context.config().state;
        int chunkX = context.origin().getX() & ~15;
        int chunkZ = context.origin().getZ() & ~15;
        boolean placed = false;
        for (int attempt = 0; attempt < 6; attempt++) {
            int x = chunkX + random.nextInt(16);
            int z = chunkZ + random.nextInt(16);
            int top = Math.min(40, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 12);
            int bottom = level.getMinBuildHeight() + 8;
            if (top <= bottom) continue;
            int y = bottom + random.nextInt(top - bottom);
            for (; y >= bottom; y--) {
                var floor = new BlockPos(x, y, z);
                var below = floor.below();
                if (!level.isEmptyBlock(floor) || !level.isEmptyBlock(floor.above())
                        || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) continue;
                int height = 1 + random.nextInt(3);
                for (int dy = 0; dy < height; dy++) {
                    var position = floor.above(dy);
                    if (!level.isEmptyBlock(position) || !block.canSurvive(level, position)) break;
                    var material = dy == height - 1 && block.is(Blocks.AMETHYST_BLOCK) && random.nextInt(3) == 0
                            ? Blocks.BUDDING_AMETHYST.defaultBlockState()
                            : block;
                    placed |= level.setBlock(position, material, 2);
                }
                if (block.is(Blocks.BLUE_ICE) || block.is(Blocks.AMETHYST_BLOCK)) {
                    for (int rise = height + 3; rise <= 12; rise++) {
                        var support = floor.above(rise);
                        if (level.isEmptyBlock(support)) continue;
                        if (!level.getBlockState(support).isFaceSturdy(level, support, Direction.DOWN)) break;
                        for (int i = 1; i <= height; i++) {
                            var point = support.below(i);
                            if (!level.isEmptyBlock(point)) break;
                            placed |= level.setBlock(point, block, 2);
                        }
                        break;
                    }
                } else if (block.is(Blocks.SHROOMLIGHT) && (x & 15) > 0 && (x & 15) < 15
                        && (z & 15) > 0 && (z & 15) < 15) {
                    var crown = floor.above(height);
                    for (var side : Direction.Plane.HORIZONTAL) {
                        var point = crown.relative(side);
                        if (level.isEmptyBlock(point)) placed |= level.setBlock(point, Blocks.RED_MUSHROOM_BLOCK.defaultBlockState(), 2);
                    }
                }
                break;
            }
        }
        return placed;
    }
}
