package com.towerofentropy.dimensions;

import com.towerofentropy.rpg.GearRolls;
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

/**
 * Spawns and populates the Tower boss reward chest using {@link TowerRunRules#rollChestLoot},
 * rolling full {@link GearRolls} TowerGear attributes (Rank, Quality, Origin, Affixes, and Legendary enchant)
 * on every eligible weapon, armor, shield, and tool.
 */
final class TowerLootChest {
    private TowerLootChest() {}

    static GearRolls.Source sourceForTier(int tier) {
        return switch (Math.max(0, Math.min(3, tier))) {
            case 0 -> GearRolls.Source.CHEST_T0; // 65/25/8/2/0
            case 1 -> GearRolls.Source.CHEST_T1; // 55/28/13/3/1
            case 2 -> GearRolls.Source.CHEST_T2; // 42/30/19/7/2
            default -> GearRolls.Source.CHEST_T3; // 28/30/24/13/5
        };
    }

    static BlockPos spawn(ServerLevel level, BlockPos preferred, int tier) {
        return spawn(level, preferred, tier, 0.0);
    }

    static BlockPos spawn(ServerLevel level, BlockPos preferred, int tier, double luckBonus) {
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

            GearRolls.Source source = sourceForTier(tier);
            int slotCursor = 0;
            for (var roll : rolls) {
                if (slotCursor >= slots.size()) break;
                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(roll.itemId()));
                if (item == null || item == Items.AIR) continue;
                int count = Math.min(roll.count(), item.getMaxStackSize());
                ItemStack stack = new ItemStack(item, Math.max(1, count));
                if (GearRolls.eligible(stack)) {
                    GearRolls.generate(stack, level.random, source, luckBonus);
                }
                chest.setItem(slots.get(slotCursor++), stack);
            }
            for (String orbId : TowerRunRules.rollOrbDrops(tier, random)) {
                if (slotCursor >= slots.size()) break;
                Item orbItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation(orbId));
                if (orbItem == null || orbItem == Items.AIR) continue;
                chest.setItem(slots.get(slotCursor++), new ItemStack(orbItem, 1));
            }
            chest.setChanged();
        }
        return target;
    }
}
