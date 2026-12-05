package com.towerofentropy.rpg;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class ExplosiveMobAffix {
    private static final String ENABLED = "TowerExplosiveMob";
    private static final String FUSE_END = "TowerExplosiveFuseEnd";

    private ExplosiveMobAffix() {}

    static void equip(Zombie zombie) {
        zombie.getPersistentData().putBoolean(ENABLED, true);
        zombie.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TNT));
        zombie.setDropChance(EquipmentSlot.OFFHAND, 0);
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Zombie zombie) || !(zombie.level() instanceof ServerLevel level)
                || !zombie.isAlive() || !zombie.getPersistentData().getBoolean(ENABLED)) return;
        var state = zombie.getPersistentData();
        long now = level.getGameTime();
        long end = state.getLong(FUSE_END);
        double radius = RpgConfig.EXPLOSIVE_RADIUS.get();
        if (end == 0) {
            if (!(zombie.getTarget() instanceof net.minecraft.server.level.ServerPlayer target)
                    || target.isCreative() || target.isSpectator() || zombie.distanceToSqr(target) > 9
                    || !zombie.hasLineOfSight(target)) return;
            state.putLong(FUSE_END, now + RpgConfig.EXPLOSIVE_FUSE.get());
            level.playSound(null, zombie, SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 1, 1);
        } else if (now < end) {
            zombie.getNavigation().stop();
            if (now % 4 == 0) level.sendParticles(ParticleTypes.SMOKE, zombie.getX(), zombie.getY(0.65), zombie.getZ(),
                    4, .25, .2, .25, .015);
        } else if (now - end > 5 || level.getNearestPlayer(zombie, 16) == null) {
            state.remove(FUSE_END);
        } else {
            var source = level.damageSources().mobAttack(zombie);
            float damage = RpgConfig.EXPLOSIVE_DAMAGE.get().floatValue();
            for (var player : level.players()) {
                if (player.isAlive() && !player.isSpectator() && zombie.distanceToSqr(player) < radius * radius
                        && zombie.hasLineOfSight(player)) player.hurt(source, damage);
            }
            level.sendParticles(ParticleTypes.EXPLOSION, zombie.getX(), zombie.getY(.5), zombie.getZ(), 1, 0, 0, 0, 0);
            level.playSound(null, zombie, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.5f, .95f);
            zombie.discard();
        }
    }
}
