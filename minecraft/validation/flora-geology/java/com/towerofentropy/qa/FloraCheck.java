package com.towerofentropy.qa;

import com.mojang.logging.LogUtils;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.WorldPresetTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class FloraCheck {
    private static final String MODE = System.getProperty("toe.floraQa.mode");
    private static final List<Double> FRAMES = new ArrayList<>();
    private static boolean opening;
    private static volatile int scene;
    private static int ticks;
    private static long frameStart;
    private static volatile boolean ready;
    private static BlockPos gallery;
    private record View(double x, double y, double z, float yaw, float pitch) {}
    private static volatile View view;
    private static volatile int auditedScene = -1;

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (MODE == null || event.phase != TickEvent.Phase.END || !ready || ticks < 120 || ticks >= 420) return;
        long now = System.nanoTime();
        if (frameStart != 0) FRAMES.add((now - frameStart) / 1_000_000.0);
        frameStart = now;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (MODE == null || event.phase != TickEvent.Phase.END) return;
        var game = Minecraft.getInstance();
        boolean natural = MODE.equals("baseline") || MODE.equals("candidate");
        if (!opening && game.getOverlay() == null && game.screen instanceof TitleScreen) {
            opening = true;
            if (ModList.get().isLoaded("distanthorizons") || !ModList.get().isLoaded("oculus")
                    || !ModList.get().isLoaded("embeddium") || !ModList.get().isLoaded("polymesh")) {
                throw new IllegalStateException("Unexpected graphics stack");
            }
            if (game.getResourceManager().getResource(id("models/block/azure_cap.json")).isEmpty()) {
                throw new IllegalStateException("Missing W004 client resources");
            }
            if (MODE.equals("menu")) {
                LogUtils.getLogger().info("TOE_FLORA PLAYABLE PASS");
                game.stop();
                return;
            }
            game.options.pauseOnLostFocus = false;
            game.options.hideGui = true;
            game.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            game.options.enableVsync().set(false);
            game.options.framerateLimit().set(260);
            var preset = natural ? ResourceKey.create(Registries.WORLD_PRESET,
                    id(MODE.equals("baseline") ? "tree_foundation" : "flora_geology")) : WorldPresets.FLAT;
            var settings = new LevelSettings("W004 QA", GameType.CREATIVE, false, Difficulty.PEACEFUL,
                    true, new GameRules(), WorldDataConfiguration.DEFAULT);
            game.createWorldOpenFlows().createFreshLevel("flora-qa", settings, new WorldOptions(42L, natural, false),
                    a -> a.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(preset).createWorldDimensions());
            return;
        }
        if (game.player == null || game.screen != null || game.getSingleplayerServer() == null) return;
        var server = game.getSingleplayerServer();
        var playerId = game.player.getUUID();
        if (++ticks == 10) server.execute(() -> setup(server.getPlayerList().getPlayer(playerId), natural));
        if (!ready) return;
        var target = view;
        if (Math.abs(game.player.getX() - target.x()) > 1 || Math.abs(game.player.getZ() - target.z()) > 1) {
            ticks--;
            return;
        }
        game.player.getAbilities().flying = true;
        game.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        game.player.setPos(target.x(), target.y(), target.z());
        game.player.setXRot(target.pitch());
        game.player.xRotO = target.pitch();
        game.player.setYRot(target.yaw());
        game.player.yRotO = target.yaw();
        String name = natural ? List.of("forest", "rocky", "forest-floor").get(scene) : "gallery";
        if (ticks == 120) LogUtils.getLogger().info("TOE_FLORA MEASURE {} {}", MODE, name);
        if (ticks == 320 || (!natural && ticks == 347)) {
            Screenshot.grab(new File("."), name + (ticks == 347 ? "-wind" : "") + ".png",
                    game.getMainRenderTarget(), ignored -> {});
        }

        if (ticks == 420) {
            report(name, game, server.getAverageTickTime());
            if (natural) server.execute(() -> {
                audit(server.getPlayerList().getPlayer(playerId));
                auditedScene = scene;
            });
            else server.execute(() -> {
                var player = server.getPlayerList().getPlayer(playerId);
                move(player, new View(gallery.getX() + 18, gallery.getY() + 5,
                        gallery.getZ() + 23, 110, 24));
            });
        }
        if (natural && ticks >= 420 && auditedScene == scene) {
            if (scene == 0 || scene == 1 && MODE.equals("candidate")) {
                ready = false;
                scene++;
                ticks = 0;
                frameStart = 0;
                FRAMES.clear();
            } else {
                finish(game);
            }
        }
        if (!natural && ticks == 480) Screenshot.grab(new File("."), "gallery-detail.png",
                game.getMainRenderTarget(), ignored -> {});
        if (!natural && ticks == 500) finish(game);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("towerofentropy", path);
    }

    private static void setup(ServerPlayer player, boolean natural) {
        ServerLevel level = player.serverLevel();
        var presets = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getTag(WorldPresetTags.NORMAL).orElseThrow();
        if (presets.stream().noneMatch(holder -> holder.is(ResourceKey.create(Registries.WORLD_PRESET, id("flora_geology"))))) {
            throw new IllegalStateException("Missing Flora and Geology preset in normal tag");
        }
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.setDayTime(6000);
        level.setWeatherParameters(0, 6000, false, false);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        if (!natural) {
            try {
                var source = player.createCommandSourceStack().withPermission(2);
                gallery = BlockPos.containing(source.getPosition()).offset(4, 5, 4);
                int count = level.getServer().getCommands().getDispatcher().execute("toe_flora_gallery", source);
                if (count != 34) throw new IllegalStateException("Incomplete gallery: " + count);
                for (int i = 0; i < 33; i++) {
                    var pos = gallery.offset(i % 4 * 5, 1, i / 4 * 5);
                    var state = level.getBlockState(pos);
                    if (!BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("towerofentropy")
                            || !state.canSurvive(level, pos)) {
                        throw new IllegalStateException("Missing or unsupported specimen " + i + " at " + pos);
                    }
                }
                LogUtils.getLogger().info("TOE_FLORA gallery specimens={}", count);
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException exception) {
                throw new IllegalStateException("Gallery command failed", exception);
            }
            move(player, new View(gallery.getX() + 8, gallery.getY() + 29, gallery.getZ() + 46, 180, 51));
        } else if (scene == 0) {
            move(player, new View(154.5, 100, 46.5, 135, 38));
        } else if (scene == 2) {
            move(player, new View(128.5, 74.5, 65.5, 90, 22));
        } else {
            var found = level.findClosestBiome3d(biome -> biome.is(Biomes.STONY_SHORE) || biome.is(Biomes.STONY_PEAKS)
                    || biome.is(Biomes.WINDSWEPT_GRAVELLY_HILLS), new BlockPos(768, 100, -768), 2304, 32, 32);
            if (found == null) throw new IllegalStateException("No rocky site near the reference");
            var site = found.getFirst();
            var chunk = level.getChunkAt(site);
            int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, site.getX() & 15, site.getZ() & 15) + 1;
            LogUtils.getLogger().info("TOE_FLORA rocky biome={} terrain={} surfaceY={}",
                    found.getSecond().unwrapKey(), site, y);
            move(player, new View(site.getX() + 0.5, y + 12, site.getZ() + 0.5, 135, 37));
        }
        LogUtils.getLogger().info("TOE_FLORA viewpoint {} {}", MODE, player.position());
        ready = true;
    }

    private static void move(ServerPlayer player, View destination) {
        player.teleportTo(player.serverLevel(), destination.x(), destination.y(), destination.z(),
                destination.yaw(), destination.pitch());
        view = destination;
    }

    private static void audit(ServerPlayer player) {
        var level = player.serverLevel();
        var center = player.chunkPosition();
        Map<String, Integer> counts = new TreeMap<>();
        int chunks = 0;
        for (int dz = -6; dz <= 6; dz++) {
            for (int dx = -6; dx <= 6; dx++) {
                var chunk = level.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
                if (chunk == null) continue;
                chunks++;
                for (var section : chunk.getSections()) {
                    if (section.hasOnlyAir()) continue;
                    section.getStates().count((state, count) -> {
                        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                        if (id.getNamespace().equals("towerofentropy")) counts.merge(id.getPath(), count, Integer::sum);
                    });
                }
            }
        }
        int foliage = counts.entrySet().stream().filter(e -> e.getKey().endsWith("_leaves")).mapToInt(Map.Entry::getValue).sum();
        counts.keySet().removeIf(name -> name.endsWith("_leaves"));
        if (foliage == 0 && scene == 0) throw new IllegalStateException("Missing W003 forest canopy");
        if (MODE.equals("baseline") && !counts.isEmpty() || MODE.equals("candidate") && counts.isEmpty()) {
            throw new IllegalStateException("Unexpected W004 distribution for " + MODE);
        }
        if (MODE.equals("candidate") && scene == 1 && !counts.containsKey("veilstone")) {
            throw new IllegalStateException("Missing rocky formations");
        }
        LogUtils.getLogger().info("TOE_FLORA audit {} scene={} chunks={} coloredLeaves={} decorations={}",
                MODE, scene, chunks, foliage, counts);
    }

    private static void report(String name, Minecraft game, float mspt) {
        FRAMES.sort(Double::compare);
        int n = FRAMES.size();
        double mean = FRAMES.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
        int slowTail = n - (int) Math.ceil(n * 0.01);
        double low = 1000 / FRAMES.subList(slowTail, n).stream().mapToDouble(Double::doubleValue).average().orElseThrow();
        var runtime = Runtime.getRuntime();
        double heap = (runtime.totalMemory() - runtime.freeMemory()) / 1048576.0;
        var process = new oshi.SystemInfo().getOperatingSystem().getProcess(Math.toIntExact(ProcessHandle.current().pid()));
        double rss = process == null ? Double.NaN : process.getResidentSetSize() / 1048576.0;
        LogUtils.getLogger().info("TOE_FLORA RESULT {} {} framebuffer={}x{} frames={} fps={} low={} meanMs={} p95={} p99={} heapMiB={} rssMiB={} mspt={}",
                MODE, name, game.getWindow().getWidth(), game.getWindow().getHeight(), n, 1000 / mean, low, mean,
                FRAMES.get((int) Math.ceil(n * 0.95) - 1), FRAMES.get((int) Math.ceil(n * 0.99) - 1), heap, rss, mspt);
    }

    private static void finish(Minecraft game) {
        LogUtils.getLogger().info("TOE_FLORA PASS {}", MODE);
        game.stop();
    }
}
