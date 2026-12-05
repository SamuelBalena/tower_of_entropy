package com.towerofentropy.dimensions;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

final class VolcanicArena {
    private VolcanicArena() {}

    static BlockPos prepare(ServerLevel level, DimensionTheme theme) {
        int x = theme.centerX();
        int z = theme.centerZ();
        int y = theme.fluidLevel() + 2;
        for (int dx : new int[]{-7, 0, 7}) {
            for (int dz : new int[]{-12, 0, 7}) {
                level.getChunk((x + dx) >> 4, (z + dz) >> 4);
                y = Math.max(y, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz));
            }
        }
        y = Math.min(level.getMaxBuildHeight() - 9, y);
        var center = new BlockPos(x, y, z);
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -12; dz <= 7; dz++) {
                if (dz < -7 && Math.abs(dx) > 2) continue;
                level.setBlockAndUpdate(center.offset(dx, -1, dz), (Math.abs(dx) == 7 || dz == 7)
                        ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                for (int dy = 0; dy < 7; dy++) {
                    var air = center.offset(dx, dy, dz);
                    if (!level.isEmptyBlock(air)) level.setBlockAndUpdate(air, Blocks.AIR.defaultBlockState());
                }
            }
        }
        return center;
    }

    static Mob createGuardian(ServerLevel level, BlockPos center, DimensionTheme theme) {
        if (!(theme.guardian().create(level) instanceof Mob boss)) throw new IllegalStateException("Guardian must be a mob");
        if (boss instanceof Slime slime) slime.setSize(theme.bossSize(), true);
        var health = boss.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) throw new IllegalStateException("Guardian has no health attribute");
        health.setBaseValue(theme.bossHealth());
        boss.setHealth(theme.bossHealth());
        boss.setCustomName(Component.translatable("entity.towerofentropy.guardian." + theme.id()));
        boss.getPersistentData().putBoolean("TowerDungeonGuardian", true);
        boss.setPersistenceRequired();
        boss.moveTo(center.getX() + .5, center.getY(), center.getZ() + .5, 0, 0);
        return boss;
    }

    static BlockPos prepareEntrance(ServerLevel level, DimensionTheme theme) {
        int z = theme.centerZ() - Math.min(320, theme.width() / 2 - 16);
        int x = theme.centerX();
        level.getChunk(x >> 4, z >> 4);
        int y = Math.min(level.getMaxBuildHeight() - 4, Math.max(theme.fluidLevel() + 2,
                level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)));
        var entrance = new BlockPos(x, y, z);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            level.setBlockAndUpdate(entrance.offset(dx,-1,dz), theme.cave().defaultBlockState());
            for (int dy = 0; dy <= 2; dy++)
                level.setBlockAndUpdate(entrance.offset(dx,dy,dz), Blocks.AIR.defaultBlockState());
        }
        return entrance;
    }
}
