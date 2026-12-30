package com.towerofentropy.client.ui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
public final class MobHealthBars {
    private static final WeakHashMap<LivingEntity, Label> LABELS = new WeakHashMap<>();
    private static final net.minecraft.client.renderer.MultiBufferSource.BufferSource BUFFERS =
            net.minecraft.client.renderer.MultiBufferSource.immediate(new BufferBuilder(2048));
    private static final float BASE_UNIT = .018f;
    private static final float SCALE = 1.25f;
    private static ClientLevel world;

    private static final class Label {
        Component name;
        int level, playerLevel, rarity;
        String language;
        FormattedCharSequence text;
        float textX;
        int checkedAt = Integer.MIN_VALUE;
        int namedAt = Integer.MIN_VALUE;
        boolean visible;
    }

    @SubscribeEvent public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        LABELS.clear();
        world = null;
    }

    @SubscribeEvent public static void vanillaName(RenderNameTagEvent event) {
        if (event.getEntity() instanceof LivingEntity mob && visibleLabel(mob) != null) event.setResult(Event.Result.DENY);
    }

    private static Label visibleLabel(LivingEntity mob) {
        var mc = Minecraft.getInstance();
        if (mc.level != world) {
            LABELS.clear();
            world = mc.level;
        }
        if (mc.player == null || mc.screen != null || mc.options.hideGui || !HudConfig.ENABLED.get()
                || !HudConfig.MOB_BARS.get()
                || !mob.isAlive() || mob.isRemoved() || mob.isInvisibleTo(mc.player) || mob.getMaxHealth() <= 0
                || !com.towerofentropy.rpg.MobVariants.healthBarType(mob)) return null;
        int range = HudConfig.MOB_BAR_RANGE.get();
        if (mob.distanceToSqr(mc.player) > range * range) return null;
        var label = LABELS.computeIfAbsent(mob, key -> new Label());
        var camera = mc.gameRenderer.getMainCamera();
        int tick = mc.player.tickCount;
        boolean sample = label.checkedAt == Integer.MIN_VALUE || tick - label.checkedAt >= 5;
        if (sample) {
            label.checkedAt = tick;
            var anchor = mob.position().add(0, mob.getBbHeight() + .25, 0);
            var hit = mob.level().clip(new ClipContext(camera.getPosition(), anchor,
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            label.visible = hit.getType() == HitResult.Type.MISS;
        }
        return label.visible ? label : null;
    }

    @SubscribeEvent public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.screen != null || mc.options.hideGui
                || !HudConfig.ENABLED.get() || !HudConfig.MOB_BARS.get()) return;
        int range = HudConfig.MOB_BAR_RANGE.get();
        var frustum = event.getFrustum();
        boolean drawn = false;
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity mob) || mob.distanceToSqr(mc.player) > range * range
                    || frustum != null && !frustum.isVisible(mob.getBoundingBox().inflate(.6))) continue;
            if (drawLabel(event, mc, BUFFERS, mob)) drawn = true;
        }
        if (drawn) BUFFERS.endBatch();
    }

    private static boolean drawLabel(RenderLevelStageEvent event, Minecraft mc,
            net.minecraft.client.renderer.MultiBufferSource buffers, LivingEntity mob) {
        var label = visibleLabel(mob);
        if (label == null) return false;
        var font = ArcaneFont.get();
        var mobInfo = ClientRpg.mobInfo(mob.getId());
        int level = mobInfo.level(), rarity = mobInfo.rarity(), playerLevel = Math.max(1, ClientRpg.value("level"));
        var name = label.name;
        if (label.namedAt != label.checkedAt) {
            label.namedAt = label.checkedAt;
            name = mob.getDisplayName();
        }
        String language = mc.getLanguageManager().getSelected();
        if (!name.equals(label.name) || level != label.level || rarity != label.rarity
                || playerLevel != label.playerLevel || !language.equals(label.language)) {
            label.name = name;
            label.level = level;
            label.playerLevel = playerLevel;
            label.rarity = rarity;
            label.language = language;
            var title = Component.empty();
            switch (rarity) {
                case 1 -> title.append(Component.translatable("toe.rpg.rarity.uncommon")
                        .withStyle(style -> style.withColor(0x9BC487))).append(" · ");
                case 2 -> title.append(Component.translatable("toe.rpg.rarity.elite")
                        .withStyle(style -> style.withColor(0xBD9ADB))).append(" · ");
                case 3 -> title.append(Component.translatable("toe.rpg.rarity.miniboss")
                        .withStyle(style -> style.withColor(0xE9BD74))).append(" · ");
                default -> {}
            }
            int delta = level - playerLevel;
            int color = delta >= 8 ? 0xEC5664 : delta >= 3 ? 0xD88F48
                    : delta <= -8 ? 0x9B9796 : delta <= -3 ? 0x91BB72 : 0xEBCD6D;
            if (level > 0) title.append(Component.literal("Lv. " + Integer.toString(level))
                    .withStyle(style -> style.withColor(color))).append(" · ");
            label.text = ArcaneFont.layout(title.append(name));
            label.textX = -font.width(label.text) / 2f;
        }
        var pose = event.getPoseStack();
        pose.pushPose();
        try {
            var camera = event.getCamera().getPosition();
            float delta = event.getPartialTick();
            pose.translate(Mth.lerp(delta, mob.xOld, mob.getX()) - camera.x,
                    Mth.lerp(delta, mob.yOld, mob.getY()) - camera.y + mob.getBbHeight() + .22 * SCALE,
                    Mth.lerp(delta, mob.zOld, mob.getZ()) - camera.z);
            pose.mulPose(event.getCamera().rotation());
            float unit = BASE_UNIT*SCALE;
            pose.scale(-unit,-unit,unit);
            var matrix = pose.last().pose();
            float width = Mth.clamp(mob.getBbWidth()*.72f/BASE_UNIT, 22, 74), half = width/2;
            float fraction = HudData.fraction(mob.getHealth(),mob.getMaxHealth());
            var vertices = buffers.getBuffer(RenderType.debugQuads());
            float border = .65f;
            float top = -4.0f, bottom = 0f;
            float fill = -half + border + (width - border * 2f) * fraction;
            // Solid dark outer frame (z=0), inner background (z=-0.01), red fill in front (z=-0.02).
            // With pose.scale(-unit, -unit, unit), negative Z faces the camera.
            quad(vertices,matrix,-half,top,half,bottom,0,0xff291e27);
            quad(vertices,matrix,-half+border,top+border,half-border,bottom-border,-.01f,0xff1a1316);
            if (fraction > 0) quad(vertices,matrix,-half+border,top+border,fill,bottom-border,-.02f,0xffb94651);
            font.drawInBatch(label.text,label.textX,-14.5f,0xfff2e7cf,false,matrix,
                    buffers,Font.DisplayMode.NORMAL,0x70211b17,LightTexture.FULL_BRIGHT);
        } finally {
            pose.popPose();
        }
        return true;
    }

    private static void quad(VertexConsumer out, Matrix4f matrix, float x, float y, float right, float bottom, float z, int color) {
        out.vertex(matrix,x,bottom,z).color(color).endVertex();
        out.vertex(matrix,right,bottom,z).color(color).endVertex();
        out.vertex(matrix,right,y,z).color(color).endVertex();
        out.vertex(matrix,x,y,z).color(color).endVertex();
    }
}
