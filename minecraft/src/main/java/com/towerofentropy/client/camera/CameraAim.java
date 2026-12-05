package com.towerofentropy.client.camera;

import com.towerofentropy.combat.SwordTargeting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class CameraAim {
    private CameraAim() {}

    public static void update(Camera camera, float partialTick) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.options.getCameraType().isFirstPerson()
                || mc.getCameraEntity() != player || !camera.isInitialized() || camera.getEntity()!=player) return;
        var eye = player.getEyePosition(partialTick);
        var start = camera.getPosition();
        var look = camera.getLookVector();
        var direction = new Vec3(look.x(), look.y(), look.z());
        double reach = player.getBlockReach();
        var end = start.add(direction.scale(start.distanceTo(eye) + reach));
        var block = mc.level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        var stop = block.getLocation();
        double nearest = start.distanceToSqr(stop);
        EntityHitResult selected = null;
        boolean blockedEntity = false;
        for (var entity : mc.level.getEntities(player, new AABB(start, stop).inflate(1),
                candidate -> candidate.isPickable() && !candidate.isSpectator())) {
            var intersection = SwordTargeting.hitArea(entity).clip(start, stop);
            if (intersection.isEmpty()) continue;
            var point = intersection.get();
            double distance = start.distanceToSqr(point);
            if (distance >= nearest) continue;
            nearest = distance;
            blockedEntity = !SwordTargeting.clearPath(player, eye, point, player.getEntityReach());
            selected = blockedEntity ? null : new EntityHitResult(entity, point);
        }
        mc.crosshairPickEntity = selected == null ? null : selected.getEntity();
        if (selected != null) mc.hitResult = selected;
        else if (!blockedEntity && block.getType() == HitResult.Type.BLOCK && eye.distanceToSqr(stop) <= reach * reach) {
            var validation = mc.level.clip(new ClipContext(eye, stop.add(direction.scale(.001)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            mc.hitResult = validation.getType() == HitResult.Type.BLOCK && validation.getBlockPos().equals(block.getBlockPos())
                    ? block : miss(stop, direction);
        } else mc.hitResult = miss(stop, direction);
    }

    private static BlockHitResult miss(Vec3 point, Vec3 direction) {
        return BlockHitResult.miss(point, Direction.getNearest(direction.x, direction.y, direction.z), BlockPos.containing(point));
    }

    public static int meleeTarget() {
        var mc = Minecraft.getInstance();
        if (mc.options.getCameraType().isFirstPerson()) return -1;
        return mc.hitResult instanceof EntityHitResult hit ? hit.getEntity().getId() : 0;
    }

    public static void releaseBow(net.minecraft.world.entity.player.Player player) {
        var mc=Minecraft.getInstance();
        if (player!=mc.player || mc.level==null || mc.options.getCameraType().isFirstPerson()
                || !(player.getUseItem().getItem() instanceof net.minecraft.world.item.BowItem)) return;
        sendRangedAim();
    }

    public static void sendRangedAim() {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.level == null || mc.options.getCameraType().isFirstPerson()) return;
        var camera=mc.gameRenderer.getMainCamera();
        var look=camera.getLookVector();
        var start=camera.getPosition();
        var end=start.add(look.x()*48,look.y()*48,look.z()*48);
        var stop=mc.level.clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player)).getLocation();
        var target=stop;
        double nearest=start.distanceToSqr(stop);
        for (var entity : mc.level.getEntities(player,new AABB(start,stop).inflate(1),
                candidate -> candidate.isPickable() && !candidate.isSpectator())) {
            var hit=SwordTargeting.hitArea(entity).clip(start,stop);
            if (hit.isEmpty()) continue;
            double distance=start.distanceToSqr(hit.get());
            if (distance>=nearest) continue;
            nearest=distance;
            target=hit.get();
        }
        com.towerofentropy.animation.ActionNetwork.aimBow(target);
    }
}
