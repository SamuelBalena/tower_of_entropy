package com.towerofentropy.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

final class ReforgedLeafLoot extends LootModifier {
    static final Codec<ReforgedLeafLoot> CODEC =
            RecordCodecBuilder.create(instance -> codecStart(instance).apply(instance, ReforgedLeafLoot::new));

    private ReforgedLeafLoot(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> drops, LootContext context) {
        var level = context.getLevel();
        var state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        var origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (!drops.isEmpty() || origin == null || state == null || !(state.getBlock() instanceof LeavesBlock)
                || state.getValue(LeavesBlock.PERSISTENT)
                || !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("towerofentropy")
                || !ReforgedBiomes.active(level, level.getChunkSource().getGenerator())) return drops;

        // The normal leaf distance gradient leads to the closest surviving trunk.
        BlockPos pos = BlockPos.containing(origin);
        Block fallback = fallbackLeaves(level.getBlockState(pos.below()));
        int distance = state.getValue(LeavesBlock.DISTANCE);
        while (distance > 0) {
            BlockPos next = pos;
            int closest = distance;
            for (Direction direction : Direction.values()) {
                var neighbor = pos.relative(direction);
                if (!level.isLoaded(neighbor)) continue;
                var candidate = level.getBlockState(neighbor);
                var species = leavesForLog(candidate);
                if (species != null) {
                    level.getServer().getLootData().getLootTable(species.getLootTable())
                            .getRandomItemsRaw(context, drops::add);
                    return drops;
                }
                if (candidate.hasProperty(LeavesBlock.DISTANCE) && candidate.getValue(LeavesBlock.DISTANCE) < closest) {
                    closest = candidate.getValue(LeavesBlock.DISTANCE);
                    next = neighbor;
                }
            }
            if (next.equals(pos)) break;
            pos = next;
            distance = closest;
        }
        level.getServer().getLootData().getLootTable(fallback.getLootTable()).getRandomItemsRaw(context, drops::add);
        return drops;
    }

    private static Block fallbackLeaves(BlockState below) {
        Block leaves = leavesForLog(below);
        return leaves == null ? Blocks.OAK_LEAVES : leaves;
    }

    private static Block leavesForLog(BlockState state) {
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!id.getNamespace().equals("minecraft")) return null;
        String path = id.getPath();
        if (!(path.endsWith("_log") || path.endsWith("_wood"))) return null;
        String species = path.replaceFirst("^stripped_", "").replaceFirst("_(log|wood)$", "");
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(species + "_leaves"));
        return block instanceof LeavesBlock ? block : null;
    }
}
