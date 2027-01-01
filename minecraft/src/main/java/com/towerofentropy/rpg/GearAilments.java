package com.towerofentropy.rpg;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server-only combat status & DoT manager (UUID-keyed: zero static Entity/Level references).
 * Handles scaled Venom (0), Bleed (1), Burn (2), Chill renewal, and Stun with DR immunity.
 */
@Mod.EventBusSubscriber(modid = "towerofentropy")
final class GearAilments {
    private static final int MAX_TRACKED_TARGETS = 512;

    private record DotEffect(UUID owner, ResourceKey<Level> dim, float damage, long expires, long next) {}

    // Keyed strictly by victim UUID (never holds static Entity or Level references)
    private static final Map<UUID, DotEffect[]> ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> STUN_IMMUNE_UNTIL = new HashMap<>();

    private GearAilments() {}

    static void apply(ServerPlayer owner, LivingEntity victim) {
        apply(owner, victim, 0.0);
    }

    static void apply(ServerPlayer owner, LivingEntity victim, double hitDamage) {
        if (owner == null || victim == null || victim == owner || victim.level().isClientSide()) return;
        int lvl = RpgData.level(RpgData.data(owner));
        var rng = owner.getRandom();
        double avoidChance = victim instanceof ServerPlayer defender
                ? CombatDefenseRules.clampAilmentAvoid(GearRolls.total(defender, GearRolls.Stat.AILMENT_AVOID)) : 0.0;

        // 0 = Venom, 1 = Bleed, 2 = Burn (scaled via ArpgScale, no flat cap of 2)
        double venom = GearRolls.total(owner, GearRolls.Stat.VENOM);
        if (venom > 0.0 && !CombatDefenseRules.shouldAvoidAilment(avoidChance, rng.nextDouble())) {
            double dmg = CombatStatusRules.scaledDotTickDamage(venom, hitDamage, lvl);
            updateDot(owner, victim, 0, dmg);
        }
        double bleed = GearRolls.total(owner, GearRolls.Stat.BLEED);
        if (bleed > 0.0) {
            double dmg = CombatStatusRules.scaledDotTickDamage(bleed, hitDamage, lvl);
            updateDot(owner, victim, 1, dmg);
        }
        double burnChance = Math.min(GearRules.MAX_BURN_CHANCE, GearRolls.total(owner, GearRolls.Stat.BURN));
        if (burnChance > 0.0 && !victim.fireImmune() && rng.nextDouble() < burnChance
                && !CombatDefenseRules.shouldAvoidAilment(avoidChance, rng.nextDouble())) {
            double dmg = CombatStatusRules.scaledDotTickDamage(GearRolls.total(owner, GearRolls.Stat.FIRE), hitDamage, lvl);
            updateDot(owner, victim, 2, Math.max(1.0, dmg));
            victim.setSecondsOnFire(2);
        }

        // Chill: renews short slow duration instead of stacking infinitely
        double chillChance = Math.min(GearRules.MAX_CHILL_CHANCE, GearRolls.total(owner, GearRolls.Stat.CHILL));
        if (chillChance > 0.0 && rng.nextDouble() < chillChance
                && !CombatDefenseRules.shouldAvoidAilment(avoidChance, rng.nextDouble())) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, false, true));
        }

        // Stun: brief interrupt with mandatory DR immunity cooldown per target UUID
        double stunChance = Math.min(GearRules.MAX_STUN_CHANCE, GearRolls.total(owner, GearRolls.Stat.STUN));
        if (stunChance > 0.0 && rng.nextDouble() < stunChance) {
            long now = victim.level().getGameTime();
            long immuneUntil = STUN_IMMUNE_UNTIL.getOrDefault(victim.getUUID(), 0L);
            if (CombatStatusRules.canApplyStun(now, immuneUntil)) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, GearRules.STUN_DURATION_TICKS, 6, false, true));
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, GearRules.STUN_DURATION_TICKS, 1, false, true));
                if (STUN_IMMUNE_UNTIL.size() > MAX_TRACKED_TARGETS) STUN_IMMUNE_UNTIL.clear();
                STUN_IMMUNE_UNTIL.put(victim.getUUID(), CombatStatusRules.nextStunImmunityUntil(now));
            }
        }
    }

    private static void updateDot(ServerPlayer owner, LivingEntity victim, int type, double damage) {
        if (damage <= 0.0) return;
        UUID vid = victim.getUUID();
        if (ACTIVE.size() >= MAX_TRACKED_TARGETS && !ACTIVE.containsKey(vid)) return;
        DotEffect[] effects = ACTIVE.computeIfAbsent(vid, k -> new DotEffect[3]);
        long now = victim.level().getGameTime();
        DotEffect old = effects[type];
        if (old != null && old.damage() > damage && old.expires() > now) return;
        effects[type] = new DotEffect(owner.getUUID(), victim.level().dimension(), (float) damage, now + 100L,
                old == null ? now + 20L : old.next());
    }

    static final class Periodic extends DamageSource {
        final int kind;
        Periodic(ServerPlayer owner, int kind) {
            super(owner.damageSources().thrown(owner, owner).typeHolder(), owner);
            this.kind = kind;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        MinecraftServer server = event.getServer();
        if (server == null) return;
        var it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            UUID vid = entry.getKey();
            DotEffect[] effects = entry.getValue();
            boolean anyActive = false;
            for (int i = 0; i < effects.length; i++) {
                DotEffect eff = effects[i];
                if (eff == null) continue;
                ServerLevel level = server.getLevel(eff.dim());
                if (level == null) { effects[i] = null; continue; }
                long now = level.getGameTime();
                if (now > eff.expires()) { effects[i] = null; continue; }
                Entity raw = level.getEntity(vid);
                if (!(raw instanceof LivingEntity victim) || !victim.isAlive() || victim.isRemoved()) {
                    effects[i] = null; continue;
                }
                anyActive = true;
                if (now < eff.next()) continue;
                ServerPlayer owner = server.getPlayerList().getPlayer(eff.owner());
                if (owner != null && owner.level() == level) {
                    victim.hurt(new Periodic(owner, i), eff.damage());
                }
                effects[i] = new DotEffect(eff.owner(), eff.dim(), eff.damage(), eff.expires(), now + 20L);
            }
            if (!anyActive) it.remove();
        }
    }

    @SubscribeEvent
    public static void stop(net.minecraftforge.event.server.ServerStoppedEvent event) {
        ACTIVE.clear();
        STUN_IMMUNE_UNTIL.clear();
    }
}
