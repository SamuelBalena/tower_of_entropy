package com.towerofentropy.rpg;

import com.towerofentropy.inventory.QuickSlots;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

final class ConnectedGathering {
    enum Mode { STANDARD, TREE, VEIN }

    record Plan(Mode mode, Map<BlockPos, Block> blocks) {}
    private static final Plan STANDARD = new Plan(Mode.STANDARD, Map.of());
    private ConnectedGathering() {}

    static Plan resolve(ServerLevel level, BlockPos origin, BlockState state, int slot) {
        if (slot == QuickSlots.AXE && unstrippedLog(state)) {
            var species = state.getTags().filter(tag -> tag.location().getNamespace().equals("minecraft")
                    && tag.location().getPath().endsWith("_logs")).findFirst();
            boolean mangrove = state.is(BlockTags.MANGROVE_LOGS);
            Predicate<BlockState> timber = candidate -> isRoot(candidate) ? mangrove
                    : unstrippedLog(candidate) && species.map(candidate::is).orElseGet(() -> candidate.is(state.getBlock()));
            var tree = search(level, origin, timber, true, RpgConfig.TREE_LIMIT.get());
            return resemblesTree(level, tree) && tree.keySet().stream().noneMatch(pos->PlacedTimber.contains(level,pos))
                    ? new Plan(Mode.TREE, tree) : fallback(level, origin, Mode.TREE);
        }
        if (slot == QuickSlots.PICKAXE) {
            var family = state.getTags().filter(tag -> tag.location().getPath().startsWith("ore_families/"))
                    .min(java.util.Comparator.comparing(tag -> tag.location().toString()))
                    .or(() -> state.getTags().filter(tag -> tag.location().getNamespace().equals("forge")
                            && tag.location().getPath().startsWith("ores/"))
                            .min(java.util.Comparator.comparing(tag -> tag.location().toString())));
            if (family.isEmpty() && !state.is(Tags.Blocks.ORES) && !state.is(Blocks.ANCIENT_DEBRIS)) return STANDARD;
            var vein = search(level, origin, candidate -> family.map(candidate::is)
                    .orElseGet(() -> candidate.is(state.getBlock())), false, RpgConfig.VEIN_LIMIT.get());
            if (vein.isEmpty()) {
                fallback(level, origin, Mode.VEIN);
                return new Plan(Mode.VEIN, Map.of(origin, state.getBlock()));
            }
            return new Plan(Mode.VEIN, vein);
        }
        return STANDARD;
    }

    private static Plan fallback(ServerLevel level, BlockPos origin, Mode mode) {
        Gathering.trace(level, 0, "special_fallback_" + mode, "shape, bounds or unloaded boundary at " + origin);
        return STANDARD;
    }

    private static Map<BlockPos, Block> search(ServerLevel level, BlockPos origin, Predicate<BlockState> matches,
                                               boolean tree, int limit) {
        int horizontal = tree ? RpgConfig.TREE_WIDTH.get() : limit;
        int vertical = tree ? RpgConfig.TREE_HEIGHT.get() : limit;
        var pending = new ArrayDeque<BlockPos>();
        var visited = new java.util.HashSet<BlockPos>();
        var found = new LinkedHashMap<BlockPos, Block>();
        pending.add(origin);
        visited.add(origin);
        while (!pending.isEmpty()) {
            var pos = pending.remove();
            if (level.isOutsideBuildHeight(pos)) continue;
            if (!level.hasChunkAt(pos)) return Map.of();
            var state = level.getBlockState(pos);
            if (!matches.test(state)) continue;
            if (found.size() == limit || Math.abs(pos.getX()-origin.getX()) > horizontal
                    || Math.abs(pos.getZ()-origin.getZ()) > horizontal || Math.abs(pos.getY()-origin.getY()) > vertical)
                return Map.of();
            found.put(pos, state.getBlock());
            for (var dir : Direction.values()) enqueue(pending, visited, pos.relative(dir));
            if (tree) {
                // Branches can climb diagonally. Same-height diagonals risk merging adjacent trunks.
                for (int y = -1; y <= 1; y += 2) {
                    for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                        if (x != 0 || z != 0) enqueue(pending, visited, pos.offset(x, y, z));
                    }
                }
            }
        }
        return found;
    }

    private static void enqueue(ArrayDeque<BlockPos> pending, java.util.Set<BlockPos> visited, BlockPos pos) {
        if (visited.add(pos)) pending.add(pos);
    }

    private static boolean resemblesTree(ServerLevel level, Map<BlockPos, Block> tree) {
        if (tree.size() < 2) return false;
        int bottom = tree.keySet().stream().mapToInt(BlockPos::getY).min().orElseThrow();
        int top = tree.keySet().stream().mapToInt(BlockPos::getY).max().orElseThrow();
        if (top - bottom < 2) return false;
        var bases = new java.util.ArrayList<BlockPos>();
        boolean crown = false;
        for (var pos : tree.keySet()) {
            var below = level.getBlockState(pos.below());
            if (!tree.containsKey(pos.below()) && (below.is(BlockTags.DIRT) || below.is(Blocks.MUD)
                    || below.is(Blocks.MUDDY_MANGROVE_ROOTS))) bases.add(pos);
            if (pos.getY() < bottom + 2 || isRoot(tree.get(pos).defaultBlockState())) continue;
            for (var dir : Direction.values()) {
                var next = pos.relative(dir);
                if (!level.hasChunkAt(next)) continue;
                var leaf = level.getBlockState(next);
                if (leaf.is(BlockTags.LEAVES) && leaf.hasProperty(LeavesBlock.PERSISTENT)
                        && leaf.hasProperty(LeavesBlock.DISTANCE)
                        && !leaf.getValue(LeavesBlock.PERSISTENT) && leaf.getValue(LeavesBlock.DISTANCE) == 1) {
                    crown = true;
                    break;
                }
            }
        }
        if (!crown || bases.isEmpty()) return false;
        var base = bases.get(0);
        // Allow a 2x2 trunk and spreading grounded mangrove roots.
        int spread = tree.containsValue(Blocks.MANGROVE_ROOTS) ? 6 : 1;
        return bases.stream().allMatch(pos -> Math.abs(pos.getX()-base.getX()) <= spread
                && Math.abs(pos.getZ()-base.getZ()) <= spread && Math.abs(pos.getY()-base.getY()) <= spread);
    }

    private static boolean isRoot(BlockState state) {
        return state.is(Blocks.MANGROVE_ROOTS) || state.is(Blocks.MUDDY_MANGROVE_ROOTS);
    }

    static boolean isTimber(BlockState state) {
        return state.is(BlockTags.LOGS) || isRoot(state);
    }

    private static boolean unstrippedLog(BlockState state) {
        if (!state.is(BlockTags.LOGS)) return false;
        var id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && !id.getPath().startsWith("stripped_");
    }
}
