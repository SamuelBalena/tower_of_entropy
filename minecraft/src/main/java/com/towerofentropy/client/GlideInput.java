package com.towerofentropy.client;

import com.towerofentropy.animation.ActionNetwork;
import com.towerofentropy.movement.WallSlide;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class GlideInput {
    private static LocalPlayer owner;
    private static Object level;
    private static boolean held, pending;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        var mc = Minecraft.getInstance();
        var player = mc.player;
        boolean down = mc.options.keyJump.isDown();
        boolean edge = down && !held;
        held = down;
        boolean connected = mc.getConnection() != null && ActionNetwork.ready(mc.getConnection().getConnection());
        if (player != owner || level != mc.level || player == null || mc.screen != null || mc.getOverlay() != null
                || !mc.isWindowActive() || !player.isAlive() || player.getAbilities().flying || player.isPassenger()
                || player.onClimbable() || player.isInWaterOrBubble() || player.isInLava()
                || player.onGround() || ClientRollMotion.busy() || ClientAttackMotion.active()
                || ClientAttackJumpGate.waitingRelease() || ClientGathering.active() || !connected) {
            if (pending && connected) ActionNetwork.aerialInput(WallSlide.Input.CANCEL);
            pending = false;
            owner = player;
            level = mc.level;
            return;
        }
        if (player.isFallFlying()) {
            pending = false;
            if (edge) ActionNetwork.aerialInput(WallSlide.Input.GLIDE_GRAB);
        } else if (ClientWallVisual.ownsJump()) {
            pending = false;
            if (edge && !ClientWallVisual.mantling())
                ActionNetwork.requestParkour(player.input.leftImpulse, player.input.forwardImpulse);
        } else if (edge) {
            pending = true;
            ActionNetwork.aerialInput(WallSlide.Input.PRESS);
        } else if (!down && pending) {
            pending = false;
            ActionNetwork.aerialInput(WallSlide.Input.RELEASE);
        }
    }

    public static boolean skipVanillaStart(LocalPlayer player) { return false; }

    private GlideInput() {}
}
