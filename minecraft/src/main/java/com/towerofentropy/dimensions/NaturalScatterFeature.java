package com.towerofentropy.dimensions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

public final class NaturalScatterFeature extends Feature<BlockStateConfiguration> {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, "towerofentropy");

    static {
        FEATURES.register("natural_scatter", NaturalScatterFeature::new);
    }

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
    }

    private NaturalScatterFeature() {
        super(BlockStateConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var material = context.config().state;
        int chunkX = context.origin().getX() & ~15;
        int chunkZ = context.origin().getZ() & ~15;
        if (!level.getChunk(chunkX >> 4, chunkZ >> 4).getAllReferences().isEmpty()) return false;
        int centerX = chunkX + 5 + random.nextInt(6), centerZ = chunkZ + 5 + random.nextInt(6);
        var start = new BlockPos(centerX, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, centerX, centerZ), centerZ);
        if (material.hasProperty(RotatedPillarBlock.AXIS)) {
            var direction = random.nextBoolean() ? Direction.NORTH : Direction.EAST;
            var log = material.setValue(RotatedPillarBlock.AXIS, direction.getAxis());
            int length = 3 + random.nextInt(3);
            for (int i = 0; i < length; i++) {
                var position = start.relative(direction, i);
                if (!level.isEmptyBlock(position)
                        || !level.getBlockState(position.below()).isFaceSturdy(level, position.below(), Direction.UP)) return false;
            }
            for (int i = 0; i < length; i++) level.setBlock(start.relative(direction, i), log, 2);
            return true;
        }
        boolean changed = false;
        for (int i = 0; i < 9; i++) {
            int x = centerX + random.nextInt(7) - 3, z = centerZ + random.nextInt(7) - 3;
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            if (Math.abs(y - start.getY()) > 3 || y < level.getMinBuildHeight() + 5) continue;
            var position = new BlockPos(x, y, z);
            var state = material;
            boolean underwater = level.getFluidState(position).is(FluidTags.WATER) && state.hasProperty(BlockStateProperties.WATERLOGGED);
            if (underwater) state = state.setValue(BlockStateProperties.WATERLOGGED, true);
            if ((level.isEmptyBlock(position) || underwater) && state.canSurvive(level, position)
                    && level.getBlockState(position.below()).isFaceSturdy(level, position.below(), Direction.UP)) {
                changed |= level.setBlock(position, state, 2);
            }
        }
        return changed;
    }
}
