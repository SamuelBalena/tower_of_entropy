package com.towerofentropy.combat;

import com.towerofentropy.animation.ActionNetwork;
import com.towerofentropy.movement.WallSlide;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The main hand is the active weapon slot. Weapon posture and threat mode are independent. */
@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class WeaponReadiness {
    public enum WeaponState { SHEATHED, DRAWING, DRAWN, SHEATHING }
    public enum ThreatMode { EXPLORATION, ARMED, COMBAT }
    public static final int TRANSITION_TICKS = 6;
    public static final int AUTO_SHEATHE_TICKS = 150;
    private static final int SCAN_TICKS = 5;
    private static final double THREAT_RADIUS = 24;
    private static final UUID SPEED_ID = UUID.fromString("8debd63c-858f-4b46-bcb4-5b5eb5488712");
    private static final Map<UUID, Session> PLAYERS = new HashMap<>();

    private static final EntityTypeTest<net.minecraft.world.entity.Entity, Mob> MOBS = EntityTypeTest.forClass(Mob.class);

    private static final class Session implements AbortableIterationConsumer<Mob> {
        final ServerPlayer owner;
        boolean foundThreat, census, measuring;
        int visited, matches;

        Session(ServerPlayer owner) { this.owner = owner; }

        @Override
        public Continuation accept(Mob mob) {
            if (measuring) visited++;
            if (!isThreat(mob, owner)) return Continuation.CONTINUE;
            foundThreat = true;
            if (!census) return Continuation.ABORT;
            matches++;
            return Continuation.CONTINUE;
        }

        ItemStack equipped = ItemStack.EMPTY;
        int slot = -1;
        WeaponState weapon = WeaponState.SHEATHED, sentWeapon;
        ThreatMode threat = ThreatMode.EXPLORATION, sentThreat;
        long transitionEnd, nextScan, threatUntil, lastCombatTick;
    }

    public static boolean shouldAutoSheathe(boolean drawn, boolean busy, long now, long lastCombatTick) {
        return drawn && !busy && now - lastCombatTick >= AUTO_SHEATHE_TICKS;
    }

    public static void markCombatActivity(ServerPlayer player) {
        var s = PLAYERS.get(player.getUUID());
        if (s != null && s.weapon != WeaponState.SHEATHED) {
            s.lastCombatTick = player.level().getGameTime();
        }
    }

    private WeaponReadiness() {}

    public static boolean canUse(ServerPlayer player, InteractionHand hand) {
        if (hand == InteractionHand.OFF_HAND) return !WeaponTags.isEquippedWeapon(player.getOffhandItem());
        return !WeaponTags.isEquippedWeapon(EffectiveEquipment.selected(player)) || posture(player) == WeaponState.DRAWN;
    }

    public static WeaponState posture(ServerPlayer player) {
        var s = PLAYERS.get(player.getUUID());
        return s != null && s.equipped == EffectiveEquipment.selected(player)
                && s.slot == com.towerofentropy.inventory.QuickSlots.WEAPON ? s.weapon : WeaponState.SHEATHED;
    }

    public static ThreatMode threat(ServerPlayer player) {
        var s = PLAYERS.get(player.getUUID());
        return s != null && s.equipped == EffectiveEquipment.selected(player) && s.slot == com.towerofentropy.inventory.QuickSlots.WEAPON
                ? s.threat : ThreatMode.EXPLORATION;
    }

    private static Session equipment(ServerPlayer p) {
        var s = PLAYERS.computeIfAbsent(p.getUUID(), ignored -> new Session(p));
        ItemStack equipped = EffectiveEquipment.selected(p);
        int slot = com.towerofentropy.inventory.QuickSlots.WEAPON;
        if (s.equipped != equipped || s.slot != slot || (s.weapon != WeaponState.SHEATHED && !WeaponTags.isEquippedWeapon(equipped))) {
            if (WeaponTags.isEquippedWeapon(s.equipped)) CombatController.cancel(p);
            s.equipped = equipped;
            s.slot = slot;
            s.weapon = WeaponState.SHEATHED;
            s.transitionEnd = s.nextScan = s.threatUntil = s.lastCombatTick = 0;
        }
        return s;
    }

    public static void toggle(ServerPlayer p) {
        com.towerofentropy.rpg.Gathering.cancel(p);
        var diagnostics = CombatDiagnostics.of(p);
        if (diagnostics != null) diagnostics.toggleRequest();
        if (!p.isAlive() || p.isSpectator() || p.containerMenu != p.inventoryMenu || p.isUsingItem()
                || p.isFallFlying() || RollController.busy(p.getUUID()) || WallSlide.holdsPlayer(p)) return;
        var attack = CombatController.status(p.getUUID());
        if (attack != null && attack.attacking()) return;
        var s = equipment(p);
        if (!WeaponTags.isEquippedWeapon(s.equipped)) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("toe.weapon.missing"),true);
            return;
        }
        if (s.weapon == WeaponState.DRAWING || s.weapon == WeaponState.SHEATHING) return;
        s.weapon = s.weapon == WeaponState.DRAWN ? WeaponState.SHEATHING : WeaponState.DRAWING;
        if (diagnostics != null) diagnostics.toggleAccepted();
        WeaponBlockProtection.abort(p);
        s.transitionEnd = p.level().getGameTime() + TRANSITION_TICKS;
        if (s.weapon == WeaponState.SHEATHING) {
            s.threatUntil = 0;
            s.lastCombatTick = 0;
        } else {
            s.lastCombatTick = p.level().getGameTime();
        }
        publish(p, s, ThreatMode.EXPLORATION);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.player instanceof ServerPlayer p)) return;
        if (!p.isAlive() || p.isSpectator()) {
            if (PLAYERS.containsKey(p.getUUID())) reset(p, true);
            return;
        }
        var s = equipment(p);
        long now = p.level().getGameTime();
        if (now >= s.transitionEnd) {
            if (s.weapon == WeaponState.DRAWING) s.weapon = WeaponState.DRAWN;
            if (s.weapon == WeaponState.SHEATHING) s.weapon = WeaponState.SHEATHED;
        }
        if (s.weapon != WeaponState.DRAWN) {
            publish(p, s, ThreatMode.EXPLORATION);
            return;
        }
        var attack = CombatController.status(p.getUUID());
        boolean busy = p.swinging || p.isUsingItem() || RollController.busy(p.getUUID())
                || WallSlide.holdsPlayer(p) || (attack != null && attack.attacking())
                || com.towerofentropy.rpg.RpgBow.isChargingOrAiming(p.getUUID());
        if (busy) {
            s.lastCombatTick = now;
        } else if (shouldAutoSheathe(true, false, now, s.lastCombatTick)) {
            s.weapon = WeaponState.SHEATHING;
            WeaponBlockProtection.abort(p);
            s.transitionEnd = now + TRANSITION_TICKS;
            s.threatUntil = 0;
            s.lastCombatTick = 0;
            publish(p, s, ThreatMode.EXPLORATION);
            return;
        }
        if (now >= s.nextScan) {
            s.nextScan = now + SCAN_TICKS;
            var profiler = p.level().getProfiler();
            profiler.push("toeThreatScan");
            try {
                var diagnostics = CombatDiagnostics.of(p);
                s.measuring = diagnostics != null;
                s.census = s.measuring && diagnostics.needsCensus();
                s.visited = s.matches = 0;
                long started = s.measuring ? System.nanoTime() : 0;
                s.foundThreat = false;
                p.serverLevel().getEntities().get(MOBS, p.getBoundingBox().inflate(THREAT_RADIUS), s);
                if (s.measuring) diagnostics.scan(s.visited, s.matches, System.nanoTime() - started, s.census);
                if (s.foundThreat) {
                    s.threatUntil = now + CombatConfig.THREAT_GRACE.get();
                    s.lastCombatTick = now;
                }
            } finally {
                profiler.pop();
            }
        }
        publish(p, s, now < s.threatUntil ? ThreatMode.COMBAT : ThreatMode.ARMED);
    }

    private static boolean isThreat(Mob mob, ServerPlayer p) {
        return mob.isAlive() && mob.getTarget() == p && !mob.isAlliedTo(p)
                && mob.distanceToSqr(p) <= THREAT_RADIUS * THREAT_RADIUS
                && (mob instanceof Enemy || mob instanceof NeutralMob
                    || mob.getType().getCategory() == MobCategory.MONSTER);
    }

    private static void publish(ServerPlayer p, Session s, ThreatMode next) {
        boolean combatChanged = (s.threat == ThreatMode.COMBAT) != (next == ThreatMode.COMBAT);
        s.threat = next;
        if (s.sentWeapon == s.weapon && s.sentThreat == next) return;
        var diagnostics = CombatDiagnostics.of(p);
        if (diagnostics != null) diagnostics.state();
        if (combatChanged) {
            var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && speed.getModifier(SPEED_ID) != null) {
                speed.removeModifier(SPEED_ID);
                if (diagnostics != null) diagnostics.speedChange();
                p.level().getProfiler().incrementCounter("toeCombatSpeedChange");
            }
        }
        p.level().getProfiler().incrementCounter("toeWeaponTransition");
        s.sentWeapon = s.weapon;
        s.sentThreat = next;
        ActionNetwork.weaponState(p, s.weapon, next);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void use(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer p && !EffectiveEquipment.canUse(p, event.getHand())) {
            event.setCancellationResult(net.minecraft.world.InteractionResult.PASS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void useBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer p && !EffectiveEquipment.canUse(p, event.getHand())) event.setUseItem(Event.Result.DENY);
    }

    private static void reset(ServerPlayer p, boolean notify) {
        PLAYERS.remove(p.getUUID());
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED_ID);
        HeavyAirLock.end(p);
        if (notify) ActionNetwork.weaponState(p, WeaponState.SHEATHED, ThreatMode.EXPLORATION);
    }

    @SubscribeEvent public static void hurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) markCombatActivity(p);
        if (e.getSource().getEntity() instanceof ServerPlayer attacker) markCombatActivity(attacker);
    }
    @SubscribeEvent public static void death(LivingDeathEvent e) { if (e.getEntity() instanceof ServerPlayer p) reset(p, true); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) reset(p, true); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { reset(p, true); CombatController.cancel(p); }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) { CombatDiagnostics.stop(p); reset(p, false); } }
    @SubscribeEvent public static void stop(ServerStoppedEvent ignored) { PLAYERS.clear(); CombatDiagnostics.clear(); }

}
