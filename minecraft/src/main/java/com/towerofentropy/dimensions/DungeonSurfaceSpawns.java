package com.towerofentropy.dimensions;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;

final class DungeonSurfaceSpawns {
    private static final int ATTEMPTS = 12;
    private static final int MIN_DISTANCE = 24;
    private static final int MAX_DISTANCE = 68;
    private static final int SURFACE_LIMIT = 16;
    private static final int LOCAL_LIMIT = 84;

    private DungeonSurfaceSpawns() {}

    static void trySpawn(ServerLevel level, ServerPlayer player, DimensionTheme theme) {
        if (player.isSpectator() || !player.isAlive() || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        boolean surface = player.getBlockY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                player.getBlockX(), player.getBlockZ()) - 8;
        var nearby = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(96, level.getHeight(), 96),
                mob -> mob.isAlive() && mob instanceof Enemy);
        if (nearby.size() >= LOCAL_LIMIT || surface && nearby.stream().filter(mob ->
                level.canSeeSky(mob.blockPosition())).count() >= SURFACE_LIMIT) return;

        var random = level.getRandom();
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int distance = MIN_DISTANCE + random.nextInt(MAX_DISTANCE - MIN_DISTANCE + 1);
            int x = player.getBlockX() + (int)Math.round(distance * Math.cos(angle));
            int z = player.getBlockZ() + (int)Math.round(distance * Math.sin(angle));
            var column = new BlockPos(x, player.getBlockY(), z);
            if (!level.isPositionEntityTicking(column) || !level.getWorldBorder().isWithinBounds(column)) continue;
            var pick = level.getBiome(column).value().getMobSettings().getMobs(MobCategory.MONSTER).getRandom(random);
            if (pick.isEmpty() || !theme.creatures().contains(pick.get().type)) continue;
            var type = pick.get().type;
            boolean aquatic = SpawnPlacements.getPlacementType(type) == SpawnPlacements.Type.IN_WATER;
            int y = surface ? level.getHeight(aquatic ? Heightmap.Types.OCEAN_FLOOR
                    : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : caveY(level, column, aquatic);
            if (y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) continue;
            var position = new BlockPos(x, y, z);
            double px = x + .5, pz = z + .5;
            if ((surface && !aquatic && !level.canSeeSky(position))
                    || (surface && aquatic && level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - y < 2)
                    || (!surface && level.canSeeSky(position))
                    || level.getNearestPlayer(px, y, pz, MIN_DISTANCE, false) != null
                    || !NaturalSpawner.isSpawnPositionOk(SpawnPlacements.getPlacementType(type), level, position, type)
                    || !SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, position, random)
                    || !(type.create(level) instanceof Mob mob)) continue;
            mob.moveTo(px, y, pz, random.nextFloat() * 360, 0);
            // The default position hook also tests the monster's preference for dark paths.
            // Surface spawns use the registered placement and light tests above instead.
            var positionCheck = new MobSpawnEvent.PositionCheck(mob, level, MobSpawnType.NATURAL, null);
            MinecraftForge.EVENT_BUS.post(positionCheck);
            if (positionCheck.getResult() == Event.Result.DENY || !mob.checkSpawnObstruction(level)) continue;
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
            if (aquatic ? level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)
                    && level.getFluidState(pos.above()).is(net.minecraft.tags.FluidTags.WATER)
                    : level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
                return y;
            }
        }
        return level.getMinBuildHeight() - 1;
    }
}
