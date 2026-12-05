package com.towerofentropy.combat;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class CombatImpact {
    private static final TagKey<EntityType<?>> RESISTANT = TagKey.create(Registries.ENTITY_TYPE,
            new ResourceLocation("towerofentropy", "hitstun_resistant"));
    private static final java.util.Map<Mob, Long> EXPIRY = new java.util.IdentityHashMap<>();

    private CombatImpact() {}

    static boolean ordinary(Mob mob) {
        return !mob.getType().is(RESISTANT) && !mob.getPersistentData().getBoolean("TowerDungeonGuardian");
    }

    public static boolean stunned(Mob mob) {
        if (mob.level().isClientSide || EXPIRY.isEmpty()) return false;
        var end = EXPIRY.get(mob);
        if (end == null) return false;
        if (end > mob.level().getGameTime()) return true;
        EXPIRY.remove(mob);
        return false;
    }

    @SubscribeEvent
    public static void expire(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END && !EXPIRY.isEmpty())
            EXPIRY.entrySet().removeIf(entry -> entry.getValue() <= entry.getKey().level().getGameTime());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event) {
        if (event.getAmount() <= 0 || !(event.getEntity() instanceof Mob mob)
                || mob.level().isClientSide || !ordinary(mob)
                || !(event.getSource().getEntity() instanceof ServerPlayer)) return;
        var source = event.getSource();
        if (SwordTargeting.swordImpact(mob)) return;
        if (!(source.getDirectEntity() instanceof AbstractArrow
                || source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() instanceof ServerPlayer)) return;
        stun(mob);
    }

    static void stun(Mob mob) {
        if (!mob.isAlive() || !ordinary(mob)) return;
        int ticks = CombatConfig.ENEMY_HITSTUN_TICKS.get();
        if (ticks <= 0) return;
        EXPIRY.put(mob, mob.level().getGameTime() + ticks);
        mob.getNavigation().stop();
        if (mob instanceof Creeper creeper && !creeper.isIgnited()) creeper.setSwellDir(-1);
    }

    /** Skips the server AI step while the rest of LivingEntity still ticks and travels. */
    public static boolean suspendAi(Mob mob) {
        if (!stunned(mob)) return false;
        mob.setXxa(0);
        mob.setYya(0);
        mob.setZza(0);
        mob.setJumping(false);
        return true;
    }

    @SubscribeEvent
    public static void unload(net.minecraftforge.event.entity.EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof Mob mob) EXPIRY.remove(mob);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide && event.getEntity() instanceof Mob mob) EXPIRY.remove(mob);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attack(LivingAttackEvent event) {
        var source = event.getSource();
        if (source.getDirectEntity() instanceof Mob mob && stunned(mob)
                && !source.is(DamageTypeTags.IS_EXPLOSION)) event.setCanceled(true);
    }

    public static void damageKnockback(LivingEntity target, double strength, double x, double z, DamageSource source) {
        if (target instanceof ServerPlayer && source.getEntity() instanceof Mob
                && (source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                    || source.is(DamageTypeTags.IS_PROJECTILE))) {
            double multiplier = CombatConfig.PLAYER_COMBAT_KNOCKBACK.get();
            if (multiplier == 0) return;
            strength *= multiplier;
        }
        target.knockback(strength, x, z);
    }

    public static void mobAttackKnockback(LivingEntity target, double strength, double x, double z) {
        if (target instanceof ServerPlayer) strength *= CombatConfig.PLAYER_COMBAT_KNOCKBACK.get();
        if (strength > 0) target.knockback(strength, x, z);
    }
}
