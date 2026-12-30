package com.towerofentropy.dimensions;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;

final class InstanceStorage extends SavedData {
    record Entry(UUID id, String theme, long created, long entrance, long arena, UUID boss, boolean defeated,
                 int referenceLevel, DungeonDifficulty difficulty,
                 int kills, int currentTarget, int tier, int pendingPrompt, boolean rewardClaimed, int appliedBossTier) {
        Entry(UUID id, String theme, long created, long entrance, long arena, UUID boss, boolean defeated,
              int referenceLevel, DungeonDifficulty difficulty) {
            this(id, theme, created, entrance, arena, boss, defeated, referenceLevel, difficulty,
                    0, TowerRunRules.MILESTONE_1, 0, 0, defeated, -1);
        }

        Entry withRun(TowerRunRules.RunState run) {
            return new Entry(id, theme, created, entrance, arena, boss, run.bossDefeated(), referenceLevel, difficulty,
                    run.kills(), run.currentTarget(), run.tier(), run.pendingPrompt(), run.rewardClaimed(), run.appliedBossTier());
        }

        TowerRunRules.RunState toRunState() {
            return new TowerRunRules.RunState(kills, currentTarget, tier, pendingPrompt, defeated, rewardClaimed, appliedBossTier);
        }
    }

    private final Map<UUID, Entry> entries = new LinkedHashMap<>();

    static InstanceStorage get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(InstanceStorage::load, InstanceStorage::new,
                "tower_temporary_instances");
    }

    Map<UUID, Entry> entries() {
        return Map.copyOf(entries);
    }

    void put(Entry entry) {
        entries.put(entry.id(), entry);
        setDirty();
    }

    void remove(UUID id) {
        entries.remove(id);
        setDirty();
    }

    private static InstanceStorage load(CompoundTag tag) {
        var data = new InstanceStorage();
        for (Tag value : tag.getList("instances", Tag.TAG_COMPOUND)) {
            var saved = (CompoundTag) value;
            if (!saved.hasUUID("id")) continue;
            UUID id = saved.getUUID("id");
            var entry = new Entry(id, saved.getString("theme"), saved.getLong("created"), saved.getLong("entrance"),
                    saved.getLong("arena"), saved.hasUUID("boss") ? saved.getUUID("boss") : null,
                    saved.getBoolean("defeated"), Math.max(1, saved.getInt("referenceLevel")),
                    DungeonDifficulty.load(saved.getString("difficulty")),
                    saved.getInt("kills"),
                    saved.contains("currentTarget") ? saved.getInt("currentTarget") : TowerRunRules.MILESTONE_1,
                    saved.getInt("tier"),
                    saved.getInt("pendingPrompt"),
                    saved.getBoolean("rewardClaimed"),
                    saved.contains("appliedBossTier") ? saved.getInt("appliedBossTier") : -1);
            data.entries.put(id, entry);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        var list = new ListTag();
        for (var entry : entries.values()) {
            var value = new CompoundTag();
            value.putUUID("id", entry.id());
            value.putString("theme", entry.theme());
            value.putLong("created", entry.created());
            value.putLong("entrance", entry.entrance());
            value.putLong("arena", entry.arena());
            if (entry.boss() != null) value.putUUID("boss", entry.boss());
            value.putBoolean("defeated", entry.defeated());
            value.putInt("referenceLevel", entry.referenceLevel());
            value.putString("difficulty", entry.difficulty().id());
            value.putInt("kills", entry.kills());
            value.putInt("currentTarget", entry.currentTarget());
            value.putInt("tier", entry.tier());
            value.putInt("pendingPrompt", entry.pendingPrompt());
            value.putBoolean("rewardClaimed", entry.rewardClaimed());
            value.putInt("appliedBossTier", entry.appliedBossTier());
            list.add(value);
        }
        tag.put("instances", list);
        return tag;
    }

    static Path worldRoot(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT);
    }

    static void deleteClosedInstance(Path worldRoot, UUID id) throws IOException {
        Path root = worldRoot.toRealPath();
        Path parent = root.resolve("dimensions/towerofentropy/temporary");
        Path folder = DimensionType.getStorageFolder(InfiniverseBackend.key(id), root).normalize();
        if (!folder.equals(parent.resolve(id.toString()))) throw new IOException("Unexpected temporary dimension path");
        Path cursor = root;
        for (Path part : root.relativize(folder)) {
            cursor = cursor.resolve(part);
            if (Files.notExists(cursor, LinkOption.NOFOLLOW_LINKS)) return;
            if (Files.isSymbolicLink(cursor) || !Files.isDirectory(cursor, LinkOption.NOFOLLOW_LINKS)
                    || !cursor.toRealPath().equals(cursor)) {
                throw new IOException("Unsafe temporary dimension path: " + cursor);
            }
        }
        var levelData = net.minecraft.nbt.NbtIo.readCompressed(root.resolve("level.dat").toFile());
        var worldgen = levelData.getCompound("Data").getCompound("WorldGenSettings");
        if (!worldgen.contains("dimensions", Tag.TAG_COMPOUND)
                || worldgen.getCompound("dimensions").contains(InfiniverseBackend.key(id).location().toString())) {
            throw new IOException("Dimension removal is not persisted for " + id);
        }
        Files.walkFileTree(folder, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                if (!attributes.isRegularFile()) throw new IOException("Unexpected file in temporary dimension: " + file);
                Files.deleteIfExists(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path directory, IOException failure) throws IOException {
                if (failure != null) throw failure;
                Files.deleteIfExists(directory);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
