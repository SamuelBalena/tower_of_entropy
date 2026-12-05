package com.towerofentropy.combat;

import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingSwapItemsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Resolves main-hand equipment independently of the physical hotbar stack. */
@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class EffectiveEquipment {
    private static Predicate<Player> clientDrawn = player -> true;
    private static Predicate<Player> clientBlocks = player -> false;

    private EffectiveEquipment() {}

    public static void registerClient(Predicate<Player> drawn, Predicate<Player> blocks) {
        clientDrawn = drawn;
        clientBlocks = blocks;
    }

    public static ItemStack selected(Player player) {
        var equipped = player.getInventory().getItem(com.towerofentropy.inventory.QuickSlots.WEAPON);
        return WeaponTags.isEquippedWeapon(equipped)
                ? com.towerofentropy.rpg.ClassEquipment.usable(equipped, player) : ItemStack.EMPTY;
    }

    // Called from the vanilla equipment and correct-tool queries.
    public static ItemStack mainHand(Inventory inventory) {
        var player = inventory.player;
        var weapon = selected(player);
        if (!weapon.isEmpty() && !player.isFallFlying() && drawn(player)) return weapon;
        var tool = ActiveTools.inHand(player);
        return tool.isEmpty() ? inventory.getSelected() : tool;
    }

    public static int handSlot(Inventory inventory) {
        var player=inventory.player;
        return !player.isFallFlying() && !selected(player).isEmpty() && drawn(player)
                ? com.towerofentropy.inventory.QuickSlots.WEAPON : ActiveTools.handSlot(player);
    }

    // Inventory.getDestroySpeed reads the slot array directly.
    public static float destroySpeed(ItemStack stack, BlockState state, Inventory inventory) {
        var tool = ActiveTools.forBlock(inventory.player,state);
        if (!tool.isEmpty()) return tool.getDestroySpeed(state);
        return stack.getDestroySpeed(state);
    }

    public static boolean blocksMining(Player player) {
        if (!WeaponTags.isEquippedWeapon(selected(player))) return false;
        return player instanceof ServerPlayer server
                ? WeaponReadiness.posture(server) != WeaponReadiness.WeaponState.SHEATHED
                : clientBlocks.test(player);
    }

    public static boolean canUse(Player player, net.minecraft.world.InteractionHand hand) {
        if (hand == net.minecraft.world.InteractionHand.OFF_HAND)
            return !WeaponTags.isEquippedWeapon(player.getOffhandItem());
        if (!WeaponTags.isEquippedWeapon(player.getMainHandItem())) return true;
        return drawn(player) && !selected(player).isEmpty();
    }

    private static boolean drawn(Player player) {
        return player instanceof ServerPlayer server
                ? WeaponReadiness.posture(server) == WeaponReadiness.WeaponState.DRAWN
                : clientDrawn.test(player);
    }

    public static boolean twoHandedDrawn(Player player) {
        return ClassArsenal.profile(selected(player)) == ClassArsenal.Profile.GREATAXE && drawn(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void refreshAttackAttributes(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // A hotbar change and attack can arrive before vanilla's next equipment tick.
        try {
            EquipmentUpdates.DETECT.invoke(player);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot refresh effective attack attributes", failure);
        }
    }

    private static final class EquipmentUpdates {
        private static final java.lang.reflect.Method DETECT =
                ObfuscationReflectionHelper.findMethod(LivingEntity.class, "m_21315_");
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void swapHands(LivingSwapItemsEvent.Hands event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (!ActiveTools.current(player).isEmpty() || (!selected(player).isEmpty() && drawn(player)))) {
            event.setCanceled(true);
        }
    }
}
