package com.towerofentropy.rpg;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * Loads exclusive per-class Passive Skill Trees (tree_warrior.json, tree_archer.json, tree_mage.json)
 * and manages per-class player NBT persistence, legacy migration, and authoritative allocation/refund.
 */
public final class PassiveTreeData {
    public static final String ALLOCATED_KEY = "AllocatedPassiveNodes";
    public static final String POINTS_KEY = "PassivePoints";
    public static final String MIGRATED_KEY = "PassiveTreeMigrated";

    private static final java.util.Map<String, Map<String, PassiveTreeRules.Node>> CLASS_GRAPHS = new java.util.concurrent.ConcurrentHashMap<>();

    private PassiveTreeData() {}

    public static Map<String, PassiveTreeRules.Node> graph() {
        return graphForRole(null);
    }

    public static Map<String, PassiveTreeRules.Node> graphForRole(String roleKey) {
        String resource = resourceForRole(roleKey);
        if (resource == null) return Collections.emptyMap();
        return CLASS_GRAPHS.computeIfAbsent(resource, PassiveTreeData::loadGraph);
    }

    public static String resourceForRole(String roleKey) {
        String key = roleKey == null ? "" : roleKey.toLowerCase(java.util.Locale.ROOT);
        return switch (key) {
            case "warrior" -> "/data/towerofentropy/passive_tree/tree_warrior.json";
            case "archer" -> "/data/towerofentropy/passive_tree/tree_archer.json";
            case "mage" -> "/data/towerofentropy/passive_tree/tree_mage.json";
            default -> null;
        };
    }

    private static Map<String, PassiveTreeRules.Node> loadGraph(String resource) {
        Map<String, PassiveTreeRules.Node> map = new LinkedHashMap<>();
        try (var stream = PassiveTreeData.class.getResourceAsStream(resource)) {
            if (stream != null) {
                JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                for (JsonElement el : root.getAsJsonArray("nos")) {
                    JsonObject o = el.getAsJsonObject();
                    String id = o.get("id").getAsString();
                    String name = o.has("nome") ? o.get("nome").getAsString() : id;
                    String effect = o.has("efeito") ? o.get("efeito").getAsString() : "";
                    String region = o.has("regiao") ? o.get("regiao").getAsString() : "universal";
                    String group = o.has("grupo") ? o.get("grupo").getAsString() : "";
                    String focus = o.has("foco") ? o.get("foco").getAsString() : "";
                    String type = o.has("tipo") ? o.get("tipo").getAsString() : "menor";
                    int cost = o.has("custo") ? o.get("custo").getAsInt() : 1;
                    JsonObject pos = o.getAsJsonObject("posicao");
                    double x = pos != null && pos.has("x") ? pos.get("x").getAsDouble() : 0.0;
                    double y = pos != null && pos.has("y") ? pos.get("y").getAsDouble() : 0.0;
                    List<String> conns = new ArrayList<>();
                    if (o.has("conexoes")) {
                        for (JsonElement c : o.getAsJsonArray("conexoes")) conns.add(c.getAsString());
                    }
                    map.put(id, new PassiveTreeRules.Node(id, name, effect, region, group, focus, type, cost, x, y,
                            Collections.unmodifiableList(conns)));
                }
            }
        } catch (Exception ignored) {}
        return Collections.unmodifiableMap(map);
    }

    private static String allocatedKeyFor(CompoundTag data) {
        var role = RpgData.role(data);
        return role == null ? ALLOCATED_KEY : ALLOCATED_KEY + "_" + role.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static Set<String> allocated(CompoundTag data) {
        Set<String> set = new LinkedHashSet<>();
        if (data == null) return set;
        String key = allocatedKeyFor(data);
        var g = graphForRole(RpgData.role(data) == null ? null : RpgData.role(data).name());
        if (data.contains(key, 9)) {
            ListTag list = data.getList(key, 8);
            for (int i = 0; i < list.size(); i++) {
                String id = list.getString(i);
                if (g.containsKey(id)) set.add(id);
            }
        } else if (data.contains(ALLOCATED_KEY, 9)) {
            ListTag list = data.getList(ALLOCATED_KEY, 8);
            for (int i = 0; i < list.size(); i++) {
                String id = list.getString(i);
                if (g.containsKey(id)) set.add(id);
            }
        }
        return set;
    }

    public static void saveAllocated(CompoundTag data, Set<String> nodes) {
        ListTag list = new ListTag();
        for (String id : nodes) list.add(StringTag.valueOf(id));
        data.put(allocatedKeyFor(data), list);
        data.putInt(POINTS_KEY, PassiveTreeRules.availablePoints(RpgData.level(data), nodes.size()));
    }

    /** Idempotent migration: clears legacy 8 distributed BuildAttribute points and grants PassivePoints by level. */
    public static void migrateIfNeeded(CompoundTag data) {
        if (data == null || RpgData.role(data) == null) return;
        if (!data.getBoolean(MIGRATED_KEY)) {
            for (BuildAttribute attr : BuildAttribute.values()) {
                data.putInt(attr.key(), 0);
            }
            data.putInt("points", 0);
            data.putBoolean(MIGRATED_KEY, true);
        }
        Set<String> alloc = allocated(data);
        data.putInt(POINTS_KEY, PassiveTreeRules.availablePoints(RpgData.level(data), alloc.size()));
    }

    public static PassiveTreeRules.TreeStats stats(CompoundTag data) {
        var role = RpgData.role(data);
        return PassiveTreeRules.aggregate(graphForRole(role == null ? null : role.name()), allocated(data));
    }

    public static boolean handleAction(ServerPlayer player, String nodeId, boolean refund, boolean refundAll) {
        var data = RpgData.data(player);
        var role = RpgData.role(data);
        if (role == null) return false;
        migrateIfNeeded(data);
        var g = graphForRole(role.name());
        var alloc = allocated(data);
        String startId = PassiveTreeRules.startNodeId(role.name(), g);
        boolean changed = false;

        if (refundAll) {
            if (!alloc.isEmpty()) {
                alloc.clear();
                changed = true;
            }
        } else if (refund) {
            if (PassiveTreeRules.canRefund(g, alloc, startId, nodeId)) {
                alloc.remove(nodeId);
                changed = true;
            }
        } else {
            int free = PassiveTreeRules.availablePoints(RpgData.level(data), alloc.size());
            if (PassiveTreeRules.canAllocate(g, alloc, startId, nodeId, free)) {
                alloc.add(nodeId);
                changed = true;
            }
        }

        if (changed) {
            saveAllocated(data, alloc);
            RpgEvents.refreshBuild(player, data);
            RpgNetwork.sync(player);
        }
        return changed;
    }

    /** Authoritatively allocates a batch of drafted nodes in strict adjacency order. */
    public static boolean handleBatchAllocate(ServerPlayer player, List<String> nodeIds) {
        if (nodeIds == null || nodeIds.isEmpty()) return false;
        var data = RpgData.data(player);
        var role = RpgData.role(data);
        if (role == null) return false;
        migrateIfNeeded(data);
        var g = graphForRole(role.name());
        var alloc = allocated(data);
        String startId = PassiveTreeRules.startNodeId(role.name(), g);
        boolean changed = false;
        for (String id : nodeIds) {
            int free = PassiveTreeRules.availablePoints(RpgData.level(data), alloc.size());
            if (PassiveTreeRules.canAllocate(g, alloc, startId, id, free)) {
                alloc.add(id);
                changed = true;
            }
        }
        if (changed) {
            saveAllocated(data, alloc);
            RpgEvents.refreshBuild(player, data);
            RpgNetwork.sync(player);
        }
        return changed;
    }
}
