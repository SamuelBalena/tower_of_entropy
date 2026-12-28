package com.towerofentropy.rpg;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Prevents items from breaking (clamps at 1 remaining = "worn"),
 * applies gradual efficiency penalties below 50%, adds tooltip warnings,
 * and allows universal proportional repair at an anvil/smithing station.
 */
@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class ItemDurability {
    private ItemDurability() {}

    public static double stackEfficiency(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem()) return 1.0;
        int max = stack.getMaxDamage();
        int remaining = Math.max(0, max - stack.getDamageValue());
        return DurabilityRules.efficiency(remaining, max);
    }

    @SubscribeEvent
    public static void preventBreak(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (player == null || player.level().isClientSide) return;
        clamp(player.getMainHandItem());
        clamp(player.getOffhandItem());
        var inv = player.getInventory();
        for (int index : new int[]{
                com.towerofentropy.inventory.QuickSlots.WEAPON,
                com.towerofentropy.inventory.QuickSlots.PICKAXE,
                com.towerofentropy.inventory.QuickSlots.AXE,
                com.towerofentropy.inventory.QuickSlots.HOE,
                com.towerofentropy.inventory.QuickSlots.SHOVEL,
                com.towerofentropy.inventory.QuickSlots.OFFHAND}) {
            clamp(inv.getItem(index));
        }
        for (ItemStack armor : inv.armor) {
            clamp(armor);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void restoreDestroyedItem(PlayerDestroyItemEvent event) {
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide) return;
        ItemStack original = event.getOriginal();
        if (original.isEmpty() || !original.isDamageableItem()) return;
        ItemStack worn = original.copy();
        worn.setCount(1);
        worn.setDamageValue(DurabilityRules.clampDamage(worn.getMaxDamage(), worn.getMaxDamage()));
        if (event.getHand() == net.minecraft.world.InteractionHand.OFF_HAND
                && player.getOffhandItem().isEmpty()) {
            player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, worn);
        } else if (original.getItem() instanceof net.minecraft.world.item.ShieldItem
                && player.getOffhandItem().isEmpty()) {
            player.getInventory().setItem(com.towerofentropy.inventory.QuickSlots.OFFHAND, worn);
        } else if (event.getHand() != null && player.getItemInHand(event.getHand()).isEmpty()) {
            player.setItemInHand(event.getHand(), worn);
        } else if (player.getInventory().getItem(com.towerofentropy.inventory.QuickSlots.WEAPON).isEmpty()) {
            player.getInventory().setItem(com.towerofentropy.inventory.QuickSlots.WEAPON, worn);
        } else {
            player.getInventory().add(worn);
        }
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
    }

    private static void clamp(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem()) return;
        int max = stack.getMaxDamage();
        int clamped = DurabilityRules.clampDamage(stack.getDamageValue(), max);
        if (stack.getDamageValue() != clamped) {
            stack.setDamageValue(clamped);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void breakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack held = event.getEntity().getMainHandItem();
        double mult = stackEfficiency(held);
        if (mult < 1.0) {
            event.setNewSpeed((float) (event.getNewSpeed() * mult));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void combatDamage(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof Player attacker) {
            double mult = stackEfficiency(attacker.getMainHandItem());
            if (mult < 1.0) {
                event.setAmount((float) (event.getAmount() * mult));
            }
        }
        if (event.getEntity() instanceof Player victim) {
            double sum = 0;
            int count = 0;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack piece = victim.getItemBySlot(slot);
                if (!piece.isEmpty() && piece.getItem() instanceof ArmorItem && piece.isDamageableItem()) {
                    sum += stackEfficiency(piece);
                    count++;
                }
            }
            if (count > 0) {
                double avg = sum / count;
                if (avg < 1.0) {
                    // Less armor efficiency = up to ~30% extra damage taken when fully worn
                    event.setAmount((float) (event.getAmount() * (1.0 + (1.0 - avg) * 0.55)));
                }
            }
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || !stack.isDamageableItem()) return;
        int max = stack.getMaxDamage();
        int remaining = Math.max(0, max - stack.getDamageValue());
        double eff = DurabilityRules.efficiency(remaining, max);
        if (DurabilityRules.isWorn(remaining, max)) {
            event.getToolTip().add(Component.translatable("toe.durability.worn", (int) Math.round(eff * 100))
                    .withStyle(ChatFormatting.RED));
        } else if (eff < 1.0) {
            event.getToolTip().add(Component.translatable("toe.durability.efficiency", (int) Math.round(eff * 100))
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    @SubscribeEvent
    public static void universalRepair(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (left.isEmpty() || right.isEmpty() || !left.isDamageableItem() || left.getDamageValue() <= 0) return;
        boolean universalMaterial = left.getItem().isValidRepairItem(left, right)
                || right.is(Items.IRON_INGOT) || right.is(Items.COPPER_INGOT)
                || right.is(Items.GOLD_INGOT) || right.is(Items.DIAMOND)
                || right.is(Items.NETHERITE_INGOT) || right.is(Items.COBBLESTONE)
                || right.is(Items.OAK_PLANKS) || right.is(Items.LEATHER);
        if (!universalMaterial) return;
        int lost = left.getDamageValue();
        int max = left.getMaxDamage();
        int needed = DurabilityRules.repairCost(lost, max, right.getCount());
        int repaired = Math.min(lost, DurabilityRules.repairAmount(max, needed));
        ItemStack result = left.copy();
        result.setDamageValue(Math.max(0, lost - repaired));
        event.setOutput(result);
        event.setMaterialCost(needed);
        event.setCost(Math.max(1, needed));
    }
}
