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

    public static void structureTitle(String translationKey) {
        if (translationKey == null || !I18n.exists(translationKey) || !HudConfig.REGION_TITLES.get()) return;
        TopNotices.enqueue(new TopNotices.Notice(
                TopNotices.Kind.REGION,
                Component.translatable(translationKey),
                null,
                DURATION,
                0xFFEAD2,
                0xE0D2B8,
                1.75f,
                1.25f,
                null));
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
        var pos = mc.player.blockPosition();
        boolean isDungeon = level.getBiome(pos).unwrapKey()
                .map(b -> b.location().getNamespace().equals("towerofentropy")
                        && b.location().getPath().startsWith("dungeon_"))
                .orElse(false);
        // Hide biome titles while underground in caves (ignore tree canopies with MOTION_BLOCKING_NO_LEAVES).
        if (!isDungeon && !level.canSeeSky(pos)) {
            int surfaceY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    pos.getX(), pos.getZ());
            if (surfaceY - pos.getY() >= com.towerofentropy.rpg.RpgConfig.CAVE_DEPTH.get()) {
                return;
            }
        }
        String key = level.getBiome(pos).unwrapKey().map(biome -> {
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
            cooldown = 200;
            Component title = Component.translatable(key);
            Component subtitle = null;
            if (minimum > 0 && level.dimension().location().equals(rangeDimension)) {
                String range = minimum == maximum ? Integer.toString(minimum) : minimum + "-" + maximum;
                subtitle = Component.translatable("toe.rpg.region_level", range);
            }
            TopNotices.enqueue(new TopNotices.Notice(
                    TopNotices.Kind.REGION,
                    title,
                    subtitle,
                    DURATION,
                    0xFFEAD2,
                    0xE0D2B8,
                    1.85f,
                    1.35f,
                    null));
        }
    }

    static void render(ForgeGui forge, GuiGraphics gui, float partialTick, int width, int height) {
        TopNotices.render(forge, gui, partialTick, width, height);
    }
}
