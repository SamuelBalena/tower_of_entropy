package com.towerofentropy.qa;

import com.mojang.logging.LogUtils;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.WorldPresetTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class TreeSkyCheck {
    private static final boolean COSMIC = Boolean.getBoolean("toe.treeSky.cosmic");
    private static final boolean NATURAL = Boolean.getBoolean("toe.treeSky.natural");
    private static final boolean CONTROL = Boolean.getBoolean("toe.treeSky.control");
    private static final boolean REOPEN = Boolean.getBoolean("toe.treeSky.reopen");
    private static final boolean GROUNDED_R3 = Boolean.getBoolean("toe.treeSky.groundedR3");
    private static final boolean GALLERY_BENCH = Boolean.getBoolean("toe.treeSky.galleryBench");
    private static final boolean MEASURE = NATURAL || GALLERY_BENCH;
    private static final long SEED = Long.getLong("toe.treeSky.seed", 42);
    private static final long[] TIMES = {23000, 6000, 12000, 13600, 18000, 18000, 18000, 6000};
    private static final String[] SCENES = {"dawn", "noon", "dusk", "early-night", "midnight", "zenith", "zenith-turn", "rain"};
    private static boolean opening;
    private static int ticks;
    private static int appliedPhase = -1;
    private static long openingAt;
    private static volatile boolean setup;
    private static final List<Double> FRAMES = new ArrayList<>();
    private static long lastFrame;
    private static BlockPos galleryAnchor;
    private static final String[] PORTRAITS = {"pink", "white", "purple", "blue", "black"};
    private static final int[] PORTRAIT_ROWS = {0, 0, 2, 4, 5};

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !setup) return;
        if (COSMIC) {
            int offset = (ticks - 20) % 100;
            if (offset < 38 || offset >= 95) return;
        } else if (!MEASURE || ticks < 100 || ticks >= 460) return;
        long now = System.nanoTime();
        if (lastFrame != 0) FRAMES.add((now - lastFrame) / 1_000_000.0);
        lastFrame = now;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var game = Minecraft.getInstance();
        if (!opening && game.screen instanceof TitleScreen && game.getOverlay() == null) {
            opening = true;
            if (ModList.get().isLoaded("distanthorizons") || !ModList.get().isLoaded("polymesh")
                    || !ModList.get().isLoaded("embeddium") || !ModList.get().isLoaded("oculus")) {
                throw new IllegalStateException("Unexpected playable graphics stack");
            }
            LogUtils.getLogger().info("TOE_TREE_SKY MENU dh=false polymesh=true embeddium=true oculus=true");
            if (Boolean.getBoolean("toe.treeSky.menuOnly")) {
                game.stop();
                return;
            }
            game.options.pauseOnLostFocus = false;
            game.options.hideGui = true;
            game.options.enableVsync().set(false);
            if (COSMIC) game.options.framerateLimit().set(260);
            openingAt = System.nanoTime();
            if (REOPEN) {
                game.createWorldOpenFlows().loadLevel(game.screen, "tree-sky-qa");
                return;
            }
            var key = NATURAL ? ResourceKey.create(Registries.WORLD_PRESET,
                    ResourceLocation.fromNamespaceAndPath("towerofentropy", CONTROL ? "world_expansion_refined" : "tree_foundation"))
                    : WorldPresets.FLAT;
            var settings = new LevelSettings("Tree Sky QA", GameType.CREATIVE, false, Difficulty.PEACEFUL,
                    true, new GameRules(), WorldDataConfiguration.DEFAULT);
            game.createWorldOpenFlows().createFreshLevel("tree-sky-qa", settings, new WorldOptions(SEED, NATURAL, false),
                    a -> a.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(key).createWorldDimensions());
            return;
        }
        if (game.player == null || game.screen != null || game.getSingleplayerServer() == null) return;
        var server = game.getSingleplayerServer();
        var playerId = game.player.getUUID();
        if (ticks == 0) {
            LogUtils.getLogger().info("TOE_TREE_SKY joinedMs={}", (System.nanoTime() - openingAt) / 1_000_000.0);
        }
        if (++ticks == 20) {
            server.execute(() -> {
                var level = server.overworld();
                var presets = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                        .getTag(WorldPresetTags.NORMAL).orElseThrow();
                for (String id : new String[]{"world_expansion", "world_expansion_refined", "tree_foundation"}) {
                    var key = ResourceKey.create(Registries.WORLD_PRESET, ResourceLocation.fromNamespaceAndPath("towerofentropy", id));
                    if (presets.stream().noneMatch(holder -> holder.is(key))) throw new IllegalStateException("Missing preset " + id);
                }
                if (GALLERY_BENCH) {
                    level.setDayTime(6000);
                    level.setWeatherParameters(0, 6000, false, false);
                    var player = server.getPlayerList().getPlayer(playerId);
                    galleryAnchor = player.blockPosition();
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                    player.teleportTo(level, player.getX() + 28, player.getY() + 36, player.getZ() + 3, 90, 50);
                } else if (!NATURAL) {
                    var player = server.getPlayerList().getPlayer(playerId);
                    var source = player.createCommandSourceStack().withPermission(2);
                    try {
                        int count = server.getCommands().getDispatcher().execute("toe_tree_gallery", source);
                        LogUtils.getLogger().info("TOE_TREE_SKY gallery={}/12", count);
                    } catch (com.mojang.brigadier.exceptions.CommandSyntaxException exception) {
                        throw new IllegalStateException("Tree gallery command failed", exception);
                    }
                    var pos = player.blockPosition();
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                    player.teleportTo(level, pos.getX() + 48, pos.getY() + 32, pos.getZ() + 65, 90, 13);
                } else {
                    var spawn = level.getSharedSpawnPos();
                    if (REOPEN) checkLeafBehavior(level, spawn);
                    var center = new ChunkPos(spawn);
                    long fingerprint = 1;
                    int coloredLeaves = 0;
                    int chunks = 0;
                    var pos = new BlockPos.MutableBlockPos();
                    for (int z = center.z - 3; z <= center.z + 3; z++) {
                        for (int x = center.x - 3; x <= center.x + 3; x++) {
                            var chunk = level.getChunkSource().getChunkNow(x, z);
                            if (chunk == null) continue;
                            chunks++;
                            for (int dz = 0; dz < 16; dz++) {
                                for (int dx = 0; dx < 16; dx++) {
                                    int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, dx, dz);
                                    var state = chunk.getBlockState(pos.set((x << 4) + dx, y, (z << 4) + dz));
                                    var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
                                    if ("towerofentropy".equals(id.getNamespace()) && id.getPath().endsWith("_leaves")) coloredLeaves++;
                                    fingerprint = fingerprint * 31 + y;
                                    fingerprint = fingerprint * 31 + id.hashCode();
                                }
                            }
                        }
                    }
                    LogUtils.getLogger().info("TOE_TREE_SKY surface seed={} chunks={} coloredLeaves={} fingerprint={}",
                            SEED, chunks, coloredLeaves, fingerprint);
                    if (SEED == 42 && !REOPEN) {
                        var player = server.getPlayerList().getPlayer(playerId);
                        player.getAbilities().flying = true;
                        player.onUpdateAbilities();
                        player.teleportTo(level, 154.5, 100, 46.5, 135, 38);
                        LogUtils.getLogger().info("TOE_TREE_SKY forestSite=154.5,100,46.5");
                    }
                }
                if (GROUNDED_R3 && REOPEN && NATURAL) {
                    var player = server.getPlayerList().getPlayer(playerId);
                    var foot = level.getSharedSpawnPos().atY(240);
                    level.setBlockAndUpdate(foot.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                    player.setGameMode(GameType.SURVIVAL);
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                    player.teleportTo(level, foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 0, 8);
                }
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                setup = true;
            });
        }
        if (!setup) return;
        if (REOPEN && NATURAL && ticks == 60) game.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        if (REOPEN && NATURAL && ticks == 95) {
            LogUtils.getLogger().info("TOE_TREE_SKY legacyWorldR3Draws={}",
                    com.towerofentropy.client.PlayerRendererR3.drawCalls);
            if (GROUNDED_R3) {
                var draws = com.towerofentropy.client.PlayerRendererR3.drawCalls;
                LogUtils.getLogger().info("TOE_TREE_SKY groundedR3 onGround={} flying={} draws={} fallback={}",
                        game.player.onGround(), game.player.getAbilities().flying, draws,
                        com.towerofentropy.client.PlayerRendererR3.fallbackReason);
                if (draws == 0) throw new IllegalStateException("Grounded R3 produced no draws");
            }
            game.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        int phase = (ticks - 20) / 100;
        if ((!MEASURE && phase >= TIMES.length) || (MEASURE && ticks >= 460)) {
            if (MEASURE && ticks == 460 && !FRAMES.isEmpty()) {
                FRAMES.sort(Double::compare);
                double mean = FRAMES.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
                int count = FRAMES.size();
                double slow = FRAMES.subList(count - (int) Math.ceil(count * 0.01), count)
                        .stream().mapToDouble(Double::doubleValue).average().orElseThrow();
                double heap = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576.0;
                var process = new oshi.SystemInfo().getOperatingSystem().getProcess(Math.toIntExact(ProcessHandle.current().pid()));
                double resident = process == null ? Double.NaN : process.getResidentSetSize() / 1048576.0;
                LogUtils.getLogger().info("TOE_TREE_SKY frames={} fps={} low={} meanMs={} p95={} p99={} heapMiB={} rssMiB={} mspt={}",
                        count, 1000 / mean, 1000 / slow, mean, FRAMES.get((int) Math.ceil(count * 0.95) - 1),
                        FRAMES.get((int) Math.ceil(count * 0.99) - 1), heap, resident, server.getAverageTickTime());
            }
            if (GALLERY_BENCH && ticks - 460 < PORTRAITS.length * 50) {
                int portrait = (ticks - 460) / 50;
                int shotTick = (ticks - 460) % 50;
                if (shotTick == 0) server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(playerId);
                    int treeX = galleryAnchor.getX() - 40 + (portrait == 1 ? 24 : 0);
                    int treeZ = galleryAnchor.getZ() - 57 + PORTRAIT_ROWS[portrait] * 24;
                    int offsetX = portrait == 4 ? -31 : 18;
                    int y = galleryAnchor.getY() - (portrait == 4 ? 14 : 24);
                    player.teleportTo(server.overworld(), treeX + offsetX + 0.5, y, treeZ + 0.5,
                            portrait == 4 ? -90 : 90, 5);
                });
                if (shotTick == 45) Screenshot.grab(new File("."), PORTRAITS[portrait] + ".png",
                        game.getMainRenderTarget(), ignored -> {});
                return;
            }
            LogUtils.getLogger().info("TOE_TREE_SKY PASS natural={} control={} reopen={} seed={} framebuffer={}x{}",
                    NATURAL, CONTROL, REOPEN, SEED, game.getWindow().getWidth(), game.getWindow().getHeight());
            game.stop();
            return;
        }
        if (GALLERY_BENCH) {
            if (ticks == 315) Screenshot.grab(new File("."), "gallery.png", game.getMainRenderTarget(), ignored -> {});
            return;
        }
        int offset = (ticks - 20) % 100;
        if (appliedPhase != phase && (!NATURAL || phase == 0)) {
            appliedPhase = phase;
            server.execute(() -> {
                server.overworld().setDayTime(NATURAL ? 6000 : TIMES[phase]);
                server.overworld().setWeatherParameters(0, 6000, !NATURAL && phase == 7, false);
            });
        }
        if (COSMIC) {
            float pitch = phase == 5 ? -76 : phase == 6 ? -22 : -32;
            float yaw = phase == 6 ? -28 : 118;
            game.player.setXRot(pitch);
            game.player.xRotO = pitch;
            game.player.setYRot(yaw);
            game.player.yRotO = yaw;
            if (offset == 37) {
                FRAMES.clear();
                lastFrame = 0;
            }
            if (offset == 95 && !FRAMES.isEmpty()) {
                FRAMES.sort(Double::compare);
                double mean = FRAMES.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
                int count = FRAMES.size();
                double slow = FRAMES.subList(count - (int) Math.ceil(count * 0.01), count)
                        .stream().mapToDouble(Double::doubleValue).average().orElseThrow();
                LogUtils.getLogger().info("TOE_COSMIC scene={} frames={} fps={} low={} p95Ms={}",
                        SCENES[phase], count, 1000 / mean, 1000 / slow,
                        FRAMES.get((int) Math.ceil(count * 0.95) - 1));
            }
        } else if (!NATURAL && phase >= 5) {
            float pitch = phase == 7 ? 13 : -65;
            float yaw = phase == 6 ? 90 + 66 * Math.min(1.0F, offset / 64.0F) : 90;
            game.player.setXRot(pitch);
            game.player.xRotO = pitch;
            game.player.setYRot(yaw);
            game.player.yRotO = yaw;
        }
        if (offset == 95 && (!NATURAL || phase == 2)) {
            Screenshot.grab(new File("."), (NATURAL ? "forest" : SCENES[phase]) + ".png",
                    game.getMainRenderTarget(), ignored -> {});
        }
    }

    private static void checkLeafBehavior(net.minecraft.server.level.ServerLevel level, BlockPos spawn) {
        var id = ResourceLocation.fromNamespaceAndPath("towerofentropy", "maple_red_leaves");
        var leaf = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id);
        var state = leaf.defaultBlockState();
        BlockPos test = new BlockPos(spawn.getX(), level.getMaxBuildHeight() - 4, spawn.getZ());
        var shears = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHEARS);
        boolean harvest = net.minecraft.world.level.block.Block.getDrops(state, level, test, null, null, shears)
                .stream().anyMatch(stack -> stack.is(leaf.asItem()));
        level.setBlockAndUpdate(test, state);
        state.randomTick(level, test, net.minecraft.util.RandomSource.create(42));
        boolean decay = level.getBlockState(test).isAir();
        LogUtils.getLogger().info("TOE_TREE_SKY shears={} decay={}", harvest, decay);
    }
}
