package com.towerofentropy.qa;

import com.mojang.logging.LogUtils;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.WorldPresetTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class BiomeCheck {
    private static final String MODE = System.getProperty("toe.biome.mode");
    private static final long SEED = Long.getLong("toe.biome.seed", 42);
    private static final boolean LONG = Boolean.getBoolean("toe.biome.long");
    private static final List<Double> FRAMES = new ArrayList<>();
    private static final List<String> PRIMARY = List.of("dark_forest", "forest", "flower_forest", "birch_forest",
            "old_growth_birch_forest", "cherry_grove", "taiga", "plains", "swamp", "stony_shore");
    private static final List<String> EXTRA = List.of("snowy_taiga", "meadow", "mangrove_swamp", "jungle", "savanna",
            "old_growth_pine_taiga", "desert", "badlands", "river", "mushroom_fields");
    private static final int WARM = LONG ? 600 : 120;
    private static final int END = WARM + (LONG ? 1200 : 300);
    private static long lastFrame;
    private static boolean opening;
    private static long cpuAt;
    private static long samplingAt;
    private static int serverTickAt;
    private static int meshWait;
    private static int routeTicks;
    private static int routeReady;
    private static int ticks;
    private static int index;
    private static volatile View view;
    private static volatile boolean done;
    private static boolean pending;
    private static volatile Throwable failure;
    private static List<String> scenes;
    private record View(String name, BlockPos anchor, double y, float yaw, float pitch) {}

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent e) {
        if (MODE == null || e.phase != TickEvent.Phase.END || view == null || ticks < WARM || ticks >= END) return;
        long now = System.nanoTime();
        if (lastFrame != 0) FRAMES.add((now - lastFrame) / 1_000_000.0);
        lastFrame = now;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (MODE == null || e.phase != TickEvent.Phase.END) return;
        if (failure != null) throw new IllegalStateException("W005 QA failed", failure);
        var mc = Minecraft.getInstance();
        if (!opening && mc.getOverlay() == null && mc.screen instanceof TitleScreen) {
            opening = true;
            if (ModList.get().isLoaded("distanthorizons") || !ModList.get().isLoaded("oculus")
                    || !ModList.get().isLoaded("embeddium") || !ModList.get().isLoaded("polymesh")) {
                throw new IllegalStateException("Unexpected development stack");
            }
            if (mc.getResourceManager().getResource(id("models/item/sapphire_lantern_cap.json")).isEmpty()) {
                throw new IllegalStateException("Missing W005 model");
            }
            if (MODE.equals("menu")) {
                finish(mc);
                return;
            }
            mc.options.pauseOnLostFocus = false;
            mc.options.hideGui = true;
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            String preset = switch (MODE) {
                case "vanilla" -> "vanilla_control";
                case "w001" -> "world_expansion_refined";
                case "w003" -> "tree_foundation";
                case "w004" -> "flora_geology";
                default -> "biomes_reforged";
            };
            var key = MODE.equals("normal") ? WorldPresets.NORMAL : ResourceKey.create(Registries.WORLD_PRESET, id(preset));
            var rules = new GameRules();
            rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, null);
            var settings = new LevelSettings("W005 QA", GameType.CREATIVE, false, Difficulty.PEACEFUL,
                    true, rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("w005-qa", settings, new WorldOptions(SEED, true, false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(key).createWorldDimensions());
            scenes = MODE.equals("showcase") ? (SEED == 42 ? PRIMARY : EXTRA)
                    : MODE.equals("normal") ? List.of("dark_forest")
                    : List.of("dark_forest", "stony_shore");
            var selected = System.getProperty("toe.biome.scenes", "");
            if (!selected.isBlank()) scenes = List.of(selected.split(","));
            return;
        }
        if (mc.player == null || mc.screen != null || mc.getSingleplayerServer() == null) return;
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        if (!pending) {
            pending = true;
            String name = scenes.get(index);
            server.execute(() -> {
                try {
                    var player = server.getPlayerList().getPlayer(uuid);
                    var level = server.overworld();
                    if (index == 0) initialize(level, player.createCommandSourceStack().withPermission(2));
                    String biomeName = name.replaceFirst("_(ground|travel)$", "");
                    var key = ResourceKey.create(Registries.BIOME, biomeName.startsWith("w006_")
                            ? id(biomeName.substring(5)) : ResourceLocation.withDefaultNamespace(biomeName));
                    var found = level.findClosestBiome3d(biome -> biome.is(key), level.getSharedSpawnPos(), 7000, 32, 32);
                    if (found == null && MODE.equals("showcase")) {
                        LogUtils.getLogger().info("TOE_BIOME NOT_FOUND seed={} biome={}", SEED, name);
                        done = true;
                        return;
                    }
                    if (found == null) throw new IllegalStateException("Missing benchmark biome " + name);
                    var pos = found.getFirst();
                    var chunkPos = new net.minecraft.world.level.ChunkPos(pos);
                    boolean loaded = level.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z) != null;
                    long before = System.nanoTime();
                    int y = level.getChunkAt(pos).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            pos.getX() & 15, pos.getZ() & 15) + 1;
                    LogUtils.getLogger().info("TOE_BIOME SERVER_CHUNK seed={} view={} loaded={} elapsedMs={}",
                            SEED, name, loaded, (System.nanoTime() - before) / 1e6);
                    var anchor = new BlockPos(pos.getX(), y, pos.getZ());
                    LogUtils.getLogger().info("TOE_BIOME SITE seed={} name={} x={} z={} surface={} panorama={}",
                            SEED, name, pos.getX(), pos.getZ(), y, y + 18);
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                    double cameraY = name.endsWith("_ground") ? y + 1.2 : name.endsWith("_travel") ? y + 52 : y + 18;
                    float yaw = name.endsWith("_travel") ? -90 : 135;
                    float pitch = name.endsWith("_ground") ? 12 : 38;
                    player.teleportTo(level, pos.getX() + 0.5, cameraY, pos.getZ() + 0.5, yaw, pitch);
                    view = new View(name, anchor, cameraY, yaw, pitch);
                } catch (Throwable ex) {
                    failure = ex;
                }
            });
        }
        if (done && view == null) {
            advance(mc);
            return;
        }
        var target = view;
        if (target == null) return;
        boolean traveling = target.name().endsWith("_travel");
        if (ticks == 0 && (Math.abs(mc.player.getX() - target.anchor().getX() - 0.5) > 1
                || Math.abs(mc.player.getZ() - target.anchor().getZ() - 0.5) > 1)) return;
        mc.player.getAbilities().flying = true;
        mc.player.setDeltaMovement(Vec3.ZERO);
        double distance = traveling ? 1.35 * Math.max(0, Math.min(ticks, END) - WARM) : 0;
        double x = target.anchor().getX() + 0.5 + distance;
        double z = target.anchor().getZ() + 0.5;
        mc.player.setPos(x, target.y(), z);
        if (traveling && ticks >= WARM && ticks < END) {
            routeTicks++;
            if (mc.level.hasChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) routeReady++;
        }
        mc.player.setXRot(target.pitch());
        mc.player.xRotO = target.pitch();
        mc.player.setYRot(target.yaw());
        mc.player.yRotO = target.yaw();
        boolean showcase = MODE.equals("showcase");
        if (showcase && ticks == 0 && meshWait++ < 260) {
            int cx = target.anchor().getX() >> 4, cz = target.anchor().getZ() >> 4;
            if (!mc.level.hasChunk(cx, cz) || !mc.level.hasChunk(cx - 2, cz - 2)
                    || !mc.level.hasChunk(cx + 2, cz + 2) || mc.levelRenderer.countRenderedChunks() < 4) return;
        }
        ++ticks;
        if (showcase && ticks == 140) capture(mc, target.name() + "-day");
        if (showcase && ticks == 160) {
            server.execute(() -> server.overworld().setDayTime(18000));
            view = new View(target.name(), target.anchor(), target.anchor().getY() + 1.2, 135, 10);
        }
        if (showcase && ticks == 230) capture(mc, target.name() + "-night");
        if (showcase && ticks == 245) {
            server.execute(() -> server.overworld().setDayTime(6000));
            view = new View(target.name(), target.anchor(), target.anchor().getY() + 2, 135, 12);
        }
        if (showcase && ticks == 300) capture(mc, target.name() + "-ground");
        if (traveling && ticks == WARM - 5) server.execute(() -> {
            try {
                audit(server.overworld(), target);
            } catch (Throwable ex) {
                failure = ex;
            }
        });
        if (!showcase && ticks == WARM) {
            cpuAt = cpuTime();
            samplingAt = System.nanoTime();
            serverTickAt = server.getTickCount();
            LogUtils.getLogger().info("TOE_BIOME MEASURE {} {}", MODE, target.name());
        }
        if (!showcase && ticks == END) {
            report(mc, target.name(), server.getAverageTickTime(), server.getTickCount() - serverTickAt);
            capture(mc, target.name());
            if (traveling) LogUtils.getLogger().info("TOE_BIOME TRAVEL {} {} distance={} ready={}/{}",
                    MODE, target.name(), distance, routeReady, routeTicks);
        }
        if (ticks == (showcase ? 301 : END + 1)) server.execute(() -> {
            try {
                if (!traveling) audit(server.overworld(), target);
                done = true;
            } catch (Throwable ex) {
                failure = ex;
            }
        });
        if (done) advance(mc);
    }

    private static void advance(Minecraft mc) {
        if (++index == scenes.size()) {
            finish(mc);
            return;
        }
        done = false;
        view = null;
        pending = false;
        ticks = 0;
        meshWait = 0;
        routeTicks = 0;
        routeReady = 0;
        lastFrame = 0;
        FRAMES.clear();
    }

    private static void initialize(ServerLevel level, net.minecraft.commands.CommandSourceStack source) throws Exception {
        var presets = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .getTag(WorldPresetTags.NORMAL).orElseThrow();
        for (String preset : List.of("world_expansion", "world_expansion_refined", "tree_foundation",
                "flora_geology", "biomes_reforged")) {
            var key = ResourceKey.create(Registries.WORLD_PRESET, id(preset));
            if (presets.stream().noneMatch(holder -> holder.is(key))) throw new IllegalStateException("Missing " + preset);
        }
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, level.getServer());
        level.setDayTime(6000);
        level.setWeatherParameters(0, 6000, false, false);
        if (MODE.equals("w005")) {
            int catalog = level.getServer().getCommands().getDispatcher().execute("toe_biome_gallery", source);
            int gallery = level.getServer().getCommands().getDispatcher().execute("toe_biome_gallery sample dark_forest",
                    source.withPosition(new Vec3(source.getPosition().x, 240, source.getPosition().z)));
            if (catalog < 40 || gallery < 3) throw new IllegalStateException("Gallery catalogue=" + catalog + " sample=" + gallery);
            LogUtils.getLogger().info("TOE_BIOME GALLERY profiles={} placed={}", catalog, gallery);
            verifyLeafLoot(level);
        }
    }

    private static void verifyLeafLoot(ServerLevel level) {
        var pos = level.getSharedSpawnPos().atY(282);
        var nearby = pos.east();
        var blocks = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        var leaf = blocks.get(id("pearl_leaves")).defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE, 1);
        var birch = net.minecraft.world.level.block.Blocks.BIRCH_LOG.defaultBlockState();
        level.setBlockAndUpdate(nearby, birch);
        var sapling = net.minecraft.world.item.Items.BIRCH_SAPLING;
        boolean found = false;
        for (int i = 0; i < 256 && !found; i++) {
            found = net.minecraft.world.level.block.Block.getDrops(leaf, level, pos, null)
                    .stream().anyMatch(item -> item.is(sapling));
        }
        level.removeBlock(nearby, false);
        if (!found) throw new IllegalStateException("W005 leaf loot did not recover a birch sapling");
        LogUtils.getLogger().info("TOE_BIOME LOOT birch_sapling=true");
    }

    private static void audit(ServerLevel level, View view) {
        var center = new net.minecraft.world.level.ChunkPos(view.anchor());
        Map<String, Long> leaves = new TreeMap<>(), details = new TreeMap<>();
        int chunks = 0, structures = 0;
        for (int dz = -5; dz <= 5; dz++) for (int dx = -5; dx <= 5; dx++) {
            var chunk = level.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
            if (chunk == null) continue;
            chunks++;
            if (!chunk.getAllReferences().isEmpty()) structures++;
            for (var section : chunk.getSections()) {
                if (section.hasOnlyAir()) continue;
                section.getStates().count((state, count) -> {
                    var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    if (state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) {
                        leaves.merge(key.toString(), (long) count, Long::sum);
                    } else if (key.getNamespace().equals("towerofentropy")) {
                        details.merge(key.getPath(), (long) count, Long::sum);
                    }
                });
            }
        }
        var vanilla = leaves.keySet().stream().anyMatch(key -> key.startsWith("minecraft:"));
        if ((List.of("normal", "legacy", "w003", "w004", "w005", "showcase").contains(MODE)) && vanilla) {
            throw new IllegalStateException("Vanilla leaves in W005 " + view.name() + ": " + leaves);
        }
        if ((MODE.equals("vanilla") || MODE.equals("w001")) && leaves.keySet().stream()
                .anyMatch(key -> key.startsWith("towerofentropy:"))) {
            throw new IllegalStateException("Color Lock leaked into " + MODE);
        }
        if ((MODE.equals("vanilla") || MODE.equals("w001") || MODE.equals("w003")) && !details.isEmpty()) {
            throw new IllegalStateException("Decorative features leaked into " + MODE);
        }
        if (MODE.equals("normal")) {
            String exposedPlant = switch (view.name()) {
                case "desert" -> "suncrest";
                case "snowy_slopes" -> "rime_bloom";
                default -> null;
            };
            if (exposedPlant != null && !details.containsKey(exposedPlant)) {
                throw new IllegalStateException("Missing exposed-terrain flora in " + view.name() + ": " + details);
            }
            if (exposedPlant == null && (leaves.isEmpty() || details.isEmpty())) {
                throw new IllegalStateException("Default world did not generate both colored trees and flora");
            }
        }
        if (MODE.equals("w004") && details.containsKey("sapphire_lantern_cap")) {
            throw new IllegalStateException("W005 lantern cap leaked into W004");
        }
        LogUtils.getLogger().info("TOE_BIOME AUDIT {} seed={} view={} chunks={} structures={} leaves={} detail={}",
                MODE, SEED, view.name(), chunks, structures, leaves, details);
    }

    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath("towerofentropy", name); }

    private static void capture(Minecraft mc, String name) {
        Screenshot.grab(new File("."), name + ".png", mc.getMainRenderTarget(), ignored -> {});
    }

    private static void report(Minecraft mc, String name, float mspt, int serverTicks) {
        FRAMES.sort(Double::compare);
        int n = FRAMES.size();
        double mean = FRAMES.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
        var process = new oshi.SystemInfo().getOperatingSystem().getProcess(Math.toIntExact(ProcessHandle.current().pid()));
        var runtime = Runtime.getRuntime();
        LogUtils.getLogger().info("TOE_BIOME RESULT {} {} framebuffer={}x{} frames={} fps={} low1={} low01={} meanMs={} p95={} p99={} heapMiB={} rssMiB={} mspt={} cpuProcessPct={} seconds={} tps={} hitches50={}",
                MODE, name, mc.getWindow().getWidth(), mc.getWindow().getHeight(), n, 1000 / mean, tail(0.01),
                n >= 1000 ? tail(0.001) : Double.NaN, mean, FRAMES.get((int) Math.ceil(n * 0.95) - 1),
                FRAMES.get((int) Math.ceil(n * 0.99) - 1), (runtime.totalMemory() - runtime.freeMemory()) / 1048576,
                process.getResidentSetSize() / 1048576, mspt,
                100.0 * (cpuTime() - cpuAt) / (System.nanoTime() - samplingAt),
                (System.nanoTime() - samplingAt) / 1e9, serverTicks * 1e9 / (System.nanoTime() - samplingAt),
                FRAMES.stream().filter(frame -> frame > 50).count());
    }

    private static long cpuTime() {
        return ProcessHandle.current().info().totalCpuDuration().map(java.time.Duration::toNanos).orElse(0L);
    }

    private static double tail(double percentage) {
        int n = FRAMES.size();
        return 1000 / FRAMES.subList(n - (int) Math.ceil(n * percentage), n)
                .stream().mapToDouble(Double::doubleValue).average().orElseThrow();
    }

    private static void finish(Minecraft mc) {
        LogUtils.getLogger().info("TOE_BIOME PASS {} seed={}", MODE, SEED);
        mc.stop();
    }
}
