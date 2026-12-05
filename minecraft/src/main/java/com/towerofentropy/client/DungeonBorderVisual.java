package com.towerofentropy.client;

public final class DungeonBorderVisual {
    private DungeonBorderVisual() {}

    public static boolean hidden() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        return level != null && com.towerofentropy.dimensions.InfiniverseBackend.instanceId(level.dimension()) != null;
    }
}
