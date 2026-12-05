package com.towerofentropy.inventory;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** One native inventory index, persisted and synchronized by the player inventory. */
public final class BackpackSlot {
    public static final int INDEX = 35;
    private static final ResourceLocation BASIC = new ResourceLocation("sophisticatedbackpacks","backpack");
    private static final String LANTERN = "TowerOfEntropyLantern";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "towerofentropy");
    private static final RegistryObject<Item> BACKPACK = ITEMS.register("backpack",
            () -> new Item(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    public static boolean mayPlace(Slot slot, ItemStack stack) {
        return EquipmentSlots.accepts(slot, stack);
    }

    public static Item item() { return BACKPACK.get(); }

    public static boolean functional(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var key=ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key!=null && key.getNamespace().equals(BASIC.getNamespace())
                && (key.getPath().equals("backpack") || key.getPath().endsWith("_backpack"));
    }

    public static ItemStack lantern(ItemStack pack) {
        if(!functional(pack) || !pack.hasTag() || !pack.getTag().contains(LANTERN,10)) return ItemStack.EMPTY;
        var light=ItemStack.of(pack.getTag().getCompound(LANTERN));
        return light.is(Items.LANTERN)?light.copyWithCount(1):ItemStack.EMPTY;
    }

    public static void toggleLantern(ServerPlayer player) {
        if(player.containerMenu!=player.inventoryMenu || player.isSpectator()) return;
        var pack=player.getInventory().getItem(INDEX);
        if(!functional(pack)) return;
        var hand=player.inventoryMenu.getCarried();
        var attached=lantern(pack);
        if(attached.isEmpty() || !hand.isEmpty()) return;
        pack.removeTagKey(LANTERN);
        player.inventoryMenu.setCarried(attached);
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
    }

    public static void clearLegacyLantern(ItemStack pack) {
        pack.removeTagKey(LANTERN);
    }

    public static ItemStack basic() {
        var item=ForgeRegistries.ITEMS.getValue(BASIC);
        return item==null || item==Items.AIR?ItemStack.EMPTY:new ItemStack(item);
    }

    public static int ordinary(int index) {
        return index >= QuickSlots.WEAPON && index <= QuickSlots.SHOVEL || index == INDEX ? -1 : index;
    }

    public static int freeOrdinarySlot(Inventory inventory) {
        for (int slot = 0; slot < inventory.items.size(); slot++) {
            if (ordinary(slot) >= 0 && inventory.getItem(slot).isEmpty()) return slot;
        }
        return -1;
    }

    private BackpackSlot() {}
}
