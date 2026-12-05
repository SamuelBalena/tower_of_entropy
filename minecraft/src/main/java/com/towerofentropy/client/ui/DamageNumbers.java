package com.towerofentropy.client.ui;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.ArrayDeque;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class DamageNumbers {
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new BufferBuilder(512));
    private static final ArrayDeque<Number> NUMBERS = new ArrayDeque<>();
    private static ClientLevel level;
    private static int sequence;

    private record Number(double x, double y, double z, long start, int duration,
                          float offset, FormattedCharSequence text, boolean critical) {}

    private DamageNumbers() {}

    public static void accept(double x, double y, double z, float amount, boolean critical) {
        var current = Minecraft.getInstance().level;
        resetFor(current);
        if (current == null || !HudConfig.DAMAGE_NUMBERS.get()) return;
        if (NUMBERS.size() >= 32) NUMBERS.removeFirst();
        float offset = ((sequence++ % 5) - 2) * 8f;
        String text = amount < .01f ? "<0.01" : String.format(Locale.ROOT, "%.2f", amount);
        if (text.endsWith("0")) text = text.substring(0, text.length() - 1);
        if (text.endsWith(".0")) text = text.substring(0, text.length() - 2);
        NUMBERS.addLast(new Number(x, y, z, current.getGameTime(), HudConfig.DAMAGE_TICKS.get(),
                offset, ArcaneFont.layout(Component.literal(text)), critical));
    }

    private static void resetFor(ClientLevel current) {
        if (level == current) return;
        NUMBERS.clear();
        sequence = 0;
        level = current;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        resetFor(null);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var mc = Minecraft.getInstance();
        resetFor(mc.level);
        if (level == null) return;
        long now = level.getGameTime();
        NUMBERS.removeIf(number -> now - number.start() >= number.duration());
        if (NUMBERS.isEmpty() || mc.options.hideGui || !HudConfig.DAMAGE_NUMBERS.get()) return;
        var pose = event.getPoseStack();
        var camera = event.getCamera().getPosition();
        var font = ArcaneFont.get();
        float scale = .022f * HudConfig.DAMAGE_SCALE.get().floatValue();
        boolean reduced = HudConfig.REDUCED.get();
        for (Number number : NUMBERS) {
            float age = (now - number.start() + event.getPartialTick()) / number.duration();
            int alpha = Math.min(255, (int)((1 - age) * 850));
            if (alpha < 8 || camera.distanceToSqr(number.x(), number.y(), number.z()) > 1600) continue;
            pose.pushPose();
            pose.translate(number.x() - camera.x, number.y() - camera.y + (reduced ? 0 : age * .5), number.z() - camera.z);
            pose.mulPose(event.getCamera().rotation());
            float size = number.critical() ? scale * 1.16f : scale;
            pose.scale(-size, -size, size);
            font.drawInBatch(number.text(), number.offset() - font.width(number.text()) / 2f, 0,
                    alpha << 24 | (number.critical() ? 0xe7b862 : 0xffead2), false, pose.last().pose(), BUFFERS,
                    Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        BUFFERS.endBatch();
    }
}
