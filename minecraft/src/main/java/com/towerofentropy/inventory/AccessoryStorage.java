package com.towerofentropy.inventory;

import com.towerofentropy.TowerOfEntropy;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server-owned persistent storage for the 4 character accessory slots (Amulet, Ring 1, Ring 2, Belt).
 * Stored in player persistent data under {@code TowerOfEntropyAccessories}, preserved across
 * dimension changes/relogs, and follows the world's {@code keepInventory} rule on death.
 */
@Mod.EventBusSubscriber(modid = TowerOfEntropy.MOD_ID)
public final class AccessoryStorage {
    public static final String KEY = "TowerOfEntropyAccessories";

    public static final TagKey<Item> AMULET_TAG = TagKey.create(Registries.ITEM, new ResourceLocation("towerofentropy", "accessory_amulet"));
    public static final TagKey<Item> RING_TAG = TagKey.create(Registries.ITEM, new ResourceLocation("towerofentropy", "accessory_ring"));
    public static final TagKey<Item> BELT_TAG = TagKey.create(Registries.ITEM, new ResourceLocation("towerofentropy", "accessory_belt"));

    private AccessoryStorage() {}

    public static boolean accepts(int slotIndex, ItemStack stack) {
        if (stack.isEmpty()) return true;
        return switch (slotIndex) {
            case AccessoryRules.AMULET -> stack.is(AMULET_TAG);
            case AccessoryRules.RING_1, AccessoryRules.RING_2 -> stack.is(RING_TAG);
            case AccessoryRules.BELT -> stack.is(BELT_TAG);
            default -> false;
        };
    }

    public static NonNullList<ItemStack> load(Player player) {
        NonNullList<ItemStack> items = NonNullList.withSize(AccessoryRules.COUNT, ItemStack.EMPTY);
        if (player == null) return items;
        var data = player.getPersistentData();
        if (data.contains(KEY)) {
            ContainerHelper.loadAllItems(data.getCompound(KEY), items);
        }
        return items;
    }

    public static void save(Player player, NonNullList<ItemStack> items) {
        if (player == null || player.level().isClientSide) return;
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items);
        player.getPersistentData().put(KEY, tag);
    }

    /** Server-authoritative Shift+Click quick-equip into the first free compatible accessory slot. */
    public static boolean tryQuickEquip(ServerPlayer player, ItemStack stack) {
        if (player == null || stack.isEmpty()) return false;
        NonNullList<ItemStack> items = load(player);
        for (int i = 0; i < AccessoryRules.COUNT; i++) {
            if (items.get(i).isEmpty() && accepts(i, stack)) {
                items.set(i, stack.split(1));
                save(player, items);
                player.containerMenu.broadcastChanges();
                com.towerofentropy.rpg.RpgEvents.refreshBuild(player, com.towerofentropy.rpg.RpgData.data(player));
                com.towerofentropy.rpg.CharacterUiNetwork.syncAccessories(player);
                com.towerofentropy.rpg.CharacterUiNetwork.syncStatus(player);
                return true;
            }
        }
        return false;
    }

    /** Server-authoritative swap between the player's carried cursor stack and an accessory slot. */
    public static boolean swapWithCarried(ServerPlayer player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= AccessoryRules.COUNT) return false;
        ItemStack carried = player.containerMenu.getCarried();
        if (!carried.isEmpty() && !accepts(slotIndex, carried)) return false;

        NonNullList<ItemStack> items = load(player);
        ItemStack current = items.get(slotIndex);

        if (carried.isEmpty()) {
            if (current.isEmpty()) return false;
            player.containerMenu.setCarried(current.copy());
            items.set(slotIndex, ItemStack.EMPTY);
        } else {
            ItemStack toEquip = carried.split(1);
            if (!current.isEmpty()) {
                if (carried.isEmpty()) {
                    player.containerMenu.setCarried(current.copy());
                } else if (!player.getInventory().add(current.copy())) {
                    player.drop(current.copy(), false);
                }
            }
            items.set(slotIndex, toEquip);
        }
        save(player, items);
        player.containerMenu.broadcastChanges();
        return true;
    }

    @SubscribeEvent
    public static void copyOnClone(PlayerEvent.Clone event) {
        Player old = event.getOriginal();
        if (!old.level().isClientSide && old.getPersistentData().contains(KEY)) {
            event.getEntity().getPersistentData().put(KEY, old.getPersistentData().getCompound(KEY).copy());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void dropOnDeath(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
                || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        var data = player.getPersistentData();
        if (!data.contains(KEY)) return;
        NonNullList<ItemStack> items = load(player);
        for (ItemStack item : items) {
            if (item.isEmpty()) continue;
            var drop = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), item);
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
        }
        data.remove(KEY);
    }
}
