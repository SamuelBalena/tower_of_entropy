package com.towerofentropy.dimensions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraftforge.registries.ForgeRegistries;

/** Spawns and populates the Tower boss reward chest using {@link TowerRunRules#rollChestLoot}. */
final class TowerLootChest {
    private TowerLootChest() {}

    static BlockPos spawn(ServerLevel level, BlockPos preferred, int tier) {
        BlockPos target = preferred;
        if (!level.isEmptyBlock(target) && !level.getBlockState(target).canBeReplaced()) {
            for (var candidate : BlockPos.spiralAround(preferred, 3, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.SOUTH)) {
                if (level.isEmptyBlock(candidate) || level.getBlockState(candidate).canBeReplaced()) {
                    target = candidate.immutable();
                    break;
                }
            }
        }
        level.setBlockAndUpdate(target, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(target) instanceof ChestBlockEntity chest) {
            chest.clearContent();
            var random = new Random(level.random.nextLong());
            List<TowerRunRules.LootRoll> rolls = TowerRunRules.rollChestLoot(tier, random);
            List<Integer> slots = new ArrayList<>(27);
            for (int i = 0; i < 27; i++) slots.add(i);
            Collections.shuffle(slots, random);

            int slotCursor = 0;
            for (var roll : rolls) {
                if (slotCursor >= slots.size()) break;
                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(roll.itemId()));
                if (item == null || item == Items.AIR) continue;
                int count = Math.min(roll.count(), item.getMaxStackSize());
                chest.setItem(slots.get(slotCursor++), new ItemStack(item, Math.max(1, count)));
            }
            chest.setChanged();
        }
        return target;
    }
}
