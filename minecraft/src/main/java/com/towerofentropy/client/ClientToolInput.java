package com.towerofentropy.client;

import com.towerofentropy.combat.ActiveTools;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
public final class ClientToolInput {
    static {
        ActiveTools.setClientGuard(player -> ClientWallVisual.ownsJump() || ClientRollMotion.busy());
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        var mc=Minecraft.getInstance();
        if(!event.isAttack() || mc.player==null || !mc.player.isCreative() || event.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND
                || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType()!=net.minecraft.world.phys.HitResult.Type.BLOCK) return;
        if(ActiveTools.resolve(mc.player,hit.getBlockPos())) {
            R3ActionPose.prepare(ActiveTools.current(mc.player));
            if(!mc.options.getCameraType().isFirstPerson()) event.setSwingHand(false);
        }
    }
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || !mc.player.isCreative()) return;
        if(mc.screen!=null || mc.getOverlay()!=null || !mc.options.keyAttack.isDown()) {
            ActiveTools.clear(mc.player);
            return;
        }
        if(event.phase==TickEvent.Phase.START && mc.hitResult instanceof BlockHitResult hit
                && hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK
                && ActiveTools.resolve(mc.player,hit.getBlockPos())) {
            R3ActionPose.prepare(ActiveTools.current(mc.player));
        }
    }
    private ClientToolInput() {}
}
