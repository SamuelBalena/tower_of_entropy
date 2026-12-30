package com.towerofentropy.rpg;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forces immediate aggro and pursuit on any hostile mob or boss damaged by a player
 * (melee, arrow/projectile, magic, or DOT), even far beyond vanilla FOLLOW_RANGE.
 * Uses a transient fixed-UUID FOLLOW_RANGE modifier so chunk reloads never stack or leak modifiers.
 */
@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class LongRangeAggro {
    private static final UUID LONG_RANGE_AGGRO_ID = UUID.fromString("7a3c9e11-4f82-4b10-9d6a-2c8e1f0b5a43");
    private static final Map<Mob, ForcedAggro> ACTIVE = new WeakHashMap<>();

    private record ForcedAggro(UUID playerId, long expireTick, long lastRepathTick) {}

    private LongRangeAggro() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHostileHurt(LivingHurtEvent event) {
        if (event.getAmount() <= 0 || event.getEntity().level().isClientSide) return;
        if (!(event.getEntity() instanceof Mob mob) || mob.isInvulnerable()) return;

        ServerPlayer attacker = resolveAttacker(event.getSource());
        if (attacker == null || attacker.level() != mob.level()) return;

        boolean hostileOrBoss = mob instanceof Enemy
                || mob.getPersistentData().getBoolean("TowerDungeonGuardian")
                || mob.getType().is(Tags.EntityTypes.BOSSES);
        boolean passive = RpgMobs.passive(mob);
        boolean petOrAlly = mob instanceof TamableAnimal tame && tame.isTame();
        boolean creativeOrSpec = attacker.isCreative() || attacker.isSpectator();

        if (!AggroRules.shouldAggro(hostileOrBoss, passive, petOrAlly, attacker.isAlive(), creativeOrSpec)) return;

        double dist = mob.distanceTo(attacker);
        applyFollowRangeBonus(mob, dist);
        mob.setLastHurtByMob(attacker);
        mob.setTarget(attacker);
        mob.getNavigation().moveTo(attacker, 1.15);

        long now = mob.level().getGameTime();
        ACTIVE.put(mob, new ForcedAggro(attacker.getUUID(), now + AggroRules.FORCED_AGGRO_TICKS, now));
    }

    @SubscribeEvent
    public static void onMobTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        ForcedAggro state = ACTIVE.get(mob);
        if (state == null) return;

        long now = mob.level().getGameTime();
        if (!mob.isAlive() || mob.isRemoved() || now >= state.expireTick) {
            clearFollowRangeBonus(mob);
            ACTIVE.remove(mob);
            return;
        }
        var server = mob.getServer();
        ServerPlayer target = server != null ? server.getPlayerList().getPlayer(state.playerId) : null;
        if (target == null || !target.isAlive() || target.isCreative() || target.isSpectator()
                || target.level() != mob.level()) {
            clearFollowRangeBonus(mob);
            ACTIVE.remove(mob);
            return;
        }

        if (mob.getTarget() != target) {
            mob.setTarget(target);
        }
        if (now - state.lastRepathTick >= AggroRules.REPATH_INTERVAL_TICKS) {
            applyFollowRangeBonus(mob, mob.distanceTo(target));
            if (!mob.getNavigation().isInProgress() || !mob.getSensing().hasLineOfSight(target)) {
                mob.getNavigation().moveTo(target, 1.15);
            }
            ACTIVE.put(mob, new ForcedAggro(state.playerId, state.expireTick, now));
        }
    }

    private static ServerPlayer resolveAttacker(DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer sp) return sp;
        if (source.getDirectEntity() instanceof ServerPlayer sp) return sp;
        if (source.getDirectEntity() instanceof Projectile proj && proj.getOwner() instanceof ServerPlayer sp) return sp;
        return null;
    }

    private static void applyFollowRangeBonus(Mob mob, double distance) {
        var attr = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (attr == null) return;
        var prev = attr.getModifier(LONG_RANGE_AGGRO_ID);
        double base = attr.getValue() - (prev != null ? prev.getAmount() : 0.0);
        double bonus = AggroRules.followRangeBonus(base, distance);
        if (prev != null && Math.abs(prev.getAmount() - bonus) < 0.25) return;
        attr.removeModifier(LONG_RANGE_AGGRO_ID);
        if (bonus > 0.0) {
            attr.addTransientModifier(new AttributeModifier(
                    LONG_RANGE_AGGRO_ID, "Tower long-range aggro", bonus, AttributeModifier.Operation.ADDITION));
        }
    }

    private static void clearFollowRangeBonus(Mob mob) {
        var attr = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (attr != null) attr.removeModifier(LONG_RANGE_AGGRO_ID);
    }
}
