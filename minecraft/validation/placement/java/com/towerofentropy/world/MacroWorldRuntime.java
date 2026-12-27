package com.towerofentropy.world;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class MacroWorldRuntime {
    private static boolean opened, created, audited;
    private static final boolean REOPEN = Boolean.getBoolean("toe.macro.world.reopen");
    private static List<Scene> scenes = List.of();
    private static int stage, ticks, waiting;
    private static final boolean D008_VISUAL = Boolean.getBoolean("toe.d008.visual.qa");
    private static boolean d008SceneReady;
    private static boolean d008TowerReady;
    private static int d008SceneTicks;
    private static java.util.UUID d008Target;
    private static final boolean GALLERY = Boolean.getBoolean("toe.macro.world.gallery");
    private static final com.towerofentropy.validation.EquipmentCapture CAPTURE = new com.towerofentropy.validation.EquipmentCapture();
    private record Scene(String name, BlockPos pos, boolean cave) {}

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END && Boolean.getBoolean("toe.release.gallery")) {
            com.towerofentropy.validation.ReleaseGallery.frame(Minecraft.getInstance());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !Boolean.getBoolean("toe.macro.world.qa")) return;
        var mc = Minecraft.getInstance();
        if (!opened && mc.screen instanceof TitleScreen && mc.getOverlay() == null
                && com.towerofentropy.validation.D008SoundQa.ready()) {
            opened = true;
            mc.options.pauseOnLostFocus = false;
            mc.options.renderDistance().set(12);
            mc.options.simulationDistance().set(Boolean.getBoolean("toe.d009.qa") ? 10 : 5);
            if (REOPEN) mc.createWorldOpenFlows().loadLevel(mc.screen,
                    System.getProperty("toe.d008.legacy.save", "Legacy World W006 QA"));
            else if (GALLERY) mc.createWorldOpenFlows().loadLevel(mc.screen, "Macro Gallery QA");
            else CreateWorldScreen.openFresh(mc, mc.screen);
        }
        if (!created && mc.screen instanceof CreateWorldScreen create && mc.getOverlay() == null) {
            created = true;
            create.getUiState().setName("Macro World QA " + System.currentTimeMillis());
            create.getUiState().setSeed("42");
            create.getUiState().setDifficulty(Boolean.getBoolean("toe.d008.world.qa") || Boolean.getBoolean("toe.d009.qa")
                    || Boolean.getBoolean("toe.balance.qa")
                    ? Difficulty.NORMAL : Difficulty.PEACEFUL);
            Screenshot.grab(mc.gameDirectory, "w007-default-world.png", mc.getMainRenderTarget(), message -> {});
            for (var child : create.children()) {
                if (child instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents label
                        && label.getKey().equals("selectWorld.create")) {
                    button.onPress();
                    return;
                }
            }
            LogUtils.getLogger().error("TOE_W007 could not find the Create New World button");
            mc.stop();
        }
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null || mc.getOverlay() != null) return;
        if (Boolean.getBoolean("toe.class.selection.qa")) {
            com.towerofentropy.rpg.ClassSelectionQa.tick(mc,server);
            return;
        }
        if(Boolean.getBoolean("toe.d010.qa")) {
            com.towerofentropy.rpg.D010Qa.tick(mc,server);
            return;
        }
        if (Boolean.getBoolean("toe.d009.qa")) {
            com.towerofentropy.rpg.D009Qa.client(mc, server);
            return;
        }
        if (d008TowerReady) {
            D008TowerCapture.tick(mc, server);
            return;
        }
        if (D008_VISUAL && d008SceneReady) {
            captureD008(mc, server);
            return;
        }
        if (Boolean.getBoolean("toe.release.gallery")) {
            com.towerofentropy.validation.ReleaseGallery.tick(mc, server);
            return;
        }
        if (!audited) {
            audited = true;
            mc.options.hideGui = true;
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            var id = mc.player.getUUID();
            server.execute(() -> {
                try {
                    com.towerofentropy.rpg.RpgData.select(server.getPlayerList().getPlayer(id), 0);
                    if (REOPEN) {
                        if (System.getProperty("toe.d008.legacy.save") != null) {
                            var saved = com.towerofentropy.rpg.RpgData.data(server.getPlayerList().getPlayer(id));
                            if (!saved.getBoolean("d008Progression") || saved.getInt("class") != 1
                                    || saved.getInt("level") != 1 || saved.getInt("xp") != 20) {
                                throw new IllegalStateException("Unexpected state for the D007 fixture");
                            }
                            LogUtils.getLogger().info("TOE_D008_LEGACY PASS persisted save class=1 level=1 xp=20");
                            if (!saved.getBoolean("d009Attributes") || saved.getInt("str") != 9
                                    || saved.getInt("dex") != 4 || saved.getInt("int") != 2) {
                                throw new IllegalStateException("D009 natural attributes did not migrate on login");
                            }
                            LogUtils.getLogger().info("TOE_D009_LEGACY PASS class=1 level=1 xp=20 attributes=9,4,2");
                            if (D008_VISUAL) {
                                prepareD008Scene(server.getPlayerList().getPlayer(id));
                                mc.execute(() -> {
                                    mc.options.hideGui = false;
                                    d008SceneReady = true;
                                });
                                return;
                            }
                        }
                        var generator = (NoiseBasedChunkGenerator) server.overworld().getChunkSource().getGenerator();
                        LogUtils.getLogger().info("TOE_W007_REOPEN generator={} seed={}",
                                generator.generatorSettings().unwrapKey(), server.overworld().getSeed());
                        mc.execute(mc::stop);
                        return;
                    }
                    if (Boolean.getBoolean("toe.macro.world.smoke")) {
                        var overworld = server.overworld();
                        var generator = (NoiseBasedChunkGenerator) overworld.getChunkSource().getGenerator();
                        var settings = generator.generatorSettings().unwrapKey().orElseThrow();
                        if (!settings.location().equals(new ResourceLocation("towerofentropy", "macro_overworld"))) {
                            throw new IllegalStateException("Unexpected default Overworld generator " + settings.location());
                        }
                        var features = overworld.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
                        var scatter = features.get(new ResourceLocation("towerofentropy", "natural_crystal_meso"));
                        if (scatter == null) throw new IllegalStateException("Decoration features were not loaded");
                        if (Boolean.getBoolean("toe.d008.world.qa")) {
                            var player = server.getPlayerList().getPlayer(id);
                            com.towerofentropy.rpg.D008ProgressionQa.run(player);
                            auditTowers(overworld);
                            auditDungeonBorder(player);
                        }
                        LogUtils.getLogger().info("TOE_D006_WORLDGEN PASS generator={} seed={} framebuffer={}x{}",
                                settings.location(), overworld.getSeed(), mc.getWindow().getWidth(), mc.getWindow().getHeight());
                        if (Boolean.getBoolean("toe.d008.world.qa") && D008_VISUAL) {
                            D008TowerCapture.prepare(server.getPlayerList().getPlayer(id));
                            mc.execute(() -> d008TowerReady = true);
                            return;
                        }
                        mc.execute(mc::stop);
                        return;
                    }
                    var result = audit(server.overworld());
                    mc.execute(() -> { scenes = result; stage = 1; });
                } catch (Exception failure) {
                    LogUtils.getLogger().error("TOE_W007 audit failed", failure);
                    mc.execute(mc::stop);
                }
            });
        }
        if (stage == 0) return;
        if (stage > scenes.size()) {
            LogUtils.getLogger().info("TOE_W007_RESULT scenes={} framebuffer={}x{}", scenes.size(),
                    mc.getWindow().getWidth(), mc.getWindow().getHeight());
            mc.stop();
            return;
        }
        var scene = scenes.get(stage - 1);
        if (waiting++ == 0) {
            var id = mc.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                player.removeEffect(MobEffects.NIGHT_VISION);
                player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                int cx=scene.pos().getX()>>4, cz=scene.pos().getZ()>>4;
                for(int x=cx-2;x<=cx+2;x++) for(int z=cz-2;z<=cz+2;z++) server.overworld().getChunk(x,z);
                player.teleportTo(server.overworld(), scene.pos().getX() + .5, scene.pos().getY() + .05,
                        scene.pos().getZ() + .5, 42, scene.cave() ? 14 : 31);
            });
        }
        if (ticks == 0 && !neighborhoodReady(mc,scene.pos())) {
            if (waiting < 700) return;
            LogUtils.getLogger().warn("TOE_W007 missing rendered neighborhood for {}",scene.name());
            stage++;
            waiting=0;
            return;
        }
        ticks++;
        if (ticks == 90 && mc.level.hasChunkAt(scene.pos())) {
            Screenshot.grab(mc.gameDirectory, scene.name()+".png", mc.getMainRenderTarget(), message -> {});
            var id = mc.player.getUUID();
            if (scene.cave()) server.execute(() -> server.getPlayerList().getPlayer(id).addEffect(
                    new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false, false)));
        }
        if (ticks == 120 && scene.cave())
            Screenshot.grab(mc.gameDirectory, scene.name()+"-geometry.png", mc.getMainRenderTarget(), message -> {});
        if (stage == 1 && scene.cave()) {
            if (ticks == 121) mc.options.keyUp.setDown(true);
            if (ticks >= 122 && ticks <= 150 && ticks%2==0) CAPTURE.sample(mc);
            if (ticks == 151) {
                mc.options.keyUp.setDown(false);
                CAPTURE.save(mc,"w008-cave-exploration.gif");
            }
        }
        if (ticks >= (stage == 1 && scene.cave() ? 152 : 120)) {
            stage++;
            ticks = 0;
            waiting = 0;
        }
    }

    private static void auditTowers(ServerLevel level) {
        long ores = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).keySet().stream()
                .filter(key -> key.getNamespace().equals("towerofentropy") && key.getPath().startsWith("dungeon_bonus_ore_"))
                .count();
        if (ores != 15) throw new IllegalStateException("Unexpected bonus ore count " + ores);
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var prefix = "dungeon_tower_";
        int templates = 0;
        for (var key : structures.keySet()) {
            if (!key.getNamespace().equals("towerofentropy") || !key.getPath().startsWith(prefix)) continue;
            String theme = key.getPath().substring(prefix.length());
            var template = level.getStructureManager().get(new ResourceLocation("towerofentropy", "dungeon_towers/" + theme))
                    .orElseThrow();
            var portals = template.filterBlocks(BlockPos.ZERO,
                    new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(),
                    net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
                            new ResourceLocation("towerofentropy", theme + "_portal")));
            if (portals.size() != 1) throw new IllegalStateException("Unexpected portal count in " + theme);
            templates++;
        }
        if (templates != 15) throw new IllegalStateException("Unexpected tower count " + templates);
        var commands = level.getServer().getCommands();
        var source = level.getServer().createCommandSourceStack().withLevel(level);
        var spawn = level.getSharedSpawnPos();
        var origin = new BlockPos(spawn.getX(), 260, spawn.getZ());
        var placement = source.withPosition(net.minecraft.world.phys.Vec3.atLowerCornerOf(origin));
        if (commands.performPrefixedCommand(placement, "toe tower place glacial") != 1
                || commands.performPrefixedCommand(placement, "toe tower place glacial") != 0) {
            throw new IllegalStateException("Tower placement or occupied-space protection failed");
        }
        if (commands.performPrefixedCommand(source, "toe tower locate glacial") <= 0) {
            throw new IllegalStateException("Glacial tower could not be located in the default Overworld");
        }
        LogUtils.getLogger().info("TOE_D008_TOWER PASS registered={} perTemplatePortal=1 manualPlacement={} occupiedSpace=protected glacialLocate=found",
                templates, origin);
    }

    private static void auditDungeonBorder(net.minecraft.server.level.ServerPlayer player) {
        var commands = player.server.getCommands();
        var source = player.createCommandSourceStack().withPermission(4);
        if (commands.performPrefixedCommand(source, "toe dungeon enter glacial medium") != 1) {
            throw new IllegalStateException("Could not enter the glacial dungeon");
        }
        var dungeon = player.serverLevel();
        var border = dungeon.getWorldBorder();
        double x = border.getMaxX() - 1.5;
        double z = border.getCenterZ();
        int y = dungeon.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int)x, (int)z) + 12;
        player.teleportTo(x, y, z);
        player.move(net.minecraft.world.entity.MoverType.SELF, new net.minecraft.world.phys.Vec3(4, 0, 0));
        if (border.getSize() != 1000 || border.getDamagePerBlock() != 0 || border.getWarningBlocks() != 0
                || player.getX() <= x || player.getBoundingBox().maxX > Math.ceil(border.getMaxX()) + .001) {
            throw new IllegalStateException("Dungeon border did not block movement at the edge: " + player.position());
        }
        if (commands.performPrefixedCommand(player.createCommandSourceStack().withPermission(4), "dungeon exit keep") != 1) {
            throw new IllegalStateException("Dungeon border fixture could not return");
        }
        LogUtils.getLogger().info("TOE_D008_BORDER PASS width={} damage={} warning={} collision=true return=true",
                border.getSize(), border.getDamagePerBlock(), border.getWarningBlocks());
    }

    private static void prepareD008Scene(net.minecraft.server.level.ServerPlayer player) {
        var level = player.serverLevel();
        var position = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                level.getSharedSpawnPos()).above(8);
        for (var floor : BlockPos.betweenClosed(position.offset(-3, -1, -2), position.offset(3, -1, 6))) {
            level.setBlockAndUpdate(floor, net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
        }
        level.setDayTime(1000);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        var target = net.minecraft.world.entity.EntityType.SHEEP.create(level);
        if (target == null) throw new IllegalStateException("Missing sheep fixture");
        target.setNoAi(true);
        target.setNoGravity(true);
        target.setPos(position.getX() + .5, position.getY(), position.getZ() + 4.5);
        level.addFreshEntity(target);
        d008Target = target.getUUID();
        player.teleportTo(position.getX() + .5, position.getY(), position.getZ() + .5);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.position().add(0, 1.5, 0));
        var pickaxes = List.of(net.minecraft.world.item.Items.WOODEN_PICKAXE, net.minecraft.world.item.Items.STONE_PICKAXE,
                net.minecraft.world.item.Items.IRON_PICKAXE, net.minecraft.world.item.Items.GOLDEN_PICKAXE,
                net.minecraft.world.item.Items.DIAMOND_PICKAXE, net.minecraft.world.item.Items.NETHERITE_PICKAXE);
        for (int slot = 0; slot < pickaxes.size(); slot++) {
            player.getInventory().setItem(slot, new net.minecraft.world.item.ItemStack(pickaxes.get(slot)));
        }
    }

    private static void captureD008(Minecraft mc, net.minecraft.client.server.IntegratedServer server) {
        int tick = ++d008SceneTicks;
        if (tick == 20 || tick == 43) {
            mc.getToasts().clear();
            mc.gui.getChat().clearMessages(false);
        }
        if (tick == 27 || tick == 50) {
            String name = tick == 27 ? "d008-region-pickaxes.png" : "d008-damage-number.png";
            Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {});
        }
        if (tick == 44) {
            var attacker = mc.player.getUUID();
            server.execute(() -> {
                var sheep = (net.minecraft.world.entity.LivingEntity)server.overworld().getEntity(d008Target);
                var player = server.getPlayerList().getPlayer(attacker);
                if (sheep == null || player == null) return;
                float before = sheep.getHealth();
                sheep.hurt(server.overworld().damageSources().playerAttack(player), 3.5f);
                LogUtils.getLogger().info("TOE_D008_VISUAL damageApplied={}", before - sheep.getHealth());
            });
        }
        if (tick == 65) {
            LogUtils.getLogger().info("TOE_D008_VISUAL framebuffer={}x{} captures=2",
                    mc.getWindow().getWidth(), mc.getWindow().getHeight());
            mc.stop();
        }
    }

    private static boolean neighborhoodReady(Minecraft mc, BlockPos pos) {
        if (mc.player.blockPosition().distSqr(pos)>64) return false;
        int cx=pos.getX()>>4, cz=pos.getZ()>>4;
        for(int x=cx-2;x<=cx+2;x++) for(int z=cz-2;z<=cz+2;z++) {
            if (mc.level.getChunkSource().getChunk(x,z,net.minecraft.world.level.chunk.ChunkStatus.FULL,false)==null)
                return false;
        }
        return true;
    }

    private static List<Scene> audit(ServerLevel level) {
        var generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var sampler = level.getChunkSource().randomState().sampler();
        var legacy = level.registryAccess().registryOrThrow(Registries.WORLD_PRESET)
                .get(new ResourceLocation("towerofentropy", "exclusive_overworld")).createWorldDimensions().overworld();
        LogUtils.getLogger().info("TOE_W007_DEFAULT generator={} seed={}",generator.generatorSettings().unwrapKey(),level.getSeed());
        var terrain = level.getChunkSource().randomState().router().initialDensityWithoutJaggedness();
        if (!GALLERY) {
            transects("w006", legacy.getBiomeSource(), sampler, terrain);
            transects("w007", generator.getBiomeSource(), sampler, terrain);
        }
        var surface=connectedRegions(generator.getBiomeSource(), sampler, terrain);
        var targets = new EnumMap<CaveRegions, BlockPos>(CaveRegions.class);
        for (int radius = 0; radius <= 4 && targets.size() < CaveRegions.values().length; radius++) {
            for (int cx = -radius; cx <= radius; cx++) for (int cz = -radius; cz <= radius; cz++) {
                if (Math.max(Math.abs(cx), Math.abs(cz)) != radius) continue;
                int x = cx * CaveRegions.SPACING + CaveRegions.SPACING / 2;
                int z = cz * CaveRegions.SPACING + CaveRegions.SPACING / 2;
                for (int dx = -144; dx <= 144; dx += 24) for (int dz = -144; dz <= 144; dz += 24) {
                    for (int y = -48; y <= 24; y += 8) {
                        var sample = CaveRegions.sample(x + dx, y, z + dz, sampler.temperature());
                        if (sample != null && sample.density() < -.37
                                && (Double.isInfinite(sample.basin()) || sample.basin() < .5))
                            targets.putIfAbsent(sample.biome(), new BlockPos(x + dx, y, z + dz));
                    }
                }
            }
        }
        var scenes = new ArrayList<Scene>();
        targets.forEach((profile, pos) -> {
            long start = System.nanoTime();
            var chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            double ms = (System.nanoTime() - start) / 1e6;
            var actual = chunk.getNoiseBiome(QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(pos.getY()),
                    QuartPos.fromBlock(pos.getZ())).unwrapKey().orElseThrow().location().getPath();
            int air = 0, fluid = 0, water = 0, lava = 0;
            int mismatches = 0;
            int qx = (pos.getX() >> 4) * 4, qz = (pos.getZ() >> 4) * 4;
            for (int dx = 0; dx < 4; dx++) for (int dz = 0; dz < 4; dz++) for (int qy = -14; qy <= 7; qy++) {
                var expected = generator.getBiomeSource().getNoiseBiome(qx+dx,qy,qz+dz,sampler);
                if (!expected.equals(chunk.getNoiseBiome(qx+dx,qy,qz+dz))) mismatches++;
            }
            BlockPos camera = null;
            BlockPos wetCamera = null;
            for (int y = -53; y <= 32; y++) {
                var sample = pos.atY(y);
                var state = chunk.getBlockState(sample);
                if (state.isAir()) {
                    air++;
                    if (chunk.getBlockState(sample.above()).isAir()
                            && (camera == null || Math.abs(y - pos.getY()) < Math.abs(camera.getY() - pos.getY()))) camera = sample;
                }
                if (!state.getFluidState().isEmpty()) {
                    fluid++;
                    if (state.getFluidState().is(net.minecraft.tags.FluidTags.WATER)
                            && (wetCamera == null || Math.abs(y - pos.getY()) < Math.abs(wetCamera.getY() - pos.getY()))) wetCamera = sample;
                }
            }
            int originX = pos.getX() & ~15, originZ = pos.getZ() & ~15;
            var cursor = new BlockPos.MutableBlockPos();
            for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) for (int y = -53; y <= 32; y++) {
                var state = chunk.getFluidState(cursor.set(originX + dx, y, originZ + dz));
                if (state.is(net.minecraft.tags.FluidTags.WATER)) water++;
                if (state.is(net.minecraft.tags.FluidTags.LAVA)) lava++;
            }
            LogUtils.getLogger().info("TOE_W008_CHUNK expected={} actual={} pos={} airColumn={} fluidColumn={} waterBlocks={} lavaBlocks={} quartMismatches={} loadMs={} camera={}",
                    profile.id, actual, pos, air, fluid, water, lava, mismatches, ms, camera);
            if (camera == null) camera = wetCamera;
            if (profile.id.equals(actual) && camera != null) scenes.add(new Scene("w008-"+profile.id,camera,true));
        });
        int height=surfaceY(terrain,surface.getX(),surface.getZ());
        scenes.add(new Scene("w007-aerial",surface.atY(height+70),false));
        return List.copyOf(scenes);
    }

    private static void transects(String revision, BiomeSource biomes, Climate.Sampler sampler, DensityFunction terrain) {
        var lengths = new ArrayList<Integer>();
        int transitions = 0;
        for (int z = -6000; z <= 6000; z += 1500) {
            ResourceLocation previous = null;
            int run = 0;
            for (int x = -8000; x <= 8000; x += 16) {
                int surface = surfaceY(terrain,x,z);
                var id = biomes.getNoiseBiome(x >> 2, surface >> 2, z >> 2, sampler).unwrapKey().orElseThrow().location();
                if (!id.equals(previous)) {
                    if (previous != null) {
                        transitions++;
                        if (previous.getNamespace().equals("towerofentropy")) lengths.add(run);
                    }
                    previous = id;
                    run = 0;
                }
                run += 16;
            }
            if (previous != null && previous.getNamespace().equals("towerofentropy")) lengths.add(run);
        }
        lengths.sort(Integer::compare);
        LogUtils.getLogger().info("TOE_W007_TRANSECT {} transitions={} runs={} mean={} median={} max={}", revision,
                transitions, lengths.size(), lengths.stream().mapToInt(Integer::intValue).average().orElse(0),
                lengths.isEmpty() ? 0 : lengths.get(lengths.size() / 2), lengths.isEmpty() ? 0 : lengths.get(lengths.size() - 1));
    }

    private static int surfaceY(DensityFunction terrain, int x, int z) {
        for (int y = 256; y >= 64; y -= 8)
            if (terrain.compute(new DensityFunction.SinglePointContext(x,y,z)) > .390625) return y + 4;
        return 64;
    }

    private static BlockPos connectedRegions(BiomeSource biomes, Climate.Sampler sampler, DensityFunction terrain) {
        int step = 96, side = 128;
        var map = new String[side * side];
        for (int z = 0; z < side; z++) for (int x = 0; x < side; x++) {
            int bx=(x-side/2)*step, bz=(z-side/2)*step;
            var id=biomes.getNoiseBiome(bx>>2,surfaceY(terrain,bx,bz)>>2,bz>>2,sampler)
                    .unwrapKey().orElseThrow().location();
            if (id.getNamespace().equals("towerofentropy")) map[z*side+x]=id.getPath();
        }
        var visited=new boolean[map.length];
        var queue=new java.util.ArrayDeque<Integer>();
        int largest=0, width=0, length=0, anchor=map.length/2;
        String name="";
        for (int first=0;first<map.length;first++) {
            if (visited[first] || map[first]==null) continue;
            String biome=map[first];
            visited[first]=true;
            queue.add(first);
            int count=0,minX=side,minZ=side,maxX=0,maxZ=0;
            while (!queue.isEmpty()) {
                int point=queue.removeFirst(), x=point%side, z=point/side;
                count++;
                minX=Math.min(minX,x); maxX=Math.max(maxX,x);
                minZ=Math.min(minZ,z); maxZ=Math.max(maxZ,z);
                if (x>0) enqueue(map,visited,queue,biome,point-1);
                if (x+1<side) enqueue(map,visited,queue,biome,point+1);
                if (z>0) enqueue(map,visited,queue,biome,point-side);
                if (z+1<side) enqueue(map,visited,queue,biome,point+side);
            }
            if (count>largest) {
                largest=count;
                name=biome;
                width=(maxX-minX+1)*step;
                length=(maxZ-minZ+1)*step;
                anchor=first;
            }
        }
        LogUtils.getLogger().info("TOE_W007_COMPONENT biome={} cells={} width={} length={} gridStep={}",
                name,largest,width,length,step);
        return new BlockPos((anchor%side-side/2)*step,64,(anchor/side-side/2)*step);
    }

    private static void enqueue(String[] map, boolean[] visited, java.util.ArrayDeque<Integer> queue,
                                String biome, int point) {
        if (!visited[point] && biome.equals(map[point])) {
            visited[point]=true;
            queue.addLast(point);
        }
    }

    private MacroWorldRuntime() {}
}
