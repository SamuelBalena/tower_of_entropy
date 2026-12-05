package com.towerofentropy.inventory;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.network.chat.Component;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class DeathEquipment {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.DoubleValue FRACTION;
    private static final ForgeConfigSpec.BooleanValue KEEP;
    private static final String MESSAGE="TowerOfEntropyDeathEquipmentMessage";
    static {
        var builder=new ForgeConfigSpec.Builder();
        KEEP=builder.define("keepInventoryByDefault",true);
        FRACTION=builder.defineInRange("deathDurabilityPenalty",.10,0,1);
        SPEC=builder.build();
    }
    @SubscribeEvent
    public static void world(ServerStartedEvent event) {
        if (!SPEC.isLoaded() || KEEP.get()) {
            var server=event.getServer();
            server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true,server);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void death(PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !(event.getEntity() instanceof ServerPlayer player)
                || !player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        var inventory=player.getInventory();
        Set<ItemStack> visited=Collections.newSetFromMap(new IdentityHashMap<>());
        double fraction=SPEC.isLoaded() ? FRACTION.get() : .10;
        boolean changed=false;
        for (int index : new int[]{QuickSlots.WEAPON,QuickSlots.PICKAXE,QuickSlots.AXE,QuickSlots.HOE,
                QuickSlots.SHOVEL,BackpackSlot.INDEX,36,37,38,39,QuickSlots.OFFHAND,inventory.selected}) {
            changed |= wear(inventory.getItem(index),fraction,visited);
        }
        var wings=player.inventoryMenu.getSlot(EquipmentSlots.WINGS);
        if (wear(wings.getItem(),fraction,visited)) {
            wings.setChanged();
            changed=true;
        }
        if (changed) {
            inventory.setChanged();
            player.getPersistentData().putBoolean(MESSAGE,true);
        }
    }
    private static boolean wear(ItemStack stack,double fraction,Set<ItemStack> visited) {
        if (!visited.add(stack) || stack.is(net.minecraft.world.item.Items.ELYTRA) || !stack.isDamageableItem()) return false;
        int damage=stack.getDamageValue();
        int next=Math.min(stack.getMaxDamage()-1,damage+(int)Math.round(stack.getMaxDamage()*fraction));
        if (next<=damage) return false;
        stack.setDamageValue(next);
        return true;
    }
    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().getBoolean(MESSAGE)) {
            player.getPersistentData().remove(MESSAGE);
            player.sendSystemMessage(Component.translatable("toe.death.wear"));
        }
    }
    private DeathEquipment() {}
}
