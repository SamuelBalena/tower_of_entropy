package com.towerofentropy.worldqa;

import com.mojang.logging.LogUtils;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import oshi.SystemInfo;

@Mod("towerofentropy")
@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class TerrainGallery {
    private static final Logger LOG = LogUtils.getLogger();
    private static final ResourceKey<WorldPreset> EXPANSION = ResourceKey.create(Registries.WORLD_PRESET,
            ResourceLocation.fromNamespaceAndPath("towerofentropy", "world_expansion"));
    private static final ResourceKey<WorldPreset> REFINED = ResourceKey.create(Registries.WORLD_PRESET,
            ResourceLocation.fromNamespaceAndPath("towerofentropy", "world_expansion_refined"));
    private static final boolean REFINEMENT = Boolean.getBoolean("toe.world.refined");
    private static final long[] SEEDS = {42L, 123456789L, -8675309L};
    private static final int TRIAL = Integer.getInteger("toe.world.trial", 0);
    private static final int CAPTURE_TICKS = Integer.getInteger("toe.world.captureTicks", 75);
    private static final boolean SKIP_TERRAIN_AUDIT = Boolean.getBoolean("toe.world.skipTerrainAudit");
    private static final boolean REOPEN = Boolean.getBoolean("toe.world.reopen");
    private static final boolean HORIZON_PANORAMA = Boolean.getBoolean("toe.world.horizonPanorama");
    private static final List<Double> FRAME_MS = new ArrayList<>();
    private static final com.sun.management.OperatingSystemMXBean CPU =
            (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
    private static final SystemInfo SYSTEM = new SystemInfo();

    private record Point(int x, int z, int cameraY) {}
    private record Viewpoints(Point peak, Point shore) {}

    private static int titleTicks, ticks, viewpoint, traverseTicks = -1, traverseReady;
    private static Viewpoints views;
    private static boolean opening, moving, finished;
    private static long start, initialCpu, lastFrame, flightStart;
    private static long phaseStart, phaseCpuStart;
    private static volatile Point destination;
    private static volatile RuntimeException failure;
    private static double loadedMs, flightMs;

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (finished) return;
        if (failure != null) throw failure;
        if (opening && milliseconds(start) > 240_000) {
            throw new IllegalStateException("World generation QA timed out in " + id());
        }
        if (!opening && mc.screen instanceof TitleScreen && mc.getOverlay() == null && ++titleTicks >= 25) {
            open(mc);
        }
        if (!opening || mc.player == null || mc.level == null || mc.screen != null || mc.getSingleplayerServer() == null) return;
        if (traverseTicks >= 0) {
            traverse(mc);
            return;
        }
        ++ticks;
        if (ticks == 1 && viewpoint == 0 && !moving && destination == null) {
            loadedMs = milliseconds(start);
            var server = mc.getSingleplayerServer();
            var playerId = mc.player.getUUID();
            LOG.info("TOE_WORLD_START id={} loadedMs={} cpuMs={} framebuffer={}x{} fullscreen={} render={} simulation={} graphics={} fov={}",
                    id(), loadedMs, (CPU.getProcessCpuTime() - initialCpu) / 1e6, mc.getWindow().getWidth(),
                    mc.getWindow().getHeight(), GLFW.glfwGetWindowMonitor(mc.getWindow().getWindow()) != 0,
                    mc.options.renderDistance().get(), mc.options.simulationDistance().get(),
                    mc.options.graphicsMode().get(), mc.options.fov().get());
            net.minecraft.Util.backgroundExecutor().execute(() -> {
                try {
                    if (SKIP_TERRAIN_AUDIT) {
                        prepareViews(readViewpoints());
                    } else {
                        sampleTerrain(server.overworld());
                    }
                } catch (RuntimeException exception) {
                    failure = exception;
                }
            });
        }
        if (destination == null) return;
        if (!moving) {
            move(mc, destination);
            return;
        }
        if (Math.abs(mc.player.getX() - (destination.x() + 0.5)) > 1.0
                || Math.abs(mc.player.getZ() - (destination.z() + 0.5)) > 1.0) return;
        mc.player.getAbilities().flying = true;
        mc.player.setDeltaMovement(Vec3.ZERO);
        mc.player.setPos(destination.x() + 0.5, destination.cameraY(), destination.z() + 0.5);
        boolean panoramic = TRIAL >= SEEDS.length * 2;
        float pitch = panoramic ? (viewpoint == 0 ? 37.0F : 28.0F) : 33.0F;
        if (HORIZON_PANORAMA) pitch = viewpoint == 0 ? 12.0F : 8.0F;
        mc.player.setXRot(flightMs > 0.0 && ticks > CAPTURE_TICKS ? 74.0F : pitch);
        mc.player.setYRot(panoramic ? (viewpoint == 0 ? -65.0F : -90.0F) : -120.0F);
        if (flightMs == 0.0 && hasViewChunks(mc, destination)) {
            flightMs = milliseconds(flightStart);
            ticks = 0;
            if (panoramic && !HORIZON_PANORAMA) mc.levelRenderer.allChanged();
        }
        if (flightMs == 0.0 || ticks < CAPTURE_TICKS) return;
        String name = capturePrefix() + "-" + (viewpoint == 0 ? "highlands" : "waterside");
        if (ticks == CAPTURE_TICKS) {
            Screenshot.grab(new File("."), name + ".png", mc.getMainRenderTarget(), ignored -> {});
            report(mc);
        }
        if (ticks < CAPTURE_TICKS + 15) return;
        Screenshot.grab(new File("."), name + "-detail.png", mc.getMainRenderTarget(), ignored -> {});
        LOG.info("TOE_WORLD_CAPTURE id={} view={} position={} pitch={} renderedChunks={}", id(), viewpoint,
                mc.gameRenderer.getMainCamera().getPosition(), mc.gameRenderer.getMainCamera().getXRot(),
                mc.levelRenderer.countRenderedChunks());
        if (++viewpoint == 1) {
            destination = views.shore();
            moving = false;
        } else if (TRIAL >= SEEDS.length * 2) {
            beginTraverse(mc);
        } else {
            finish(mc);
        }
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !moving) return;
        long now = System.nanoTime();
        if (lastFrame != 0L) FRAME_MS.add((now - lastFrame) / 1e6);
        lastFrame = now;
    }

    private static void open(Minecraft mc) {
        opening = true;
        mc.options.pauseOnLostFocus = false;
        mc.options.enableVsync().set(false);
        mc.options.framerateLimit().set(260);
        mc.options.hideGui = true;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (mc.getWindow().isFullscreen()) mc.getWindow().toggleFullScreen();
        mc.getWindow().setWindowed(1280, 720);
        var key = REFINEMENT ? REFINED : experimental() ? EXPANSION : WorldPresets.NORMAL;
        var settings = new LevelSettings(id(), GameType.CREATIVE, false, Difficulty.NORMAL, true,
                new GameRules(), WorldDataConfiguration.DEFAULT);
        start = System.nanoTime();
        initialCpu = CPU.getProcessCpuTime();
        if (REOPEN) {
            mc.createWorldOpenFlows().loadLevel(mc.screen, id());
            return;
        }
        mc.createWorldOpenFlows().createFreshLevel(id(), settings, new WorldOptions(seed(), true, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(key).createWorldDimensions());
    }

    private static void sampleTerrain(ServerLevel level) {
        var presets = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getTag(WorldPresetTags.NORMAL).orElseThrow();
        if (presets.stream().noneMatch(holder -> holder.is(EXPANSION))
                || presets.stream().noneMatch(holder -> holder.is(WorldPresets.NORMAL))
                || (REFINEMENT && presets.stream().noneMatch(holder -> holder.is(REFINED)))) {
            throw new IllegalStateException("Expected the QA world presets in the world menu tag");
        }
        if (!(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator)) {
            throw new IllegalStateException("Expected the vanilla noise chunk generator");
        }
        String settings = generator.generatorSettings().unwrapKey().orElseThrow().location().toString();
        String expectedSettings = REFINEMENT ? "towerofentropy:world_expansion_refined"
                : experimental() ? "towerofentropy:world_expansion" : "minecraft:overworld";
        if (!settings.equals(expectedSettings) || generator.getMinY() != -64
                || generator.getGenDepth() != 384 || generator.getSeaLevel() != 63) {
            throw new IllegalStateException("Unexpected noise settings " + settings);
        }
        RandomState random = level.getChunkSource().randomState();
        RandomState replay = RandomState.create(generator.generatorSettings().value(),
                level.registryAccess().registryOrThrow(Registries.NOISE).asLookup(), seed());
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, ocean = 0, flat = 0, count = 0;
        int maximumStep = 0, maximumBorderStep = 0;
        long signature = 1;
        Point peak = new Point(0, 0, 95), shore = peak;
        int shoreScore = Integer.MAX_VALUE;
        long begin = System.nanoTime();
        for (int z = -2048; z <= 2048; z += 128) {
            for (int x = -2048; x <= 2048; x += 128) {
                int height = height(generator, level, random, x, z);
                if (height > high) peak = point(x, z, height);
                high = Math.max(high, height);
                low = Math.min(low, height);
                if (height < generator.getSeaLevel()) ocean++;
                if (height >= generator.getSeaLevel() && height <= 78) flat++;
                int shoreHeight = height(generator, level, random, x + 64, z);
                int score = Math.abs(height - 64) * 2 + Math.abs(shoreHeight - 60);
                if (shoreHeight < 63 && height >= 63 && score < shoreScore) {
                    shoreScore = score;
                    shore = point(x, z, height);
                }
                signature = signature * 31 + height;
                ++count;
                if ((count % 13) == 0 && height != height(generator, level, replay, x, z)) {
                    throw new IllegalStateException("Seed replay mismatch at " + x + "," + z);
                }
            }
        }
        var view = matchedViewpoints(peak, shore);
        for (int z = view.peak().z() - 16; z < view.peak().z() + 16; z++) {
            int previous = height(generator, level, random, view.peak().x() - 17, z);
            for (int x = view.peak().x() - 16; x <= view.peak().x() + 16; x++) {
                int next = height(generator, level, random, x, z);
                int step = Math.abs(next - previous);
                maximumStep = Math.max(maximumStep, step);
                if (Math.floorMod(x, 16) == 0) maximumBorderStep = Math.max(maximumBorderStep, step);
                previous = next;
            }
        }
        LOG.info("TOE_WORLD_TERRAIN id={} settings={} columns={} low={} high={} ocean={} lowLand={} borderStep={} step={} samplingMs={} digest={} replay=OK",
                id(), settings, count, low, high, ocean, flat, maximumBorderStep, maximumStep, milliseconds(begin), signature);
        prepareViews(view);
    }

    private static void prepareViews(Viewpoints view) {
        if (TRIAL >= SEEDS.length * 2) {
            Point summit = view.peak();
            view = new Viewpoints(new Point(summit.x() - 48, summit.z() - 23,
                    Math.min(312, summit.cameraY() + 12)), view.shore());
        }
        views = view;
        destination = view.peak();
    }

    private static Point point(int x, int z, int height) {
        return new Point(x, z, Math.min(305, Math.max(84, height + 23)));
    }

    private static Viewpoints matchedViewpoints(Point peak, Point shore) {
        if (!experimental()) return readViewpoints();
        try {
            if (TRIAL < SEEDS.length * 2) {
                Files.writeString(Path.of("viewpoints-" + seed() + ".csv"), "%d,%d,%d,%d,%d,%d%n".formatted(
                        peak.x(), peak.z(), peak.cameraY(), shore.x(), shore.z(), shore.cameraY()));
            }
            return new Viewpoints(peak, shore);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not save the matched camera positions", exception);
        }
    }

    private static Viewpoints readViewpoints() {
        try {
            String[] values = Files.readString(Path.of("viewpoints-" + seed() + ".csv")).trim().split(",");
            return new Viewpoints(
                    new Point(Integer.parseInt(values[0]), Integer.parseInt(values[1]), Integer.parseInt(values[2])),
                    new Point(Integer.parseInt(values[3]), Integer.parseInt(values[4]), Integer.parseInt(values[5])));
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not load the matched camera positions", exception);
        }
    }

    private static int height(NoiseBasedChunkGenerator generator, ServerLevel level, RandomState random, int x, int z) {
        return generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1;
    }

    private static void move(Minecraft mc, Point point) {
        moving = true;
        startFrameSample();
        flightMs = 0.0;
        flightStart = System.nanoTime();
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            ServerLevel level = server.overworld();
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
            level.setDayTime(1000);
            level.setWeatherParameters(6000, 0, false, false);
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(level, point.x() + 0.5, point.cameraY(), point.z() + 0.5, -120.0F, 33.0F);
        });
    }

    private static boolean hasViewChunks(Minecraft mc, Point point) {
        int x = Math.floorDiv(point.x(), 16), z = Math.floorDiv(point.z(), 16);
        return mc.level.hasChunk(x, z) && mc.level.hasChunk(x + 3, z) && mc.level.hasChunk(x - 3, z)
                && mc.level.hasChunk(x, z + 3) && mc.level.hasChunk(x, z - 3);
    }

    private static void beginTraverse(Minecraft mc) {
        traverseTicks = 0;
        moving = true;
        FRAME_MS.clear();
        lastFrame = 0L;
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        Point origin = views.shore();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(uuid);
            player.teleportTo(server.overworld(), origin.x() + 0.5, 220, origin.z() + 0.5, -90.0F, 47.0F);
        });
    }

    private static void traverse(Minecraft mc) {
        if (traverseTicks == 0 && mc.player.getY() < 215.0) return;
        Point origin = views.shore();
        ++traverseTicks;
        double x = origin.x() + 0.5 + 2.0 * traverseTicks;
        mc.player.getAbilities().flying = true;
        mc.player.setDeltaMovement(Vec3.ZERO);
        mc.player.setPos(x, 220, origin.z() + 0.5);
        mc.player.setYRot(-90.0F);
        mc.player.setXRot(47.0F);
        if (traverseTicks == 80) {
            startFrameSample();
        }
        if (traverseTicks > 80 && mc.level.hasChunk(Math.floorDiv((int)Math.floor(x), 16), Math.floorDiv(origin.z(), 16))) {
            ++traverseReady;
        }
        if (traverseTicks == 160) {
            Screenshot.grab(new File("."), capturePrefix() + "-flight.png", mc.getMainRenderTarget(), ignored -> {});
        }
        if (traverseTicks == 200) {
            var sample = FRAME_MS.stream().sorted().toList();
            double mean = sample.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
            LOG.info("TOE_WORLD_TRAVERSE id={} blocks=400 sampleBlocks=240 centerReadyTicks={}/120 frames={} fps={} p95Ms={} serverMspt={}",
                    id(), traverseReady, sample.size(), 1000 / mean, percentile(sample, 0.95),
                    mc.getSingleplayerServer().getAverageTickTime());
            reportFrametime("flight", sample, mean, mc);
            finish(mc);
        }
    }

    private static void finish(Minecraft mc) {
        moving = false;
        finished = true;
        mc.stop();
    }

    private static void report(Minecraft mc) {
        var sample = FRAME_MS.stream().sorted().toList();
        double average = sample.stream().mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
        double ram = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576.0;
        float mspt = mc.getSingleplayerServer().getAverageTickTime();
        LOG.info("TOE_WORLD_VIEW id={} view={} x={} y={} z={} pitch={} fiveChunksMs={} frames={} fps={} p95Ms={} serverMspt={} estimatedTps={} heapMiB={}",
                id(), viewpoint, destination.x(), destination.cameraY(), destination.z(), mc.gameRenderer.getMainCamera().getXRot(),
                flightMs, sample.size(), 1000 / average, percentile(sample, 0.95),
                mspt, Math.min(20.0, 1000.0 / mspt), ram);
        reportFrametime("view-" + viewpoint, sample, average, mc);
    }

    private static double percentile(List<Double> sample, double fraction) {
        return sample.isEmpty() ? Double.NaN : sample.get((int) Math.ceil(sample.size() * fraction) - 1);
    }

    private static void startFrameSample() {
        FRAME_MS.clear();
        lastFrame = 0L;
        phaseStart = System.nanoTime();
        phaseCpuStart = CPU.getProcessCpuTime();
    }

    private static void reportFrametime(String phase, List<Double> sample, double mean, Minecraft mc) {
        int count = (int) Math.ceil(sample.size() * 0.01);
        double slowestMean = sample.subList(sample.size() - count, sample.size()).stream()
                .mapToDouble(Double::doubleValue).average().orElse(Double.NaN);
        double cpuCores = (CPU.getProcessCpuTime() - phaseCpuStart) / (double) (System.nanoTime() - phaseStart);
        double heapMiB = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576.0;
        double tps = Math.min(20.0, 1000.0 / mc.getSingleplayerServer().getAverageTickTime());
        var process = SYSTEM.getOperatingSystem().getProcess(Math.toIntExact(ProcessHandle.current().pid()));
        double rssMiB = process == null ? Double.NaN : process.getResidentSetSize() / 1048576.0;
        LOG.info("TOE_WORLD_FRAMETIME id={} phase={} meanMs={} p99Ms={} onePercentLowFps={} cpuCores={} heapMiB={} rssMiB={} estimatedTps={}",
                id(), phase, mean, percentile(sample, 0.99), 1000 / slowestMean, cpuCores, heapMiB, rssMiB, tps);
    }

    private static double milliseconds(long from) {
        return (System.nanoTime() - from) / 1e6;
    }

    private static boolean experimental() {
        return TRIAL % 2 == 0;
    }

    private static long seed() {
        return SEEDS[(TRIAL / 2) % SEEDS.length];
    }

    private static String capturePrefix() {
        return id() + (REOPEN ? "-reopened" : "");
    }

    private static String id() {
        if (REFINEMENT) return "refined-" + seed();
        String prefix = TRIAL >= SEEDS.length * 2 ? "replay-" : "";
        return prefix + (experimental() ? "expansion-" : "vanilla-") + seed();
    }
}
