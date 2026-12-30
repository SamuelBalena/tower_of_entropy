package com.towerofentropy.dimensions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * Continuous monster spawner exclusively for active tower dimensions.
 *
 * Bypasses vanilla daylight/darkness checks (Monster::checkMonsterSpawnRules) so tower mobs keep
 * respawning continuously regardless of day/night cycle, while keeping a balanced mob cap, safe
 * distance around the player, and excluding the boss arena safe zone.
 */
final class DungeonSurfaceSpawns {
    private static final int ATTEMPTS = 14;
    private static final int MIN_DISTANCE = 18;
    private static final int MAX_DISTANCE = 58;
    private static final int SURFACE_LIMIT = 24;
    private static final int LOCAL_LIMIT = 48;
    private static final int ARENA_EXCLUSION_RADIUS = 18;

    private DungeonSurfaceSpawns() {}

    static void trySpawn(ServerLevel level, ServerPlayer player, DimensionTheme theme, BlockPos arenaCenter) {
        if (player.isSpectator() || !player.isAlive() || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;

        boolean surface = player.getBlockY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                player.getBlockX(), player.getBlockZ()) - 8;
        var nearby = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(80, level.getHeight(), 80),
                mob -> mob.isAlive() && mob instanceof Enemy && !mob.getPersistentData().getBoolean("TowerDungeonGuardian"));
        if (nearby.size() >= LOCAL_LIMIT) return;
        if (surface && nearby.stream().filter(mob -> level.canSeeSky(mob.blockPosition())).count() >= SURFACE_LIMIT) return;

        var random = level.getRandom();
        double arenaExclSq = (double) ARENA_EXCLUSION_RADIUS * ARENA_EXCLUSION_RADIUS;

        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int distance = MIN_DISTANCE + random.nextInt(MAX_DISTANCE - MIN_DISTANCE + 1);
            int x = player.getBlockX() + (int) Math.round(distance * Math.cos(angle));
            int z = player.getBlockZ() + (int) Math.round(distance * Math.sin(angle));
            var column = new BlockPos(x, player.getBlockY(), z);
            if (!level.isPositionEntityTicking(column) || !level.getWorldBorder().isWithinBounds(column)) continue;
            if (arenaCenter != null) {
                double dx = x - arenaCenter.getX();
                double dz = z - arenaCenter.getZ();
                if (dx * dx + dz * dz < arenaExclSq) continue;
            }

            var pick = level.getBiome(column).value().getMobSettings().getMobs(MobCategory.MONSTER).getRandom(random);
            if (pick.isEmpty() || !theme.creatures().contains(pick.get().type)) continue;
            var type = pick.get().type;
            boolean aquatic = SpawnPlacements.getPlacementType(type) == SpawnPlacements.Type.IN_WATER;
            int y = surface
                    ? level.getHeight(aquatic ? Heightmap.Types.OCEAN_FLOOR : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)
                    : caveY(level, column, aquatic);
            if (y <= level.getMinBuildHeight() + 1 || y >= level.getMaxBuildHeight() - 2) continue;

            var position = new BlockPos(x, y, z);
            double px = x + 0.5, pz = z + 0.5;
            if (level.getNearestPlayer(px, y, pz, MIN_DISTANCE, false) != null) continue;
            if (aquatic) {
                if (surface && level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - y < 2) continue;
                if (!NaturalSpawner.isSpawnPositionOk(SpawnPlacements.Type.IN_WATER, level, position, type)) continue;
            } else {
                var below = level.getBlockState(position.below());
                if (!below.isFaceSturdy(level, position.below(), Direction.UP)
                        || below.is(Blocks.MAGMA_BLOCK) || below.is(Blocks.CACTUS)
                        || !level.getFluidState(position).isEmpty()
                        || !level.isEmptyBlock(position) || !level.isEmptyBlock(position.above())) {
                    continue;
                }
            }

            if (!(type.create(level) instanceof Mob mob)) continue;
            mob.moveTo(px, y, pz, random.nextFloat() * 360f, 0f);
            if (!mob.checkSpawnObstruction(level)) continue;
            // Use MobSpawnType.NATURAL so TemporaryDimensions.markNaturalSpawn tags it as an eligible kill
            // while intentionally bypassing light-level/daytime checkSpawnRules.
            ForgeEventFactory.onFinalizeSpawn(mob, level, level.getCurrentDifficultyAt(position),
                    MobSpawnType.NATURAL, null, null);
            if (level.addFreshEntity(mob)) return;
        }
    }

    private static int caveY(ServerLevel level, BlockPos column, boolean aquatic) {
        var random = level.getRandom();
        int top = Math.min(level.getMaxBuildHeight() - 2, column.getY() + random.nextInt(13) - 3);
        for (int y = top; y >= Math.max(level.getMinBuildHeight() + 1, top - 12); y--) {
            BlockPos pos = column.atY(y);
            if (aquatic
                    ? level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.above()).is(FluidTags.WATER)
                    : level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                return y;
            }
        }
        return level.getMinBuildHeight() - 1;
    }
}
