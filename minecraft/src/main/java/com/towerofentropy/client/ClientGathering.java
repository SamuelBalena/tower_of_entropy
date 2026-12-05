package com.towerofentropy.client;

import com.towerofentropy.combat.ActiveTools;
import com.towerofentropy.rpg.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
public final class ClientGathering {
    private static int id, slot, duration, start, retry, pendingUntil;
    private static boolean refreshTarget;
    private static boolean visualEndLogged;
    private static float targetYaw;
    private ClientGathering() {}
    public static boolean active() { return id!=0; }
    private static void trace(String stage,Object detail) {
        var player=Minecraft.getInstance().player;
        if(com.towerofentropy.rpg.Gathering.TRACE && player!=null)
            com.mojang.logging.LogUtils.getLogger().info("Gather client id={} tick={} ms={} stage={} detail={}",
                    id,player.tickCount,System.nanoTime()/1_000_000,stage,detail);
    }
    static int duration() { return duration; }
    static float targetYaw() { return targetYaw; }
    static float elapsed(float partial) {
        var p=Minecraft.getInstance().player;
        if(p==null) return 0;
        float elapsed=Math.min(duration,p.tickCount-start+partial);
        if(active()&&elapsed>=duration&&!visualEndLogged) {
            visualEndLogged=true;
            trace("visual_duration_reached",elapsed);
        }
        return elapsed;
    }
    static ItemStack stack() {
        var p=Minecraft.getInstance().player;
        return active()&&p!=null ? p.getInventory().getItem(slot):ItemStack.EMPTY;
    }
    public static void accept(int action,int toolSlot,int length) {
        var p=Minecraft.getInstance().player;
        boolean wasActive=active();
        if(wasActive && action==0) trace("ack_and_release_ticks",p==null?0:p.tickCount-start);
        id=action;slot=toolSlot;duration=length;
        pendingUntil=0;
        if(p!=null) {
            start=p.tickCount;
            if(wasActive || id!=0) retry=start;
            if(id!=0) {
                visualEndLogged=false;
                R3ActionPose.beginCycle(stack());
                trace("visual_start_duration_ticks",length);
            } else {
                ActiveTools.clear(p);
                refreshTarget=wasActive;
            }
        }
    }
    private static boolean target(Minecraft mc) {
        return mc.player!=null&&!mc.player.isCreative()&&!mc.player.isSpectator()&&!ClientWeaponState.drawn()
                &&mc.hitResult instanceof BlockHitResult hit&&hit.getType()==HitResult.Type.BLOCK
                &&ActiveTools.resolve(mc.player,hit.getBlockPos());
    }
    private static void request(Minecraft mc) {
        if(active()||mc.player.tickCount<retry||mc.player.tickCount<pendingUntil) return;
        var hit=(BlockHitResult)mc.hitResult;
        trace("input_target_and_request",hit.getBlockPos());
        var direction = net.minecraft.world.phys.Vec3.atCenterOf(hit.getBlockPos()).subtract(mc.player.position());
        targetYaw = direction.horizontalDistanceSqr() > .01
                ? (float)Math.toDegrees(Math.atan2(-direction.x,direction.z)) : mc.player.getYRot();
        RpgNetwork.gather(hit.getBlockPos(),hit.getDirection());
        ActiveTools.clear(mc.player);
        retry=mc.player.tickCount+8;
        pendingUntil=mc.player.tickCount+40;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void input(InputEvent.InteractionKeyMappingTriggered event) {
        var mc=Minecraft.getInstance();
        if(event.isUseItem() && event.getHand()==InteractionHand.MAIN_HAND
                && mc.player!=null && (active() || mc.player.tickCount<pendingUntil)) {
            RpgNetwork.cancelGather();
            return;
        }
        if(!event.isAttack()||event.getHand()!=InteractionHand.MAIN_HAND) return;
        refreshTarget(mc);
        if(!active()&&!target(mc)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if(!active()) request(mc);
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||active()) return;
        var mc=Minecraft.getInstance();
        if(mc.options.keyAttack.isDown()) refreshTarget(mc);
        if(mc.screen==null&&mc.options.keyAttack.isDown()&&target(mc)) request(mc);
    }
    private static void refreshTarget(Minecraft mc) {
        if(!refreshTarget) return;
        refreshTarget=false;
        if(mc.player!=null&&mc.screen==null) mc.gameRenderer.pick(1);
    }
    @SubscribeEvent public static void movement(MovementInputUpdateEvent event) {
        if(!active()) return;
        var input=event.getInput();
        input.up=input.down=input.left=input.right=input.jumping=input.shiftKeyDown=false;
        input.leftImpulse=input.forwardImpulse=0;
        event.getEntity().setSprinting(false);
    }
    @SubscribeEvent public static void opening(ScreenEvent.Opening event) {
        var player=Minecraft.getInstance().player;
        if(event.getNewScreen()!=null && (active() || player!=null&&player.tickCount<pendingUntil))
            RpgNetwork.cancelGather();
    }
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut event) {
        id=retry=pendingUntil=0;
        refreshTarget=false;
    }
}
