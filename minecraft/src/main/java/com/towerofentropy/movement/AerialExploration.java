package com.towerofentropy.movement;

import com.towerofentropy.inventory.EquipmentSlots;
import java.nio.file.Files;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class AerialExploration {
    private static final String STARTER_KEY = "TowerOfEntropyStarterElytra";
    private static final ItemStack REMOTE_WINGS = new ItemStack(Items.ELYTRA);

    public static ItemStack flightEquipment(LivingEntity entity, EquipmentSlot office) {
        if (entity instanceof Player player) {
            if (player.isInWaterOrBubble()) return ItemStack.EMPTY;
            if (!player.isFallFlying() && player instanceof ServerPlayer server
                    && (WallSlide.engaged(server) || com.towerofentropy.rpg.Gathering.active(server)
                    || com.towerofentropy.combat.RollController.busy(server.getUUID())
                    || com.towerofentropy.combat.AttackMovement.committed(server.getUUID())
                    || com.towerofentropy.combat.WeaponReadiness.posture(server)
                    == com.towerofentropy.combat.WeaponReadiness.WeaponState.DRAWN)) return ItemStack.EMPTY;
            var wings = player.inventoryMenu.getSlot(EquipmentSlots.WINGS).getItem();
            if (!wings.isEmpty()) return wings;
        }
        return entity.getItemBySlot(office);
    }

    public static ItemStack visibleEquipment(LivingEntity entity, EquipmentSlot office) {
        if (!(entity instanceof Player)) return entity.getItemBySlot(office);
        if (!entity.isFallFlying() || entity.isInWaterOrBubble()) return ItemStack.EMPTY;
        var item = flightEquipment(entity, office);
        return EquipmentSlots.wings(item) ? item : REMOTE_WINGS;
    }

    public static boolean canBoost(LivingEntity rider) {
        return rider.isFallFlying() && !rider.isInWaterOrBubble();
    }

    @SubscribeEvent
    public static void starter(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = player.getPersistentData();
        if (data.getBoolean(STARTER_KEY)) return;
        data.putBoolean(STARTER_KEY, true);
        var slot = player.inventoryMenu.getSlot(EquipmentSlots.WINGS);
        var server = player.server;
        boolean returning = Files.isRegularFile(server.getWorldPath(LevelResource.PLAYER_DATA_DIR)
                .resolve(player.getStringUUID()+".dat")) || (server.isSingleplayerOwner(player.getGameProfile())
                && server.getWorldData().getLoadedPlayerTag()!=null);
        if (!returning && player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) == 0 && !slot.hasItem()
                && !player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
            slot.set(new ItemStack(Items.ELYTRA));
        }
    }

    @SubscribeEvent
    public static void copyStarter(PlayerEvent.Clone event) {
        if (event.getOriginal().getPersistentData().getBoolean(STARTER_KEY)) {
            event.getEntity().getPersistentData().putBoolean(STARTER_KEY, true);
        }
    }

    @SubscribeEvent
    public static void persistWear(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.isFallFlying()) {
            var slot = player.inventoryMenu.getSlot(EquipmentSlots.WINGS);
            if (slot.hasItem() && player.getFallFlyingTicks() % 20 == 0) slot.setChanged();
        }
    }

    @SubscribeEvent
    public static void wallImpact(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer
                && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FLY_INTO_WALL)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void enterWater(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Player player && player.isInWaterOrBubble() && player.isFallFlying()) {
            player.stopFallFlying();
        }
    }

    private AerialExploration() {}
}
