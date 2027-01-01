package com.towerofentropy.inventory;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.*;
import net.minecraftforge.event.entity.living.LivingSwapItemsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class EquipmentSlots {
    public static final int WEAPON = 41, OFFHAND = 45, WINGS = 49;
    private static final int BACKPACK = BackpackSlot.INDEX;
    private static final TagKey<Item> MAIN = tag("main_weapons"), SECONDARY = tag("offhand_equipment"),
            PACKS = tag("backpacks"), FLIGHT = tag("wings");

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("towerofentropy", name));
    }

    public static boolean accepts(Slot slot, ItemStack stack) {
        if (!(slot.container instanceof Inventory inventory)) return true;
        return switch (slot.getSlotIndex()) {
            case QuickSlots.WEAPON -> weapon(stack) && com.towerofentropy.rpg.ClassEquipment.permits(inventory.player, stack);
            case QuickSlots.PICKAXE -> stack.getItem() instanceof PickaxeItem;
            case QuickSlots.AXE -> stack.getItem() instanceof AxeItem;
            case QuickSlots.SHOVEL -> stack.getItem() instanceof ShovelItem;
            case QuickSlots.HOE -> stack.getItem() instanceof HoeItem;
            case QuickSlots.OFFHAND -> offhand(stack) && com.towerofentropy.rpg.ClassEquipment.permits(inventory.player, stack);
            case BACKPACK -> backpack(stack);
            default -> true;
        };
    }

    private static boolean weapon(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.BOOK)
                || com.towerofentropy.combat.WeaponTags.isEquippedWeapon(stack);
    }

    private static boolean offhand(ItemStack stack) {
        if (stack.is(com.towerofentropy.combat.ClassArsenal.QUIVER.get())
                || stack.is(com.towerofentropy.combat.ClassArsenal.MAGE_SCROLL.get())) {
            return true;
        }
        var profile = com.towerofentropy.combat.ClassArsenal.profile(stack);
        if (profile != null) {
            return profile == com.towerofentropy.combat.ClassArsenal.Profile.DAGGER
                    || profile == com.towerofentropy.combat.ClassArsenal.Profile.ARCANE_DAGGER;
        }
        return stack.is(SECONDARY) || stack.getItem() instanceof ShieldItem || stack.getItem() instanceof SwordItem;
    }

    @SubscribeEvent
    public static void validateHandSwap(LivingSwapItemsEvent.Hands event) {
        if (!(event.getEntity() instanceof Player player) || player.getAbilities().instabuild) return;
        var incoming = event.getItemSwappedToOffHand();
        if (incoming.isEmpty()) return;
        if (!offhand(incoming) || !com.towerofentropy.rpg.ClassEquipment.permits(player, incoming)) {
            var req = com.towerofentropy.rpg.ClassEquipment.required(incoming);
            if (req != null && !com.towerofentropy.rpg.ClassEquipment.permits(player, incoming)) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "toe.equipment.requires",
                        net.minecraft.network.chat.Component.translatable("toe.rpg." + req.name().toLowerCase(java.util.Locale.ROOT))), true);
            }
            event.setCanceled(true);
        }
    }

    private static boolean backpack(ItemStack stack) {
        return stack.is(PACKS) || stack.is(BackpackSlot.item()) || BackpackSlot.functional(stack);
    }

    public static boolean wings(ItemStack stack) {
        return stack.is(FLIGHT) || stack.getItem() instanceof ElytraItem;
    }

    private static int destination(ItemStack stack) {
        var item = stack.getItem();
        if (item instanceof PickaxeItem) return 42;
        if (item instanceof AxeItem && !stack.is(MAIN)) return 43;
        if (item instanceof ShovelItem) return 9;
        if (item instanceof HoeItem) return 44;
        if (wings(stack)) return WINGS;
        if (backpack(stack)) return BACKPACK;
        if (weapon(stack)) return WEAPON;
        return offhand(stack) ? OFFHAND : -1;
    }

    private static boolean specialized(int slot) {
        return slot == 9 || slot == BACKPACK || slot >= WEAPON && slot <= OFFHAND || slot == WINGS;
    }

    // Null delegates crafting and vanilla armor cases to InventoryMenu.
    public static ItemStack quickMove(InventoryMenu menu, Player player, int index) {
        if (index < 9 || player.getAbilities().instabuild) return null;
        Slot source = menu.getSlot(index);
        var stack = source.getItem();
        if (stack.isEmpty() || !source.mayPickup(player)) return ItemStack.EMPTY;
        var original = stack.copy();
        if (specialized(index)) {
            moveRange(menu, stack, 10, 35);
            moveRange(menu, stack, 46, 49);
        } else {
            // Shift+Click on Ring / Amulet / Belt -> equip into first free compatible AccessoryStorage slot
            if (player instanceof net.minecraft.server.level.ServerPlayer sp
                    && (stack.is(AccessoryStorage.RING_TAG) || stack.is(AccessoryStorage.AMULET_TAG) || stack.is(AccessoryStorage.BELT_TAG))) {
                if (AccessoryStorage.tryQuickEquip(sp, stack)) {
                    source.setChanged();
                    return original;
                }
            }
            int destination = destination(stack);
            if (destination == -1 && net.minecraft.world.entity.Mob.getEquipmentSlotForItem(stack).getType()
                    == net.minecraft.world.entity.EquipmentSlot.Type.ARMOR) return null;
            if (destination >= 0) {
                equip(menu.getSlot(destination), stack);
                if (!stack.isEmpty() && destination == WEAPON && offhand(stack)) equip(menu.getSlot(OFFHAND), stack);
            }
            if (stack.getCount() == original.getCount()) {
                if (index >= 36 && index <= 40) {
                    moveRange(menu, stack, 10, 35);
                    moveRange(menu, stack, 46, 49);
                } else {
                    moveRange(menu, stack, 36, 41);
                }
            }
        }
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return original;
    }

    private static void equip(Slot target, ItemStack stack) {
        if (!target.hasItem() && target.mayPlace(stack)) target.setByPlayer(stack.split(1));
    }

    private static void moveRange(InventoryMenu menu, ItemStack stack, int start, int end) {
        for (int i = start; i < end && !stack.isEmpty(); i++) {
            var target = menu.getSlot(i);
            var held = target.getItem();
            if (!target.mayPlace(stack) || !ItemStack.isSameItemSameTags(stack, held)) continue;
            int count = Math.min(stack.getCount(), target.getMaxStackSize(stack) - held.getCount());
            if (count <= 0) continue;
            held.grow(count);
            stack.shrink(count);
            target.setChanged();
        }
        for (int i = start; i < end && !stack.isEmpty(); i++) {
            var target = menu.getSlot(i);
            if (!target.hasItem() && target.mayPlace(stack)) {
                target.setByPlayer(stack.split(target.getMaxStackSize(stack)));
            }
        }
    }

    private EquipmentSlots() {}
}
