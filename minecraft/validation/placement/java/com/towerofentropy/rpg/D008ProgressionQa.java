package com.towerofentropy.rpg;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public final class D008ProgressionQa {
    private D008ProgressionQa() {}

    public static void run(ServerPlayer player) {
        var data = RpgData.data(player);
        if (RpgData.level(data) != 1 || !data.getBoolean("d008Progression")) {
            throw new IllegalStateException("New character did not initialize D008 XP");
        }
        for (int level : new int[] {1, 10, 50, 100, 149}) {
            int n = level - 1;
            int expected = 100 + 25 * n + 65 * n * n / 100;
            if (RpgData.required(level) != expected) throw new IllegalStateException("Invalid XP curve at " + level);
        }
        var old = new CompoundTag();
        old.putInt("class", 1);
        old.putInt("level", 10);
        old.putInt("points", 7);
        old.putInt("int", 13);
        int previous = RpgConfig.XP_BASE.get() + 9 * RpgConfig.XP_LINEAR.get()
                + (int)Math.floor(81 * RpgConfig.XP_QUADRATIC.get());
        old.putInt("xp", previous / 2);
        int migrated = (previous / 2) * RpgData.required(10) / previous;
        RpgData.migrateProgress(old);
        if (old.getInt("xp") != migrated || old.getInt("level") != 10
                || old.getInt("points") != 7 || old.getInt("int") != 13 || !old.getBoolean("d008Progression")) {
            throw new IllegalStateException("Legacy XP migration changed other RPG state");
        }
        RpgData.migrateProgress(old);
        if (old.getInt("xp") != migrated) throw new IllegalStateException("Legacy XP migrated twice");
        int vanillaXp = player.totalExperience;
        int points = data.getInt("points");
        RpgData.grantXp(player, 100_000);
        if (RpgData.level(data) != 2 || data.getInt("points") != points + RpgConfig.pointsPerLevel()
                || player.totalExperience != vanillaXp) {
            throw new IllegalStateException("RPG level-up limit or vanilla XP separation failed");
        }
        data.putInt("level", 149);
        RpgData.grantXp(player, 100_000);
        RpgData.grantXp(player, 100_000);
        if (RpgData.level(data) != 150 || data.getInt("xp") != 0) throw new IllegalStateException("XP cap failed");
        LogUtils.getLogger().info("TOE_D008_XP PASS legacy={}→{} newCharacter=true curve=5 singleLevel=true cap=150 vanillaXp={}",
                previous / 2, migrated, vanillaXp);
    }
}
