package com.towerofentropy.dimensions;

import commoble.infiniverse.api.InfiniverseAPI;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

public final class InfiniverseBackend {
    private static final String PREFIX = "temporary/";
    private static final String NAMESPACE = "towerofentropy";
    private static final Field LISTENERS = ObfuscationReflectionHelper.findField(WorldBorder.class, "f_61905_");
    private static final Field DELEGATE = ObfuscationReflectionHelper.findField(
            BorderChangeListener.DelegateBorderChangeListener.class, "f_61864_");
    private static final Field STORAGE = ObfuscationReflectionHelper.findField(MinecraftServer.class, "f_129744_");

    private InfiniverseBackend() {}

    static ResourceKey<Level> key(UUID id) {
        return ResourceKey.create(Registries.DIMENSION, new ResourceLocation(NAMESPACE, PREFIX + id));
    }

    public static UUID instanceId(ResourceKey<Level> key) {
        var location = key.location();
        if (!location.getNamespace().equals(NAMESPACE) || !location.getPath().startsWith(PREFIX)) return null;
        String name = location.getPath().substring(PREFIX.length());
        try {
            UUID id = UUID.fromString(name);
            return id.toString().equals(name) ? id : null;
        } catch (IllegalArgumentException malformed) {
            return null;
        }
    }

    // Applied before ServerLevel constructs the generator's RandomState and structure state.
    static long seed(long original, ResourceKey<Level> key) {
        UUID id = instanceId(key);
        return id == null ? original : id.getMostSignificantBits() ^ id.getLeastSignificantBits();
    }

    public static long worldSeed(long original, ServerLevel level) {
        return seed(original, level.dimension());
    }

    public static long biomeSeed(long original, ResourceKey<Level> key) {
        return instanceId(key) == null ? original : net.minecraft.world.level.biome.BiomeManager.obfuscateSeed(seed(original, key));
    }

    static ServerLevel create(MinecraftServer server, ResourceKey<Level> key, LevelStem stem) {
        if (instanceId(key) == null || server.getLevel(key) != null) throw new IllegalArgumentException("Invalid instance key");
        return InfiniverseAPI.get().getOrCreateLevel(server, key, () -> stem);
    }

    static void separateBorder(ServerLevel level) {
        var overworldBorder = level.getServer().overworld().getWorldBorder();
        try {
            var listeners = List.copyOf((List<?>) LISTENERS.get(overworldBorder));
            for (Object listener : listeners) {
                if (listener instanceof BorderChangeListener.DelegateBorderChangeListener delegate
                        && DELEGATE.get(delegate) == level.getWorldBorder()) overworldBorder.removeListener(delegate);
            }
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException("Could not isolate temporary world border", failure);
        }
    }

    static void requestUnload(ServerLevel level) {
        if (instanceId(level.dimension()) == null || !level.players().isEmpty()) return;
        InfiniverseAPI.get().markDimensionForUnregistration(level.getServer(), level.dimension());
    }

    static boolean detached(MinecraftServer server, ResourceKey<Level> key) {
        return server.getLevel(key) == null && server.registryAccess().registryOrThrow(Registries.LEVEL_STEM)
                .get(ResourceKey.create(Registries.LEVEL_STEM, key.location())) == null;
    }

    static void close(ServerLevel level) throws IOException {
        if (!detached(level.getServer(), level.dimension()) || !level.players().isEmpty())
            throw new IOException("Temporary level still registered or occupied");
        level.close();
    }

    static void persistRegistry(MinecraftServer server) throws IOException {
        try {
            var access = (LevelStorageAccess) STORAGE.get(server);
            access.saveDataTag(server.registryAccess(), server.getWorldData(), server.getPlayerList().getSingleplayerData());
        } catch (IllegalAccessException failure) {
            throw new IOException("Cannot persist detached dimension registry", failure);
        }
    }
}
