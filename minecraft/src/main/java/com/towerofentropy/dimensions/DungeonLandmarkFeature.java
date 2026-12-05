package com.towerofentropy.dimensions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

public final class DungeonLandmarkFeature extends Feature<BlockStateConfiguration> {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, "towerofentropy");

    static {
        FEATURES.register("dungeon_landmark", DungeonLandmarkFeature::new);
    }

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
    }

    private DungeonLandmarkFeature() {
        super(BlockStateConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var material = context.config().state.getBlock();
        int x = (context.origin().getX() & ~15) + 8;
        int z = (context.origin().getZ() & ~15) + 8;
        var surface = level instanceof net.minecraft.server.level.ServerLevel
                ? Heightmap.Types.OCEAN_FLOOR : Heightmap.Types.OCEAN_FLOOR_WG;
        int y = level.getHeight(surface, x, z);
        var origin = new BlockPos(x, y, z);
        if (y <= level.getMinBuildHeight() + 4 || y + 20 >= level.getMaxBuildHeight()
                || !level.getBlockState(origin.below()).isFaceSturdy(level, origin.below(), Direction.UP)) return false;
        if (material == Blocks.MUSHROOM_STEM || material == Blocks.CRIMSON_STEM) {
            canopy(level, origin, random, material,
                    material == Blocks.CRIMSON_STEM ? Blocks.NETHER_WART_BLOCK :
                            (random.nextBoolean() ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK), true);
        } else if (material == Blocks.OAK_LOG || material == Blocks.MANGROVE_LOG || material == Blocks.DARK_OAK_LOG
                || material == Blocks.JUNGLE_LOG) {
            Block leaves = material == Blocks.MANGROVE_LOG ? Blocks.MANGROVE_LEAVES :
                    material == Blocks.DARK_OAK_LOG ? Blocks.DARK_OAK_LEAVES :
                            material == Blocks.JUNGLE_LOG ? Blocks.JUNGLE_LEAVES : Blocks.OAK_LEAVES;
            if (material == Blocks.MANGROVE_LOG) shallowPool(level, origin.east(4));
            canopy(level, origin, random, material, leaves, false);
        } else if (material == Blocks.BONE_BLOCK) {
            fossil(level, origin, random);
        } else {
            Block[] tips = material == Blocks.AMETHYST_BLOCK ? new Block[]{Blocks.AMETHYST_BLOCK, Blocks.BUDDING_AMETHYST} :
                    material == Blocks.PACKED_ICE ? new Block[]{Blocks.PACKED_ICE, Blocks.BLUE_ICE} :
                            new Block[]{material};
            for (int column = 0; column < 8; column++) {
                int dx = random.nextInt(11) - 5, dz = random.nextInt(11) - 5;
                int baseY = level.getHeight(surface, x + dx, z + dz);
                if (Math.abs(baseY - y) > 5) continue;
                int height = 2 + random.nextInt(material == Blocks.PACKED_ICE ? 12 : 8);
                Block tip = tips[random.nextInt(tips.length)];
                for (int dy = 0; dy < height; dy++) {
                    int elbow = height * 2 / 3 + 1;
                    if (dy == elbow) put(level, new BlockPos(x + dx, baseY + dy, z + dz), tip);
                    put(level, new BlockPos(x + dx + (dy >= elbow ? 1 : 0), baseY + dy, z + dz),
                            dy < height / 3 ? material : tip);
                    if (dy < height / 2) put(level, new BlockPos(x + dx, baseY + dy, z + dz + 1), material);
                }
            }
        }
        return true;
    }

    private static void fossil(WorldGenLevel level, BlockPos origin, RandomSource random) {
        int form = random.nextInt(5);
        if (form <= 1) {
            int hornSpan = form + 1;
            put(level, origin, Blocks.BONE_BLOCK);
            put(level, origin.above(), Blocks.BONE_BLOCK);
            put(level, origin.north(), Blocks.BONE_BLOCK);
            for (int side : new int[]{-1, 1}) {
                for (int n = 1; n <= hornSpan; n++) {
                    put(level, origin.offset(n * side, 1, 0), Blocks.BONE_BLOCK);
                }
                if (form == 1) put(level, origin.offset(hornSpan * side, 2, 0), Blocks.BONE_BLOCK);
            }
            return;
        }
        int length = form == 4 ? 5 : 3;
        for (int dx = -length; dx <= length; dx++) {
            put(level, origin.offset(dx, 1, 0), Blocks.BONE_BLOCK);
            if (form == 2 || (dx + length) % 2 != 0) continue;
            int width = form == 4 ? 3 : 2;
            for (int dz = -width; dz <= width; dz++) {
                int lift = 1 + width - Math.abs(dz);
                put(level, origin.offset(dx, lift, dz), Blocks.BONE_BLOCK);
                if (dz == 0) for (int dy = 2; dy < lift; dy++) {
                    put(level, origin.offset(dx, dy, dz), Blocks.BONE_BLOCK);
                }
            }
        }
    }

    private static void canopy(WorldGenLevel level, BlockPos origin, RandomSource random, Block stem, Block crown,
            boolean fungus) {
        int height = (stem == Blocks.MANGROVE_LOG ? 6 : 9) + random.nextInt(7);
        int bend = random.nextBoolean() ? 1 : -1;
        for (int y = 0; y < height; y++) {
            int shift = bend * (y / 6);
            put(level, origin.offset(shift, y, 0), stem);
            if (y < height - 3) put(level, origin.offset(shift, y, 1), stem);
            if (y > 0 && y % 6 == 0) put(level, origin.offset(shift - bend, y, 0), stem);
        }
        for (var direction : Direction.Plane.HORIZONTAL) {
            for (int distance = 1; distance <= 4; distance++) {
                put(level, origin.relative(direction, distance).above((4 - distance) / 2), stem);
            }
        }
        int radius = fungus ? 5 : 4;
        var top = origin.offset(bend * ((height - 1) / 6), height, 0);
        for (int dy = -2; dy <= 2; dy++) for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz + dy * dy * 4 <= radius * radius)
                    put(level, top.offset(dx, dy, dz), crown);
            }
        }
        if (fungus) put(level, top.offset(2, -2, 0), Blocks.SHROOMLIGHT);
    }

    private static void put(WorldGenLevel level, BlockPos pos, Block block) {
        var existing = level.getBlockState(pos);
        if (!existing.isAir() && !existing.is(Blocks.WATER)) return;
        var state = block.defaultBlockState();
        if (state.hasProperty(LeavesBlock.PERSISTENT)) state = state.setValue(LeavesBlock.PERSISTENT, true);
        level.setBlock(pos, state, 2);
    }

    private static void shallowPool(WorldGenLevel level, BlockPos center) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            var bank = center.offset(dx, -1, dz);
            if (!level.getBlockState(bank).is(Blocks.MUD) || !level.isEmptyBlock(bank.above())) return;
        }
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            var floor = center.offset(dx, -2, dz);
            level.setBlock(floor, Blocks.MUD.defaultBlockState(), 2);
            level.setBlock(floor.above(), Blocks.WATER.defaultBlockState(), 2);
        }
    }
}
