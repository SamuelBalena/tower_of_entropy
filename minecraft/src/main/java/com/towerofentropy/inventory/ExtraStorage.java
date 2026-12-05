package com.towerofentropy.inventory;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Appended menu slots backed by server-owned Forge player data. */
@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class ExtraStorage implements Container {
    public static final int FIRST_MENU_SLOT = 46;
    private static final int SIZE = 4;
    private static final String KEY = "TowerOfEntropyExtraInventory";
    private final Player owner;
    private NonNullList<ItemStack> items;

    public ExtraStorage(Player owner) { this.owner = owner; }

    public Slot slot(int index) {
        if (index != 3) return new Slot(this, index, 0, 0);
        return new Slot(this, index, 0, 0) {
            @Override public boolean mayPlace(ItemStack stack) { return EquipmentSlots.wings(stack); }
            @Override public int getMaxStackSize() { return 1; }
        };
    }

    private NonNullList<ItemStack> items() {
        if (items == null) {
            items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            if (!owner.level().isClientSide) ContainerHelper.loadAllItems(owner.getPersistentData().getCompound(KEY), items);
        }
        return items;
    }

    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean isEmpty() { return items().stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items().get(slot); }
    @Override public boolean stillValid(Player player) { return player == owner; }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(items(), slot, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack result = ContainerHelper.takeItem(items(), slot);
        if (!result.isEmpty()) setChanged();
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items().set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override public void clearContent() { items().clear(); setChanged(); }

    @Override
    public void setChanged() {
        if (!owner.level().isClientSide) {
            CompoundTag data = new CompoundTag();
            ContainerHelper.saveAllItems(data, items());
            owner.getPersistentData().put(KEY, data);
        }
    }

    @SubscribeEvent
    public static void copy(PlayerEvent.Clone event) {
        Player old = event.getOriginal();
        if (!old.level().isClientSide && old.getPersistentData().contains(KEY)) {
            event.getEntity().getPersistentData().put(KEY, old.getPersistentData().getCompound(KEY).copy());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void drop(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
                || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        var data = player.getPersistentData();
        if (!data.contains(KEY)) return;
        var inventory = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(data.getCompound(KEY), inventory);
        for (var item : inventory) {
            if (item.isEmpty()) continue;
            var drop = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), item);
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
        }
        data.remove(KEY);
    }
}
