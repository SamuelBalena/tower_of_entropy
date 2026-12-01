package com.towerofentropy.inventory;

import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Native inventory indices remain unchanged for saves, menus and packets. */
@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class QuickSlots {
    public static final int COUNT = 5;
    public static final int WEAPON = 5, PICKAXE = 6, AXE = 7, HOE = 8, SHOVEL = 9, OFFHAND = 40;

    public static void select(Inventory inventory, int slot) {
        if (slot >= 0 && slot < COUNT) inventory.selected = slot;
    }

    @SubscribeEvent
    public static void normalize(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.player.isSpectator()) return;
        var inventory = event.player.getInventory();
        if (inventory.selected < 0 || inventory.selected >= COUNT) inventory.selected = 0;
    }

    private QuickSlots() {}
}
