package com.towerofentropy.client.studio;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.towerofentropy.client.ui.WorldMapScreen;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class StudioMapNavigationQa {
    private static int stage, ticks, delay;
    private static boolean done;
    private static StudioProject snapshot;
    private static AnimationStudioScreen studio;
    private static String secondBone;
    private static final boolean EVIDENCE = Boolean.getBoolean("toe.a007.evidence");
    private static int created, shot;
    private static int benchmarkWaypoints;
    private static boolean largeScaleApplied, travelConfirmed;
    private static String recording;
    private static long nextShot;
    private static final boolean BENCH = Boolean.getBoolean("toe.a007.bench");
    private static final String[] SCENARIOS = {"closed", "studio-1", "studio-16", "studio-32",
            "studio-play", "map-open", "map-zoom", "map-pan", "map-waypoints"};
    private static final ArrayList<Double> frameTimes = new ArrayList<>();
    private static long scenarioStart, previousFrame;
    private static int scenario, repetitions, scenarioTicks;
    private static StudioSession benchmarkStudio;
    private static WorldMapScreen benchmarkMap;
    private static double cx, cy;
    private static int minimapZoom;

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (!Boolean.getBoolean("toe.a007.qa") || done || event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        try {
            check(++ticks < 5000, "timeout stage " + stage);
            if (mc.getOverlay() != null || delay-- > 0) return;
            switch (stage) {
                case 0 -> {
                    if (!(mc.screen instanceof TitleScreen)) return;
                    mc.options.pauseOnLostFocus = false;
                    mc.options.guiScale().set(2);
                    mc.getWindow().setWindowed(1280, 720);
                    mc.resizeDisplay();
                    mc.createWorldOpenFlows().loadLevel(mc.screen, "Global Survival one");
                }
                case 1 -> {
                    if (mc.player == null) return;
                    if (mc.screen != null && mc.screen.getClass().getSimpleName().equals("ChooseClass")) {
                        String warrior = net.minecraft.network.chat.Component.translatable("toe.rpg.warrior").getString();
                        var confirm = net.minecraft.network.chat.Component.translatable("toe.rpg.confirm").getString();
                        var buttons = mc.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast);
                        if (buttons.anyMatch(button -> button.active && button.getMessage().getString().equals(warrior))) {
                            click(mc.screen, warrior);
                            click(mc.screen, confirm);
                        }
                        delay = 15;
                        return;
                    }
                    if (mc.screen != null || com.towerofentropy.client.ui.ClientRpg.role() == null) return;
                    press(GLFW.GLFW_KEY_F8);
                }
                case 2 -> {
                    if (!(mc.screen instanceof AnimationStudioScreen screen)) {
                        if (mc.screen == null && ticks % 10 == 0) press(GLFW.GLFW_KEY_F8);
                        return;
                    }
                    if ((boolean) field(screen, "loading")) return;
                    studio = screen;
                    StudioSession session = field(studio, "session");
                    StudioRig rig = field(studio, "rig");
                    secondBone = rig.bones.get(1).id();
                    if (created == 0) {
                        matrix(mc, rig);
                        if (EVIDENCE) recording = "studio";
                    }
                    int until = EVIDENCE ? created + 1 : 32;
                    for (int at = created; at < until; at++) {
                        click(studio, "+ Key");
                        double frame = session.frame;
                        check(frame == at, "add button advances to " + at);
                        session.edit(secondBone, StudioProject.Transform.IDENTITY.rotate(new Quaternionf().rotationX(at / 40f)));
                        session.edit(rig.bones.get(0).id(), new StudioProject.Transform(
                                (float) Math.sin(at / 5.0) * .12f, 0, 0, 0, 0, 0, 1));
                        click(studio, "+ Key");
                        check(session.frame == frame && session.poses().size() == at + 1,
                                "edit keeps timestamp " + at + " actual " + session.frame + " poses " + session.poses().size());
                    }
                    created = until;
                    if (created < 32) {
                        delay = 1;
                        return;
                    }
                    var capped = session.project;
                    click(studio, "+ Key");
                    check(capped.equals(session.project), "33rd pose rejected");
                    check(((String) field(studio, "status")).equals(StudioProject.POSE_LIMIT), "cap feedback");
                    delay = 10;
                }
                case 3 -> {
                    capture(mc, "editor-32-last");
                    key(studio, GLFW.GLFW_KEY_LEFT);
                    StudioSession session = field(studio, "session");
                    check(session.frame == 30, "previous key");
                    delay = 4;
                }
                case 4 -> {
                    capture(mc, "editor-32-selected");
                    click(studio, "Stop");
                    click(studio, "Play");
                    delay = 48;
                }
                case 5 -> {
                    StudioSession session = field(studio, "session");
                    if (session.playing) return;
                    check(session.frame == session.project.frames(), "complete playback");
                    click(studio, "Salvar");
                    var name = mc.screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
                    name.setValue("A007 QA 32");
                    key(mc.screen, GLFW.GLFW_KEY_ENTER);
                }
                case 6 -> {
                    StudioSession session = field(studio, "session");
                    if ((boolean) field(studio, "loading") || session.dirty()) return;
                    snapshot = session.project;
                    studio.onClose();
                    press(GLFW.GLFW_KEY_F8);
                }
                case 7 -> {
                    if (!(mc.screen instanceof AnimationStudioScreen screen) || screen == studio) {
                        if (mc.screen == null && ticks % 10 == 0) press(GLFW.GLFW_KEY_F8);
                        return;
                    }
                    if ((boolean) field(screen, "loading")) return;
                    studio = screen;
                    studio.libraryOpen(snapshot.name());
                }
                case 8 -> {
                    if ((boolean) field(studio, "loading")) return;
                    StudioSession session = field(studio, "session");
                    check(snapshot.equals(session.project), "screen reopens saved clip");
                    if (EVIDENCE) capture(mc, "editor-reopened");
                    studio.onClose();
                    recording = null;
                    press(GLFW.GLFW_KEY_M);
                }
                case 9 -> {
                    if (!(mc.screen instanceof WorldMapScreen)) return;
                    minimapZoom = minimapZoom();
                    delay = 12;
                }
                case 10 -> {
                    capture(mc, "map-initial");
                    mapZoom((WorldMapScreen) mc.screen);
                    delay = 12;
                }
                case 11 -> {
                    capture(mc, "map-zoom-pan");
                    var map = (WorldMapScreen) mc.screen;
                    check(com.towerofentropy.client.ui.ClientRpg.role() != null, "RPG class preserved through editor");
                    key(map, GLFW.GLFW_KEY_W);
                    double scale = field(map, "zoom");
                    key(map, GLFW.GLFW_KEY_KP_ADD);
                    near(field(map, "zoom"), scale);
                    key(map, GLFW.GLFW_KEY_ESCAPE);
                    key(map, GLFW.GLFW_KEY_R);
                    check(minimapZoom() == minimapZoom, "map zoom leaves minimap preference");
                    near(field(map, "x"), mc.player.getX());
                    near(field(map, "z"), mc.player.getZ());
                    key(map, GLFW.GLFW_KEY_M);
                    check(mc.screen == null, "M closes map");
                    press(GLFW.GLFW_KEY_M);
                }
                case 12 -> {
                    if (!(mc.screen instanceof WorldMapScreen map)) return;
                    key(map, GLFW.GLFW_KEY_ESCAPE);
                    check(mc.screen == null, "Esc closes map");
                    LogUtils.getLogger().info("TOE_A007 PASS");
                    if (!BENCH && !EVIDENCE) {
                        done = true;
                        mc.stop();
                    }
                }
                case 13 -> {
                    if (!EVIDENCE) {
                        benchmark(mc);
                        return;
                    }
                    mc.setScreen(studio);
                    mc.getWindow().setWindowed(854, 480);
                    mc.resizeDisplay();
                    delay = 10;
                }
                case 14 -> {
                    capture(mc, "editor-854");
                    mc.getWindow().setWindowed(1600, 900);
                    mc.resizeDisplay();
                    delay = 12;
                }
                case 15 -> {
                    if (!largeScaleApplied) {
                        mc.options.guiScale().set(3);
                        mc.resizeDisplay();
                        largeScaleApplied = true;
                        delay = 8;
                        return;
                    }
                    capture(mc, "editor-1600");
                    mc.getWindow().toggleFullScreen();
                    delay = 16;
                }
                case 16 -> {
                    capture(mc, "editor-fullscreen");
                    mc.getWindow().toggleFullScreen();
                    mc.options.guiScale().set(2);
                    mc.getWindow().setWindowed(1280, 720);
                    mc.resizeDisplay();
                    studio.onClose();
                    press(GLFW.GLFW_KEY_M);
                }
                case 17 -> {
                    if (!(mc.screen instanceof WorldMapScreen map)) return;
                    benchmarkMap = map;
                    int mapX = field(map, "mapX"), mapY = field(map, "mapY");
                    int width = field(map, "mapWidth"), height = field(map, "mapHeight");
                    cx = mapX + width / 2d;
                    cy = mapY + height / 2d;
                    recording = "map";
                    shot = 0;
                    delay = 12;
                }
                case 18 -> {
                    benchmarkMap.mouseScrolled(cx + 42, cy + 14, 2);
                    delay = 10;
                }
                case 19 -> {
                    key(benchmarkMap, GLFW.GLFW_KEY_KP_ADD);
                    benchmarkMap.mouseClicked(cx, cy, 0);
                    delay = 5;
                }
                case 20 -> {
                    int i = scenarioTicks++;
                    benchmarkMap.mouseDragged(cx + (i + 1) * 6, cy, 0, 6, 0);
                    if (i < 11) return;
                    benchmarkMap.mouseReleased(cx + 72, cy, 0);
                    delay = 7;
                }
                case 21 -> {
                    key(benchmarkMap, GLFW.GLFW_KEY_KP_SUBTRACT);
                    benchmarkMap.mouseScrolled(cx - 14, cy, -4);
                    benchmarkMap.mouseClicked(cx, cy, 0);
                    scenarioTicks = 0;
                    delay = 6;
                }
                case 22 -> {
                    int i = scenarioTicks++;
                    benchmarkMap.mouseDragged(cx - (i + 1) * 7, cy + (i + 1) * 3, 0, -7, 3);
                    if (i < 11) return;
                    benchmarkMap.mouseReleased(cx - 84, cy + 36, 0);
                    delay = 7;
                }
                case 23 -> {
                    key(benchmarkMap, GLFW.GLFW_KEY_R);
                    delay = 10;
                }
                case 24 -> {
                    capture(mc, "map-recentered");
                    recording = null;
                    key(benchmarkMap, GLFW.GLFW_KEY_W);
                    fillWaypoint(benchmarkMap, "A007 Survey");
                    delay = 12;
                }
                case 25 -> {
                    selectWaypoint(benchmarkMap);
                    check(((com.towerofentropy.exploration.Waypoint) field(benchmarkMap, "selected")).name().equals("A007 Survey"),
                            "new waypoint selected");
                    click(benchmarkMap, mapText("edit"));
                    fillWaypoint(benchmarkMap, "A007 Survey Revised");
                    delay = 10;
                }
                case 26 -> {
                    if (travelConfirmed) {
                        capture(mc, "map-waypoint-travel");
                        click(benchmarkMap, mapText("travel"));
                        delay = 10;
                        break;
                    }
                    benchmarkMap.mouseClicked(cx, cy, 0);
                    benchmarkMap.mouseDragged(cx + 28, cy, 0, 28, 0);
                    benchmarkMap.mouseReleased(cx + 28, cy, 0);
                    check(field(benchmarkMap, "dialog").toString().equals("NONE"), "drag from waypoint does not open it");
                    key(benchmarkMap, GLFW.GLFW_KEY_R);
                    selectWaypoint(benchmarkMap);
                    check(((com.towerofentropy.exploration.Waypoint) field(benchmarkMap, "selected")).name().equals("A007 Survey Revised"),
                            "waypoint edited");
                    click(benchmarkMap, mapText("travel"));
                    check(field(benchmarkMap, "dialog").toString().equals("TRAVEL"), "travel asks for confirmation");
                    travelConfirmed = true;
                    delay = 5;
                    return;
                }
                case 27 -> {
                    check("arrived".equals(field(benchmarkMap, "notice")), "server confirmed travel");
                    key(benchmarkMap, GLFW.GLFW_KEY_R);
                    selectWaypoint(benchmarkMap);
                    click(benchmarkMap, mapText("delete"));
                    check(field(benchmarkMap, "dialog").toString().equals("DELETE"), "delete asks for confirmation");
                    click(benchmarkMap, mapText("delete"));
                    delay = 10;
                }
                case 28 -> {
                    benchmarkMap.mouseClicked(cx, cy, 0);
                    benchmarkMap.mouseReleased(cx, cy, 0);
                    check(field(benchmarkMap, "dialog").toString().equals("NONE"), "waypoint removed");
                    LogUtils.getLogger().info("TOE_A007 EVIDENCE PASS");
                    if (!BENCH) {
                        done = true;
                        mc.stop();
                    } else {
                        double zoom = field(benchmarkMap, "zoom");
                        benchmarkMap.mouseScrolled(cx, cy, Math.log(.25 / zoom) / Math.log(.8));
                    }
                }
                case 29 -> {
                    if (benchmarkWaypoints < 4) {
                        double centerX = field(benchmarkMap, "x"), centerZ = field(benchmarkMap, "z");
                        var chunk = mc.player.chunkPosition();
                        int x = chunk.getMinBlockX() + (benchmarkWaypoints % 2 == 0 ? 4 : 11);
                        int z = chunk.getMinBlockZ() + (benchmarkWaypoints < 2 ? 4 : 11);
                        benchmarkMap.mouseClicked(cx + (x + .5 - centerX) * 4, cy + (z + .5 - centerZ) * 4, 1);
                        fillWaypoint(benchmarkMap, "A007 benchmark " + ++benchmarkWaypoints);
                        delay = 8;
                        return;
                    }
                    var visible = WorldMapScreen.class.getDeclaredMethod("visiblePoints");
                    visible.setAccessible(true);
                    var points = (List<?>) visible.invoke(benchmarkMap);
                    check(points.stream().map(com.towerofentropy.exploration.Waypoint.class::cast)
                            .filter(point -> point.name().startsWith("A007 benchmark ")).count() == 4,
                            "four visible waypoints for benchmark");
                    capture(mc, "map-four-waypoints");
                    mc.setScreen(null);
                }
                case 30 -> {
                    benchmark(mc);
                    return;
                }
                default -> throw new AssertionError("unexpected stage");
            }
            stage++;
        } catch (Exception | AssertionError failure) {
            LogUtils.getLogger().error("TOE_A007 FAIL stage=" + stage, failure);
            done = true;
            mc.stop();
        }
    }

    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent event) {
        if (done || event.phase != TickEvent.Phase.END) return;
        long now = System.nanoTime();
        if (recording != null && now >= nextShot) {
            var mc = Minecraft.getInstance();
            nextShot = now + 125_000_000L;
            String name = String.format(java.util.Locale.ROOT, "record-%s-%03d.png", recording, shot++);
            Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), ignored -> {});
        }
        if (stage != 13 && stage != 30 || scenarioStart == 0) return;
        long elapsed = now - scenarioStart;
        if (previousFrame != 0 && elapsed >= 2_000_000_000L && elapsed <= 5_000_000_000L)
            frameTimes.add((now - previousFrame) / 1e6);
        previousFrame = now;
    }

    private static String mapText(String key) {
        return net.minecraft.network.chat.Component.translatable("toe.waypoint." + key).getString();
    }

    private static void fillWaypoint(WorldMapScreen map, String name) {
        var field = map.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
        field.setValue(name);
        click(map, mapText("save"));
    }

    private static void selectWaypoint(WorldMapScreen map) {
        map.mouseClicked(cx, cy, 0);
        map.mouseReleased(cx, cy, 0);
    }

    private static int minimapZoom() throws Exception {
        var getter = com.towerofentropy.client.ui.HudConfig.class.getDeclaredMethod("zoom");
        getter.setAccessible(true);
        return (int) getter.invoke(null);
    }

    private static void benchmark(Minecraft mc) throws Exception {
        if (scenarioStart == 0) {
            frameTimes.clear();
            previousFrame = 0;
            scenarioTicks = 0;
            if (scenario == 0) mc.setScreen(null);
            else if (scenario <= 4) {
                if (mc.screen != studio) mc.setScreen(studio);
                int count = switch (scenario) { case 1 -> 1; case 2 -> 16; default -> 32; };
                int end = count - 1;
                var project = new StudioProject(snapshot.schema(), snapshot.name(), snapshot.model(), snapshot.skeleton(),
                        snapshot.idle(), snapshot.frames(), snapshot.fps(), scenario == 4,
                        snapshot.keys().stream().filter(key -> key.frame() <= end).toList(), snapshot.origin());
                benchmarkStudio = field(studio, "session");
                benchmarkStudio.project = project;
                benchmarkStudio.seek(0);
                if (scenario == 4) benchmarkStudio.toggle();
            } else {
                if (!(mc.screen instanceof WorldMapScreen)) {
                    mc.setScreen(null);
                    press(GLFW.GLFW_KEY_M);
                    return;
                }
                benchmarkMap = (WorldMapScreen) mc.screen;
                int mapX = field(benchmarkMap, "mapX"), mapY = field(benchmarkMap, "mapY");
                int width = field(benchmarkMap, "mapWidth"), height = field(benchmarkMap, "mapHeight");
                cx = mapX + width / 2d;
                cy = mapY + height / 2d;
                key(benchmarkMap, GLFW.GLFW_KEY_R);
                double zoom = field(benchmarkMap, "zoom");
                benchmarkMap.mouseScrolled(cx, cy, Math.log(1 / zoom) / Math.log(.8));
                if (scenario == 7) benchmarkMap.mouseClicked(cx, cy, 0);
            }
            scenarioStart = System.nanoTime();
            return;
        }
        if (scenario == 6 && scenarioTicks % 3 == 0)
            benchmarkMap.mouseScrolled(cx + 24, cy, scenarioTicks % 6 == 0 ? 1 : -1);
        if (scenario == 7) {
            int direction = scenarioTicks % 24 < 12 ? 1 : -1;
            double x = cx + 4 * (12 - Math.abs(12 - (scenarioTicks + 1) % 24));
            benchmarkMap.mouseDragged(x, cy, 0, direction * 4, 0);
        }
        scenarioTicks++;
        if (System.nanoTime() - scenarioStart < 5_000_000_000L) return;
        if (scenario == 7) benchmarkMap.mouseReleased(cx, cy, 0);
        check(!frameTimes.isEmpty(), "benchmark samples");
        var sorted = frameTimes.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        double mean = java.util.Arrays.stream(sorted).average().orElseThrow();
        int tail = Math.max(1, (int) Math.ceil(sorted.length * .01));
        double slow = java.util.Arrays.stream(sorted, sorted.length - tail, sorted.length).average().orElseThrow();
        long stalls = java.util.Arrays.stream(sorted).filter(frame -> frame >= 50).count();
        var runtime = Runtime.getRuntime();
        LogUtils.getLogger().info(String.format(java.util.Locale.ROOT,
                "TOE_A007 BENCH %s run=%d fb=%dx%d samples=%d fps=%.2f low1=%.2f mean=%.2f p95=%.2f p99=%.2f heapMiB=%d stalls50ms=%d",
                SCENARIOS[scenario], repetitions + 1, mc.getWindow().getWidth(), mc.getWindow().getHeight(),
                sorted.length, 1000 / mean, 1000 / slow, mean, percentile(sorted, .95), percentile(sorted, .99),
                (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024), stalls));
        scenarioStart = 0;
        if (++scenario == SCENARIOS.length - (EVIDENCE ? 0 : 1)) {
            scenario = 0;
            if (++repetitions == 3) {
                done = true;
                mc.stop();
            }
        }
    }

    private static double percentile(double[] sorted, double fraction) {
        return sorted[(int) Math.ceil(sorted.length * fraction) - 1];
    }

    private static void matrix(Minecraft mc, StudioRig rig) throws Exception {
        var files = new StudioFiles(mc.gameDirectory.toPath(), "a007_qa");
        for (int count : List.of(1, 2, 4, 8, 16, 31, 32, 40)) {
            var keys = new java.util.ArrayList<StudioProject.Key>();
            var project = new StudioProject(1, "matrix-" + count, rig.resource.toString(), rig.signature,
                    false, 120, 30, true, List.of());
            for (int i = 0; i < count; i++) {
                var transform = StudioProject.Transform.IDENTITY.rotate(new Quaternionf().rotationX(i / 40f));
                var key = new StudioProject.Key(secondBone, i * 2, transform, StudioProject.Curve.LINEAR);
                if (count <= 32) project = project.replace(null, key);
                else keys.add(key);
            }
            if (count > 32)
                project = new StudioProject(1, project.name(), project.model(), project.skeleton(), false,
                        120, 30, true, keys, StudioProject.Origin.IMPORTED);
            StudioFiles.validate(project, rig);
            files.write(project, false);
            var reopened = files.read(project.name());
            check(reopened.equals(project) && reopened.poseCount() == count, "JSON " + count);
            near(reopened.sample(secondBone, 1).qx(), count == 1 ? 0 : Math.sin(1 / 160d));
            var exported = mc.gameDirectory.toPath().resolve(project.name() + "-exported.json");
            StudioFiles.export(reopened, exported);
            check(StudioFiles.readPath(exported).equals(project), "export " + count);
            var edited = new StudioSession(reopened);
            edited.seek((count - 1) * 2);
            edited.edit(secondBone, StudioProject.Transform.IDENTITY);
            edited.captureEdits();
            check(edited.project.poseCount() == count && edited.project.keys().get(0).equals(project.keys().get(0)),
                    "edit reopened " + count);
            LogUtils.getLogger().info("TOE_A007 MATRIX poses={} keys={}", count, reopened.keys().size());
        }
    }

    private static void mapZoom(WorldMapScreen map) throws Exception {
        int mapX = field(map, "mapX"), mapY = field(map, "mapY");
        int width = field(map, "mapWidth"), height = field(map, "mapHeight");
        double cx = mapX + width / 2d, cy = mapY + height / 2d;
        double start = field(map, "x");
        map.mouseScrolled(cx + 20, cy, 1);
        near(field(map, "zoom"), .8);
        near(field(map, "x"), start + 4);
        double beforePan = field(map, "x");
        map.mouseClicked(cx, cy, 0);
        map.mouseDragged(cx + 2, cy, 0, 2, 0);
        near(field(map, "x"), beforePan);
        map.mouseDragged(cx + width, cy, 0, width - 2, 0);
        map.mouseReleased(cx + width, cy, 0);
        near(field(map, "x"), beforePan - width * .8);
        double center = field(map, "x");
        key(map, GLFW.GLFW_KEY_KP_ADD);
        near(field(map, "zoom"), .64);
        near(field(map, "x"), center);
        key(map, GLFW.GLFW_KEY_KP_SUBTRACT);
        near(field(map, "zoom"), .8);
        map.mouseScrolled(cx, cy, -100);
        near(field(map, "zoom"), 12);
        map.mouseClicked(cx, cy, 0);
        map.mouseDragged(cx - 12, cy, 0, -12, 0);
        map.mouseReleased(cx - 12, cy, 0);
        near(field(map, "x"), center + 144);
        map.mouseScrolled(cx, cy, 100);
        near(field(map, "zoom"), .25);
        map.mouseClicked(cx, cy, 0);
        map.mouseDragged(cx + 12, cy, 0, 12, 0);
        map.mouseReleased(cx + 12, cy, 0);
        near(field(map, "x"), center + 141);
    }

    private static void press(int key) { KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(key)); }
    private static void key(Screen screen, int key) {
        screen.keyPressed(key, 0, 0);
        screen.keyReleased(key, 0, 0);
    }
    private static void click(Screen screen, String label) {
        var button = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(widget -> widget.getMessage().getString().equals(label)).findFirst().orElseThrow();
        int x = button.getX() + button.getWidth() / 2, y = button.getY() + button.getHeight() / 2;
        check(screen.mouseClicked(x, y, 0), "button " + label);
        screen.mouseReleased(x, y, 0);
    }
    private static void capture(Minecraft mc, String name) {
        LogUtils.getLogger().info("TOE_A007 FRAMEBUFFER {}x{} GUI {}x{} {}", mc.getWindow().getWidth(), mc.getWindow().getHeight(),
                mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), name);
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), ignored -> {});
    }
    @SuppressWarnings("unchecked")
    private static <T> T field(Object target, String name) throws ReflectiveOperationException {
        var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(target);
    }
    private static void near(double actual, double expected) {
        check(Math.abs(actual - expected) < .00002, actual + " != " + expected);
    }
    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
