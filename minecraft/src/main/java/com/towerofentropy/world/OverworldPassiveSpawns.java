package com.towerofentropy.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;

public final class OverworldPassiveSpawns {
    private static final ThreadLocal<Boolean> OVERWORLD_PASS = new ThreadLocal<>();
    private static final boolean QA=Boolean.getBoolean("toe.balance.qa");
    private static final java.util.Set<MobCategory> REPORTED=java.util.EnumSet.noneOf(MobCategory.class);

    private OverworldPassiveSpawns() {}

    public static void spawnForChunk(ServerLevel level, LevelChunk chunk, NaturalSpawner.SpawnState state,
                                     boolean friendlies, boolean hostiles, boolean animals) {
        if (level.dimension()!=Level.OVERWORLD || !friendlies) {
            NaturalSpawner.spawnForChunk(level,chunk,state,friendlies,hostiles,animals);
            return;
        }
        OVERWORLD_PASS.set(Boolean.TRUE);
        try {
            // Vanilla opens the persistent category every 400 ticks. Add the midpoint pass.
            NaturalSpawner.spawnForChunk(level,chunk,state,true,hostiles,animals || level.getGameTime()%400==200);
        } finally {
            OVERWORLD_PASS.remove();
        }
    }

    public static int cap(MobCategory category) {
        int vanilla=category.getMaxInstancesPerChunk();
        boolean overworld=Boolean.TRUE.equals(OVERWORLD_PASS.get());
        int result=overworld && category.isFriendly() && vanilla>0 ? vanilla*2 : vanilla;
        if (QA && overworld && REPORTED.add(category))
            com.mojang.logging.LogUtils.getLogger().info("TOE_BALANCE_QA spawn_category={} vanilla_cap={} applied_cap={}",
                    category,vanilla,result);
        return result;
    }
}
