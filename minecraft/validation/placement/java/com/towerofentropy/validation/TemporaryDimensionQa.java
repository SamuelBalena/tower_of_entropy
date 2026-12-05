package com.towerofentropy.validation;

import com.mojang.logging.LogUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class TemporaryDimensionQa {
    private static int stage, elapsed;
    private static ServerLevel first;
    private static ServerLevel second;
    private static Path firstFolder, secondFolder;
    private static BlockPos expectedExit;
    private static double border;
    private static final String[] THEMES = {"volcanic", "swamp", "fungal", "crystal", "putrid", "desert",
            "ancestral_forest", "glacial", "dark_forest", "crimson", "primordial_jungle", "drowned",
            "scarlet_canyons", "corrupted", "titan_peaks"};
    private static int themeIndex;
    private static volatile net.minecraft.resources.ResourceKey<Level> expectedClientDimension;
    private static volatile boolean clientDimensionObserved;
    private static volatile boolean regionalTextureObserved;
    private static volatile String captureTheme;
    private static volatile boolean atmosphereObserved;
    private static volatile boolean originalAtmosphereObserved;
    private static int waterRetests;
    private static int renderedClientTicks;
    private static final java.util.ArrayList<Double> FRAME_TIMES = new java.util.ArrayList<>();
    private static String sampledTheme;
    private static long lastFrame;
    private static BlockPos entryPortal;
    private static volatile boolean entryMenuObserved;
    private static volatile boolean respawnRequested;
    private static boolean respawnSent;
    private static long enteredAt;
    private static java.util.UUID tumbleweedFixture;
    private static net.minecraft.world.entity.monster.Zombie explosiveFixture;
    private static BlockPos explosiveMarker;

    @SubscribeEvent
    public static void renderTick(TickEvent.RenderTickEvent event) {
        if (!Boolean.getBoolean("toe.temporary.qa") || event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        if (respawnRequested && !respawnSent && client.screen instanceof net.minecraft.client.gui.screens.DeathScreen
                && client.player != null) {
            respawnSent = true;
            client.player.respawn();
            client.setScreen(null);
        }
        if (!entryMenuObserved && client.screen instanceof com.towerofentropy.client.ui.DungeonEntryScreen) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "d006-difficulty.png",
                    client.getMainRenderTarget(), message -> {});
            entryMenuObserved = true;
        }
        String theme = captureTheme;
        if (theme == null || clientDimensionObserved || client.level == null
                || client.level.dimension() != expectedClientDimension || client.screen != null) return;
        if (!theme.equals(sampledTheme)) {
            sampledTheme = theme;
            FRAME_TIMES.clear();
            lastFrame = 0;
        }
        long now = System.nanoTime();
        if (lastFrame != 0 && FRAME_TIMES.size() < 360) FRAME_TIMES.add((now - lastFrame) / 1e6);
        lastFrame = now;
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (!Boolean.getBoolean("toe.temporary.qa") || event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        if (client.level != null && client.level.dimension() == Level.OVERWORLD
                && com.towerofentropy.client.DimensionAtmospheres.profile().equals("original"))
            originalAtmosphereObserved = true;
        if (client.getSingleplayerServer() != null) {
            client.setWindowActive(true);
            client.options.pauseOnLostFocus = false;
            if (client.screen instanceof net.minecraft.client.gui.screens.PauseScreen) client.setScreen(null);
        }
        if (expectedClientDimension == null || clientDimensionObserved) return;
        if (client.level == null || client.player == null || client.level.dimension() != expectedClientDimension
                || client.screen != null || client.getOverlay() != null
                || !client.level.hasChunkAt(client.player.blockPosition())) return;
        if (captureTheme != null) {
            client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            if (++renderedClientTicks < 30) return;
            atmosphereObserved = com.towerofentropy.client.DimensionAtmospheres.bridgeRegistered()
                    && com.towerofentropy.client.DimensionAtmospheres.profile().equals(captureTheme);
            var target = client.getMainRenderTarget();
            if (captureTheme.equals(sampledTheme) && !FRAME_TIMES.isEmpty()) {
                FRAME_TIMES.sort(Double::compare);
                int frames = FRAME_TIMES.size();
                double avg = FRAME_TIMES.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
                LogUtils.getLogger().info("TOE_ATMOSPHERE_FRAMES theme={} framebuffer={}x{} samples={} meanMs={} p95Ms={} p99Ms={}",
                        captureTheme, target.width, target.height, frames, avg,
                        FRAME_TIMES.get((int)Math.ceil(frames * .95) - 1), FRAME_TIMES.get((int)Math.ceil(frames * .99) - 1));
            }
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "polish-" + captureTheme + ".png",
                    client.getMainRenderTarget(), message -> {});
            clientDimensionObserved = true;
            return;
        }
        client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        if (++renderedClientTicks < 10) return;
        var guardians = client.level.getEntitiesOfClass(MagmaCube.class, client.player.getBoundingBox().inflate(24),
                cube -> cube.hasCustomName());
        if (!guardians.isEmpty()) {
            var guardian = guardians.get(0);
            var base = client.getEntityRenderDispatcher().getRenderer(guardian).getTextureLocation(guardian);
            var regional = com.towerofentropy.client.RegionalMobTextures.texture(base, guardian);
            regionalTextureObserved = !regional.equals(base);
        }
        if (!regionalTextureObserved && renderedClientTicks < 100
                && System.getProperty("toe.temporary.reopen") == null) return;
        net.minecraft.client.Screenshot.grab(client.gameDirectory, "temporary-volcanic-qa.png",
                client.getMainRenderTarget(), message -> {});
        clientDimensionObserved = true;
    }

    private TemporaryDimensionQa() {}

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (!Boolean.getBoolean("toe.temporary.qa") || event.phase != TickEvent.Phase.END || stage == 99) return;
        var server = event.getServer();
        if (server.getPlayerList().getPlayers().isEmpty()) return;
        var player = server.getPlayerList().getPlayers().get(0);
        try {
            elapsed++;
            if (elapsed > 6200) throw new IllegalStateException("Timed out waiting for cleanup");
            if (System.getProperty("toe.temporary.reopen") != null && stage == 0) {
                var live = java.util.stream.StreamSupport.stream(server.getAllLevels().spliterator(), false)
                        .filter(level -> level.dimension().location().getPath().startsWith("temporary/")).toList();
                require(live.size() == 2, "restart_restores_both_instances");
                require(live.stream().allMatch(level -> level.getWorldBorder().getSize() == 1000
                        && level.getSeed() != server.overworld().getSeed()), "restart_restores_seed_and_border");
                require(live.contains(player.serverLevel()), "restart_player_resumes_in_instance");
                expectedClientDimension = player.level().dimension();
                stage = 4;
                return;
            }
            if (stage == 4 && clientDimensionObserved) {
                require(server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4),
                        "dungeon exit") == 1 && player.serverLevel() == server.overworld(), "restart_preserves_return_position");
                end(true);
                return;
            }
            if (stage == 0) {
                if (entryPortal == null) {
                server.setDifficulty(Difficulty.NORMAL, true);
                border = server.overworld().getWorldBorder().getSize();
                BlockPos floor = server.overworld().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        server.overworld().getSharedSpawnPos());
                player.teleportTo(floor.getX() + .5, floor.getY(), floor.getZ() + .5);
                if (com.towerofentropy.rpg.RpgData.role(com.towerofentropy.rpg.RpgData.data(player)) == null)
                    com.towerofentropy.rpg.RpgData.select(player, 0);
                entryPortal = floor.east(2);
                var portal = BuiltInRegistries.BLOCK.get(new ResourceLocation("towerofentropy", "volcanic_portal"));
                server.overworld().setBlockAndUpdate(entryPortal, portal.defaultBlockState());
                useBlock(player, entryPortal);
                return;
                }
                if (!entryMenuObserved) return;
                require(player.serverLevel() == server.overworld()
                        && player.containerMenu instanceof com.towerofentropy.dimensions.DungeonEntryMenu, "difficulty_ui_pending");
                var entryMenu = (com.towerofentropy.dimensions.DungeonEntryMenu) player.containerMenu;
                require(entryMenu.clickMenuButton(player, 1), "difficulty_ui_medium");
                first = player.serverLevel();
                require(first != server.overworld(), "entry_portal");
                require(first.getWorldBorder().getSize() == 1000 && server.overworld().getWorldBorder().getSize() == border,
                        "isolated_world_border");
                require(first.getSeed() != server.overworld().getSeed(), "world_seed_independent");
                firstFolder = DimensionType.getStorageFolder(first.dimension(), server.getWorldPath(LevelResource.ROOT));
                require(server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4),
                        "dungeon exit keep") == 1, "administrative_return");
                use(player, entryPortal);
                second = player.serverLevel();
                require(second != first && second != server.overworld() && second.getSeed() != first.getSeed(),
                        "two_live_instances");
                first.getChunk(1, 1);
                second.getChunk(1, 1);
                int firstHeight = first.getHeight(Heightmap.Types.OCEAN_FLOOR, 31, 31);
                int secondHeight = second.getHeight(Heightmap.Types.OCEAN_FLOOR, 31, 31);
                LogUtils.getLogger().info("TOE_TEMPORARY_TERRAIN sample=31,31 first={} second={}",firstHeight,secondHeight);
                boolean terrainDiffers = firstHeight != secondHeight;
                for (int x = 24; x < 31 && !terrainDiffers; x++) {
                    terrainDiffers = first.getHeight(Heightmap.Types.OCEAN_FLOOR, x, 27)
                            != second.getHeight(Heightmap.Types.OCEAN_FLOOR, x, 27);
                }
                require(terrainDiffers, "different_terrain");
                var unauthorized = net.minecraft.world.entity.EntityType.COW.create(second);
                var authorized = net.minecraft.world.entity.EntityType.MAGMA_CUBE.create(second);
                if (unauthorized == null || authorized == null) throw new IllegalStateException("Missing mob fixture");
                unauthorized.setPos(player.getX(), player.getY(), player.getZ());
                authorized.setPos(player.getX(), player.getY(), player.getZ());
                require(!second.addFreshEntity(unauthorized) && second.addFreshEntity(authorized), "mob_allow_list");
                authorized.discard();
                require(Math.abs(player.getZ()) >= 300, "entry_far_from_guardian");
                var progress = player.getPersistentData().getCompound("TowerTemporaryReturn");
                progress.putInt("kills", 99);
                require(command(player, "toe challenge") == 0, "challenge_locked_before_100");
                var enemy = net.minecraft.world.entity.EntityType.ZOMBIE.create(second);
                if (enemy == null) throw new IllegalStateException("Could not create challenge fixture");
                enemy.setPos(player.getX(), player.getY(), player.getZ());
                require(second.addFreshEntity(enemy), "challenge_enemy_spawn");
                enemy.hurt(second.damageSources().playerAttack(player), Float.MAX_VALUE);
                require(command(player, "toe challenge") == 0, "artificial_kill_does_not_unlock");
                enemy = net.minecraft.world.entity.EntityType.ZOMBIE.create(second);
                if (enemy == null) throw new IllegalStateException("Could not create eligible challenge fixture");
                enemy.setPos(player.getX(), player.getY(), player.getZ());
                enemy.getPersistentData().putBoolean("TowerDungeonNaturalSpawn", true);
                require(second.addFreshEntity(enemy), "eligible_challenge_fixture");
                enemy.hurt(second.damageSources().playerAttack(player), Float.MAX_VALUE);
                require(command(player, "toe challenge") == 1, "challenge_opens_after_100");
                expectedExit = player.blockPosition().south(15);
                com.towerofentropy.combat.WeaponReadiness.toggle(player);
                expectedClientDimension = second.dimension();
                stage = 1;
            } else if (stage == 1 && clientDimensionObserved) {
                require(player.serverLevel() == second, "client_loaded_dynamic_dimension");
                require(regionalTextureObserved, "regional_texture_created_on_client");
                var guardian = second.getEntitiesOfClass(MagmaCube.class, player.getBoundingBox().inflate(32),
                        cube -> cube.hasCustomName()).stream().findFirst().orElseThrow();
                var exit = expectedExit;
                require(!second.getBlockState(exit).is(BuiltInRegistries.BLOCK.get(
                        new ResourceLocation("towerofentropy", "volcanic_exit"))), "exit_absent_before_guardian");
                guardian.hurt(second.damageSources().genericKill(), Float.MAX_VALUE);
                require(second.getBlockState(exit).is(BuiltInRegistries.BLOCK.get(
                        new ResourceLocation("towerofentropy", "volcanic_exit"))), "guardian_opens_exit");
                require(second.getBlockEntity(exit.north(2)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest
                        && chest.saveWithFullMetadata().getString("LootTable").equals("towerofentropy:chests/dungeon/medium"),
                        "guardian_opens_difficulty_reward");
                int experience = player.totalExperience;
                var held = player.getInventory().getItem(5).copy();
                originalAtmosphereObserved = false;
                use(player, exit);
                require(player.level().dimension() == Level.OVERWORLD && player.totalExperience == experience
                        && net.minecraft.world.item.ItemStack.isSameItemSameTags(held, player.getInventory().getItem(5)),
                        "exit_preserves_player_equipment_and_experience");
                secondFolder = DimensionType.getStorageFolder(second.dimension(), server.getWorldPath(LevelResource.ROOT));
                stage = 2;
            } else if (stage == 2 && server.getLevel(second.dimension()) == null && Files.notExists(secondFolder)) {
                if (com.towerofentropy.client.DimensionAtmospheres.bridgeRegistered()) {
                    if (!originalAtmosphereObserved) return;
                    require(true, "overworld_atmosphere_restored");
                }
                require(server.getLevel(first.dimension()) == first, "second_cleanup_preserves_first");
                String id = first.dimension().location().getPath().substring("temporary/".length());
                require(server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4),
                        "dungeon destroy " + id) == 1, "empty_instance_unload_requested");
                stage = 3;
            } else if (stage == 3 && server.getLevel(first.dimension()) == null && Files.notExists(firstFolder)) {
                require(server.overworld().getWorldBorder().getSize() == border, "overworld_border_preserved");
                require(command(player, "toe dungeon list") == THEMES.length, "catalog_has_fifteen_themes");
                stage = 5;
            } else if (stage == 5) {
                String theme = THEMES[themeIndex];
                require(command(player, "toe dungeon enter " + theme + " medium") == 1, "enter_" + theme);
                second = player.serverLevel();
                enteredAt = second.getGameTime();
                var source = second.getChunkSource().getGenerator().getBiomeSource();
                var expected = new ResourceLocation("towerofentropy", "dungeon_" + theme);
                require(source.possibleBiomes().size() == 1 && source.getNoiseBiome(3, -12, 4,
                        second.getChunkSource().randomState().sampler()).unwrapKey()
                        .map(key -> key.location().equals(expected)).orElse(false), "fixed_surface_and_cave_biome_" + theme);
                var portal = BuiltInRegistries.ITEM.get(new ResourceLocation("towerofentropy", theme + "_portal"));
                require(portal instanceof net.minecraft.world.item.BlockItem, "registered_portal_" + theme);
                require(Math.abs(player.getZ()) >= 300, "entry_far_from_guardian_" + theme);
                if (theme.equals("swamp") || theme.equals("ancestral_forest")) sampleWater(player, theme);
                if (theme.equals("swamp") || theme.equals("drowned")) {
                    checkSunProtection(player,theme);
                }
                if (theme.equals("crimson")) {
                    var hoglin = net.minecraft.world.entity.EntityType.HOGLIN.create(second);
                    require(hoglin != null, "crimson_hoglin_fixture");
                    hoglin.setPos(player.getX() + 5, player.getY(), player.getZ());
                    require(second.addFreshEntity(hoglin) && !hoglin.isConverting(), "crimson_hoglin_immune");
                }
                if (theme.equals("desert") && net.minecraftforge.fml.ModList.get().isLoaded("tumbleweed")) {
                    var whitelist = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME,
                            new ResourceLocation("tumbleweed", "whitelist"));
                    require(second.getBiome(player.blockPosition()).is(whitelist), "tumbleweed_desert_whitelist");
                    var type = BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation("tumbleweed", "tumbleweed"));
                    var tumbleweed = type.map(value -> value.create(second)).orElse(null);
                    require(tumbleweed != null, "tumbleweed_registry_fixture");
                    var fixture = player.position().add(1.5, .1, 3);
                    tumbleweed.setPos(fixture.x, fixture.y, fixture.z);
                    require(second.addFreshEntity(tumbleweed), "tumbleweed_desert_entity");
                    tumbleweedFixture = tumbleweed.getUUID();
                }
                if (java.util.Set.of("swamp", "ancestral_forest", "fungal", "crystal", "glacial", "desert").contains(theme)
                        || com.towerofentropy.client.DimensionAtmospheres.bridgeRegistered()) {
                    renderedClientTicks = 0;
                    captureTheme = theme;
                    clientDimensionObserved = false;
                    expectedClientDimension = second.dimension();
                    stage = 8;
                } else advanceTheme(player, theme);
            } else if (stage == 8 && clientDimensionObserved) {
                long observationTicks = "desert".equals(captureTheme) ? 420 : 100;
                if (second.getGameTime() - enteredAt < observationTicks) return;
                samplePopulation(player, captureTheme);
                require(true, "surface_capture_" + captureTheme);
                if (com.towerofentropy.client.DimensionAtmospheres.bridgeRegistered())
                    require(atmosphereObserved, "atmosphere_profile_" + captureTheme);
                captureTheme = null;
                advanceTheme(player, THEMES[themeIndex]);
            } else if (stage == 7) {
                String theme = THEMES[themeIndex];
                var boss = second.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(32),
                        mob -> mob.getPersistentData().getBoolean("TowerDungeonGuardian")).stream().findFirst().orElse(null);
                if (boss == null || !boss.getPersistentData().contains("TowerRegionalVariant")) return;
                require(!boss.getPersistentData().getString("TowerRegionalVariant").equals("ORIGINAL"), "regional_palette_" + theme);
                var exit = expectedExit;
                boss.hurt(second.damageSources().genericKill(), Float.MAX_VALUE);
                use(player, exit);
                require(player.serverLevel() == server.overworld(), "guardian_exit_" + theme);
                secondFolder = DimensionType.getStorageFolder(second.dimension(), server.getWorldPath(LevelResource.ROOT));
                stage = 6;
            } else if (stage == 6 && server.getLevel(second.dimension()) == null && Files.notExists(secondFolder)) {
                require(true, "discard_" + THEMES[themeIndex]);
                if (++themeIndex == THEMES.length) stage = 9;
                else stage = 5;
            } else if (stage == 9) {
                String theme = waterRetests == 0 ? "swamp" : "ancestral_forest";
                require(command(player, "toe dungeon enter " + theme + " medium") == 1, "water_retest_" + theme);
                second = player.serverLevel();
                sampleWater(player, theme);
                require(command(player, "toe dungeon exit") == 1, "water_retest_exit_" + theme);
                secondFolder = DimensionType.getStorageFolder(second.dimension(), server.getWorldPath(LevelResource.ROOT));
                stage = 10;
            } else if (stage == 10 && server.getLevel(second.dimension()) == null && Files.notExists(secondFolder)) {
                if (++waterRetests == 2) stage = 11;
                else stage = 9;
            } else if (stage == 11) {
                require(command(player, "toe dungeon enter glacial hard") == 1, "hard_death_fixture");
                second = player.serverLevel();
                secondFolder = DimensionType.getStorageFolder(second.dimension(), server.getWorldPath(LevelResource.ROOT));
                require(com.towerofentropy.dimensions.TemporaryDimensions.mobLevel(second, 0, 150)
                        == com.towerofentropy.rpg.RpgData.level(com.towerofentropy.rpg.RpgData.data(player)) + 4,
                        "hard_level_offset");
                require(command(player, "execute positioned ~1 ~ ~ run toe mob spawn minecraft:zombie glacial elite explosive") == 1,
                        "admin_spawn_explosive_elite");
                explosiveFixture = second.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class,
                        player.getBoundingBox().inflate(3), mob -> mob.getPersistentData().getBoolean("TowerExplosiveMob"))
                        .stream().findFirst().orElseThrow();
                require(explosiveFixture.getOffhandItem().is(net.minecraft.world.item.Items.TNT), "explosive_visual_item");
                explosiveFixture.setNoAi(true);
                explosiveFixture.setTarget(player);
                explosiveMarker = player.blockPosition().north().below();
                second.setBlockAndUpdate(explosiveMarker, net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState());
                stage = 14;
            } else if (stage == 14 && explosiveFixture.isRemoved()) {
                require(second.getBlockState(explosiveMarker).is(net.minecraft.world.level.block.Blocks.OAK_PLANKS),
                        "affix_preserves_blocks");
                respawnRequested = true;
                player.hurt(second.damageSources().genericKill(), Float.MAX_VALUE);
                stage = 12;
            } else if (stage == 12 && player.isAlive() && player.serverLevel() == server.overworld()) {
                require(!player.getPersistentData().contains("TowerTemporaryReturn"), "death_clears_participation");
                stage = 13;
            } else if (stage == 13 && server.getLevel(second.dimension()) == null && Files.notExists(secondFolder)) {
                require(true, "death_unloads_empty_instance");
                end(true);
            }
        } catch (RuntimeException failure) {
            LogUtils.getLogger().error("Temporary dimension QA failed", failure);
            end(false);
        }
    }

    private static void useBlock(ServerPlayer player, BlockPos pos) {
        var level = player.serverLevel();
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static void use(ServerPlayer player, BlockPos pos) {
        var level = player.serverLevel();
        useBlock(player, pos);
        if (player.containerMenu instanceof com.towerofentropy.dimensions.DungeonEntryMenu menu) {
            require(player.serverLevel() == level && menu.stillValid(player), "difficulty_pending");
            require(menu.clickMenuButton(player, 1), "difficulty_confirmed");
        }
    }

    private static int command(ServerPlayer player, String command) {
        return player.serverLevel().getServer().getCommands().performPrefixedCommand(
                player.createCommandSourceStack().withPermission(4), command);
    }

    private static void sampleWater(ServerPlayer player, String theme) {
        var level = player.serverLevel();
        int wet = 0;
        for (int dx = -16; dx <= 16; dx += 8) for (int dz = -16; dz <= 16; dz += 8) {
            int x = player.blockPosition().getX() + dx, z = player.blockPosition().getZ() + dz;
            level.getChunk(x >> 4, z >> 4);
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (!level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) wet++;
        }
        LogUtils.getLogger().info("TOE_POLISH_WATER theme={} seed={} wet={} columns=25", theme, level.getSeed(), wet);
    }

    public static void samplePopulation(ServerPlayer player, String theme) {
        var level = player.serverLevel();
        var region = player.getBoundingBox().inflate(112, level.getHeight(), 112);
        var natural = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, region,
                mob -> mob.getPersistentData().getBoolean("TowerDungeonNaturalSpawn") && mob.isAlive());
        long surface = natural.stream().filter(mob -> level.canSeeSky(mob.blockPosition())).count();
        int weeds = level.getEntities((net.minecraft.world.entity.Entity) null, region,
                entity -> !entity.getUUID().equals(tumbleweedFixture)
                        && BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().equals("tumbleweed:tumbleweed")).size();
        LogUtils.getLogger().info("TOE_D006_POPULATION theme={} seed={} surface={} covered={} tumbleweed={}",
                theme, level.getSeed(), surface, natural.size() - surface, weeds);
    }

    private static final class SunProbe extends net.minecraft.world.entity.monster.Zombie {
        SunProbe(ServerLevel level) {
            super(net.minecraft.world.entity.EntityType.ZOMBIE,level);
        }

        boolean burnsInSun() {
            return isSunBurnTick();
        }
    }

    public static void checkSunProtection(ServerPlayer player,String theme) {
        var level=player.serverLevel();
        var mob=new SunProbe(level);
        mob.setPos(player.getX(),level.getMaxBuildHeight()-2,player.getZ());
        long time=level.getDayTime();
        level.setDayTime(6000);
        require(level.canSeeSky(mob.blockPosition()),"sun_exposed_"+theme);
        boolean solarIgnition=false;
        for(int i=0;i<100;i++) solarIgnition|=mob.burnsInSun();
        require(!solarIgnition,"sun_query_"+theme);
        level.setDayTime(time);
        mob.setSecondsOnFire(5);
        require(mob.isOnFire(),"ordinary_ignition_"+theme);
        if (!theme.equals("swamp")) return;
        var overworld=player.getServer().overworld();
        var control=new SunProbe(overworld);
        var spawn=overworld.getSharedSpawnPos();
        control.setPos(spawn.getX()+.5,overworld.getMaxBuildHeight()-2,spawn.getZ()+.5);
        long previous=overworld.getDayTime();
        boolean rain=overworld.isRaining(), thunder=overworld.isThundering();
        overworld.setDayTime(6000);
        overworld.setWeatherParameters(100,0,false,false);
        boolean burn=false;
        for(int i=0;i<160 && !burn;i++) burn=control.burnsInSun();
        overworld.setDayTime(previous);
        overworld.setWeatherParameters(100,0,rain,thunder);
        require(burn,"overworld_solar_control_"+theme);
    }

    private static void advanceTheme(ServerPlayer player, String theme) {
        if (themeIndex % 2 == 0) {
            require(command(player, "toe dungeon exit") == 1, "admin_exit_discards_" + theme);
            var server = player.serverLevel().getServer();
            secondFolder = DimensionType.getStorageFolder(second.dimension(), server.getWorldPath(LevelResource.ROOT));
            stage = 6;
        } else {
            require(command(player, "toe dungeon tp boss") == 1, "admin_boss_access_" + theme);
            expectedExit = player.blockPosition().south(15);
            stage = 7;
        }
    }

    private static void require(boolean condition, String name) {
        LogUtils.getLogger().info("TOE_TEMPORARY_CHECK {} {}", name, condition ? "PASS" : "FAIL");
        if (!condition) throw new IllegalStateException(name);
    }

    private static void end(boolean passed) {
        stage = 99;
        LogUtils.getLogger().info("TOE_TEMPORARY_RESULT {}", passed ? "PASS" : "FAIL");
        var client = Minecraft.getInstance();
        client.execute(client::stop);
    }
}
