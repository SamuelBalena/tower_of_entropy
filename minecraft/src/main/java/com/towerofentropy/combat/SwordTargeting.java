package com.towerofentropy.combat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Enemy;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="towerofentropy")
public final class SwordTargeting {
    private static final ThreadLocal<Mob> MELEE_TARGET = new ThreadLocal<>();
    public static AABB hitArea(Entity target) {
        var box = target.getBoundingBox().inflate(target.getPickRadius());
        if (!(target instanceof Enemy)) return box;
        double width = (CombatConfig.HOSTILE_HIT_WIDTH.get() - 1) * .5;
        double height = (CombatConfig.HOSTILE_HIT_HEIGHT.get() - 1) * .5;
        return box.inflate(box.getXsize() * width, box.getYsize() * height, box.getZsize() * width);
    }

    public static boolean clearPath(Player player, Vec3 start, Vec3 point, double reach) {
        return start.distanceToSqr(point) <= reach * reach
                && player.level().clip(new ClipContext(start, point, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void meleeKnockback(net.minecraftforge.event.entity.living.LivingKnockBackEvent event) {
        if (event.getEntity() == MELEE_TARGET.get() && event.getEntity() instanceof Mob mob && CombatImpact.ordinary(mob)) {
            float multiplier = CombatConfig.MELEE_KNOCKBACK_SCALE.get().floatValue();
            if (multiplier == 0) event.setCanceled(true);
            else event.setStrength(event.getStrength() * multiplier);
        }
    }
    static boolean swordImpact(Mob mob) { return MELEE_TARGET.get() == mob; }
    public static boolean eligible(net.minecraft.world.entity.Entity entity) {
        return entity instanceof Mob mob && mob.isAlive() && mob.isAttackable() && !mob.isInvulnerable();
    }
    static boolean hurt(Mob target,net.minecraft.world.damagesource.DamageSource source,float amount) {
        var previous=MELEE_TARGET.get();
        MELEE_TARGET.set(target);
        try { return target.hurt(source,amount); }
        finally {
            if (previous==null) MELEE_TARGET.remove();
            else MELEE_TARGET.set(previous);
        }
    }
    static Mob explicitTarget(ServerPlayer player, int id, double range) {
        if (id <= 0 || !(player.serverLevel().getEntity(id) instanceof Mob mob)
                || !eligible(mob) || mob.isAlliedTo(player) || player.isAlliedTo(mob)
                || mob instanceof TamableAnimal pet && pet.isOwnedBy(player)) return null;
        return clearPath(player,player.getEyePosition(),mob.getBoundingBox().getCenter(),
                Math.min(range,player.getEntityReach())) ? mob : null;
    }
}
