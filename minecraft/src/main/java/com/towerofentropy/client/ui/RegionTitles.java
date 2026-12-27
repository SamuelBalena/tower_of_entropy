package com.towerofentropy.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class RegionTitles {
    private static final int DURATION = 72;
    private static ClientLevel level;
    private static String candidate, shown;
    private static int stableTicks, remaining, cooldown;
    private static net.minecraft.resources.ResourceLocation rangeDimension;
    private static int minimum, maximum;

    private RegionTitles() {}

    public static void regionLevel(net.minecraft.resources.ResourceLocation dimension,int low,int high) {
        rangeDimension=dimension;
        minimum=low;
        maximum=high;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (level != mc.level) {
            level = mc.level;
            candidate = shown = null;
            stableTicks = remaining = cooldown = 0;
        }
        if (level == null || mc.player == null || mc.isPaused() || !HudConfig.REGION_TITLES.get()) return;
        if (remaining > 0) remaining--;
        if (cooldown > 0) cooldown--;
        String key = level.getBiome(mc.player.blockPosition()).unwrapKey().map(biome -> {
            var id = biome.location();
            String path = id.getPath();
            if (id.getNamespace().equals("towerofentropy") && path.startsWith("dungeon_")) {
                return "toe.dungeon." + path.substring("dungeon_".length());
            }
            return "biome." + id.getNamespace() + "." + path;
        }).orElse(null);
        if (!java.util.Objects.equals(candidate, key)) {
            candidate = key;
            stableTicks = 0;
        }
        if (key == null || key.equals(shown) || !I18n.exists(key)) return;
        if (++stableTicks >= 20 && cooldown == 0) {
            shown = key;
            remaining = DURATION;
            cooldown = 200;
        }
    }

    static void render(ForgeGui forge, GuiGraphics gui, float partialTick, int width, int height) {
        var mc = forge.getMinecraft();
        if (shown == null || remaining <= 0 || mc.options.hideGui || mc.screen != null || !HudConfig.REGION_TITLES.get()) return;
        var font = ArcaneFont.get();
        Component title = Component.translatable(shown);
        float time = remaining - partialTick;
        int alpha = (int)(255 * Mth.clamp(Math.min((DURATION - time) / 10, time / 20), 0, 1));
        if (alpha < 8) return;
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(width / 2f, height * .23f, 0);
        float scale = Math.min(1.85f, (width - 24f) / Math.max(1, font.width(title)));
        pose.scale(scale, scale, 1);
        font.drawRegionTitle(gui,title,-font.width(title)/2f,0,alpha << 24 | 0xffead2);
        pose.popPose();
        if (minimum<=0 || level==null || !level.dimension().location().equals(rangeDimension)) return;
        String range=minimum==maximum ? Integer.toString(minimum) : minimum+"-"+maximum;
        Component subtitle=Component.translatable("toe.rpg.region_level",range);
        float subtitleScale=Math.min(1.35f,(width-24f)/Math.max(1,font.width(subtitle)));
        pose.pushPose();
        pose.translate(width/2f,height*.23f+14*scale,0);
        pose.scale(subtitleScale,subtitleScale,1);
        font.drawRegionTitle(gui,subtitle,-font.width(subtitle)/2f,0,alpha << 24 | 0xe0d2b8);
        pose.popPose();
    }
}
