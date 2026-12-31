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

    public static AttributeRequirements.ItemFamily familyOf(ItemStack stack) {
        if (stack.isEmpty()) return AttributeRequirements.ItemFamily.OTHER;
        if (stack.is(com.towerofentropy.inventory.AccessoryStorage.RING_TAG)) return AttributeRequirements.ItemFamily.ACCESSORY_RING;
        if (stack.is(com.towerofentropy.inventory.AccessoryStorage.AMULET_TAG)) return AttributeRequirements.ItemFamily.ACCESSORY_AMULET;
        if (stack.is(com.towerofentropy.inventory.AccessoryStorage.BELT_TAG)) return AttributeRequirements.ItemFamily.ACCESSORY_BELT;
        if (stack.is(ClassArsenal.QUIVER.get())) return AttributeRequirements.ItemFamily.QUIVER;
        if (stack.is(ClassArsenal.MAGE_SCROLL.get())) return AttributeRequirements.ItemFamily.MAGE_SCROLL;
        if (stack.is(ClassArsenal.GRIMOIRE.get())) return AttributeRequirements.ItemFamily.GRIMOIRE;
        if (stack.getItem() instanceof ShieldItem) return AttributeRequirements.ItemFamily.SHIELD;
        if (stack.getItem() instanceof ProjectileWeaponItem) return AttributeRequirements.ItemFamily.BOW;
        var profile = ClassArsenal.profile(stack);
        if (profile == ClassArsenal.Profile.DAGGER) return AttributeRequirements.ItemFamily.DAGGER;
        if (profile == ClassArsenal.Profile.ARCANE_DAGGER) return AttributeRequirements.ItemFamily.ARCANE_DAGGER;
        if (stack.getItem() instanceof SwordItem || stack.getItem() instanceof net.minecraft.world.item.TridentItem) {
            return AttributeRequirements.ItemFamily.SWORD;
        }
        if (stack.getItem() instanceof ArmorItem) {
            Role legacy = required(stack);
            if (legacy != null) {
                return switch (legacy) {
                    case WARRIOR -> AttributeRequirements.ItemFamily.ARMOR_HEAVY;
                    case ARCHER -> AttributeRequirements.ItemFamily.ARMOR_LIGHT;
                    case MAGE -> AttributeRequirements.ItemFamily.ARMOR_MYSTIC;
                };
            }
            var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
            String path = key == null ? "" : key.getPath();
            if (path.contains("leather")) return AttributeRequirements.ItemFamily.ARMOR_LIGHT;
            if (path.contains("chainmail")) return AttributeRequirements.ItemFamily.ARMOR_HYBRID_STR_DEX;
            if (path.contains("golden")) return AttributeRequirements.ItemFamily.ARMOR_MYSTIC;
            return AttributeRequirements.ItemFamily.ARMOR_HEAVY;
        }
        return AttributeRequirements.ItemFamily.OTHER;
    }

    /** Resolves the STR/DEX/INT requirement for any item stack (replaces hard class locks). */
    public static AttributeRequirements.Requirement requirement(ItemStack stack) {
        if (stack.isEmpty()) return AttributeRequirements.NONE;
        var family = familyOf(stack);
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        int tier = AttributeRequirements.tierFromId(key == null ? "" : key.getPath());
        return AttributeRequirements.forFamily(family, tier);
    }

    public static int effectiveStat(CompoundTag data, String baseKey, String gearKey) {
        return Math.max(0, data.getInt(baseKey) + data.getInt(gearKey));
    }

    private static CompoundTag playerData(Player player) {
        if (player instanceof ServerPlayer server) return RpgData.data(server);
        return player.getPersistentData().getCompound(RpgData.KEY);
    }

    public static boolean permits(Player player, ItemStack stack) {
        if (player == null || stack.isEmpty()) return true;
        var req = requirement(stack);
        if (req.isEmpty()) return true;
        var data = playerData(player);
        if (RpgData.role(data) == null) return true;
        int str = effectiveStat(data, "str", "gearStr") - (int) Math.round(GearRolls.value(stack, GearRolls.Stat.STRENGTH));
        int dex = effectiveStat(data, "dex", "gearDex") - (int) Math.round(GearRolls.value(stack, GearRolls.Stat.DEXTERITY));
        int intel = effectiveStat(data, "int", "gearInt") - (int) Math.round(GearRolls.value(stack, GearRolls.Stat.INTELLIGENCE));
        return req.metBy(Math.max(0, str), Math.max(0, dex), Math.max(0, intel));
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
        var req = requirement(event.getItemStack());
        if (req.isEmpty()) return;
        boolean met = event.getEntity() == null || permits(event.getEntity(), event.getItemStack());
        String text = "Req: " + req.formatCompact();
        if (!met && event.getEntity() != null) {
            var data = playerData(event.getEntity());
            StringBuilder cur = new StringBuilder();
            if (req.str() > 0 && effectiveStat(data, "str", "gearStr") < req.str()) {
                cur.append("STR ").append(effectiveStat(data, "str", "gearStr")).append('/').append(req.str());
            }
            if (req.dex() > 0 && effectiveStat(data, "dex", "gearDex") < req.dex()) {
                if (cur.length() > 0) cur.append(", ");
                cur.append("DEX ").append(effectiveStat(data, "dex", "gearDex")).append('/').append(req.dex());
            }
            if (req.intel() > 0 && effectiveStat(data, "int", "gearInt") < req.intel()) {
                if (cur.length() > 0) cur.append(", ");
                cur.append("INT ").append(effectiveStat(data, "int", "gearInt")).append('/').append(req.intel());
            }
            if (cur.length() > 0) text = text + " (" + cur + ")";
        }
        event.getToolTip().add(Component.literal(text).withStyle(met ? ChatFormatting.GRAY : ChatFormatting.RED));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void rightClick(PlayerInteractEvent.RightClickItem event) {
        if (!permits(event.getEntity(), event.getItemStack())) {
            var req = requirement(event.getItemStack());
            event.getEntity().displayClientMessage(
                    Component.literal("Req: " + req.formatCompact()).withStyle(ChatFormatting.RED), true);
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
