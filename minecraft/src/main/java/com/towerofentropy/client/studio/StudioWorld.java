package com.towerofentropy.client.studio;

import com.towerofentropy.client.ClientCombatState;
import com.towerofentropy.client.ClientRollMotion;
import dev.phe.polymesh.model.RuntimeModel;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
public final class StudioWorld {
    private static final boolean PROFILE = Boolean.getBoolean("toe.studio.qa");
    static final String[] ACTIONS = {"idle", "walk", "jog", "sprint", "sword", "sword_b", "sword_c", "heavy", "roll"};
    private static final Map<String, StudioProject> clips = new HashMap<>();
    private static final Properties bindings = new Properties();
    private static boolean loaded;
    private static LocalPlayer player;
    private static net.minecraft.client.multiplayer.ClientLevel level;
    private static RuntimeModel model;
    private static StudioRig rig;
    private static StudioSession sample;
    private static StudioProject preview;
    private static CameraType camera;
    private static long start, paused;
    private static boolean repeat;
    private static double speed = 1;
    private static Matrix4f[] output, previous, from;
    private static String active;
    private static long transition;
    private static long sampleNanos, samples;

    private StudioWorld() {}

    static StudioFiles runtime() { return new StudioFiles(Minecraft.getInstance().gameDirectory.toPath(), "runtime"); }
    private static StudioFiles bindingFiles() { return new StudioFiles(Minecraft.getInstance().gameDirectory.toPath(), "bindings"); }

    static void export(StudioProject project, StudioRig source) throws IOException {
        StudioFiles.validate(project, source);
        if (project.keys().isEmpty()) throw new IOException("Registre pelo menos uma chave para exportar");
        runtime().write(project, true);
    }

    static void reload() { clips.clear(); sample = null; loaded = false; bindings.clear(); }

    private static StudioProject clip(String name, StudioRig target) throws IOException {
        var cached = clips.get(name);
        if (cached != null) {
            if (!cached.model().equals(target.resource.toString()) || !cached.skeleton().equals(target.signature))
                throw new IOException("Modelo Classic/Slim ou esqueleto incompatível");
            return cached;
        }
        var project = runtime().read(name);
        StudioFiles.validate(project, target);
        if (!name.equals(project.name())) throw new IOException("Identificador do recurso difere do arquivo");
        if (clips.size() >= 16) clips.clear();
        clips.put(name, project);
        return project;
    }

    static void play(String name) throws IOException {
        var mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive()) throw new IOException("Entre em um mundo com o R3 ativo");
        var target = new StudioRig("slim".equals(mc.player.getModelName()), mc.player.getSkinTextureLocation());
        var project = clip(name, target);
        if (preview == null) camera = mc.options.getCameraType();
        preview = project;
        player = mc.player;
        level = mc.level;
        repeat = project.loop();
        speed = 1;
        restart();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    static void restart() { start = System.nanoTime(); paused = 0; }
    static void pause() {
        if (preview == null) return;
        long now = System.nanoTime();
        if (paused == 0) paused = now;
        else { start += now - paused; paused = 0; }
    }
    static void loop() { if (preview != null) repeat = !repeat; }
    static void speed(double next) {
        if (preview == null) return;
        long now = paused == 0 ? System.nanoTime() : paused;
        start = now - Math.round((now - start) * speed / next);
        speed = next;
    }
    static void stop() {
        if (preview != null && camera != null) {
            var options = Minecraft.getInstance().options;
            if (options.getCameraType() == CameraType.THIRD_PERSON_BACK) options.setCameraType(camera);
        }
        preview = null;
        camera = null;
    }

    public static void unavailable() { stop(); }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        var local = client.player;
        if (local != player || client.level != level || local == null || !local.isAlive()) {
            stop();
            player = local;
            level = client.level;
            active = null;
            previous = from = null;
            if (local == null) { sample = null; rig = null; model = null; }
        } else if (preview != null && !repeat && seconds() >= (double) preview.frames() / preview.fps()) stop();
    }

    private static double seconds() { return ((paused == 0 ? System.nanoTime() : paused) - start) * speed / 1e9; }

    private static void loadBindings() throws IOException {
        if (loaded) return;
        var path = bindingFiles().directory().resolve("actions.properties");
        if (Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            if (Files.size(path) > 8192) throw new IOException("Arquivo de associações excede o limite");
            try (var input = Files.newInputStream(path)) { bindings.load(input); }
        }
        loaded = true;
    }

    static String binding(String action) throws IOException { loadBindings(); return bindings.getProperty(action, ""); }
    static boolean enabled(String action) throws IOException {
        return !binding(action).isEmpty() && !bindings.containsKey("disabled." + action);
    }
    static void enable(String action, boolean enable) throws IOException {
        String name = binding(action);
        if (name.isEmpty()) return;
        if (enable) { bind(action, name); return; }
        var next = (Properties) bindings.clone();
        next.setProperty("disabled." + action, "true");
        saveBindings(next);
    }

    static void bind(String action, String name) throws IOException {
        if (!java.util.List.of(ACTIONS).contains(action)) throw new IOException("Ação desconhecida");
        loadBindings();
        if (!name.isBlank()) {
            var local = Minecraft.getInstance().player;
            if (local == null) throw new IOException("Entre em um mundo");
            clip(name, new StudioRig("slim".equals(local.getModelName()), local.getSkinTextureLocation()));
        }
        var next = new Properties();
        next.putAll(bindings);
        next.remove("disabled." + action);
        if (name.isBlank()) next.remove(action);
        else next.setProperty(action, name);
        saveBindings(next);
    }

    static void restore() throws IOException { saveBindings(new Properties()); stop(); }
    private static void saveBindings(Properties next) throws IOException {
        var bytes = new java.io.ByteArrayOutputStream();
        next.store(bytes, "Tower Animation Studio bindings v1");
        StudioFiles.writeBytes(bindingFiles().directory().resolve("actions.properties"), bytes.toByteArray(), true);
        bindings.clear();
        bindings.putAll(next);
        loaded = true;
    }

    public static Matrix4f[] pose(LocalPlayer local, RuntimeModel current, boolean slim, String action,
                                 float partial, double locomotionPhase, Matrix4f[] official) {
        try {
            if (player != local) return official;
            var attack = ClientCombatState.clip();
            boolean roll = action.equals("roll") && ClientRollMotion.visual();
            boolean attacking = !attack.isEmpty() && attack.equals(action);
            boolean gait = action.equals("idle") || action.equals("walk") || action.equals("jog") || action.equals("sprint");
            if (preview != null && (roll || attacking)) stop();
            String name = preview != null ? preview.name() : (roll || attacking || gait) && enabled(action) ? binding(action) : "";
            if (name.isEmpty() && active == null && from == null) return official;
            if (current != model || rig == null) {
                var candidate = new StudioRig(slim, local.getSkinTextureLocation());
                if (!candidate.matches(current)) throw new IOException("Modelo em uso é incompatível com o Studio");
                model = current;
                rig = candidate;
                active = null;
                sample = null;
                previous = from = output = null;
            }
            boolean testing = preview != null;
            StudioProject project = name.isEmpty() ? null : clip(name, rig);
            if (testing) preview = project;
            double progress = testing ? seconds() * project.fps() / project.frames()
                    : roll ? ClientRollMotion.elapsed(partial) / com.towerofentropy.combat.RollRules.MOVE_TICKS
                    : attacking ? ClientCombatState.time(partial) * 20 / Math.max(1, ClientCombatState.durationTicks())
                    : action.equals("idle") && project != null ? (local.tickCount + partial) * project.fps() / (20.0 * project.frames())
                    : locomotionPhase;
            Matrix4f[] target = official;
            if (project != null) {
                long sampledAt = PROFILE ? System.nanoTime() : 0;
                if (sample == null || sample.project != project) sample = new StudioSession(project);
                boolean cycle = testing ? repeat : gait;
                sample.frame = project.frames() * (cycle ? progress - Math.floor(progress) : Math.max(0, Math.min(1, progress)));
                target = rig.evaluate(sample);
                if (PROFILE) {
                    sampleNanos += System.nanoTime() - sampledAt;
                    samples++;
                }
            }
            String identity = project == null ? null : (testing ? "preview" : action) + '/' + name;
            if (!java.util.Objects.equals(active, identity)) {
                from = previous;
                if (from == null && project != null && !testing) {
                    from = matrices(official.length);
                    for (int i = 0; i < official.length; i++) from[i].set(official[i]);
                }
                previous = null;
                transition = System.nanoTime();
                active = identity;
            }
            if (identity == null && from == null) { previous = null; return official; }
            if (previous == null) previous = matrices(target.length);
            float blend = Math.min(1, (System.nanoTime() - transition) / 100_000_000f);
            if (from != null && blend < 1) {
                if (output == null) output = matrices(target.length);
                mix(current, target, blend);
                target = output;
            } else from = null;
            if (identity == null && from == null) { previous = null; return official; }
            for (int i = 0; i < target.length; i++) previous[i].set(target[i]);
            return target;
        } catch (IOException | RuntimeException error) {
            if (preview != null) {
                stop();
                local.displayClientMessage(Component.literal(error.getMessage() == null ? "Animação indisponível" : error.getMessage()), true);
            } else if (bindings.remove(action) != null) {
                com.mojang.logging.LogUtils.getLogger().warn("Studio binding disabled: {}", action, error);
                try { saveBindings((Properties) bindings.clone()); }
                catch (IOException ignored) { }
            } else if (!loaded) {
                loaded = true;
                bindings.clear();
                com.mojang.logging.LogUtils.getLogger().warn("Studio bindings unavailable", error);
            }
            active = null;
            from = previous = null;
            return official;
        }
    }

    private static Matrix4f[] matrices(int count) {
        var result = new Matrix4f[count];
        for (int i = 0; i < count; i++) result[i] = new Matrix4f();
        return result;
    }

    private static final Matrix4f a = new Matrix4f(), b = new Matrix4f();
    private static final Quaternionf qa = new Quaternionf(), qb = new Quaternionf();
    private static final Vector3f ta = new Vector3f(), tb = new Vector3f(), sa = new Vector3f(), sb = new Vector3f();
    private static boolean[] composed;

    private static void mix(RuntimeModel model, Matrix4f[] target, float alpha) {
        if (composed == null || composed.length != target.length) composed = new boolean[target.length];
        java.util.Arrays.fill(composed, false);
        for (int i = 0; i < target.length; i++) mixNode(model, target, i, alpha);
    }

    private static void mixNode(RuntimeModel model, Matrix4f[] target, int i, float alpha) {
        if (composed[i]) return;
        int parent = model.getNodes().get(i).getParentIndex();
        if (parent >= 0) mixNode(model, target, parent, alpha);
        if (parent < 0) { a.set(from[i]); b.set(target[i]); }
        else { a.set(from[parent]).invert().mul(from[i]); b.set(target[parent]).invert().mul(target[i]); }
        var rotation = a.getUnnormalizedRotation(qa).normalize().slerp(b.getUnnormalizedRotation(qb).normalize(), alpha);
        var translation = a.getTranslation(ta).lerp(b.getTranslation(tb), alpha);
        var scale = a.getScale(sa).lerp(b.getScale(sb), alpha);
        output[i].translationRotateScale(translation, rotation, scale);
        if (parent >= 0) output[i].mulLocal(output[parent]);
        composed[i] = true;
    }
}
