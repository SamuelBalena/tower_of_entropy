package com.towerofentropy.client;

import com.towerofentropy.combat.WeaponReadiness.ThreatMode;
import com.towerofentropy.combat.WeaponReadiness.WeaponState;
import com.towerofentropy.combat.WeaponTags;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import com.towerofentropy.combat.EffectiveEquipment;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class ClientWeaponState {
    private static WeaponState weapon = WeaponState.SHEATHED;
    private static ThreatMode threat = ThreatMode.EXPLORATION;
    private static int itemId = -1;
    private static int slot = -1;
    private static int started;
    private static int lastHotbarHeld = -1;
    private static int pendingAutoConsumeSlot = -1;
    private static Item pendingAutoConsumeItem;
    private static int pendingSinceTick = -1;
    private static int autoConsumeSlot = -1;
    private static Item autoConsumeItem;
    private static int autoConsumeStartTick = -1;
    private static boolean holdingUseKey;

    private ClientWeaponState() {}

    public static void registerEquipment() {
        EffectiveEquipment.registerClient(
                player -> !player.isLocalPlayer() || posture(player) == WeaponState.DRAWN,
                player -> player.isLocalPlayer() && posture(player) != WeaponState.SHEATHED);
    }

    private static WeaponState posture(Player player) {
        return selectedWeapon(player) ? weapon : WeaponState.SHEATHED;
    }

    public static void accept(WeaponState next, ThreatMode mode, int selectedSlot, int selectedItemId) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        if (weapon != next) started = p.tickCount;
        weapon = next;
        threat = mode;
        itemId = selectedItemId;
        slot = selectedSlot;
    }

    public static boolean canUse(InteractionHand hand) {
        var p = Minecraft.getInstance().player;
        if (p == null || !WeaponTags.isEquippedWeapon((hand == InteractionHand.MAIN_HAND ? EffectiveEquipment.selected(p) : p.getOffhandItem()))) return true;
        return hand == InteractionHand.MAIN_HAND && weapon == WeaponState.DRAWN && selectedWeapon(p);
    }

    public static boolean drawn() {
        return posture(Minecraft.getInstance().player) == WeaponState.DRAWN;
    }

    public static float handProgress(Player player,float partialTick) {
        if (!selectedWeapon(player)) return 0;
        float progress=net.minecraft.util.Mth.clamp((player.tickCount-started+partialTick)
                /com.towerofentropy.combat.WeaponReadiness.TRANSITION_TICKS,0,1);
        return switch(weapon) {
            case DRAWING -> progress;
            case SHEATHING -> 1-progress;
            case DRAWN -> 1;
            default -> 0;
        };
    }

    public static boolean inCombat() {
        return threat == ThreatMode.COMBAT && selectedWeapon(Minecraft.getInstance().player);
    }

    private static boolean selectedWeapon(Player p) {
        return p != null && slot == com.towerofentropy.inventory.QuickSlots.WEAPON && itemId == Item.getId(EffectiveEquipment.selected(p).getItem())
                && WeaponTags.isEquippedWeapon(EffectiveEquipment.selected(p));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            var mc = Minecraft.getInstance();
            if (mc.player != null && mc.gameMode != null && mc.screen == null) {
                int pressed = -1;
                for (int i = 0; i < mc.options.keyHotbarSlots.length; i++) {
                    if (mc.options.keyHotbarSlots[i].isDown()) {
                        pressed = i;
                        break;
                    }
                }
                if (pressed >= 0 && pressed != lastHotbarHeld) {
                    boolean wasInCombat = weapon != WeaponState.SHEATHED;
                    if (weapon == WeaponState.DRAWN) {
                        com.towerofentropy.animation.ActionNetwork.toggleWeapon();
                    }
                    mc.player.getInventory().selected = pressed;
                    var stack = mc.player.getInventory().getItem(pressed);
                    if (isConsumable(mc.player, stack)) {
                        if (wasInCombat) {
                            // Wait for the server to confirm SHEATHED before firing useItem / holding keyUse.
                            stopAutoConsume(mc);
                            pendingAutoConsumeSlot = pressed;
                            pendingAutoConsumeItem = stack.getItem();
                            pendingSinceTick = mc.player.tickCount;
                        } else if (!mc.player.isUsingItem()) {
                            clearPendingAutoConsume();
                            startAutoConsume(mc, pressed, stack.getItem());
                        }
                    } else {
                        clearPendingAutoConsume();
                        if (autoConsumeSlot >= 0) stopAutoConsume(mc);
                    }
                }
                lastHotbarHeld = pressed;

                if (pendingAutoConsumeSlot >= 0) {
                    var pendingStack = mc.player.getInventory().getItem(pendingAutoConsumeSlot);
                    boolean expired = !mc.player.isAlive()
                            || mc.player.getInventory().selected != pendingAutoConsumeSlot
                            || pendingStack.getItem() != pendingAutoConsumeItem
                            || ClientRollMotion.busy()
                            || mc.player.tickCount - pendingSinceTick > 40;
                    if (expired) {
                        clearPendingAutoConsume();
                    } else if (weapon == WeaponState.SHEATHED && isConsumable(mc.player, pendingStack)) {
                        int targetSlot = pendingAutoConsumeSlot;
                        Item targetItem = pendingAutoConsumeItem;
                        clearPendingAutoConsume();
                        if (!mc.player.isUsingItem()) {
                            startAutoConsume(mc, targetSlot, targetItem);
                        }
                    }
                }

                if (autoConsumeSlot >= 0) {
                    boolean finished = mc.player.tickCount > autoConsumeStartTick + 1 && !mc.player.isUsingItem();
                    boolean invalid = !mc.player.isAlive()
                            || mc.player.getInventory().selected != autoConsumeSlot
                            || mc.player.getInventory().getItem(autoConsumeSlot).getItem() != autoConsumeItem
                            || ClientRollMotion.busy()
                            || weapon == WeaponState.DRAWN
                            || finished;
                    if (invalid) {
                        stopAutoConsume(mc);
                    } else {
                        mc.options.keyUse.setDown(true);
                    }
                }
            } else {
                lastHotbarHeld = -1;
                clearPendingAutoConsume();
                if (autoConsumeSlot >= 0) stopAutoConsume(mc);
            }
        }
        if (event.phase == TickEvent.Phase.END && weapon != WeaponState.SHEATHED
                && !selectedWeapon(Minecraft.getInstance().player)) clear();
    }

    private static void startAutoConsume(Minecraft mc, int slotIndex, Item item) {
        autoConsumeSlot = slotIndex;
        autoConsumeItem = item;
        autoConsumeStartTick = mc.player.tickCount;
        holdingUseKey = true;
        mc.options.keyUse.setDown(true);
        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
    }

    private static void clearPendingAutoConsume() {
        pendingAutoConsumeSlot = -1;
        pendingAutoConsumeItem = null;
        pendingSinceTick = -1;
    }

    private static void stopAutoConsume(Minecraft mc) {
        if (holdingUseKey) {
            mc.options.keyUse.setDown(false);
            holdingUseKey = false;
        }
        autoConsumeSlot = -1;
        autoConsumeItem = null;
        autoConsumeStartTick = -1;
    }

    private static boolean isConsumable(Player player, net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) return false;
        var anim = stack.getUseAnimation();
        boolean drink = stack.getItem() instanceof net.minecraft.world.item.PotionItem
                || anim == net.minecraft.world.item.UseAnim.DRINK;
        if (drink) return true;
        boolean food = stack.isEdible() || anim == net.minecraft.world.item.UseAnim.EAT;
        if (!food) return false;
        var props = stack.getFoodProperties(player);
        return player.canEat(props != null && props.canAlwaysEat());
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut ignored) {
        clearPendingAutoConsume();
        stopAutoConsume(Minecraft.getInstance());
        clear();
    }

    private static void clear() {
        weapon = WeaponState.SHEATHED;
        threat = ThreatMode.EXPLORATION;
        itemId = -1;
        slot = -1;
    }
}
