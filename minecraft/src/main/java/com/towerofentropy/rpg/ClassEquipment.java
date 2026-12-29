package com.towerofentropy.rpg;

import com.towerofentropy.rpg.RpgData.Role;
import com.towerofentropy.inventory.QuickSlots;
import com.towerofentropy.combat.ClassArsenal;
import com.towerofentropy.combat.EffectiveEquipment;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class ClassEquipment {
    private static final String OWNER = "TowerEquipmentClass";

    private ClassEquipment() {}

    public static Role required(ItemStack stack) {
        var profile = ClassArsenal.profile(stack);
        if (profile != null) return profile.role;
        var item = stack.getItem();
        if (stack.is(ClassArsenal.GRIMOIRE.get()) || stack.is(ClassArsenal.MAGE_SCROLL.get())) return Role.MAGE;
        if (item instanceof SwordItem || item instanceof ShieldItem) return Role.WARRIOR;
        if (item instanceof ProjectileWeaponItem || stack.is(ClassArsenal.QUIVER.get())) return Role.ARCHER;
        if (item instanceof ArmorItem && stack.getTag() != null) {
            return switch (stack.getTag().getString(OWNER)) {
                case "warrior" -> Role.WARRIOR;
                case "archer" -> Role.ARCHER;
                case "mage" -> Role.MAGE;
                default -> null;
            };
        }
        return null;
    }

    public static boolean permits(Player player, ItemStack stack) {
        if (!(player instanceof ServerPlayer server)) return true;
        Role owner = required(stack);
        Role role = RpgData.role(RpgData.data(server));
        return owner == null || role == null || owner == role;
    }

    public static ItemStack usable(ItemStack stack, Player player) {
        return permits(player, stack) ? stack : ItemStack.EMPTY;
    }

    public static ItemStack usableInSlot(ItemStack stack, Player player, EquipmentSlot slot) {
        if (slot == EquipmentSlot.OFFHAND && EffectiveEquipment.twoHandedDrawn(player)) return ItemStack.EMPTY;
        return usable(stack, player);
    }

    public static boolean mayPlace(boolean vanilla, Slot slot, ItemStack stack) {
        if (!vanilla) return false;
        if (slot.container instanceof Inventory inventory) {
            int index = slot.getContainerSlot();
            boolean equipmentSlot = index == QuickSlots.WEAPON || index == QuickSlots.OFFHAND
                    || (index >= Inventory.INVENTORY_SIZE && index < Inventory.INVENTORY_SIZE + 4);
            return !equipmentSlot || permits(inventory.player, stack);
        }
        return true;
    }

    public static ItemStack personalize(ItemStack result, Player player, Container ingredients) {
        if (!(player instanceof ServerPlayer server)) return result;
        Role role = RpgData.role(RpgData.data(server));
        if (role == null || result.isEmpty()) return result;
        if (!(result.getItem() instanceof ArmorItem)) return result;
        for (int i = 0; i < ingredients.getContainerSize(); i++) {
            ItemStack input = ingredients.getItem(i);
            if (input.getItem() instanceof ArmorItem && !permits(player, input)) return ItemStack.EMPTY;
        }
        return bind(result.copy(), role);
    }

    static ItemStack bind(ItemStack armor, Role role) {
        if (armor.getItem() instanceof ArmorItem && required(armor) == null) {
            armor.getOrCreateTag().putString(OWNER, role.name().toLowerCase(Locale.ROOT));
        }
        return armor;
    }

    private static Component className(Role role) {
        return Component.translatable("toe.rpg." + role.name().toLowerCase(Locale.ROOT));
    }

    public static Component displayName(Component name, ItemStack stack) {
        Role owner = required(stack);
        if (owner == null || !(stack.getItem() instanceof ArmorItem) || stack.hasCustomHoverName()) return name;
        return Component.translatable("toe.equipment.armor_name", name, className(owner));
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        Role owner = required(event.getItemStack());
        if (owner != null) event.getToolTip().add(Component.translatable("toe.equipment.requires", className(owner))
                .withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void rightClick(PlayerInteractEvent.RightClickItem event) {
        if (!permits(event.getEntity(), event.getItemStack())) {
            event.getEntity().displayClientMessage(Component.translatable("toe.equipment.requires",
                    className(required(event.getItemStack()))), true);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void validateEquipped(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.player instanceof ServerPlayer player)) return;
        var data = RpgData.data(player);
        Role role = RpgData.role(data);
        if (role == null) return;
        var inventory = player.getInventory();
        for (int index = 0; index < inventory.armor.size(); index++) {
            bind(inventory.armor.get(index), role);
            recoverIncompatible(player, Inventory.INVENTORY_SIZE + index, data, role);
        }
        recoverIncompatible(player, QuickSlots.WEAPON, data, role);
        recoverIncompatible(player, QuickSlots.OFFHAND, data, role);
    }

    private static void recoverIncompatible(ServerPlayer player, int index, CompoundTag data, Role role) {
        var inventory = player.getInventory();
        ItemStack stack = inventory.getItem(index);
        Role owner = required(stack);
        if (owner == null || owner == role) return;
        var pending = data.getList("pendingKit", 10);
        pending.add(stack.save(new CompoundTag()));
        data.put("pendingKit", pending);
        inventory.setItem(index, ItemStack.EMPTY);
        player.displayClientMessage(Component.translatable("toe.equipment.requires", className(owner)), true);
    }
}
