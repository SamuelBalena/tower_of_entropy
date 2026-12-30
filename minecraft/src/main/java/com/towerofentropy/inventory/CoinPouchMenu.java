package com.towerofentropy.inventory;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Container menu for the tiered Coin Pouch (9 x rows storage + 1 dedicated upgrade slot). */
public final class CoinPouchMenu extends AbstractContainerMenu {
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "towerofentropy");
    public static final RegistryObject<MenuType<CoinPouchMenu>> TYPE =
            MENUS.register("coin_pouch", () -> IForgeMenuType.create(CoinPouchMenu::new));

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }

    public final int invSlot;
    public final int tier;
    public final int rows;
    public final int storageSlots;
    public final int upgradeSlotIndex;
    private final ItemStack[] backing;
    private final SimpleContainer storage;
    private final SimpleContainer upgrade;
    private final Player player;
    private boolean loading = true;
    private boolean upgrading;

    public CoinPouchMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, buf.readVarInt(), buf.readVarInt());
    }

    public CoinPouchMenu(int id, Inventory inv, int invSlot, int tier) {
        super(TYPE.get(), id);
        this.player = inv.player;
        this.invSlot = invSlot;
        this.tier = Math.max(0, Math.min(CoinPouchItem.MAX_TIER, tier));
        this.rows = CoinPouchItem.rowsForTier(this.tier);
        this.storageSlots = this.rows * 9;
        this.upgradeSlotIndex = this.storageSlots;
        ItemStack pouch = pouchStack();
        this.backing = CoinPouchItem.loadItems(pouch);
        this.storage = new SimpleContainer(this.storageSlots) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (!loading) persist();
            }
        };
        for (int i = 0; i < this.storageSlots; i++) {
            this.storage.setItem(i, this.backing[i].copy());
        }
        this.loading = false;
        this.upgrade = new SimpleContainer(1) {
            @Override
            public void setChanged() {
                super.setChanged();
                tryUpgrade();
            }
        };

        // Storage grid (9 x rows)
        for (int r = 0; r < this.rows; r++) {
            for (int c = 0; c < 9; c++) {
                this.addSlot(new Slot(this.storage, r * 9 + c, 8 + c * 18, 18 + r * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return !(stack.getItem() instanceof CoinPouchItem);
                    }
                });
            }
        }

        // Dedicated upgrade slot on the right side
        int upgradeX = 180;
        int upgradeY = 18;
        this.addSlot(new Slot(this.upgrade, 0, upgradeX, upgradeY) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                Item needed = CoinPouchItem.upgradeMaterial(CoinPouchMenu.this.tier);
                return needed != null && stack.is(needed);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Player inventory below
        int invY = 18 + this.rows * 18 + 14;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int slotIndex = 9 + r * 9 + c;
                this.addSlot(new Slot(inv, slotIndex, 8 + c * 18, invY + r * 18) {
                    @Override
                    public boolean mayPickup(Player p) {
                        return slotIndex != CoinPouchMenu.this.invSlot;
                    }
                });
            }
        }
        int hotbarY = invY + 58;
        for (int c = 0; c < 9; c++) {
            int slotIndex = c;
            this.addSlot(new Slot(inv, c, 8 + c * 18, hotbarY) {
                @Override
                public boolean mayPickup(Player p) {
                    return slotIndex != CoinPouchMenu.this.invSlot;
                }
            });
        }
    }

    private ItemStack pouchStack() {
        if (invSlot < 0 || invSlot >= player.getInventory().getContainerSize()) return ItemStack.EMPTY;
        return player.getInventory().getItem(invSlot);
    }

    private void persist() {
        if (player.level().isClientSide) return;
        ItemStack pouch = pouchStack();
        if (!(pouch.getItem() instanceof CoinPouchItem)) return;
        for (int i = 0; i < storageSlots; i++) {
            backing[i] = storage.getItem(i).copy();
        }
        CoinPouchItem.saveItems(pouch, backing);
        player.getInventory().setChanged();
    }

    private void tryUpgrade() {
        if (upgrading || player.level().isClientSide || !(player instanceof ServerPlayer sp)) return;
        Item needed = CoinPouchItem.upgradeMaterial(this.tier);
        if (needed == null) return;
        ItemStack input = this.upgrade.getItem(0);
        if (input.isEmpty() || !input.is(needed)) return;
        ItemStack pouch = pouchStack();
        if (!(pouch.getItem() instanceof CoinPouchItem)) return;

        upgrading = true;
        try {
            persist();
            int nextTier = this.tier + 1;
            int nextSlots = CoinPouchItem.slotsForTier(nextTier);
            int used = CoinPouchItem.usedSlots(pouch);
            if (!CoinPouchRules.canUpgrade(this.tier, nextTier, used, nextSlots)) {
                return;
            }
            input.shrink(1);
            this.upgrade.setItem(0, input.isEmpty() ? ItemStack.EMPTY : input);
            CoinPouchItem.setTier(pouch, nextTier);
            sp.getInventory().setChanged();
            this.broadcastChanges();
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.7f, 1.15f);
            // Reopen menu with the new row count so client & server slots stay perfectly synced
            sp.getServer().execute(() -> CoinPouchItem.open(sp, invSlot));
        } finally {
            upgrading = false;
        }
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide) {
            persist();
            ItemStack leftover = upgrade.removeItemNoUpdate(0);
            if (!leftover.isEmpty()) p.getInventory().placeItemBackInInventory(leftover);
        }
    }

    @Override
    public boolean stillValid(Player p) {
        return pouchStack().getItem() instanceof CoinPouchItem;
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        ItemStack out = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return out;
        ItemStack stack = slot.getItem();
        out = stack.copy();

        int playerStart = upgradeSlotIndex + 1;
        int playerEnd = this.slots.size();
        if (index < storageSlots) {
            if (!this.moveItemStackTo(stack, playerStart, playerEnd, true)) return ItemStack.EMPTY;
        } else if (index == upgradeSlotIndex) {
            if (!this.moveItemStackTo(stack, playerStart, playerEnd, true)) return ItemStack.EMPTY;
        } else {
            if (stack.getItem() instanceof CoinPouchItem) return ItemStack.EMPTY;
            if (!this.moveItemStackTo(stack, 0, storageSlots, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return out;
    }
}
