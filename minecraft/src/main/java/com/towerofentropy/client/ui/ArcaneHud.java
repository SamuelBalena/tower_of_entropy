package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.GameType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;

@Mod.EventBusSubscriber(modid = "towerofentropy", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ArcaneHud {
    private static final Set<ResourceLocation> REPLACED = Set.of(
            VanillaGuiOverlay.HOTBAR.id(), VanillaGuiOverlay.PLAYER_HEALTH.id(),
            VanillaGuiOverlay.ARMOR_LEVEL.id(), VanillaGuiOverlay.FOOD_LEVEL.id(),
            VanillaGuiOverlay.AIR_LEVEL.id(), VanillaGuiOverlay.EXPERIENCE_BAR.id(),
            VanillaGuiOverlay.POTION_ICONS.id(), VanillaGuiOverlay.JUMP_BAR.id());
    private static final HudData DATA = new HudData();
    private static final HudMotion MOTION = new HudMotion();
    private static final PlayerResources RESOURCES = new PlayerResources();
    private static final PlayerHotbar HOTBAR = new PlayerHotbar();
    private static final ExplorationHud EXPLORATION = new ExplorationHud();
    private static final PlayerEffects EFFECTS = new PlayerEffects();

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.EXPERIENCE_BAR.id(), "arcane_hud", ArcaneHud::render);
        event.registerAboveAll("region_title", RegionTitles::render);
        event.registerAboveAll("rpg_level_up", LevelUpNotice::render);
        event.registerAboveAll("unlocked_title",TitleNotice::render);
    }

    private static boolean activePlayer(Minecraft mc) {
        return mc.player != null && mc.gameMode != null
                && mc.getCameraEntity() == mc.player && mc.gameMode.getPlayerMode() != GameType.SPECTATOR;
    }

    private static void render(ForgeGui forge, GuiGraphics gui, float partialTick, int width, int height) {
        Minecraft mc = forge.getMinecraft();
        if (mc.options.hideGui || !activePlayer(mc)) {
            if (mc.level == null) EXPLORATION.clear();
            MOTION.reset();
            DATA.player = null;
            return;
        }
        DATA.read(mc.player);
        boolean detailedHud = HudDiagnostics.enabled(HudConfig.ENABLED.get());
        boolean reduced = HudConfig.REDUCED.get();
        MOTION.update(DATA, System.nanoTime(), reduced ? 0 : HudConfig.MOTION.get().floatValue(), mc.isPaused());
        float scale = Math.min(HudConfig.SCALE.get().floatValue(), Math.max(.05f, (width - 14f) / PlayerHotbar.FOOTPRINT));
        float lowerScale = Math.min(scale, width * .235f / ArcaneTheme.HOTBAR);
        int margin = ArcaneTheme.MARGIN;

        HudLayoutConfig layout = HudLayoutConfig.current();
        gui.flush();
        forge.setupOverlayRenderState(true, false);
        var art = new ArcaneGraphics(gui,HudConfig.OPACITY.get().floatValue());
        var pose = gui.pose();
        try {
            if (detailedHud && (forge.shouldDrawSurvivalElements() || mc.screen instanceof HudConfigScreen)) {
                pose.pushPose();
                try {
                    // ~24% smaller than b7f538b4, flush to bottom-left (2px left margin), bottom aligned with hotbar bottomY (height - margin)
                    float baseResourceScale = Math.min(scale, width * .19f / PlayerResources.WIDTH);
                    float resourceScale = baseResourceScale * layout.status.scale;
                    float drawW = PlayerResources.WIDTH * resourceScale;
                    float drawH = RESOURCES.contentHeight(DATA) * resourceScale;
                    float x = HudLayoutConfig.clampScreenX(2f + layout.status.offsetX, drawW, width);
                    float y = HudLayoutConfig.clampScreenY((height - margin - drawH) + layout.status.offsetY, drawH, height);
                    pose.translate(Math.round(x), Math.round(y), 0);
                    pose.scale(resourceScale, resourceScale, 1);
                    RESOURCES.render(art, DATA, MOTION, 1, 1);
                } finally {
                    pose.popPose();
                }
            }
            if (!(mc.screen instanceof ArcaneInventory)) {
                pose.pushPose();
                try {
                    float hotbarScale = lowerScale * layout.hotbar.scale;
                    float drawW = PlayerHotbar.FOOTPRINT * hotbarScale;
                    float drawH = PlayerHotbar.HEIGHT * hotbarScale;
                    float baseX = (width - drawW) * 0.5f;
                    float baseY = height - margin - drawH;
                    float x = HudLayoutConfig.clampScreenX(baseX + layout.hotbar.offsetX, drawW, width);
                    float y = HudLayoutConfig.clampScreenY(baseY + layout.hotbar.offsetY, drawH, height);
                    pose.translate(Math.round(x), Math.round(y), 0);
                    pose.scale(hotbarScale, hotbarScale, 1);
                    HOTBAR.render(mc, art.faded(layout.hotbar.opacity), DATA, partialTick);
                } finally {
                    pose.popPose();
                }
            }
            if (detailedHud) {
                int mapBottom = EXPLORATION.render(mc, art, width, height, partialTick);
                EFFECTS.render(mc, art, DATA, width, height, scale, mapBottom);
                TowerQuestHud.render(art);
            } else {
                EXPLORATION.clear();
            }
        } finally {
            gui.flush();
            gui.setColor(1, 1, 1, 1);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
        }
    }

    @Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent
        public static void suppress(RenderGuiOverlayEvent.Pre event) {
            var id = event.getOverlay().id();
            if (activePlayer(Minecraft.getInstance()) && REPLACED.contains(id)
                    && (id.equals(VanillaGuiOverlay.HOTBAR.id()) || id.equals(VanillaGuiOverlay.JUMP_BAR.id())
                        || id.equals(VanillaGuiOverlay.EXPERIENCE_BAR.id()) || HudDiagnostics.enabled(HudConfig.ENABLED.get()))) {
                event.setCanceled(true);
            }
        }
    }

    private ArcaneHud() {}
}
