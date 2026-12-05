package com.towerofentropy.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.towerofentropy.rpg.MobVariants.Palette;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class RegionalMobTextures {
    private static final LinkedHashMap<UUID, Palette> MOBS = new LinkedHashMap<>(64, .75f, true);
    private record Key(ResourceLocation texture, Palette palette) {}
    private static final HashMap<Key, ResourceLocation> TEXTURES = new HashMap<>();

    private RegionalMobTextures() {}

    public static void accept(UUID mob, Palette palette) {
        if (palette == Palette.ORIGINAL) return;
        MOBS.put(mob, palette);
        if (MOBS.size() > 4096) MOBS.remove(MOBS.keySet().iterator().next());
    }

    public static ResourceLocation texture(ResourceLocation original, LivingEntity entity) {
        Palette palette = MOBS.get(entity.getUUID());
        if (palette == null || !original.getNamespace().equals("minecraft")) return original;
        var key = new Key(original, palette);
        var existing = TEXTURES.get(key);
        if (existing != null) return existing;
        if (TEXTURES.size() >= 256) return original;
        var minecraft = Minecraft.getInstance();
        var resource = minecraft.getResourceManager().getResource(original);
        if (resource.isEmpty() || !resource.get().sourcePackId().equals("vanilla")) return original;
        try (var input = resource.get().open()) {
            NativeImage pixels = NativeImage.read(input);
            String path = original.getPath();
            boolean enderman = path.endsWith("/enderman.png");
            boolean motifs = path.contains("/zombie") || path.contains("/skeleton") || path.contains("/spider")
                    || path.contains("/creeper") || path.contains("/enderman");
            for (int y = 0; y < pixels.getHeight(); y++) {
                for (int x = 0; x < pixels.getWidth(); x++) {
                    int color = pixels.getPixelRGBA(x, y);
                    if ((color >>> 24) == 0) continue;
                    int red = color & 255, green = (color >>> 8) & 255, blue = (color >>> 16) & 255;
                    int luminance = (red * 3 + green * 6 + blue) / 10;
                    red = tint(red, luminance, (palette.color >>> 16) & 255);
                    green = tint(green, luminance, (palette.color >>> 8) & 255);
                    blue = tint(blue, luminance, palette.color & 255);
                    int u = x * 64 / pixels.getWidth(), v = y * 32 / pixels.getHeight();
                    int detail = enderman ? endermanDetail(palette, u, v)
                            : motifs ? regionalDetail(palette, u, v * 2, luminance) : -1;
                    if (detail >= 0) {
                        red = (red + 2 * (detail >> 16 & 255)) / 3;
                        green = (green + 2 * (detail >> 8 & 255)) / 3;
                        blue = (blue + 2 * (detail & 255)) / 3;
                    }
                    pixels.setPixelRGBA(x, y, (color & 0xff000000) | (blue << 16) | (green << 8) | red);
                }
            }
            var result = minecraft.getTextureManager().register("tower_regional_mob", new DynamicTexture(pixels));
            TEXTURES.put(key, result);
            return result;
        } catch (IOException invalid) {
            TEXTURES.put(key, original);
            return original;
        }
    }

    private static int tint(int channel, int luminance, int pigment) {
        int regional = Math.min(255, luminance * pigment / 112);
        return (channel + 3 * regional) / 4;
    }

    private static int endermanDetail(Palette palette, int u, int v) {
        int grain = (u * 17 + v * 7 + u * v * 3) & 15;
        return switch (palette) {
            case ICE -> (v < 3 || ((u + v / 2) & 7) < 2) ? 0xa5dbef : 0x305e7b;
            case ASH -> ((u + 2 * v) & 15) < 2 ? 0xe57d47 : 0x473731;
            case ARID -> (v % 6 <= 1) ? 0xd09a63 : 0x654734;
            case FOREST, WETLAND -> grain < 5 && (u + v) % 7 < 4 ? 0x91a258 : 0x34492e;
            case CORRUPTED -> ((u ^ (v * 3)) & 7) <= 1 ? 0x49b9ab : 0x27334b;
            case CRYSTAL -> (u * 2 + v) % 11 < 3 ? 0xb991ec : 0x47406e;
            case SHADOW -> ((u + 3 * v) & 15) < 2 ? 0x546eab : 0x222c48;
            case FUNGAL -> grain < 4 ? 0xb283cf : 0x5b3548;
            case CRIMSON -> (u + 2 * v) % 12 < 3 ? 0xd15556 : 0x572e36;
            case COAST -> (v % 7 == 1 || grain == 0) ? 0x71b6b1 : 0x314858;
            default -> -1;
        };
    }

    private static int regionalDetail(Palette palette, int x, int y, int luminance) {
        if (luminance < 28) return -1;
        int grain = (x * 31 + y * 73 + x * y * 11) & 63;
        int fleck = ((x / 2) * 17 + (y / 2) * 31 + (x / 2) * (y / 2) * 13) & 31;
        return switch (palette) {
            case ICE -> luminance > 100 && (grain < 15 || ((x + y * 2) % 13 == 0)) ? 0xcceaf2 : -1;
            case FUNGAL -> fleck < 5 ? (grain < 30 ? 0xbb6780 : 0x79518a) : -1;
            case WETLAND, FOREST -> fleck < 7 && (y % 8) > 2 ? 0x5d713c : -1;
            case CRYSTAL -> ((2 * x - y) & 15) < 2 && fleck < 17 ? 0x85cfe0 : -1;
            case CORRUPTED -> grain < 15 && ((x + 3 * y) & 7) < 5 ? 0x54bdb3 : -1;
            case ASH -> fleck < 6 && grain < 26 ? 0xbd603b : -1;
            case ARID -> luminance > 75 && grain < 10 ? 0xd3bc90 : -1;
            case SHADOW -> fleck < 4 ? 0x4e4269 : -1;
            case CRIMSON -> fleck < 6 ? 0x9e323d : -1;
            case COAST -> grain < 11 && y % 8 > 3 ? 0x5c8a82 : -1;
            default -> -1;
        };
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        MOBS.clear();
    }

    @Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Reload {
        @SubscribeEvent
        public static void register(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) resources -> {
                var manager = Minecraft.getInstance().getTextureManager();
                TEXTURES.forEach((key, value) -> {
                    if (!key.texture().equals(value)) manager.release(value);
                });
                TEXTURES.clear();
            });
        }
    }
}
