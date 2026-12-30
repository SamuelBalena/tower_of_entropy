package com.towerofentropy.combat;

import com.mojang.logging.LogUtils;
import com.towerofentropy.animation.ActionNetwork;
import com.towerofentropy.animation.LocomotionController;
import com.towerofentropy.animation.VisualActionWindow;
import com.towerofentropy.combat.AttackMovement;
import com.towerofentropy.combat.AttackState;
import com.towerofentropy.combat.ClassArsenal;
import com.towerofentropy.combat.CombatConfig;
import com.towerofentropy.combat.CombatMove;
import com.towerofentropy.combat.EffectiveEquipment;
import com.towerofentropy.combat.HeavyAirLock;
import com.towerofentropy.combat.RollController;
import com.towerofentropy.combat.SwordSweep;
import com.towerofentropy.combat.SwordTargeting;
import com.towerofentropy.combat.WeaponReadiness;
import com.towerofentropy.movement.WallSlide;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class CombatController {
    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<UUID, Session>();
    private static final Map<UUID, Mode> MODES = new ConcurrentHashMap<UUID, Mode>();

    public static Mode mode(UUID id) {
        return MODES.getOrDefault(id, Mode.AUTO);
    }

    public static boolean supportedWeapon(ServerPlayer p) {
        return EffectiveEquipment.selected((Player)p).getItem() instanceof SwordItem;
    }

    private static boolean desired(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && CombatController.mode(p.getUUID()) != Mode.OFF && (CombatController.mode(p.getUUID()) == Mode.ON || CombatController.supportedWeapon(p));
    }

    public static boolean enabled(ServerPlayer player) {
        return CombatController.desired(player);
    }

    public static Status status(UUID id) {
        Session s = SESSIONS.get(id);
        return s == null ? null : s.status;
    }

    public static ActionStatus actionStatus(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        String weapon = p.getMainHandItem().getItem() instanceof SwordItem ? "SWORD" : "UNSUPPORTED";
        String action = "IDLE";
        String clip = "idle";
        LocomotionController.Status locomotion = LocomotionController.status(p.getUUID());
        if (locomotion != null) {
            action = locomotion.state().name();
            String string = clip = action.equals("JOG") ? "jog" : "idle";
        }
        if (RollController.busy(p.getUUID())) {
            action = "ROLL";
            clip = "roll";
        } else if (s != null && s.attack != null) {
            action = s.move.name();
            clip = s.move.clip;
        }
        return new ActionStatus(weapon, action, clip, s == null ? 0 : s.queued, s == null ? "LIGHT_ATTACK_A" : s.next.name(), s == null ? -1L : s.continuation);
    }

    public static void enable(ServerPlayer player) throws Exception {
        MODES.put(player.getUUID(), Mode.ON);
        ActionNetwork.combatMode(player, Mode.ON);
        CombatController.refresh(player);
    }

    private static void activate(ServerPlayer player) throws Exception {
        if (SESSIONS.containsKey(player.getUUID())) {
            return;
        }
        if (LocomotionController.status(player.getUUID()) == null) {
            try {
                LocomotionController.enable(player, false);
            }
            catch (Exception error) {
                LogUtils.getLogger().warn("TOE optional CPM locomotion unavailable", (Throwable)error);
            }
        }
        SESSIONS.put(player.getUUID(), new Session());
        ActionNetwork.combatState(player, true, "", 0, 0);
    }

    public static void disable(ServerPlayer player) {
        MODES.put(player.getUUID(), Mode.OFF);
        ActionNetwork.combatMode(player, Mode.OFF);
        CombatController.deactivate(player);
    }

    public static void automatic(ServerPlayer player) throws Exception {
        MODES.remove(player.getUUID());
        ActionNetwork.combatMode(player, Mode.AUTO);
        CombatController.refresh(player);
    }

    private static void deactivate(ServerPlayer player) {
        HeavyAirLock.end(player);
        Session s = SESSIONS.remove(player.getUUID());
        if (s != null && (s.attack != null || RollController.busy(player.getUUID()))) {
            LocomotionController.cancelAction(player);
        }
        ActionNetwork.combatState(player, false, "", 0, 0);
    }

    public static void refresh(ServerPlayer p) throws Exception {
        if (CombatController.desired(p)) {
            CombatController.activate(p);
        } else if (SESSIONS.containsKey(p.getUUID())) {
            CombatController.deactivate(p);
        }
    }

    @SubscribeEvent
    public static void automaticTick(TickEvent.PlayerTickEvent e) {
        Player player;
        if (e.phase == TickEvent.Phase.START && (player = e.player) instanceof ServerPlayer) {
            ServerPlayer p = (ServerPlayer)player;
            try {
                CombatController.refresh(p);
            }
            catch (Exception ex) {
                LogUtils.getLogger().error("TOE AUTO activation failed", (Throwable)ex);
            }
        }
    }

    public static String requestSword(ServerPlayer player) throws Exception {
        return CombatController.requestAttack(player, false);
    }

    public static String requestAttack(ServerPlayer player, boolean heavy) throws Exception {
        return CombatController.requestAttack(player, heavy, -1);
    }

    public static String requestAttack(ServerPlayer player, boolean heavy, int target) throws Exception {
        if (heavy) return "heavy attack disabled";
        if (com.towerofentropy.rpg.RpgBow.rangedWeapon(player.getMainHandItem(),
                com.towerofentropy.rpg.RpgData.role(com.towerofentropy.rpg.RpgData.data(player)))) {
            return com.towerofentropy.rpg.RpgBow.request(player);
        }
        CombatController.refresh(player);
        Session s = SESSIONS.get(player.getUUID());
        if (s == null) {
            return "combat disabled";
        }
        if (RollController.busy(player.getUUID())) {
            return "busy";
        }
        if (!CombatController.valid(player)) {
            return "sword in main hand and supported state required";
        }
        long now = player.serverLevel().getGameTime();
        if (s.lastInput == now) {
            return "duplicate input";
        }
        s.lastInput = now;
        WeaponReadiness.markCombatActivity(player);
        if (s.attack != null) {
            if (heavy || s.move == CombatMove.HEAVY_ATTACK) {
                return "busy";
            }
            if (s.queued >= 3) {
                return "queue full";
            }
            ++s.queued;
            s.intendedTargets.addLast(target);
            return "queued";
        }
        if (now > s.continuation) {
            s.next = CombatMove.LIGHT_ATTACK_A;
        }
        CombatController.start(player, s, s.next, target);
        return "accepted";
    }

    private static void start(ServerPlayer player, Session s, CombatMove move, int target) {
        boolean heavyAir;
        ClassArsenal.Profile profile;
        s.move = move;
        s.target = -1;
        s.weapon = player.getMainHandItem();
        s.attack = new AttackState();
        s.settings = CombatConfig.snapshot();
        s.dimension = player.level().dimension();
        if (move == CombatMove.HEAVY_ATTACK) {
            s.settings = new CombatConfig.Settings(s.settings.reach(), s.settings.arc(), ((Double)CombatConfig.HEAVY_DAMAGE.get()).floatValue(), move.impactTicks);
        }
        if ((profile = ClassArsenal.profile(s.weapon)) != null) {
            s.settings = new CombatConfig.Settings(s.settings.reach() * (double)profile.reach, s.settings.arc() * profile.arc, s.settings.damage() * profile.damage, move.impactTicks);
        }
        s.requested = player.serverLevel().getGameTime();
        ++s.accepted;
        s.publish();
        s.lastStart = s.requested;
        s.attack.start(s.lastStart);
        s.publish();
        boolean bl = heavyAir = move == CombatMove.HEAVY_ATTACK && !player.onGround();
        if (heavyAir) {
            HeavyAirLock.begin(player);
        }
        int scaledDuration = com.towerofentropy.rpg.GearRules.meleeDurationTicks(
                move.durationTicks,
                com.towerofentropy.rpg.GearRolls.total(player, com.towerofentropy.rpg.GearRolls.Stat.ATTACK_SPEED));
        ActionNetwork.combatState(player, true, move.clip, scaledDuration, 0, heavyAir);
        Mob intended = SwordTargeting.explicitTarget(player, target, s.settings.reach());
        float yaw = player.getYRot();
        if (intended != null) {
            Vec3 delta = intended.position().subtract(player.position());
            float suggested = (float)Math.toDegrees(Math.atan2(-delta.x, delta.z));
            if (Math.abs(Mth.wrapDegrees((float)(suggested - yaw))) <= 35.0f) {
                yaw = suggested;
            }
        }
        s.sweep = new SwordSweep(player, move, yaw, s.lastStart, s.settings);
        if (player.onGround()) {
            AttackMovement.begin(player, move, s.lastStart, yaw);
        } else {
            AttackMovement.end(player);
        }
    }

    public static boolean valid(ServerPlayer p) {
        return CombatController.desired(p) && CombatController.supportedWeapon(p) && WeaponReadiness.canUse(p, InteractionHand.MAIN_HAND) && p.containerMenu == p.inventoryMenu && LocomotionController.supportedSwordPosture(p) && !WallSlide.holdsPlayer(p);
    }

    public static void animationStarted(ServerPlayer player, VisualActionWindow.Action action) {
        Session s = SESSIONS.get(player.getUUID());
        if (s != null && s.attack != null && !s.attack.started() && action == VisualActionWindow.Action.SWORD_ATTACK) {
            s.lastStart = player.serverLevel().getGameTime();
            s.attack.start(s.lastStart);
            s.publish();
        }
    }

    public static void cancel(ServerPlayer player) {
        CombatController.cancel(player, true);
    }

    public static void cancel(ServerPlayer player, boolean notify) {
        AttackMovement.end(player);
        HeavyAirLock.end(player);
        Session s = SESSIONS.get(player.getUUID());
        if (s != null) {
            boolean had;
            boolean bl = had = s.attack != null;
            if (had && s.sweep != null) {
                s.sweep.finish(player, "cancelled");
            }
            s.sweep = null;
            s.attack = null;
            s.queued = 0;
            s.intendedTargets.clear();
            s.next = CombatMove.LIGHT_ATTACK_A;
            s.continuation = -1L;
            s.publish();
            if (had && notify) {
                ActionNetwork.combatState(player, true, "", 0, 0);
            }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        for (Map.Entry<UUID, Session> entry : SESSIONS.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Session s = entry.getValue();
            if (player == null) {
                SESSIONS.remove(entry.getKey());
                continue;
            }
            if (s.attack == null) continue;
            long now = player.serverLevel().getGameTime();
            if (!CombatController.valid(player) || player.getMainHandItem() != s.weapon || player.level().dimension() != s.dimension || now - s.requested > 155L) {
                LocomotionController.cancelAction(player);
                CombatController.cancel(player);
                continue;
            }
            AttackState current = s.attack;
            SwordSweep.Sample sample = s.sweep.sample(player, (int)(now - s.lastStart));
            if (s.attack != current) continue;
            if (sample.target() >= 0) {
                s.target = sample.target();
            }
            s.hits += sample.hits();
            if (s.attack.consumeImpact(now, s.move.impactTicks)) {
                ++s.impacts;
                s.lastImpact = now;
            }
            if (s.attack.finished(now, s.move.durationTicks)) {
                s.next = s.move.next();
                s.continuation = now + (long)((Integer)CombatConfig.COMBO_WINDOW.get()).intValue();
                boolean end = s.move == CombatMove.HEAVY_ATTACK;
                s.sweep.finish(player, "completed");
                s.sweep = null;
                s.attack = null;
                HeavyAirLock.end(player);
                if (end) {
                    s.queued = 0;
                    s.intendedTargets.clear();
                }
                if (s.queued > 0) {
                    --s.queued;
                    CombatController.start(player, s, s.next, s.intendedTargets.removeFirst());
                } else {
                    AttackMovement.end(player);
                    ActionNetwork.combatState(player, true, "", 0, 0);
                }
            }
            s.publish();
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        SESSIONS.remove(e.getEntity().getUUID());
        MODES.remove(e.getEntity().getUUID());
    }

    private static void reset(Player player) {
        SESSIONS.remove(player.getUUID());
        MODES.remove(player.getUUID());
        if (player instanceof ServerPlayer) {
            ServerPlayer p = (ServerPlayer)player;
            HeavyAirLock.end(p);
            AttackMovement.end(p);
            ActionNetwork.combatMode(p, Mode.AUTO);
            ActionNetwork.combatState(p, false, "", 0, 0);
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        CombatController.reset(e.getEntity());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        CombatController.reset(e.getEntity());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent e) {
        SESSIONS.clear();
        MODES.clear();
    }

    public static void inputSword(ServerPlayer player) throws Exception {
        if (!WeaponReadiness.canUse(player, InteractionHand.MAIN_HAND)) {
            return;
        }
        if (CombatController.enabled(player)) {
            String result = CombatController.requestSword(player);
            if (!result.equals("accepted") && !result.contains("busy")) {
                player.displayClientMessage((Component)Component.literal((String)("TOE combat: " + result)), true);
            }
        } else {
            LocomotionController.requestAction(player, VisualActionWindow.Action.SWORD_ATTACK);
        }
    }

    public static enum Mode {
        AUTO,
        ON,
        OFF;

    }

    private static final class Session {
        AttackState attack;
        SwordSweep sweep;
        ItemStack weapon;
        CombatMove move;
        CombatMove next = CombatMove.LIGHT_ATTACK_A;
        int queued;
        final ArrayDeque<Integer> intendedTargets = new ArrayDeque();
        long continuation = -1L;
        long lastInput = -1L;
        CombatConfig.Settings settings;
        ResourceKey<Level> dimension;
        long requested;
        long lastStart = -1L;
        long lastImpact = -1L;
        int accepted;
        int impacts;
        int hits;
        int target = -1;
        volatile Status status = new Status(false, false, 0, 0, 0, -1L, -1L, -1);

        private Session() {
        }

        void publish() {
            this.status = new Status(this.attack != null, this.attack != null && this.attack.started(), this.accepted, this.impacts, this.hits, this.lastStart, this.lastImpact, this.target);
        }
    }

    public record Status(boolean attacking, boolean started, int accepted, int impacts, int hits, long startedTick, long impactTick, int targetId) {
    }

    public record ActionStatus(String weapon, String action, String clip, int queued, String nextLight, long comboDeadline) {
    }
}
