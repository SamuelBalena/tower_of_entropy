package com.towerofentropy.client.qa;

import com.mojang.logging.LogUtils;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Random;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class ShaderBenchmark {
    private static final boolean ATMOSPHERE = Boolean.getBoolean("toe.atmosphere.qa");
    private static final boolean FULLSCREEN = Boolean.getBoolean("toe.benchmark.fullscreen");
    private static final int REPEATS = Integer.getInteger("toe.s001.repeat",1);
    private static int repetition;
    private static final int DISPLAY_WIDTH = Integer.getInteger("toe.s0016.width", 1920);
    private static final int DISPLAY_HEIGHT = Integer.getInteger("toe.s0016.height", 1080);
    private static final String EFFECT_PLAN = System.getProperty("toe.atmosphere.effects", "");
    private static final String[] EFFECT_TRIALS = EFFECT_PLAN.isBlank() ? new String[0] : EFFECT_PLAN.split(",");
    private static java.util.Properties referenceEffects;
    private static String effectSuffix = "";
    private static EquippedLightFixture equippedFixture;
    private static final String[] ATMOSPHERE_SCENES = {
        "aurora_snowy_plains", "aurora_ice_spikes", "aurora_frozen_ocean", "aurora_snowy_taiga",
        "aurora_grove", "aurora_frozen_peaks", "aurora_dusk", "aurora_desert", "fog_forest_dawn",
        "fog_forest_noon", "fog_swamp", "fog_mountain", "fog_plains_dawn", "fog_rain", "fog_storm",
        "aa_forest", "aa_roof", "aa_motion", "material_armor", "camera_tunnel", "combat", "waterside_village",
        "material_water", "material_lava", "material_ores", "material_nether", "material_end", "aa_stars"
    };
    private static final boolean ENABLED = Boolean.getBoolean("toe.s001.bench");
    private static final String[] BASE_SCENES = {"forest", "plains", "cave", "water", "underwater", "night_torches",
            "crowd", "armor", "camera_tunnel", "camera_restore", "golden_hour", "rain", "combat", "camera_tunnel_opaque", "camera_tunnel_clear", "village_still", "village_walk", "village_sprint", "village_turn", "village_shoulder", "dawn", "sunset", "village_night", "village_rain",
            "sky_sunrise", "sky_morning", "sky_noon", "sky_afternoon", "sky_sunset", "sky_dusk", "sky_night",
            "lake_shallow", "river_trees", "lake_deep", "water_sunset", "water_moon", "water_rain",
            "water_swim", "water_submerged", "waterside_village", "water_cave", "water_turn", "water_edge",
            "lava_pool", "lava_nether", "lava_river", "lava_fall", "lava_cave", "lava_water", "lava_obsidian",
            "lava_day", "lava_night", "lava_player", "lava_turn", "lava_close", "lava_mobs",
            "material_stone", "material_brick", "material_wood", "material_metals", "material_copper",
            "material_ores", "material_ice", "material_rain", "material_rake", "material_dusk",
            "material_torch", "material_armor", "material_mining", "material_water", "material_lava",
            "aa_forest", "aa_roof", "material_glass", "material_emission", "material_block_entities",
            "material_nether", "material_end", "aa_motion", "aa_stars", "material_soils"};
    private static final String[] SCENES = java.util.stream.Stream.concat(java.util.Arrays.stream(BASE_SCENES),
            java.util.Arrays.stream(AtmosphereGallery.SCENES).map(AtmosphereGallery.Scene::name)).toArray(String[]::new);
    private static final boolean S0013 = Boolean.getBoolean("toe.s0013.qa");
    private static final int ORIGINAL_SCENES = 15;
    private static final int[] SHARPNESS_SCENES = {15, 16, 17, 18, 19, 12, 3, 8};
    private static final boolean S0014 = Boolean.getBoolean("toe.s0014.qa");
    private static final boolean S0015 = Boolean.getBoolean("toe.s0015.qa");
    private static final boolean S0016 = Boolean.getBoolean("toe.s0016.qa");
    private static final boolean LAVA = Boolean.getBoolean("toe.s00161.qa");
    private static final int[] LAVA_SCENES = Boolean.getBoolean("toe.s00161.quick")
            ? new int[]{44, 43, 46, 47}
            : new int[]{43, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 55, 44};
    private static final boolean MATERIALS = Boolean.getBoolean("toe.s0017.qa");
    private static final int[] MATERIAL_SCENES = Boolean.getBoolean("toe.s0017.quick")
            ? new int[]{58, 59, 64, 67, 69}
            : new int[]{56, 57, 58, 59, 60, 61, 62, 63, 64, 65, 66, 67, 68, 69, 70};
    private static final boolean UNIVERSAL = Boolean.getBoolean("toe.universal.qa");
    private static final int[] UNIVERSAL_SCENES = Boolean.getBoolean("toe.universal.metal")
            ? new int[]{59} : Boolean.getBoolean("toe.universal.quick")
            ? new int[]{71, 72, 59, 67, 69, 70, 61, 78}
            : new int[]{56, 58, 59, 61, 62, 64, 67, 69, 70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 80};
    private static final int[] WATER_SCENES = Boolean.getBoolean("toe.s0016.quick")
            ? new int[]{31, 32, 34, 35, 39, 41}
            : new int[]{31, 32, 33, 34, 35, 36, 7, 37, 38, 39, 40, 41, 42, 8, 9, 12};
    private static final int[] SKY_SCENES = {24, 25, 26, 27, 28, 29, 30, 0, 3, 7, 8, 9, 12, 4};
    private static final int[] LIGHTING_SCENES = {15, 0, 1, 20, 21, 22, 23, 7, 8, 9, 12, 4, 3};
    private static int selectedScene = -1;
    private static final int Y = 108;
    private static final int WARMUP = Integer.getInteger("toe.s001.warmup", 48);
    private static final int END = WARMUP + Integer.getInteger("toe.s001.measure", 60);
    private static final boolean LIGHT_PROFILE = Boolean.getBoolean("toe.equippedLight.profile");
    private static final LightingFrameProfile lightingProfile = new LightingFrameProfile();
    private static final ArrayList<Double> samples = new ArrayList<>();
    private static final ArrayList<Zombie> mobs = new ArrayList<>();
    private static int titleTicks, scene = -1, tick;
    private static long lastFrame, initialArmor, initialComposites;
    private static long initialDraws, initialPipeline, initialCapture, initialComposite, initialOculus, initialOculusBinds;
    private static volatile boolean ready;
    private static volatile RuntimeException preparationFailure;
    private static float lavaOceanYaw;
    private static boolean opening;

    @SubscribeEvent
    public static void client(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (!opening && mc.screen instanceof TitleScreen && mc.getOverlay() == null && ++titleTicks > 40) {
            opening = true;
            if (Boolean.getBoolean("toe.materials.inventory")) {
                VanillaMaterialInventory.write(mc);
                mc.stop();
                return;
            }
            mc.options.pauseOnLostFocus = false;
            if (FULLSCREEN) {
                BenchmarkDisplay.select(mc, DISPLAY_WIDTH, DISPLAY_HEIGHT);
            } else if (System.getProperty("toe.s0016.width") != null) {
                if (mc.getWindow().isFullscreen()) mc.getWindow().toggleFullScreen();
                mc.getWindow().setWindowed(Integer.getInteger("toe.s0016.width"), Integer.getInteger("toe.s0016.height"));
            }
            mc.createWorldOpenFlows().loadLevel(mc.screen, "Global Survival one");
        }
        if (preparationFailure != null) throw preparationFailure;
        boolean inventoryCapture = ATMOSPHERE && scene == 5 && ready && tick >= WARMUP - 20 && tick < WARMUP - 12;
        if (mc.player == null || (mc.screen != null && !inventoryCapture)) return;
        if (scene < 0) {
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
            mc.options.hideGui = true;
            if (!FULLSCREEN) BenchmarkDisplay.logWindow(mc, DISPLAY_WIDTH, DISPLAY_HEIGHT);
            LogUtils.getLogger().info("TOE_S001_SETUP shader={} gpu={} gl={} size={}x{} distance={} vsync={}",
                    shaderActive(), GL11.glGetString(GL11.GL_RENDERER), GL11.glGetString(GL11.GL_VERSION),
                    mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.options.renderDistance().get(),
                    mc.options.enableVsync().get());
            scene = Integer.getInteger("toe.s001.scene", 0) - 1;
            advance(mc);
        }
        if (!ready || scene >= SCENES.length) return;
        ++tick;
        if (ATMOSPHERE) {
            String name = SCENES[scene];
            if (name.equals("expansion_rain_motion") || name.equals("expansion_snow_motion")) {
                mc.player.setYRot(-91.0F + 20.0F * (float)Math.sin(tick * 0.06));
            }
            if (name.equals("expansion_rain_transition") && (tick == WARMUP || tick == (WARMUP + END) / 2)) {
                var server = mc.getSingleplayerServer();
                var playerId = mc.player.getUUID();
                boolean raining = tick == WARMUP;
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(playerId);
                    if (player != null) AtmosphereGallery.transitionRain(player, raining);
                });
            }
        }
        if (ATMOSPHERE && SCENES[scene].equals("aurora_boundary")) {
            if (tick == 25 || tick == 45 || tick == 95) {
                Screenshot.grab(new File("."), "s002-boundary-" + tick + ".png", mc.getMainRenderTarget(), ignored -> {});
            }
            if (tick == 30) {
                var server = mc.getSingleplayerServer();
                var playerId = mc.player.getUUID();
                server.execute(() -> {
                    try {
                        AtmosphereGallery.crossBoundary(server.getPlayerList().getPlayer(playerId));
                    } catch (RuntimeException failure) {
                        preparationFailure = failure;
                    }
                });
            }
        }
        if (ATMOSPHERE && (SCENES[scene].equals("expansion_wind") || SCENES[scene].equals("expansion_dry"))
                && (tick == WARMUP - 20 || tick == WARMUP))
            Screenshot.grab(new File("."), "s002-" + SCENES[scene] + effectSuffix + "-" + tick + ".png",
                mc.getMainRenderTarget(), ignored -> {});
        if (ATMOSPHERE && SCENES[scene].equals("expansion_held_light")) {
            mc.options.keyUp.setDown(tick >= WARMUP && tick < WARMUP + 24);
            if (tick == WARMUP && !mc.player.getMainHandItem().is(Items.TORCH))
                throw new IllegalStateException("The client must be holding a torch for " + SCENES[scene]);
            if (tick == WARMUP || tick == WARMUP + 24)
                Screenshot.grab(new File("."), "s002-held-light" + effectSuffix + "-" + tick + ".png", mc.getMainRenderTarget(), ignored -> {});
        }
        if (ATMOSPHERE && SCENES[scene].startsWith("equipped_"))
            equippedFixture.tick(mc, SCENES[scene], tick, WARMUP);
        if (ATMOSPHERE && scene == 5) captureHud(mc);
        if (S0013) sharpnessInput(mc);
        if ((S0016 || ATMOSPHERE) && scene == 37) {
            mc.options.keyUp.setDown(tick >= 24);
            mc.options.keySprint.setDown(tick >= 24);
        }
        if ((S0016 || ATMOSPHERE) && scene == 41) mc.player.setYRot(39.0f * (float)Math.sin(tick * 0.23f));
        if (LAVA && scene == 44) {
            mc.player.setYRot(lavaOceanYaw);
            mc.player.setXRot(14.0f);
        }
        if (LAVA && scene == 53) mc.player.setYRot(34.0f * (float)Math.sin(tick * .27f));
        if (MATERIALS && scene == 68 && tick >= 30 && tick % 6 == 0) {
            // Reuse the normal input path so the mining animation and block interaction are exercised.
            mc.options.keyAttack.setDown(true);
            net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.Type.MOUSE.getOrCreate(0));
        }
        if (UNIVERSAL && scene == 71 && Boolean.getBoolean("toe.universal.switch")) {
            if (tick == WARMUP + 8) {
                Screenshot.grab(new File("."), "s001-aa-before-resize.png", mc.getMainRenderTarget(), ignored -> {});
                mc.getWindow().setWindowed(1280, 720);
                reloadHigh(Boolean.getBoolean("toe.atmosphere.switch"));
            }
            if (tick == END - 8) {
                LogUtils.getLogger().info("TOE_{}_SWITCH shader={} size={}x{}",
                        Boolean.getBoolean("toe.atmosphere.switch") ? "SMAA" : "FXAA", shaderActive(),
                        mc.getWindow().getWidth(), mc.getWindow().getHeight());
                Screenshot.grab(new File("."), "s001-aa-after-resize.png", mc.getMainRenderTarget(), ignored -> {});
            }
        }
        if ((UNIVERSAL || ATMOSPHERE) && scene == 78) {
            mc.player.setYRot(-90.0f + 34.0f * (float)Math.sin(tick * 0.24));
            if (!ATMOSPHERE && (tick == WARMUP + 12 || tick == WARMUP + 36))
                Screenshot.grab(new File("."), "s001-aa-motion-" + tick + ".png", mc.getMainRenderTarget(), ignored -> {});
        }
        if (ATMOSPHERE && (scene == 78 || scene == 41) && tick >= WARMUP - 16 && tick < WARMUP - 8) {
            Screenshot.grab(new File("."), "s002-sequence-" + SCENES[scene] + "-" + (tick - WARMUP + 16) + ".png",
                    mc.getMainRenderTarget(), ignored -> {});
        }
        if (scene == 12) {
            int attackTick = tick - (WARMUP - 48);
            if (attackTick == 43 || attackTick == 65 || attackTick == 86) attack();
        }
        if (tick == WARMUP) {
            if (FULLSCREEN) BenchmarkDisplay.verify(mc, DISPLAY_WIDTH, DISPLAY_HEIGHT);
            samples.clear();
            if (LIGHT_PROFILE) lightingProfile.reset();
            lastFrame = 0;
            initialArmor = counter("PlayerRendererR3", "armorDraws");
            initialComposites = counter("ContextualPlayerLayer", "composites");
            initialDraws = counter("PlayerRendererR3", "drawCalls");
            initialPipeline = counter("PlayerRendererR3", "pipelineNanos");
            initialCapture = counter("ContextualPlayerLayer", "captureNanos");
            initialComposite = counter("ContextualPlayerLayer", "compositeNanos");
            initialOculus = counter("ContextualPlayerLayer", "oculusComposites");
            initialOculusBinds = counter("ContextualPlayerLayer", "oculusCaptureBinds");
        }
        if (tick == END) {
            if (FULLSCREEN) BenchmarkDisplay.verify(mc, DISPLAY_WIDTH, DISPLAY_HEIGHT);
            report(mc);
            Screenshot.grab(new File("."), "s001-" + SCENES[scene] + effectSuffix + ".png",
                    mc.getMainRenderTarget(), ignored -> {});
            if (Boolean.getBoolean("toe.s001.oneScene")) {
                if (++repetition < REPEATS) {
                    ready=false;
                    tick=0;
                    var server=mc.getSingleplayerServer();
                    var id=mc.player.getUUID();
                    server.execute(()->{
                        try {
                            prepare(server.getPlayerList().getPlayer(id),scene);
                            ready=true;
                        } catch (RuntimeException failure) {
                            preparationFailure=failure;
                        }
                    });
                    return;
                }
                mc.stop();
                return;
            }
            advance(mc);
        }
    }

    @SubscribeEvent
    public static void render(TickEvent.RenderTickEvent event) {
        if (!ENABLED || !ready || tick < WARMUP || tick >= END) return;
        if (LIGHT_PROFILE) lightingProfile.sample(event.phase);
        if (event.phase != TickEvent.Phase.END) return;
        long now = System.nanoTime();
        if (lastFrame != 0) samples.add((now - lastFrame) / 1e6);
        lastFrame = now;
    }

    private static void advance(Minecraft mc) {
        ready = false;
        tick = 0;
        if (ATMOSPHERE) {
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
        }
        if (EFFECT_TRIALS.length > 0) {
            selectEffectTrial();
        } else if (ATMOSPHERE) {
            String[] requested = System.getProperty("toe.atmosphere.scenes", String.join(",", ATMOSPHERE_SCENES)).split(",");
            scene = ++selectedScene < requested.length ? java.util.Arrays.asList(SCENES).indexOf(requested[selectedScene]) : SCENES.length;
            if (scene < 0) throw new IllegalArgumentException("Unknown atmosphere QA scene " + requested[selectedScene]);
            if (selectedScene == 0 || scene == BASE_SCENES.length) tick = -100;
        } else if (S0013) {
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
            scene = ++selectedScene < SHARPNESS_SCENES.length ? SHARPNESS_SCENES[selectedScene] : SCENES.length;
        } else if (S0014) {
            scene = ++selectedScene < LIGHTING_SCENES.length ? LIGHTING_SCENES[selectedScene] : SCENES.length;
        } else if (S0015) {
            scene = ++selectedScene < SKY_SCENES.length ? SKY_SCENES[selectedScene] : SCENES.length;
        } else if (UNIVERSAL) {
            scene = ++selectedScene < UNIVERSAL_SCENES.length ? UNIVERSAL_SCENES[selectedScene] : SCENES.length;
        } else if (MATERIALS) {
            mc.options.keyAttack.setDown(false);
            scene = ++selectedScene < MATERIAL_SCENES.length ? MATERIAL_SCENES[selectedScene] : SCENES.length;
        } else if (LAVA) {
            scene = ++selectedScene < LAVA_SCENES.length ? LAVA_SCENES[selectedScene] : SCENES.length;
        } else if (S0016) {
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
            scene = ++selectedScene < WATER_SCENES.length ? WATER_SCENES[selectedScene] : SCENES.length;
        } else {
            ++scene;
        }
        if (scene >= (S0013 || S0014 || S0015 || S0016 || LAVA || MATERIALS || UNIVERSAL || ATMOSPHERE ? SCENES.length : ORIGINAL_SCENES)) {
            if (equippedFixture != null) equippedFixture.setClientScene(mc, "");
            mc.stop();
            return;
        }
        mc.options.setCameraType((scene >= 7 && scene <= 9) || (scene >= 12 && scene < 24) || scene == 37 || scene == 52 || scene == 67
                ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
        if (ATMOSPHERE && SCENES[scene].startsWith("equipped_") && equippedFixture == null)
            equippedFixture = EquippedLightFixture.load();
        if (equippedFixture != null) equippedFixture.setClientScene(mc, SCENES[scene]);
        setMinimumOpacity(scene == 13 ? 1.0 : scene == 14 ? 0.0 : .12);
        if (S0013 || S0014) setCameraOption("RIGHT_SHOULDER", true);
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        int stage = scene;
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(id);
            if (player == null) throw new IllegalStateException("Missing benchmark player");
            try {
                prepare(player, stage);
                ready = true;
            } catch (RuntimeException failure) {
                preparationFailure = failure;
            }
        });
    }

    private static void selectEffectTrial() {
        if (++selectedScene >= EFFECT_TRIALS.length * 2) {
            scene = SCENES.length;
            return;
        }
        String[] trial = EFFECT_TRIALS[selectedScene / 2].split("=", 2);
        if (trial.length != 2) throw new IllegalArgumentException("Expected OPTION=scene: " + EFFECT_TRIALS[selectedScene / 2]);
        scene = java.util.Arrays.asList(SCENES).indexOf(trial[1]);
        if (scene < 0) throw new IllegalArgumentException("Unknown effect QA scene " + trial[1]);
        boolean enabled = selectedScene % 2 == 0;
        effectSuffix = "-" + trial[0] + (enabled ? "-on" : "-off");
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            if (referenceEffects == null) {
                referenceEffects = new java.util.Properties();
                // Oculus rewrites its live preferences to omit options that equal pack defaults.
                try (var input = java.nio.file.Files.newInputStream(java.nio.file.Path.of("effect-reference.properties"))) {
                    referenceEffects.load(input);
                }
            }
            var options = new java.util.Properties();
            options.putAll(referenceEffects);
            String value = options.getProperty(trial[0]);
            if (value == null || value.equals("0"))
                throw new IllegalStateException("The reference preset must enable " + trial[0]);
            if (!enabled) options.setProperty(trial[0], "0");
            iris.getMethod("queueShaderPackOptionsFromProperties", java.util.Properties.class).invoke(null, options);
            iris.getMethod("reload").invoke(null);
            String active = shaderActive();
            if (active.equals("off") || active.equals("no-loader"))
                throw new IllegalStateException("Oculus is inactive for " + effectSuffix);
            LogUtils.getLogger().info("TOE_S002_EFFECT {}={} scene={} shader={}", trial[0],
                    options.getProperty(trial[0]), SCENES[scene], active);
        } catch (ReflectiveOperationException | java.io.IOException failure) {
            throw new IllegalStateException("Unable to load effect trial " + effectSuffix, failure);
        }
    }

    private static void report(Minecraft mc) {
        if (samples.isEmpty()) throw new IllegalStateException("Benchmark recorded no frames");
        if (LIGHT_PROFILE) lightingProfile.report(SCENES[scene] + effectSuffix);
        samples.sort(Comparator.naturalOrder());
        int n = samples.size();
        double average = samples.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
        int tail = Math.max(1, (int)Math.ceil(n * .01));
        double worst = samples.subList(n - tail, n).stream().mapToDouble(Double::doubleValue).average().orElseThrow();
        double p95 = samples.get((int)Math.ceil(n * .95) - 1);
        double p99 = samples.get((int)Math.ceil(n * .99) - 1);
        if (FULLSCREEN || ATMOSPHERE) {
            int tailPointOne = (int)Math.ceil(n * .001);
            double lowPointOne = n < 1000 ? Double.NaN
                    : 1000 / samples.subList(n - tailPointOne, n).stream().mapToDouble(Double::doubleValue).average().orElseThrow();
            LogUtils.getLogger().info("TOE_BENCH_FRAME {} meanMs={} p95Ms={} p99Ms={} lowPointOne={}",
                    SCENES[scene] + effectSuffix, average, p95, p99, lowPointOne);
        }
        LogUtils.getLogger().info("TOE_S001_RESULT {} n={} fps={} low={} p95={} opacity={} armor={} composites={} dimension={}",
                SCENES[scene] + effectSuffix, n, 1000 / average, 1000 / worst, p95, opacity(mc),
                delta("PlayerRendererR3", "armorDraws", initialArmor), delta("ContextualPlayerLayer", "composites", initialComposites),
                mc.level.dimension().location());
        if(REPEATS>1) {
            var runtime=Runtime.getRuntime();
            LogUtils.getLogger().info("TOE_EXTERNAL_FRAME repeat={} meanMs={} p95Ms={} p99Ms={} framebuffer={}x{} heapMiB={}",
                    repetition+1,average,p95,p99,mc.getWindow().getWidth(),mc.getWindow().getHeight(),
                    (runtime.totalMemory()-runtime.freeMemory())/1048576);
        }
        long draws = delta("PlayerRendererR3", "drawCalls", initialDraws);
        long blends = delta("ContextualPlayerLayer", "composites", initialComposites);
        LogUtils.getLogger().info("TOE_S0011_TIMING {} p99={} draws={} r3Ms={} captureMs={} compositeMs={}",
                SCENES[scene] + effectSuffix, p99, draws, meanMillis(delta("PlayerRendererR3", "pipelineNanos", initialPipeline), draws),
                meanMillis(delta("ContextualPlayerLayer", "captureNanos", initialCapture), blends),
                meanMillis(delta("ContextualPlayerLayer", "compositeNanos", initialComposite), blends));
        LogUtils.getLogger().info("TOE_S0011_OCULUS {} composites={} binds={}", SCENES[scene],
                delta("ContextualPlayerLayer", "oculusComposites", initialOculus),
                delta("ContextualPlayerLayer", "oculusCaptureBinds", initialOculusBinds));
        if (S0014 || S0015 || S0016) {
            LogUtils.getLogger().info("TOE_S0014_WEATHER {} time={} rain={}", SCENES[scene],
                    mc.level.getDayTime(), mc.level.getRainLevel(1.0f));
        }
        if (S0016 && (scene == 37 || scene == 38 || scene == 41)) {
            LogUtils.getLogger().info("TOE_S0016_MOTION {} swimming={} submerged={} pos={} yaw={}",
                    SCENES[scene], mc.player.isSwimming(), mc.player.isUnderWater(),
                    mc.player.position(), mc.player.getYRot());
        }
    }

    private static void captureHud(Minecraft mc) {
        if (tick == WARMUP - 24) mc.options.hideGui = false;
        if (tick == WARMUP - 20) {
            Screenshot.grab(new File("."), "s002-hud.png", mc.getMainRenderTarget(), ignored -> {});
            mc.setScreen(new InventoryScreen(mc.player));
        }
        if (tick == WARMUP - 12) {
            if (!(mc.screen instanceof AbstractContainerScreen<?>))
                throw new IllegalStateException("Inventory screen was not open for the screenshot");
            Screenshot.grab(new File("."), "s002-inventory.png", mc.getMainRenderTarget(), ignored -> {});
            mc.setScreen(null);
            mc.options.hideGui = true;
        }
    }

    private static double meanMillis(long nanos, long count) {
        return count <= 0 ? 0 : nanos / (count * 1e6);
    }

    private static void sharpnessInput(Minecraft mc) {
        boolean moving = tick >= 35 && tick <= END && (scene == 16 || scene == 17);
        mc.options.keyUp.setDown(moving);
        mc.options.keySprint.setDown(moving && scene == 17);
        if (scene == 18 && tick >= 36) mc.player.setYRot(54f * (float)Math.sin((tick - 36) * .27));
        if (scene == 19 && tick == 78) setCameraOption("RIGHT_SHOULDER", false);
        if (tick == END) {
            String clip = activeClip();
            LogUtils.getLogger().info("TOE_S0013_VISUAL {} clip={} sprint={} pos={} yaw={}",
                    SCENES[scene], clip,
                    mc.player.isSprinting(), mc.player.position(), mc.player.getYRot());
        }
    }

    private static String activeClip() {
        try {
            var type = Class.forName("com.towerofentropy.client.PlayerRendererR3");
            var controller = type.getMethod("controller").invoke(null);
            return controller == null ? "" : (String)controller.getClass().getMethod("getAnimationName").invoke(controller);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not query the R3 clip", error);
        }
    }

    private static void setMinimumOpacity(double opacity) {
        setCameraOption("FADE_MINIMUM", opacity);
    }

    private static void setCameraOption(String field, Object option) {
        try {
            var settings = Class.forName("com.towerofentropy.client.camera.CameraSettings");
            var minimum = settings.getDeclaredField(field);
            minimum.setAccessible(true);
            var value = minimum.get(null);
            if (!option.equals(value.getClass().getMethod("get").invoke(value))) {
                value.getClass().getMethod("set", Object.class).invoke(value, option);
            }
        } catch (ClassNotFoundException standalone) {
            // The standalone fixture uses the vanilla camera.
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not configure the camera benchmark", failure);
        }
    }

    private static void attack() {
        try {
            Class.forName("com.towerofentropy.animation.ActionNetwork")
                    .getMethod("requestAttack", boolean.class).invoke(null, false);
        } catch (ClassNotFoundException standalone) {
            // Combat is measured with the complete mod only.
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not trigger a benchmark attack", failure);
        }
    }

    private static long counter(String type, String field) {
        try {
            return Class.forName("com.towerofentropy.client." + type).getField(field).getLong(null);
        } catch (ClassNotFoundException missing) {
            return -1;
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not read renderer counter", error);
        }
    }

    private static long delta(String type, String field, long start) {
        return start < 0 ? -1 : counter(type, field) - start;
    }

    private static float opacity(Minecraft mc) {
        try {
            var camera = Class.forName("com.towerofentropy.client.camera.ShoulderCamera");
            return (float)camera.getMethod("characterOpacity", Minecraft.class).invoke(null, mc);
        } catch (ClassNotFoundException missing) {
            return Float.NaN;
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not read camera opacity", error);
        }
    }

    private static String shaderActive() {
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            var active = (boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null));
            if (!active) return "off";
            var iris = Class.forName("net.irisshaders.iris.Iris");
            var pack = ((java.util.Optional<?>)iris.getMethod("getCurrentPack").invoke(null)).orElseThrow();
            var dimension = iris.getMethod("getCurrentDimension");
            var program = pack.getClass().getMethod("getProgramSet", dimension.getReturnType())
                    .invoke(pack, dimension.invoke(null));
            var directives = program.getClass().getMethod("getPackDirectives").invoke(program);
            var shadow = directives.getClass().getMethod("getShadowDirectives").invoke(directives);
            var size = shadow.getClass().getMethod("getResolution").invoke(shadow);
            if (S0014) {
                LogUtils.getLogger().info("TOE_S0014_SHADOW range={} renderMultiplier={}",
                        shadow.getClass().getMethod("getDistance").invoke(shadow),
                        shadow.getClass().getMethod("getDistanceRenderMul").invoke(shadow));
            }
            return iris.getMethod("getCurrentPackName").invoke(null) + "/"
                    + pack.getClass().getMethod("getProfileInfo").invoke(pack) + " shadow=" + size;
        } catch (ClassNotFoundException missing) {
            return "no-loader";
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not query Oculus", error);
        }
    }

    private static void prepare(ServerPlayer player, int stage) {
        if (stage >= BASE_SCENES.length) {
            var scene = AtmosphereGallery.SCENES[stage - BASE_SCENES.length];
            if (scene.name().startsWith("equipped_env_")) {
                int location = switch (scene.name()) {
                    case "equipped_env_cave" -> 2;
                    case "equipped_env_forest" -> 0;
                    case "equipped_env_village" -> 22;
                    default -> throw new IllegalArgumentException(scene.name());
                };
                prepare(player, location);
                var level = player.serverLevel();
                level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, level.getServer());
                level.setDayTime(scene.time());
                player.getInventory().clearContent();
                player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TORCH));
            } else if (scene.name().startsWith("equipped_")) {
                equippedFixture.prepare(player, scene.name());
            } else if (scene.name().startsWith("expansion_nether_")) {
                prepareMaterialGallery(player, 76);
                AtmosphereGallery.prepareNether(player, scene);
            } else {
                AtmosphereGallery.prepare(player, scene);
            }
            return;
        }
        if (stage >= 56) {
            prepareMaterialGallery(player, stage);
            return;
        }
        if (stage >= 43) {
            prepareLava(player, stage);
            return;
        }
        ServerLevel level = ATMOSPHERE ? player.getServer().overworld() : player.serverLevel();
        if (ATMOSPHERE && stage == 5) player.setGameMode(GameType.SURVIVAL);
        if (stage == 0 || (S0013 || S0014) && stage == 15 || S0015 && stage == 24 || S0016 && stage == 31 || Boolean.getBoolean("toe.s001.oneScene")) {
            level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
            level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS).set(false, level.getServer());
            player.setGameMode(GameType.SURVIVAL);
            player.setInvulnerable(true);
            player.getInventory().clearContent();
        }
        for (var mob : mobs) mob.discard();
        mobs.clear();
        for (var item : level.getEntitiesOfClass(ItemEntity.class, new AABB(-20, Y - 5, -16, 20, Y + 15, 30))) item.discard();
        var random = new Random(30791);
        boolean rain = stage == 11 || stage == 23 || stage == 36;
        level.setWeatherParameters(rain ? 0 : 10000, rain ? 10000 : 0, rain, false);
        if (S0016 || ATMOSPHERE && stage >= 31 && stage <= 42) {
            level.setRainLevel(rain ? 1.0f : 0.0f);
            level.setThunderLevel(0.0f);
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                    net.minecraft.network.protocol.game.ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,
                    rain ? 1.0f : 0.0f));
            level.setDayTime(switch (stage) {
                case 34 -> 12400;
                case 35 -> 14800;
                default -> 3900;
            });
        } else if (S0015) {
            level.setDayTime(switch (stage) {
                case 24 -> 23600;
                case 25 -> 2300;
                case 26 -> 6000;
                case 27 -> 8800;
                case 28 -> 12400;
                case 29 -> 13000;
                case 30 -> 14800;
                default -> stage == 3 ? 8500 : 3800;
            });
        } else if (S0014) {
            level.setRainLevel(rain ? 1.0f : 0.0f);
            level.setThunderLevel(0.0f);
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                    net.minecraft.network.protocol.game.ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,
                    rain ? 1.0f : 0.0f));
            level.setDayTime(switch (stage) {
                case 0, 1, 15 -> 3500;
                case 20 -> 1200;
                case 21 -> 11200;
                case 22 -> 17000;
                default -> 6000;
            });
        } else {
            level.setDayTime(stage == 5 ? 17700 : (stage == 8 || stage == 13 || stage == 14) ? 3000 : stage == 0 ? 1500 : stage == 10 ? 11400 : 5500);
        }
        for (int x = -16; x <= 16; x++) for (int z = -12; z <= 25; z++) {
            put(level, x, Y - 2, z, Blocks.STONE);
            put(level, x, Y - 1, z, stage == 2 || stage == 8 || stage == 13 || stage == 14 ? Blocks.STONE
                    : stage == 3 || stage == 4 ? Blocks.SAND : Blocks.GRASS_BLOCK);
            for (int y = 0; y <= 7; y++) put(level, x, Y + y, z, Blocks.AIR);
            if (S0016 && stage < 31) {
                for (int y = -8; y < -2; y++) put(level, x, Y + y, z, Blocks.STONE);
            }
            if (stage == 0 || stage == 1 || stage == 5 || stage == 7 || stage == 10 || stage == 11 || stage >= 24) {
                int r = random.nextInt(24);
                if (Math.abs(x) > 2 || Math.abs(z) > 3) {
                    if (r < 3) put(level, x, Y, z, r == 0 ? Blocks.ALLIUM : r == 1 ? Blocks.POPPY : Blocks.DANDELION);
                    if (r >= 3 && r < 8) put(level, x, Y, z, Blocks.GRASS);
                }
            }
        }
        if (stage >= 31) {
            prepareWater(player, stage);
            return;
        }
        switch (stage) {
            case 0 -> {
                for (int x = -12; x <= 12; x += 6) for (int z = 3; z <= 23; z += 6) {
                    int px = x + random.nextInt(3) - 1, pz = z + random.nextInt(3) - 1;
                    for (int y = 0; y < 5; y++) put(level, px, Y + y, pz, Blocks.OAK_LOG);
                    for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                        for (int dy = 3; dy <= 6; dy++)
                            if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy - 4) <= 4 && !(dx == 0 && dz == 0 && dy < 5))
                                level.setBlock(new BlockPos(px + dx, Y + dy, pz + dz),
                                        Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), Block.UPDATE_CLIENTS);
                }
            }
            case 1 -> {
                if (S0014) {
                    for (int x = 5; x <= 13; ++x) for (int z = 7; z <= 16; ++z)
                        for (int y = 0; y < Math.min(5, x - 4); ++y)
                            put(level, x, Y + y, z, y < 2 ? Blocks.STONE : Blocks.GRASS_BLOCK);
                }
            }
            case 2 -> {
                for (int x = -12; x <= 12; x++) for (int z = -8; z <= 19; z++)
                    for (int y = 0; y <= 4; y++)
                        if (y == 4 || Math.abs(x) == 12 || z == -8 || z == 19)
                            put(level, x, Y + y, z, random.nextInt(4) == 0 ? Blocks.TUFF : Blocks.DEEPSLATE);
                for (int z = 3; z < 18; z += 5) put(level, z % 2 == 0 ? 4 : -4, Y, z, Blocks.TORCH);
            }
            case 3, 4 -> {
                for (int x = -12; x <= 12; x++) for (int z = 2; z <= 22; z++)
                    for (int y = 0; y <= 2; y++)
                        put(level, x, Y + y, z, Math.abs(x) == 12 || z == 22 || z == 2 ? Blocks.SANDSTONE : Blocks.WATER);
                for (int x = -8; x <= 8; x += 4) for (int z = 6; z <= 18; z += 6)
                    put(level, x, Y - 1, z, Blocks.PRISMARINE);
            }
            case 5 -> {
                for (int x = -12; x <= 12; x += 4) for (int z = 2; z <= 22; z += 5) {
                    put(level, x, Y, z, Blocks.COBBLESTONE);
                    put(level, x, Y + 1, z, Blocks.TORCH);
                }
            }
            case 6 -> {
                for (int x = -9; x <= 9; x += 2) for (int z = 4; z < 16; z += 2) {
                    var mob = EntityType.ZOMBIE.create(level);
                    if (mob == null) continue;
                    mob.setNoAi(true);
                    mob.setInvulnerable(true);
                    mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                    mob.setPos(x + .5, Y, z + .5);
                    level.addFreshEntity(mob);
                    mobs.add(mob);
                }
            }
            case 8, 13, 14 -> {
                for (int x = -3; x <= 3; x++) for (int z = -6; z <= 4; z++) put(level, x, Y + 2, z, Blocks.STONE);
                for (int x = -1; x <= 1; x++) for (int y = 0; y < 2; y++) put(level, x, Y + y, 3, Blocks.DIAMOND_ORE);
            }
            case 15, 16, 17, 18, 19, 20, 21, 22, 23 -> {
                village(level);
                if (S0014) {
                    for (int z = 3; z <= 23; z += 5) {
                        put(level, -2, Y, z, Blocks.COBBLESTONE_WALL);
                        put(level, -2, Y + 1, z, Blocks.COBBLESTONE_WALL);
                        put(level, -2, Y + 2, z, Blocks.LANTERN);
                    }
                }
            }
            case 28, 29 -> {
                for (int z : new int[]{-11, -6, 3, 8}) {
                    for (int x = -15; x <= -10; ++x) for (int dz = 0; dz < 4; ++dz) {
                        boolean wall = x == -15 || x == -10 || dz == 0 || dz == 3;
                        if (wall) for (int y = 0; y < 3; ++y) put(level, x, Y + y, z + dz, Blocks.OAK_PLANKS);
                        put(level, x, Y + 3, z + dz, Blocks.SPRUCE_PLANKS);
                        if (dz == 1 || dz == 2) put(level, x, Y + 4, z + dz, Blocks.SPRUCE_PLANKS);
                    }
                    put(level, -10, Y + 1, z + 1, Blocks.GLASS);
                    put(level, -9, Y, z + 2, Blocks.LANTERN);
                }
            }
            default -> {}
        }
        if (stage == 7 || S0013 && stage == 15 || stage == 8 && Boolean.getBoolean("toe.s001.oneScene")) {
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            var helmet = new ItemStack(Items.DIAMOND_HELMET);
            helmet.enchant(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING, 1);
            var registries = level.registryAccess();
            var material = registries.registryOrThrow(net.minecraft.core.registries.Registries.TRIM_MATERIAL)
                    .getHolderOrThrow(net.minecraft.world.item.armortrim.TrimMaterials.GOLD);
            var pattern = registries.registryOrThrow(net.minecraft.core.registries.Registries.TRIM_PATTERN)
                    .getHolderOrThrow(net.minecraft.world.item.armortrim.TrimPatterns.COAST);
            net.minecraft.world.item.armortrim.ArmorTrim.setTrim(registries, helmet,
                    new net.minecraft.world.item.armortrim.ArmorTrim(material, pattern));
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
        }
        if (stage == 12) {
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            try {
                Class.forName("com.towerofentropy.combat.WeaponReadiness")
                        .getMethod("toggle", ServerPlayer.class).invoke(null, player);
            } catch (ClassNotFoundException standalone) {
                // Vanilla rendering still exercises the sword and target model.
            } catch (ReflectiveOperationException failure) {
                throw new IllegalStateException("Could not equip the benchmark sword", failure);
            }
            var target = EntityType.ZOMBIE.create(level);
            if (target != null) {
                target.setNoAi(true);
                target.setInvulnerable(true);
                target.setPos(.5, Y, 2.4);
                level.addFreshEntity(target);
                mobs.add(target);
            }
        }
        if (stage >= 13) player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        double height = stage == 3 ? 4.0 : 0.0;
        float yaw = 0;
        float pitch = stage == 3 ? 23 : (stage == 8 || stage == 13 || stage == 14) ? 18 : 4;
        if (S0015) {
            yaw = switch (stage) {
                case 24, 25, 30 -> -90;
                case 27, 28, 29 -> 90;
                default -> 0;
            };
            pitch = switch (stage) {
                case 24, 28, 29 -> -7;
                case 25, 26, 27 -> -21;
                case 30 -> -34;
                case 3 -> 3;
                default -> pitch;
            };
            if (stage >= 24) height = 2.0;
        }
        player.teleportTo(level, stage == 0 ? -2.5 : .5, Y + height, stage == 4 ? 6.5 : .5, yaw, pitch);
        if (stage == 3) {
            put(level, 0, Y + 2, 0, Blocks.SANDSTONE);
            put(level, 0, Y + 3, 0, Blocks.SANDSTONE);
        }
    }

    private static void prepareMaterialGallery(ServerPlayer player, int stage) {
        var server = player.getServer();
        ServerLevel level = stage == 76 ? server.getLevel(net.minecraft.world.level.Level.NETHER)
                : stage == 77 ? server.getLevel(net.minecraft.world.level.Level.END) : server.overworld();
        int origin = 160;
        boolean cave = stage == 61 || stage == 66 || stage == 76;
        boolean fluid = stage == 69 || stage == 70;
        boolean raining = stage == 63;
        for (var mob : mobs) mob.discard();
        mobs.clear();
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, server);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, server);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOFIRETICK).set(false, server);
        level.setWeatherParameters(raining ? 0 : 20000, raining ? 20000 : 0, raining, false);
        level.setRainLevel(raining ? 1.0f : 0.0f);
        level.setThunderLevel(0.0f);
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundGameEventPacket(
                net.minecraft.network.protocol.game.ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, raining ? 1.0f : 0.0f));
        level.setDayTime(stage == 79 || stage == 74 ? 17000 : stage == 65 ? 11300 : stage == 64 ? 1450 : 3100);
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);
        player.getInventory().clearContent();
        Block[] materials = switch (stage) {
            case 56 -> new Block[]{Blocks.COBBLESTONE, Blocks.DEEPSLATE, Blocks.STONE, Blocks.TUFF};
            case 57 -> new Block[]{Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.BRICKS, Blocks.NETHER_BRICKS};
            case 58 -> new Block[]{Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_OAK_LOG, Blocks.SPRUCE_LOG};
            case 59 -> new Block[]{Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK};
            case 60 -> new Block[]{Blocks.COPPER_BLOCK, Blocks.EXPOSED_COPPER, Blocks.WEATHERED_COPPER, Blocks.OXIDIZED_COPPER};
            case 61, 66 -> new Block[]{Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE, Blocks.DEEPSLATE, Blocks.NETHER_QUARTZ_ORE};
            case 62 -> new Block[]{Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.ICE};
            case 63 -> new Block[]{Blocks.SPRUCE_PLANKS, Blocks.STONE_BRICKS, Blocks.COPPER_BLOCK, Blocks.DEEPSLATE};
            case 71, 72, 75, 78, 79 -> new Block[]{Blocks.AIR, Blocks.AIR, Blocks.AIR, Blocks.AIR};
            case 73 -> new Block[]{Blocks.GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.HONEY_BLOCK, Blocks.ICE};
            case 74 -> new Block[]{Blocks.GLOWSTONE, Blocks.SEA_LANTERN, Blocks.SHROOMLIGHT, Blocks.REDSTONE_LAMP};
            case 76 -> new Block[]{Blocks.NETHERRACK, Blocks.BLACKSTONE, Blocks.NETHER_BRICKS, Blocks.BASALT};
            case 77 -> new Block[]{Blocks.END_STONE, Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR};
            case 80 -> new Block[]{Blocks.PODZOL, Blocks.WHITE_CONCRETE, Blocks.CYAN_GLAZED_TERRACOTTA, Blocks.MUD_BRICKS};
            default -> new Block[]{Blocks.STONE_BRICKS, Blocks.OAK_PLANKS, Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK};
        };
        for (int x = -14; x <= 15; ++x) for (int z = -15; z <= 15; ++z) {
            boolean basin = fluid && x >= -1 && x <= 5 && Math.abs(z) <= 8;
            put(level, x, Y - 3, origin + z, Blocks.STONE);
            put(level, x, Y - 2, origin + z, basin ? Blocks.SAND : Blocks.DEEPSLATE);
            put(level, x, Y - 1, origin + z, basin ? (stage == 69 ? Blocks.WATER : Blocks.LAVA)
                    : Math.abs(z) % 5 == 0 ? Blocks.STONE_BRICKS : Blocks.COBBLESTONE);
            for (int y = 0; y <= (UNIVERSAL ? 11 : 7); ++y) {
                Block block = Blocks.AIR;
                if (cave && (y == 6 || Math.abs(z) == 15 || x == -14 || x == 15)) block = Blocks.DEEPSLATE;
                if (x == 7 && y <= 4 && Math.abs(z) <= 9) block = materials[(z + 9) / 5];
                if (x == 6 && y == 0 && Math.abs(z) <= 9 && z % 5 == 0) block = Blocks.STONE_BRICK_STAIRS;
                put(level, x, Y + y, origin + z, block);
            }
        }
        if (stage >= 71) populateUniversalScene(level, origin, stage);
        if (cave) for (int z : new int[]{-8, -2, 4, 8}) put(level, 5, Y, origin + z, Blocks.TORCH);
        if (stage == 68) {
            put(level, 1, Y + 1, origin + 1, Blocks.DIAMOND_ORE);
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
        }
        if (stage == 67) {
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            for (int x = 1; x <= 4; ++x) for (int z = -8; z <= 8; z += 2) {
                var mob = EntityType.HUSK.create(level);
                if (mob == null) continue;
                mob.setNoAi(true);
                mob.setInvulnerable(true);
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                mob.setPos(x + .5, Y, origin + z + .5);
                level.addFreshEntity(mob);
                mobs.add(mob);
            }
        }
        float yaw = stage == 59 || stage == 60 ? -96 : -90;
        player.teleportTo(level, stage == 68 ? -1.5 : fluid || stage == 67 ? -4.5 : -2.5, Y, origin + 1.5, yaw, stage == 68 ? 0 : -3);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    }

    private static void reloadHigh(boolean smaa) {
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            var options = new java.util.Properties();
            options.setProperty("SHADOW_RESOLUTION", "2048");
            options.setProperty("SHADOW_FILTER", "2");
            options.setProperty("WATER_DETAIL", "2");
            options.setProperty("LAVA_DETAIL", "2");
            options.setProperty("MATERIAL_QUALITY", "3");
            options.setProperty("AA_QUALITY", "3");
            options.setProperty("ANTIALIASING", smaa ? "2" : "1");
            if (smaa) {
                options.setProperty("AURORA_QUALITY", "3");
                options.setProperty("FOG_QUALITY", "3");
            }
            iris.getMethod("queueShaderPackOptionsFromProperties", java.util.Properties.class).invoke(null, options);
            iris.getMethod("reload").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not reload Oculus for the resolution and preset check", e);
        }
    }
    private static void populateUniversalScene(ServerLevel level, int origin, int stage) {
        if (stage == 71 || stage == 78) {
            var leaves = Blocks.OAK_LEAVES.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
            for (int x = 5; x <= 13; x += 4) for (int z = -10; z <= 10; z += 7) {
                for (int y = 0; y <= 5; ++y) put(level, x, Y + y, origin + z, Blocks.OAK_LOG);
                for (int dx = -2; dx <= 2; ++dx) for (int dz = -2; dz <= 2; ++dz) {
                    if (Math.abs(dx) + Math.abs(dz) <= 3)
                        level.setBlock(new BlockPos(x + dx, Y + 5, origin + z + dz), leaves, Block.UPDATE_CLIENTS);
                }
            }
            for (int z = -11; z <= 11; ++z) {
                var fence = Blocks.OAK_FENCE.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.FenceBlock.NORTH, z > -11)
                        .setValue(net.minecraft.world.level.block.FenceBlock.SOUTH, z < 11);
                level.setBlock(new BlockPos(3, Y + (z / 4 + 2), origin + z), fence, Block.UPDATE_CLIENTS);
                put(level, 5, Y, origin + z, z % 2 == 0 ? Blocks.FERN : Blocks.GRASS);
            }
        }
        if (stage == 72) {
            for (int z = -12; z <= 12; ++z) {
                int top = 2 + (6 - Math.abs(z % 7));
                for (int y = 0; y < top; ++y) put(level, 8, Y + y, origin + z, Blocks.OAK_PLANKS);
                put(level, 7, Y + top, origin + z, Blocks.SPRUCE_STAIRS);
                put(level, 5, Y + (z + 12) / 5, origin + z, Blocks.STONE_BRICK_STAIRS);
                for (int x = 10; x <= 14; ++x)
                    for (int y = 0; y <= top + (x - 10) / 2; ++y)
                        put(level, x, Y + y, origin + z, Blocks.STONE);
            }
        }
        if (stage == 73) {
            for (int z = -8; z <= 8; z += 2) {
                put(level, 4, Y + 1, origin + z, Blocks.CYAN_STAINED_GLASS_PANE);
                put(level, 9, Y + 1, origin + z, Blocks.OAK_PLANKS);
            }
        }
        if (stage == 74) for (int z : new int[]{-6, 0, 5}) {
            put(level, 4, Y, origin + z, Blocks.LANTERN);
            put(level, 5, Y + 1, origin + z, Blocks.END_ROD);
        }
        if (stage == 75) {
            Block[] furniture = {Blocks.CHEST, Blocks.BELL, Blocks.BARREL, Blocks.PURPLE_SHULKER_BOX,
                    Blocks.RED_BED, Blocks.OAK_SIGN, Blocks.WHITE_BANNER, Blocks.DECORATED_POT};
            for (int i = 0; i < furniture.length; ++i) put(level, 4, Y, origin - 7 + i * 2, furniture[i]);
            for (int z = -8; z <= 8; ++z) for (int y = 0; y < 4; ++y)
                put(level, 7, Y + y, origin + z, Blocks.BIRCH_PLANKS);
        }
    }

    private static void prepareLava(ServerPlayer player, int stage) {
        var server = player.serverLevel().getServer();
        var level = server.overworld();
        for (var mob : mobs) mob.discard();
        mobs.clear();
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, server);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, server);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOFIRETICK).set(false, server);
        level.setWeatherParameters(20000, 0, false, false);
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);
        player.getInventory().clearContent();
        if (stage == 44) {
            prepareNetherOcean(player, server.getLevel(net.minecraft.world.level.Level.NETHER));
            return;
        }
        level.setDayTime(stage == 51 ? 17000 : 5700);
        int anchorZ = 80;
        boolean river = stage == 45;
        boolean fall = stage == 46;
        boolean cave = stage == 47;
        var random = new Random(3193);
        for (int x = -16; x <= 16; ++x) for (int z = -12; z <= 24; ++z) {
            boolean lava = z >= 0 && z <= 17 && Math.abs(x) <= (river ? 3 : 8);
            if (stage == 48 && x >= 2) lava = false;
            boolean water = stage == 48 && x >= 3 && x <= 10 && z >= 0 && z <= 17;
            for (int y = river ? -7 : -2; y <= -2; ++y)
                put(level, x, Y + y, anchorZ + z, Blocks.STONE);
            put(level, x, Y - 1, anchorZ + z, lava || water ? Blocks.SMOOTH_BASALT : Blocks.STONE);
            Block shore = stage == 49 ? Blocks.OBSIDIAN : random.nextInt(5) == 0 ? Blocks.SMOOTH_BASALT
                    : cave || random.nextInt(4) == 0 ? Blocks.BLACKSTONE : Blocks.STONE;
            if (stage == 43 && !lava && random.nextInt(4) == 0) shore = Blocks.DIRT;
            put(level, x, Y, anchorZ + z, water ? Blocks.WATER : lava && !river ? Blocks.LAVA : lava ? Blocks.AIR : shore);
            for (int y = 1; y <= 8; ++y) {
                boolean caveWall = cave && (y == 5 || Math.abs(x) == 16 || z == -12 || z == 24);
                boolean cliff = fall && z >= 13 && z <= 17 && Math.abs(x) <= 5 && y <= 6 + (x % 3 == 0 ? 1 : 0);
                put(level, x, Y + y, anchorZ + z, caveWall ? Blocks.DEEPSLATE : cliff ? Blocks.BASALT : Blocks.AIR);
            }
        }
        if (river) {
            for (int z = 0; z < 18; ++z) for (int x = -3; x <= 3; ++x) {
                int step = z / 3;
                put(level, x, Y - 1 - step, anchorZ + z, Blocks.BLACKSTONE);
                for (int y = Y - step; y <= Y; ++y) put(level, x, y, anchorZ + z, Blocks.AIR);
                if (Math.abs(x) <= 2) {
                    int fluidLevel = z % 3 == 0 ? 0 : z % 3 * 2;
                    level.setBlock(new BlockPos(x, Y - step, anchorZ + z),
                            Blocks.LAVA.defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, fluidLevel),
                            Block.UPDATE_CLIENTS);
                }
            }
            for (int x = -2; x <= 2; ++x)
                level.setBlock(new BlockPos(x, Y, anchorZ), Blocks.LAVA.defaultBlockState(), Block.UPDATE_ALL);
        }
        if (fall) for (int x : new int[]{-2, -1, 0, 2}) {
            for (int y = 1; y <= 6; ++y) {
                level.setBlock(new BlockPos(x, Y + y, anchorZ + 12),
                        Blocks.LAVA.defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 8),
                        Block.UPDATE_CLIENTS);
            }
            level.setBlock(new BlockPos(x, Y + 7, anchorZ + 12), Blocks.LAVA.defaultBlockState(), Block.UPDATE_ALL);
        }
        if (stage == 52) {
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        }
        if (stage == 55) {
            for (int x = -10; x <= 10; x += 2) for (int z : new int[]{-1, 19, 21}) {
                var mob = EntityType.ZOMBIE.create(level);
                if (mob == null) continue;
                mob.setNoAi(true);
                mob.setInvulnerable(true);
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                mob.setPos(x + 0.5, Y + 1, anchorZ + z + 0.5);
                level.addFreshEntity(mob);
                mobs.add(mob);
            }
        }
        double x = river ? 4.5 : 0.5;
        double z = stage == 54 || stage == 43 ? -0.5 : fall ? -5.5 : -2.5;
        player.teleportTo(level, x, Y + 1, anchorZ + z, river ? 26 : 0, fall ? -2 : stage == 54 ? 56 : 21);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    }

    private static void prepareNetherOcean(ServerPlayer player, ServerLevel level) {
        // Fixed sampling order gives each preset the same natural sea and camera.
        BlockPos best = null;
        int score = -1;
        for (int x = -56; x <= 56; x += 16) for (int z = -56; z <= 56; z += 16) {
            if (!level.getBlockState(new BlockPos(x, 31, z)).is(Blocks.LAVA)) continue;
            int open = 0;
            for (int dx = -6; dx <= 6; dx += 3) for (int dz = -6; dz <= 6; dz += 3) {
                if (level.getBlockState(new BlockPos(x + dx, 31, z + dz)).is(Blocks.LAVA)
                        && level.isEmptyBlock(new BlockPos(x + dx, 37, z + dz))) ++open;
            }
            if (open > score && level.isEmptyBlock(new BlockPos(x, 39, z))) {
                score = open;
                best = new BlockPos(x, 37, z);
            }
            if (score == 25) break;
        }
        if (best == null) throw new IllegalStateException("QA seed did not expose a Nether lava sea near the origin");
        float yaw = 0;
        int bestView = -1;
        for (int angle = 0; angle < 360; angle += 45) {
            int visible = 0;
            for (int distance = 4; distance <= 40; distance += 4) {
                double radians = Math.toRadians(angle);
                int x = best.getX() - (int)Math.round(Math.sin(radians) * distance);
                int z = best.getZ() + (int)Math.round(Math.cos(radians) * distance);
                if (level.getBlockState(new BlockPos(x, 31, z)).is(Blocks.LAVA)) ++visible;
            }
            if (visible > bestView) {
                bestView = visible;
                yaw = angle;
            }
        }
        lavaOceanYaw = yaw;
        level.setBlock(best, Blocks.BLACKSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        player.teleportTo(level, best.getX() + .5, best.getY() + 1, best.getZ() + .5, yaw, 14);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        LogUtils.getLogger().info("TOE_S00161_OCEAN {} yaw={} seaSamples={}", best, yaw, bestView);
    }

    private static void prepareWater(ServerPlayer player, int stage) {
        ServerLevel level = ATMOSPHERE ? player.getServer().overworld() : player.serverLevel();
        int halfWidth = stage == 32 ? 7 : 15;
        int deep = stage == 33 ? 8 : stage == 31 ? 2 : 5;
        for (int x = -16; x <= 16; ++x) for (int z = -12; z <= 25; ++z) {
            boolean wet = Math.abs(x) <= halfWidth && z >= -10 && z <= 23;
            int depth = wet ? Math.min(deep, Math.min(halfWidth + 1 - Math.abs(x), z + 11)) : 0;
            for (int y = -8; y <= 0; ++y) {
                var block = y > -depth ? Blocks.WATER : y == -depth && wet
                        ? ((x + z * 3) % 11 == 0 ? Blocks.PRISMARINE : Blocks.SAND)
                        : y == 0 ? Blocks.GRASS_BLOCK : Blocks.STONE;
                put(level, x, Y + y, z, block);
            }
        }
        if (stage == 32 || stage == 39 || stage >= 41) {
            for (int z = 1; z <= 22; z += 6) {
                for (int x : new int[]{-halfWidth - 1, halfWidth + 1}) {
                    for (int y = 1; y <= 4; ++y) put(level, x, Y + y, z, Blocks.OAK_LOG);
                    for (int dx = -2; dx <= 2; ++dx) for (int dz = -2; dz <= 2; ++dz) {
                        if (Math.abs(dx) + Math.abs(dz) <= 3) {
                            var leaves = Blocks.OAK_LEAVES.defaultBlockState()
                                    .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
                            level.setBlock(new BlockPos(x + dx, Y + 5, z + dz), leaves, Block.UPDATE_CLIENTS);
                            if (Math.abs(dx) + Math.abs(dz) <= 1)
                                level.setBlock(new BlockPos(x + dx, Y + 6, z + dz), leaves, Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }
        if (stage == 39 || stage == 42) {
            for (int x = -6; x <= 6; ++x) for (int z = 19; z <= 24; ++z) {
                put(level, x, Y, z, Blocks.COBBLESTONE);
                for (int y = 1; y <= 4; ++y) {
                    var block = y == 4 ? Blocks.SPRUCE_PLANKS : y == 2 && x % 3 == 0 ? Blocks.GLASS : Blocks.OAK_PLANKS;
                    put(level, x, Y + y, z, block);
                }
            }
            for (int x : new int[]{-5, 5}) put(level, x, Y + 1, 18, Blocks.LANTERN);
        }
        if (stage == 40) {
            for (int x = -15; x <= 15; ++x) for (int z = -12; z <= 24; ++z) {
                put(level, x, Y + 5, z, Blocks.DEEPSLATE);
                if (Math.abs(x) == 15 || z == 24 || z == -12)
                    for (int y = 1; y < 5; ++y) put(level, x, Y + y, z, Blocks.DEEPSLATE);
            }
            for (int z = -7; z <= 20; z += 6) for (int x : new int[]{-6, 6}) {
                put(level, x, Y, z, Blocks.TUFF);
                put(level, x, Y + 1, z, Blocks.TORCH);
            }
        }
        boolean swimming = stage == 37 || stage == 38;
        double x = stage == 34 ? 13.5 : stage == 35 ? -12.5 : stage == 42 ? 6.5 : 0.5;
        double z = stage == 34 || stage == 35 ? 1.5 : swimming ? -5.5 : -9.5;
        int base = swimming ? Y - 3 : Y + 1;
        if (!swimming) put(level, (int)Math.floor(x), Y, (int)Math.floor(z), Blocks.SMOOTH_STONE);
        float yaw = stage == 34 ? 90 : stage == 35 ? -90 : stage == 42 ? -23 : 0;
        float pitch = stage == 34 ? 8 : stage == 35 ? 32 : swimming ? -4 : 16;
        player.teleportTo(level, x, base, z, yaw, pitch);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    }

    private static void village(ServerLevel level) {
        for (int z = -6; z <= 25; z++) {
            for (int x = -2; x <= 2; x++) put(level, x, Y - 1, z, Blocks.DIRT_PATH);
        }
        for (int side : new int[]{-1, 1}) {
            for (int origin : new int[]{3, 12, 21}) {
                for (int z = origin; z <= origin + 4; z++) for (int x = 4; x <= 9; x++) {
                    for (int h = 0; h <= 3; h++) {
                        boolean edge = x == 4 || x == 9 || z == origin || z == origin + 4;
                        if (edge) put(level, side * x, Y + h, z, h == 2 && z == origin + 2 ? Blocks.GLASS
                                : h == 0 ? Blocks.COBBLESTONE : z == origin || z == origin + 4 ? Blocks.OAK_PLANKS : Blocks.WHITE_TERRACOTTA);
                    }
                    int ridge = 4 + Math.min(x - 4, 9 - x);
                    put(level, side * x, Y + ridge, z, Blocks.DARK_OAK_PLANKS);
                }
                put(level, side * 3, Y, origin + 1, Blocks.ALLIUM);
                put(level, side * 3, Y, origin + 3, Blocks.GRASS);
            }
        }
    }

    private static void put(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
