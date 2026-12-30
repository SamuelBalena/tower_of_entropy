package com.towerofentropy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.towerofentropy.dimensions.InfiniverseBackend;
import com.towerofentropy.dimensions.TowerRunNetwork;
import com.towerofentropy.dimensions.TowerRunRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Client state holder, non-modal Y/N milestone prompt handler, and world-space Boss Beacon beam renderer.
 */
@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class TowerRunClient {
    private static volatile TowerRunNetwork.SyncState state =
            new TowerRunNetwork.SyncState(false, 0, TowerRunRules.MILESTONE_1, 0, 0, false, 0, 0, 0);

    private TowerRunClient() {}

    public static void applySync(TowerRunNetwork.SyncState incoming) {
        state = incoming;
    }

    public static TowerRunNetwork.SyncState state() {
        return state;
    }

    public static boolean activeInTower() {
        var mc = Minecraft.getInstance();
        return state.active() && mc.level != null
                && InfiniverseBackend.instanceId(mc.level.dimension()) != null;
    }

    public static boolean showBossSignal() {
        return activeInTower() && !state.bossDefeated();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        state = new TowerRunNetwork.SyncState(false, 0, TowerRunRules.MILESTONE_1, 0, 0, false, 0, 0, 0);
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (event.getAction() != GLFW.GLFW_PRESS) return;
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || !activeInTower()) return;
        int pending = state.pendingPrompt();
        if (pending <= 0 || state.bossDefeated()) return;

        if (event.getKey() == GLFW.GLFW_KEY_Y) {
            TowerRunNetwork.sendPromptResponse(true);
        } else if (event.getKey() == GLFW.GLFW_KEY_N && pending < TowerRunRules.MILESTONE_3) {
            TowerRunNetwork.sendPromptResponse(false);
        }
    }

    @SubscribeEvent
    public static void renderBossBeacon(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        if (!showBossSignal()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        float[] rgb = TowerRunRules.specForTier(state.tier()).beaconRgb();
        long gameTime = mc.level.getGameTime();
        float partialTick = event.getPartialTick();

        pose.pushPose();
        try {
            // Render from world bottom to sky so the beam is visible from afar even before arena chunks load.
            pose.translate(state.bossX() - cam.x, -64.0 - cam.y, state.bossZ() - cam.z);
            BeaconRenderer.renderBeaconBeam(
                    pose,
                    buffers,
                    BeaconRenderer.BEAM_LOCATION,
                    partialTick,
                    1.0f,
                    gameTime,
                    0,
                    384,
                    rgb,
                    0.28f,
                    0.42f
            );
        } finally {
            pose.popPose();
        }
        buffers.endBatch();
    }
}
