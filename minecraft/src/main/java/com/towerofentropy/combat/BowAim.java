package com.towerofentropy.combat;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class BowAim {
    private record Intent(Vec3 point, long tick, net.minecraft.world.level.Level level) {}
    private static final Map<ServerPlayer,Intent> INTENTS=new WeakHashMap<>();

    private BowAim() {}

    @SubscribeEvent
    public static void preventSprintWhileDrawing(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        var player = event.player;
        if (player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem) {
            player.setSprinting(false);
        }
    }

    public static void accept(ServerPlayer player, Vec3 point) {
        boolean vanilla = player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem;
        boolean quick = com.towerofentropy.rpg.RpgBow.rangedWeapon(player.getMainHandItem(),
                com.towerofentropy.rpg.RpgData.role(com.towerofentropy.rpg.RpgData.data(player)));
        if (!player.isAlive() || !(vanilla || quick)
                || !Double.isFinite(point.x) || !Double.isFinite(point.y) || !Double.isFinite(point.z)) return;
        var direction=point.subtract(player.getEyePosition());
        if (direction.lengthSqr()>.04 && direction.lengthSqr()<=64*64
                && direction.normalize().dot(player.getLookAngle())>=.65) {
            INTENTS.put(player,new Intent(point,player.level().getGameTime(),player.level()));
        }
    }

    public static void shoot(Projectile arrow, Entity shooter, float pitch, float yaw,
            float pitchOffset, float speed, float spread) {
        if (shooter instanceof ServerPlayer player) {
            if (arrow instanceof net.minecraft.world.entity.projectile.AbstractArrow shot) {
                com.towerofentropy.rpg.RpgBow.mark(shot, player);
            }
            shootAimed(arrow, player, pitch, yaw, pitchOffset, speed, spread, 2);
            return;
        }
        arrow.shootFromRotation(shooter,pitch,yaw,pitchOffset,speed,spread);
    }

    public static void shootQuick(Projectile projectile, ServerPlayer player, float speed) {
        shootAimed(projectile, player, player.getXRot(), player.getYRot(), 0, speed, 0, 8);
    }

    private static void shootAimed(Projectile projectile, ServerPlayer shooter, float pitch, float yaw,
            float pitchOffset, float speed, float spread, int lifetime) {
        var intent = INTENTS.remove(shooter);
        if (intent != null && intent.level() == shooter.level() && shooter.level().getGameTime() - intent.tick() <= lifetime) {
            var aim = intent.point().subtract(projectile.position());
            if (aim.lengthSqr() > .04) {
                pitch = (float)Math.toDegrees(-Math.atan2(aim.y, aim.horizontalDistance()));
                yaw = (float)Math.toDegrees(Math.atan2(-aim.x, aim.z));
            }
        }
        projectile.shootFromRotation(shooter, pitch, yaw, pitchOffset, speed, spread);
    }
}
