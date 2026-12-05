package com.towerofentropy.client.studio;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.Util;
import com.towerofentropy.client.ui.ArcaneFont;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

final class AnimationStudioScreen extends Screen {
    private static final int TEXT = 0xffeee7da, MUTED = 0xffb4aca0, GOLD = 0xffe4bd77, PANEL = 0xff242529;
    private static final int VIEW_TOP = 48;
    private static final ResourceLocation HEADING_FONT = new ResourceLocation("towerofentropy", "arcane");
    private final Screen previous;
    private final StudioViewport viewport = new StudioViewport();
    private StudioRig rig;
    private StudioSession session;
    private StudioFiles files;
    private StudioRig.Bone selected;
    private StudioProject.Key selectedKey;
    private final List<EditBox> transforms = new ArrayList<>();
    private boolean slim, loading, timelineDrag, keyDrag, anatomical = true;
    private int axis = -1, left, right, bottom, treeScroll, trackScroll, fieldStep;
    private static final int[] SNAP = {0, 1, 5, 15};
    private static final String[] VIEWS = {"Livre", "Frente", "Costas", "Esquerda", "Direita", "Superior", "Vista do eixo"};
    private int snap, view;
    private int timeSnap = 1;
    private record Clipboard(String model, String skeleton, boolean idle, java.util.Map<String, StudioProject.Transform> pose,
                             StudioProject.Key key) {}
    private Clipboard poseClipboard, keyClipboard;
    private StudioRing.Drag rotationDrag;
    private StudioProject.Transform initialRotation, previousDraft;
    private StudioRotation dragRotation;
    private double dragDegrees;
    private double dragFrame;
    private String currentFile, status = "";
    private StudioProject.Curve curve = StudioProject.Curve.LINEAR;
    private String recoverySlot;
    private long lastAutosave = System.nanoTime();
    private StudioProject lastRecovery;
    private CompletableFuture<Void> recoveryWrite = CompletableFuture.completedFuture(null);
    private record Recovery(String slot, String name) {}
    private record Library(List<String> names, java.util.Map<String, StudioFiles.Summary> summaries, boolean recovery) {}

    AnimationStudioScreen(Screen previous) {
        super(Component.literal("Tower Animation Studio"));
        this.previous = previous;
    }

    @Override protected void init() {
        font = ArcaneFont.get();
        left = Math.max(66, Math.min(116, width * 3 / 20));
        right = width - Math.max(82, Math.min(125, width * 3 / 20));
        bottom = height - Math.max(88, Math.min(120, height / 4));
        transforms.clear();
        if (files == null) {
            files = new StudioFiles(minecraft.gameDirectory.toPath());
            try {
                installRig(minecraft.player != null && minecraft.player.getModelName().equals("slim"), true);
                newProject();
                checkRecovery(false);
            } catch (RuntimeException | LinkageError error) {
                status = "Polymesh R3 indisponível";
                com.mojang.logging.LogUtils.getLogger().warn("Could not open Animation Studio", error);
            }
        }
        int topX = 6;
        boolean narrow = width < 365;
        String[] topLabels = {"Novo", "Abrir", "Salvar", "Salvar +",
                narrow ? "Undo" : "Desfazer", narrow ? "Redo" : "Refazer", "Ajustes"};
        Runnable[] topActions = {() -> discard(() -> { newProject(); refresh(); }), this::openManager,
                () -> save(false), () -> save(true), () -> history(false), () -> history(true), this::settings};
        for (int i = 0; i < topLabels.length; i++) {
            int size = font.width(topLabels[i]) + 6;
            button(topX, 16, size, topLabels[i], topActions[i]);
            topX += size + 2;
        }
        button(width - 34, 16, 28, "Sair", this::onClose);
        if (session == null) return;
        int toolWidth = Math.min(43, (right - left - 14) / 6);
        button(left + 2, 34, toolWidth, "Ossos", () -> viewport.overlay = !viewport.overlay);
        button(left + 4 + toolWidth, 34, toolWidth, "Câmera", this::viewMenu);
        button(left + 6 + toolWidth * 2, 34, toolWidth, "Foco", () -> viewport.focus(selected, (left + right) / 2f, (bottom + 48) / 2f));
        button(left + 8 + toolWidth * 3, 34, toolWidth, "Modo", () -> { anatomical = !anatomical; refresh(); });
        button(left + 10 + toolWidth * 4, 34, toolWidth, "Snap", () -> snap = (snap + 1) % SNAP.length);
        button(left + 12 + toolWidth * 5, 34, toolWidth, "Editar", this::editMenu);
        int fieldWidth = Math.max(font.width("-0.00000") + 8, Math.min(52, (width - right) / 2));
        fieldStep = Math.max(10, Math.min(13, (bottom - 81) / 6));
        for (int i = 0; i < 6; i++) {
            var field = new EditBox(font, width - fieldWidth - 7, 63 + i * fieldStep, fieldWidth, fieldStep, Component.literal(i < 3 ? "Rotação" : "Translação"));
            field.setMaxLength(12);
            field.setFilter(value -> value.matches("[-+0-9.,]*"));
            field.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                    i < 3 ? "Rotação local em graus. Enter aplica." : "Translação da raiz. Enter aplica.")));
            transforms.add(addRenderableWidget(field));
        }
        button(right + 6, bottom - 16, 32, "Osso", () -> resetPose(false));
        button(right + 40, bottom - 16, 34, "Pose", () -> resetPose(true));
        int row = bottom + 4;
        String[] labels = {"|<", "Play", "Stop", ">|", "Loop", "Vel.", "+ Key", "Auto", "Curva", narrow ? "Del" : "Apagar"};
        Runnable[] actions = {() -> endpoint(false), this::togglePlayback, () -> seek(0),
                () -> endpoint(true), this::toggleLoop, () -> session.speed = (session.speed + 1) % StudioSession.SPEEDS.length,
                this::addKey, () -> session.autoKey = !session.autoKey, this::cycleCurve, this::deleteKey};
        int position = 6;
        for (int i = 0; i < labels.length; i++) {
            int size = font.width(labels[i]) + (narrow ? 5 : 7);
            button(position, row, size, labels[i], actions[i]);
            position += size + 2;
        }
        refresh();
    }

    private void button(int x, int y, int w, String label, Runnable action) {
        String visible = font.plainSubstrByWidth(label, Math.max(1, w - 4));
        var button = new StudioButton(x, y, w, 13, visible, b -> {
            if (!loading) {
                try { action.run(); }
                catch (IllegalArgumentException invalid) { status = invalid.getMessage(); }
            }
        });
        if (label.equals("+ Key")) button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                "Registra a edição atual. Com uma chave selecionada, cria outra no próximo quadro livre.")));
        else if (!visible.equals(label)) button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(label)));
        addRenderableWidget(button);
    }

    private void installRig(boolean slim, boolean currentSkin) {
        var skin = currentSkin && minecraft.player != null ? minecraft.player.getSkinTextureLocation()
                : new ResourceLocation("minecraft", "textures/entity/player/" + (slim ? "slim" : "wide") + "/steve.png");
        rig = new StudioRig(slim, skin);
        this.slim = slim;
        selected = rig.bones.get(0);
        viewport.solo = -1;
    }

    private void newProject() {
        if (rig == null) return;
        clearOwnRecovery();
        session = new StudioSession(new StudioProject(1, "Sem título", rig.resource.toString(), rig.signature,
                false, 60, 30, false, List.of()));
        selectedKey = null;
        viewport.solo = -1;
        currentFile = null;
        treeScroll = trackScroll = 0;
        status = "Novo projeto";
    }

    @Override public boolean isPauseScreen() { return true; }
    @Override public void removed() {
        finishDrag(false);
        if (session != null) session.playing = false;
        axis = -1;
        keyDrag = timelineDrag = false;
    }
    @Override public void onClose() {
        if (!loading) discard(() -> { clearOwnRecovery(); minecraft.setScreen(previous); });
    }

    @Override public void tick() {
        if (session == null || !session.dirty() || loading || session.playing || rotationDrag != null
                || keyDrag || timelineDrag || !recoveryWrite.isDone()
                || System.nanoTime() - lastAutosave < 15_000_000_000L) return;
        lastAutosave = System.nanoTime();
        var snapshot = session.recoverySnapshot();
        if (snapshot.equals(lastRecovery)) return;
        if (recoverySlot == null) recoverySlot = java.util.UUID.randomUUID().toString();
        String slot = recoverySlot;
        var model = rig;
        recoveryWrite = CompletableFuture.runAsync(() -> {
            try {
                StudioFiles.validate(snapshot, model);
                files.writeRecovery(slot, snapshot);
            } catch (IOException error) { throw new java.util.concurrent.CompletionException(error); }
        }, Util.ioPool()).whenComplete((ignored, error) -> minecraft.execute(() -> {
            if (!slot.equals(recoverySlot)) return;
            if (error == null) lastRecovery = snapshot;
            else status = "Falha na recuperação · " + error.getCause().getMessage();
        }));
    }

    private void clearOwnRecovery() {
        String slot = recoverySlot;
        recoverySlot = null;
        lastRecovery = null;
        lastAutosave = System.nanoTime();
        if (slot != null) recoveryWrite.handle((ignored, failure) -> null).thenRunAsync(() -> {
            try { files.clearRecovery(slot); }
            catch (IOException error) {
                com.mojang.logging.LogUtils.getLogger().warn("Não foi possível remover a recuperação do Studio", error);
            }
        }, Util.ioPool());
    }
    private void discard(Runnable action) {
        if (session != null && session.dirty()) {
            confirm("Descartar alterações?", "O projeto tem alterações ainda não salvas.", action);
        } else action.run();
    }
    private void confirm(String title, String detail, Runnable yes) {
        minecraft.setScreen(new ConfirmScreen(answer -> {
            minecraft.setScreen(this);
            if (answer) yes.run();
        }, Component.literal(title), Component.literal(detail)));
    }

    private void refresh() {
        if (session == null || transforms.isEmpty()) return;
        var transform = session.transform(selected.id());
        var rotation = rig.rotation(selected, anatomical);
        var angles = rotation.degrees(transform.rotation());
        float[] values = {angles[0], angles[1], angles[2], transform.x(), transform.y(), transform.z()};
        for (int i = 0; i < transforms.size(); i++) {
            transforms.get(i).setValue(String.format(Locale.ROOT, "%.5f", values[i]));
            transforms.get(i).active = i < 3 ? !rotation.labels()[i].isEmpty() : selected.parent() < 0;
            transforms.get(i).visible = transforms.get(i).active;
            if (i < 3) transforms.get(i).setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                    Component.literal(rotation.labels()[i] + " · graus · Enter aplica")));
        }
    }

    private void applyFields() {
        var values = new float[6];
        try {
            for (int i = 0; i < values.length; i++) values[i] = Float.parseFloat(transforms.get(i).getValue().replace(',', '.'));
            var delta = new StudioProject.Transform(values[3], values[4], values[5], 0, 0, 0, 1)
                    .rotate(rig.rotation(selected, anatomical).compose(values));
            if (!delta.valid(selected.parent() < 0)) throw new NumberFormatException();
            session.checkpoint();
            session.edit(selected.id(), delta);
            status = session.autoKey ? "Chave atualizada" : "Pose pendente · + Key registra";
        } catch (NumberFormatException invalid) { status = "Transformação inválida"; }
        catch (IllegalArgumentException invalid) { status = invalid.getMessage(); }
        refresh();
    }

    private void select(StudioRig.Bone bone) {
        if (!bone.equals(selected)) viewport.solo = -1;
        selected = bone;
        selectedKey = null;
        int index = rig.bones.indexOf(bone);
        trackScroll = Math.max(0, Math.min(index, rig.bones.size() - trackRows()));
        refresh();
    }
    private void seek(double target) {
        if (!session.edits.isEmpty()) status = "Pose anterior registrada como chave";
        session.seek(target);
        selectedKey = null;
        var key = keyAt(selected.id(), (int) Math.round(session.frame));
        if (key != null) curve = key.curve();
        refresh();
    }
    private void endpoint(boolean end) {
        var keys = session.project.keys().stream().mapToInt(StudioProject.Key::frame);
        seek(end ? keys.max().orElse(session.project.frames()) : keys.min().orElse(0));
    }

    private void copyPose() {
        var p = session.project;
        poseClipboard = new Clipboard(p.model(), p.skeleton(), p.idle(), rig.pose(session), null);
        status = "Pose copiada · quadro " + Math.round(session.frame);
    }

    private boolean compatible(Clipboard clip) {
        if (clip == null) { status = "Copie primeiro uma pose ou chave"; return false; }
        var p = session.project;
        if (p.model().equals(clip.model) && p.skeleton().equals(clip.skeleton) && p.idle() == clip.idle) return true;
        status = "A cópia exige o mesmo modelo e pose de referência";
        return false;
    }

    private void pastePose(boolean mirrored, boolean clipboard) {
        if (clipboard && !compatible(poseClipboard)) return;
        var pose = clipboard ? poseClipboard.pose : rig.pose(session);
        if (mirrored) pose = rig.mirror(pose, session.project.idle());
        for (var entry : pose.entrySet()) if (!entry.getValue().valid(rig.bone(entry.getKey()).parent() < 0)) {
            status = "Pose fora dos limites de translação";
            return;
        }
        try {
            session.pastePose(pose);
            selectedKey = keyAt(selected.id(), (int) Math.round(session.frame));
            status = mirrored ? "Pose espelhada registrada" : "Pose colada e registrada";
            refresh();
        } catch (IllegalArgumentException invalid) { status = invalid.getMessage(); }
    }

    private StudioProject.Key currentKey() {
        return selectedKey != null && selectedKey.frame() == Math.round(session.frame)
                && session.track(selectedKey.bone()).contains(selectedKey) ? selectedKey
                : keyAt(selected.id(), (int) Math.round(session.frame));
    }

    private void copyKey() {
        var source = currentKey();
        if (source == null) { status = "Selecione uma chave"; return; }
        var p = session.project;
        keyClipboard = new Clipboard(p.model(), p.skeleton(), p.idle(), null, source);
        status = "Chave copiada · " + selected.label();
    }

    private void pasteKey() {
        if (!compatible(keyClipboard)) return;
        try { placeKey(keyClipboard.key, (int) Math.round(session.frame), false); }
        catch (IllegalArgumentException invalid) { status = invalid.getMessage(); }
    }

    private void keyDestination(boolean move) {
        var source = currentKey();
        if (source == null) { status = "Selecione uma chave"; return; }
        int suggestion = Math.min(session.project.frames(), source.frame() + timeSnap);
        minecraft.setScreen(new StudioDialog(this, move ? "Mover chave" : "Duplicar chave", List.of("Quadro destino"),
                List.of(Integer.toString(suggestion)), values -> placeKey(source, Integer.parseInt(values.get(0)), move)));
    }

    private void placeKey(StudioProject.Key source, int at, boolean move) {
        if (at < 0 || at > session.project.frames()) throw new IllegalArgumentException("Quadro fora da duração");
        if (keyAt(source.bone(), at) != null || at == Math.round(session.frame) && session.edits.containsKey(source.bone()))
            throw new IllegalArgumentException("O quadro destino já tem uma pose nesse osso");
        if (!move && session.project.keys().size() + session.edits.size() >= 6000)
            throw new IllegalArgumentException("Limite de 6.000 chaves");
        var previous = session.recoverySnapshot();
        if (move && source.frame() == Math.round(session.frame)) {
            var value = session.edits.get(source.bone());
            if (value != null) source = new StudioProject.Key(source.bone(), source.frame(), value, source.curve());
        }
        var key = new StudioProject.Key(source.bone(), at, source.transform(), source.curve());
        var next = previous.replace(move ? source : null, key);
        session.checkpoint();
        session.project = next;
        session.edits.clear();
        select(rig.bone(source.bone()));
        seek(at);
        selectedKey = key;
        curve = key.curve();
        status = "Chave registrada · quadro " + at;
    }
    private void togglePlayback() {
        if (!session.edits.isEmpty()) status = "Pose anterior registrada como chave";
        session.toggle();
        refresh();
    }
    private void history(boolean redo) {
        if (session == null) return;
        session.history(redo);
        selectedKey = null;
        status = redo ? "Histórico · refazer" : "Histórico · desfazer";
        refresh();
    }
    private void addKey() {
        int current = (int) Math.round(session.frame);
        int destination = current;
        var next = session.project;
        if (session.edits.isEmpty() && keyAt(selected.id(), current) != null) {
            do { destination += timeSnap; }
            while (session.poses().contains(destination));
            if (destination > next.frames()) {
                status = "Fim da duração · escolha outro quadro ou ajuste a duração";
                return;
            }
        }
        if (session.edits.isEmpty()) {
            next = next.replace(null, new StudioProject.Key(selected.id(), destination, session.transform(selected.id()), curve));
        } else next = next.withPose(destination, session.edits, curve);
        session.checkpoint();
        session.project = next;
        session.edits.clear();
        seek(destination);
        selectedKey = keyAt(selected.id(), destination);
        status = "Chave registrada · quadro " + destination;
    }
    private StudioProject.Key keyAt(String bone, int frame) {
        return session.track(bone).stream().filter(key -> key.frame() == frame).findFirst().orElse(null);
    }
    private void deleteKey() {
        var key = currentKey();
        if (key == null) return;
        session.checkpoint();
        session.edits.remove(key.bone());
        session.project = session.project.replace(key, null);
        selectedKey = null;
        refresh();
    }
    private void deletePose() {
        int frame = (int) Math.round(session.frame);
        if (!session.poses().contains(frame) && session.edits.isEmpty()) return;
        session.checkpoint();
        session.edits.clear();
        session.project = session.project.withoutPose(frame);
        selectedKey = null;
        status = "Pose removida · quadro " + frame;
        refresh();
    }
    private void toggleLoop() {
        var p = session.project;
        session.checkpoint();
        session.project = p.settings(p.name(), p.frames(), p.fps(), !p.loop(), p.idle());
    }
    private void cycleCurve() {
        var key = currentKey();
        applyCurve(StudioProject.Curve.values()[((key == null ? curve : key.curve()).ordinal() + 1) % StudioProject.Curve.values().length]);
    }
    private void applyCurve(StudioProject.Curve nextCurve) {
        curve = nextCurve;
        var key = currentKey();
        if (key != null && key.curve() != nextCurve) {
            session.checkpoint();
            var next = new StudioProject.Key(key.bone(), key.frame(), key.transform(), curve);
            session.project = session.project.replace(key, next);
            selectedKey = next;
        }
        status = "Curva de saída · " + nextCurve.name();
    }
    private void resetPose(boolean all) {
        if (all && session.autoKey) {
            var neutral = new java.util.HashMap<String, StudioProject.Transform>();
            for (var bone : rig.bones) neutral.put(bone.id(), StudioProject.Transform.IDENTITY);
            session.pastePose(neutral);
        } else {
            session.checkpoint();
            if (all) for (var bone : rig.bones) session.edit(bone.id(), StudioProject.Transform.IDENTITY);
            else session.edit(selected.id(), StudioProject.Transform.IDENTITY);
        }
        refresh();
    }

    @Override public void render(GuiGraphics gui, int mx, int my, float partial) {
        gui.fill(0, 0, width, height, 0xff171719);
        gui.fill(0, 0, width, 31, PANEL);
        gui.drawString(font, title, 6, 4, GOLD, false);
        if (session != null) {
            session.advance();
            String name = session.project.name() + (session.dirty() ? " *" : "");
            gui.drawString(font, font.plainSubstrByWidth(name, Math.max(0, width - 147)), 141, 5, TEXT, false);
            gui.fill(3, 33, left - 2, bottom - 1, PANEL);
            gui.fill(right + 2, 33, width - 3, bottom - 1, PANEL);
            if (right > left + 2 && bottom > VIEW_TOP + 3) {
                viewport.render(gui, rig, session, selected, left, VIEW_TOP, right, bottom, anatomical, axis, mx, my);
                int focus = axis >= 0 ? axis : viewport.hovered();
                if (focus >= 0) {
                    var rotation = rig.rotation(selected, anatomical);
                    String motion = rotation.labels()[focus] + (viewport.fallback(focus) ? " · arco de tela" : "")
                            + String.format(Locale.ROOT, " · %.1f°", rotation.degrees(session.transform(selected.id()).rotation())[focus]);
                    gui.drawString(font, font.plainSubstrByWidth(motion, right - left - 8), left + 4, VIEW_TOP + 2,
                            StudioViewport.AXIS_COLORS[focus], false);
                }
                String guide = (anatomical ? "Anatômico" : "Eixos locais") + "  ·  "
                        + (SNAP[snap] == 0 ? "Livre" : SNAP[snap] + "°") + "  ·  " + VIEWS[view]
                        + (viewport.solo < 0 ? "" : "  ·  Eixo isolado");
                gui.drawString(font, font.plainSubstrByWidth(guide, right - left - 8), left + 4, bottom - 11, GOLD, false);
            }
            drawTree(gui);
            drawInspector(gui);
            drawTimeline(gui);
        }
        gui.drawString(font, font.plainSubstrByWidth(status, width - 12), 6, height - 10, GOLD, false);
        super.render(gui, mx, my, partial);
        int channel = inspectorChannel(mx, my);
        if (channel >= 0) {
            String label = rig.rotation(selected, anatomical).labels()[channel];
            if (!label.isEmpty()) gui.renderTooltip(font, Component.literal((viewport.solo == channel ? "Mostrar todos · " : "Isolar · ") + label), mx, my);
        }
    }

    private int treeRows() { return Math.max(1, (bottom - 53) / 12); }
    private int trackRows() { return Math.max(1, (height - bottom - 57) / 12); }
    private void drawTree(GuiGraphics gui) {
        heading(gui, "Esqueleto", 8, 38, left - 12);
        gui.enableScissor(3, 53, left - 2, bottom);
        for (int i = 0; i < treeRows() && treeScroll + i < rig.bones.size(); i++) {
            var bone = rig.bones.get(treeScroll + i);
            int y = 54 + i * 12;
            int x = 8 + bone.depth() * 5;
            if (bone.equals(selected)) gui.fill(5, y - 1, left - 4, y + 10, 0xff594a34);
            gui.drawString(font, boneLabel(bone, left - x - 4), x, y, TEXT, false);
        }
        gui.disableScissor();
    }
    private void drawInspector(GuiGraphics gui) {
        heading(gui, "Transformação", right + 6, 38, width - right - 12);
        gui.drawString(font, font.plainSubstrByWidth(selected.label(), width - right - 13), right + 6, 54, TEXT, false);
        var rotation = rig.rotation(selected, anatomical);
        int labelWidth = transforms.get(0).getX() - right - 10;
        for (int i = 0; i < 3; i++) {
            String label = rotation.labels()[i];
            if (font.width(label) > labelWidth) label = switch (label) {
                case "Abrir/fechar", "Olhar lados", "Inclinação lateral" -> "Lateral";
                case "Frente/trás", "Inclinação frontal" -> "Frontal";
                case "Flexão/extensão" -> "Flexão";
                case "Olhar cima/baixo" -> "Vertical";
                default -> label;
            };
            if (viewport.solo == i) gui.fill(right + 5, 63 + i * fieldStep, transforms.get(0).getX() - 2,
                    63 + (i + 1) * fieldStep, 0xff493b30);
            if (font.width(label) > labelWidth) label = switch (label) {
                case "Torção" -> "Torç.";
                case "Lateral" -> "Lat.";
                case "Frontal" -> "Front.";
                default -> font.plainSubstrByWidth(label, labelWidth);
            };
            if (font.width(label) > labelWidth && !label.isEmpty()) label = label.substring(0, 1);
            gui.drawString(font, label, right + 7, 64 + i * fieldStep, StudioViewport.AXIS_COLORS[i], false);
            if (selected.parent() < 0)
                gui.drawString(font, "T" + "XYZ".charAt(i), right + 7, 64 + (i + 3) * fieldStep, MUTED, false);
        }
        if (selected.parent() >= 0 && bottom >= 136) {
            var parent = rig.bones.stream().filter(bone -> bone.index() == selected.parent()).findFirst().orElseThrow();
            gui.drawString(font, "Pai · " + boneLabel(parent, width - right - 34), right + 7, 66 + 3 * fieldStep, MUTED, false);
            gui.drawString(font, "Enter aplica", right + 7, 78 + 3 * fieldStep, MUTED, false);
        }
    }
    private String boneLabel(StudioRig.Bone bone, int available) {
        String label = bone.label();
        if (bone.parent() < 0 && font.width(label) > available) label = "Raiz";
        if (font.width(label) > available) label = label.replace(" esquerdo", " E").replace(" esquerda", " E")
                .replace(" direito", " D").replace(" direita", " D");
        return font.plainSubstrByWidth(label, available);
    }
    private int trackX() { return Math.min(118, left); }
    private void heading(GuiGraphics gui, String label, int x, int y, int available) {
        var text = Component.literal(label).withStyle(style -> style
                .withFont(HEADING_FONT));
        gui.enableScissor(x, y - 2, x + available, y + 10);
        gui.drawString(font, text, x, y, GOLD, false);
        gui.disableScissor();
    }
    private int frameX(double frame) {
        return trackX() + (int) Math.round(frame / session.project.frames() * Math.max(1, width - 11 - trackX()));
    }
    private int frameAt(double x) {
        double fraction = Math.max(0, Math.min(1, (x - trackX()) / Math.max(1, width - 11 - trackX())));
        return fraction == 1 ? session.project.frames()
                : Math.min(session.project.frames(), timeSnap * (int) Math.round(fraction * session.project.frames() / timeSnap));
    }
    private void drawTimeline(GuiGraphics gui) {
        gui.fill(3, bottom, width - 3, height - 12, PANEL);
        var at = currentKey();
        String summary = String.format(Locale.ROOT, "%d / %d · %.2f/%.2fs · %s · %dfps · %.2f× · Loop %s · Auto %s · %s · %dq",
                session.poses().size(), StudioProject.MAX_POSES,
                session.frame / session.project.fps(), (double) session.project.frames() / session.project.fps(),
                session.playing ? "Play" : "Pausa", session.project.fps(), StudioSession.SPEEDS[session.speed],
                session.project.loop() ? "✓" : "—", session.autoKey ? "✓" : "—", (at == null ? curve : at.curve()).name(), timeSnap);
        gui.drawString(font, font.plainSubstrByWidth(summary, width - 12), 6, bottom + 21, GOLD, false);
        int top = bottom + 34;
        for (int i = 0; i <= 4; i++) {
            int x = frameX(session.project.frames() * i / 4.0);
            String value = String.format(Locale.ROOT, "%.2f", (double) session.project.frames() * i / (4 * session.project.fps()));
            gui.drawString(font, value, Math.min(x, width - 8 - font.width(value)), top, MUTED, false);
        }
        for (int row = 0; row < trackRows() && trackScroll + row < rig.bones.size(); row++) {
            var bone = rig.bones.get(trackScroll + row);
            int y = top + 11 + row * 12;
            gui.fill(6, y - 1, width - 7, y + 10, bone.equals(selected) ? 0xff3e3528 : 0xff2d2e33);
            gui.drawString(font, boneLabel(bone, trackX() - 13), 8, y, TEXT, false);
            for (var key : session.track(bone.id())) {
                int x = frameX(keyDrag && key.equals(selectedKey) ? dragFrame : key.frame());
                int color = key.equals(selectedKey) ? 0xffffe4a8 : switch (key.curve()) {
                    case LINEAR -> 0xffbb9155;
                    case STEP -> 0xffb4aca0;
                    case SMOOTH -> 0xff8cace4;
                };
                int halfMarker = width < 500 ? 1 : 2;
                gui.fill(x - halfMarker, y + 1, x + halfMarker + 1, y + 8, color);
            }
        }
        int play = frameX(session.frame);
        gui.fill(play, top + 9, play + 1, height - 13, GOLD);
        if (session.project.loop()) {
            gui.fill(trackX(), top + 9, frameX(session.project.frames()) + 1, top + 10, 0xff9dcc86);
        }
        for (int frame : session.poses()) {
            int x = frameX(frame);
            gui.fill(x, top + 8, x + 1, top + 11, frame == Math.round(session.frame) ? GOLD : MUTED);
        }
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (loading || rotationDrag != null) return true;
        if (super.mouseClicked(x, y, button)) return true;
        if (session == null || button != 0) return false;
        int channel = inspectorChannel(x, y);
        if (channel >= 0) {
            if (!rig.rotation(selected, anatomical).labels()[channel].isEmpty()) {
                viewport.solo = viewport.solo == channel ? -1 : channel;
                status = viewport.solo < 0 ? "Todos os eixos" : "Eixo isolado · clique no rótulo para voltar";
            }
            return true;
        }
        if (x < left && y >= 54 && y < bottom) {
            int i = treeScroll + ((int) y - 54) / 12;
            if (i < rig.bones.size()) select(rig.bones.get(i));
            return true;
        }
        if (x >= left && x < right && y >= VIEW_TOP && y < bottom) {
            int preciseJoint = viewport.pick(x, y, 2);
            var hit = preciseJoint < 0 ? viewport.ring(x, y) : null;
            if (hit != null) {
                axis = hit.ring().channel();
                viewport.hold(hit.ring());
                rotationDrag = new StudioRing.Drag(hit, x, y);
                dragRotation = rig.rotation(selected, anatomical);
                initialRotation = session.transform(selected.id());
                previousDraft = session.edits.get(selected.id());
                dragDegrees = 0;
                session.playing = false;
                return true;
            }
            int joint = viewport.pick(x, y);
            for (var bone : rig.bones) if (bone.index() == joint) { select(bone); break; }
            return true;
        }
        if (y >= bottom + 34 && y < height - 12) {
            int row = y < bottom + 45 ? -1 : ((int) y - bottom - 45) / 12;
            if (row >= 0 && trackScroll + row < rig.bones.size()) {
                var bone = rig.bones.get(trackScroll + row);
                if (!bone.equals(selected)) viewport.solo = -1;
                selected = bone;
                selectedKey = null;
                var key = session.track(bone.id()).stream().filter(candidate -> Math.abs(frameX(candidate.frame()) - x) < 5)
                        .min(java.util.Comparator.comparingDouble(candidate -> Math.abs(frameX(candidate.frame()) - x))).orElse(null);
                if (key != null) {
                    seek(key.frame());
                    selectedKey = keyAt(bone.id(), key.frame());
                    curve = selectedKey.curve();
                    dragFrame = key.frame();
                    keyDrag = true;
                    return true;
                }
                refresh();
            }
            if (x >= trackX()) {
                timelineDrag = true;
                var nearest = row < 0 ? session.poses().stream().filter(at -> Math.abs(frameX(at) - x) <= 2)
                        .min(java.util.Comparator.comparingDouble(at -> Math.abs(frameX(at) - x))) : java.util.Optional.<Integer>empty();
                seek(nearest.orElseGet(() -> frameAt(x)));
            }
            return true;
        }
        return false;
    }

    private int inspectorChannel(double x, double y) {
        return session != null && !transforms.isEmpty() && x >= right + 6 && x < transforms.get(0).getX()
                && y >= 63 && y < 63 + 3 * fieldStep && y < bottom - 17 ? ((int) y - 63) / fieldStep : -1;
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (session == null || loading) return false;
        if (rotationDrag != null && button == 0) {
            dragDegrees = Math.toDegrees(rotationDrag.move(x, y, hasShiftDown()));
            int increment = SNAP[snap];
            if (increment != 0) dragDegrees = Math.rint(dragDegrees / increment) * increment;
            var q = dragRotation.drag(initialRotation.rotation(), axis, (float) Math.toRadians(dragDegrees % 360));
            session.edits.put(selected.id(), initialRotation.rotate(q));
            status = String.format(Locale.ROOT, "%s · %s · %+.1f° · atual %.1f°", selected.label(),
                    dragRotation.labels()[axis], dragDegrees, dragRotation.degrees(q)[axis]);
            refresh();
            return true;
        }
        if (rotationDrag != null) return true;
        if (keyDrag && button == 0) { dragFrame = frameAt(x); return true; }
        if (timelineDrag && button == 0) { seek(frameAt(x)); return true; }
        if (x >= left && x < right && y >= VIEW_TOP && y < bottom && (button == 1 || button == 2)) {
            viewport.drag(dx, dy, button == 2 || hasShiftDown());
            view = 0;
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        if (button == 0) {
            if (rotationDrag != null) { finishDrag(true); return true; }
            if (keyDrag && selectedKey != null && dragFrame != selectedKey.frame()) {
                try { placeKey(selectedKey, (int) dragFrame, true); }
                catch (IllegalArgumentException invalid) { status = invalid.getMessage(); }
            }
            axis = -1;
            keyDrag = timelineDrag = false;
        }
        return super.mouseReleased(x, y, button);
    }
    @Override public boolean mouseScrolled(double x, double y, double amount) {
        if (rotationDrag != null) return true;
        if (session == null) return false;
        int delta = amount > 0 ? -1 : 1;
        if (y >= bottom) trackScroll = Math.max(0, Math.min(Math.max(0, rig.bones.size() - trackRows()), trackScroll + delta));
        else if (x < left) treeScroll = Math.max(0, Math.min(Math.max(0, rig.bones.size() - treeRows()), treeScroll + delta));
        else if (x < right && y >= VIEW_TOP) viewport.zoom(amount);
        else return false;
        return true;
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (loading) return true;
        if (rotationDrag != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) finishDrag(false);
            return true;
        }
        if (session == null) return super.keyPressed(key, scan, mods);
        if (hasControlDown() && key == GLFW.GLFW_KEY_S) { save(false); return true; }
        if (hasControlDown() && (key == GLFW.GLFW_KEY_Z || key == GLFW.GLFW_KEY_Y)) {
            history(key == GLFW.GLFW_KEY_Y || hasShiftDown()); return true;
        }
        if (getFocused() instanceof EditBox field && field.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { applyFields(); return true; }
            if (key == GLFW.GLFW_KEY_ESCAPE) { setFocused(null); refresh(); return true; }
            return super.keyPressed(key, scan, mods);
        }
        if (key == GLFW.GLFW_KEY_SPACE) { togglePlayback(); return true; }
        if (key == GLFW.GLFW_KEY_DELETE) {
            if (hasShiftDown()) deletePose();
            else deleteKey();
            return true;
        }
        if (key == GLFW.GLFW_KEY_HOME) { seek(0); return true; }
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            boolean forward = key == GLFW.GLFW_KEY_RIGHT;
            int target = forward ? session.project.frames() : 0;
            for (int pose : session.poses()) {
                if (forward && pose > session.frame) { target = pose; break; }
                if (!forward && pose < session.frame) target = pose;
            }
            seek(target);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private void finishDrag(boolean apply) {
        if (rotationDrag == null) return;
        String id = selected.id();
        var result = session.transform(id);
        if (previousDraft == null) session.edits.remove(id);
        else session.edits.put(id, previousDraft);
        if (apply && Math.abs(dragDegrees % 360) > .0001 && !result.equals(initialRotation)) {
            try {
                session.checkpoint();
                session.edit(id, result);
                status = session.autoKey ? "Chave atualizada" : "Pose pendente · + Key registra";
            } catch (IllegalArgumentException invalid) { status = invalid.getMessage(); }
        } else if (!apply) status = "Rotação cancelada";
        rotationDrag = null;
        viewport.hold(null);
        axis = -1;
        refresh();
    }

    private void viewMenu() {
        minecraft.setScreen(new Screen(Component.literal("Vistas do modelo")) {
            @Override protected void init() {
                font = ArcaneFont.get();
                for (int i = 0; i < VIEWS.length; i++) {
                    int index = i;
                    addRenderableWidget(new StudioButton(width / 2 - 66, height / 2 - 53 + i * 18, 132, 16,
                            VIEWS[i], b -> {
                                if (index < 6) { viewport.view(index); view = index; }
                                else if (viewport.faceAxis(viewport.solo < 0 ? 2 : viewport.solo)) view = index;
                                onClose();
                            }));
                }
            }
            @Override public void onClose() { minecraft.setScreen(AnimationStudioScreen.this); }
            @Override public void render(GuiGraphics gui, int x, int y, float partial) {
                gui.fill(0, 0, width, height, 0xff18181b);
                gui.drawCenteredString(font, title, width / 2, height / 2 - 72, GOLD);
                super.render(gui, x, y, partial);
            }
        });
    }

    private void editMenu() {
        record Command(String label, Runnable action) {}
        var commands = List.of(new Command("Copiar pose", this::copyPose),
                new Command("Colar pose", () -> pastePose(false, true)),
                new Command("Colar espelhada", () -> pastePose(true, true)),
                new Command("Espelhar pose atual", () -> pastePose(true, false)),
                new Command("Copiar chave", this::copyKey), new Command("Colar chave", this::pasteKey),
                new Command("Duplicar chave", () -> keyDestination(false)), new Command("Mover chave", () -> keyDestination(true)),
                new Command("Curva constante", () -> applyCurve(StudioProject.Curve.STEP)),
                new Command("Curva linear", () -> applyCurve(StudioProject.Curve.LINEAR)),
                new Command("Curva suave", () -> applyCurve(StudioProject.Curve.SMOOTH)),
                new Command("Grade: " + timeSnap + " q", () -> timeSnap = timeSnap == 1 ? 5 : timeSnap == 5 ? 10 : 1),
                new Command(viewport.ghosts ? "Ocultar extremos" : "Mostrar extremos", () -> viewport.ghosts = !viewport.ghosts),
                new Command("Duplicar projeto", () -> saveCopy(true)), new Command("Clipes do R3", this::clipMenu),
                new Command("Jogo", this::gameMenu));
        minecraft.setScreen(new Screen(Component.literal("Edição de animação")) {
            @Override protected void init() {
                font = ArcaneFont.get();
                for (int i = 0; i < commands.size(); i++) {
                    var command = commands.get(i);
                    addRenderableWidget(new StudioButton(width / 2 - 123 + i % 2 * 124, height / 2 - 66 + i / 2 * 17,
                            120, 15, command.label, b -> { onClose(); command.action.run(); }));
                }
            }
            @Override public void onClose() { minecraft.setScreen(AnimationStudioScreen.this); }
            @Override public void render(GuiGraphics gui, int x, int y, float partial) {
                gui.fill(0, 0, width, height, 0xff18181b);
                gui.drawCenteredString(font, title, width / 2, height / 2 - 82, GOLD);
                super.render(gui, x, y, partial);
            }
        });
    }

    private void gameMenu() {
        var labels = List.of("Exportar para o jogo", "Testar no mundo", "Animações do jogo", "Recarregar animações", "Restaurar todas as originais");
        var actions = List.<Runnable>of(() -> runtimeExport(false), () -> runtimeExport(true), this::bindingsMenu,
                () -> { StudioWorld.reload(); status = "Cache de animações recarregado"; },
                () -> confirm("Restaurar animações originais?", "As associações locais serão limpas.", () -> {
                    try { StudioWorld.restore(); status = "Animações originais restauradas"; }
                    catch (IOException error) { status = error.getMessage(); }
                }));
        chooseGameOption("Jogo", labels, actions);
    }

    private void runtimeExport(boolean test) {
        String suggestion = currentFile == null ? "" : currentFile;
        minecraft.setScreen(new StudioDialog(this, test ? "Testar no mundo" : "Exportar para o jogo",
                List.of("Identificador para o jogo"), List.of(suggestion), values -> {
            var snapshot = session.recoverySnapshot();
            var named = snapshot.settings(values.get(0), snapshot.frames(), snapshot.fps(), snapshot.loop(), snapshot.idle());
            var source = rig;
            async(() -> { StudioWorld.export(named, source); return named.name(); }, id -> {
                StudioWorld.reload();
                status = "Exportado · " + id;
                if (test) {
                    try { StudioWorld.play(id); StudioAccess.testing(this); }
                    catch (IOException | RuntimeException error) { status = error.getMessage(); }
                }
            });
        }));
    }

    private void bindingsMenu() {
        var labels = new ArrayList<String>();
        var actions = new ArrayList<Runnable>();
        var names = List.of("Idle", "Walk", "Jog", "Sprint", "Light Attack A", "Light Attack B", "Light Attack C", "Heavy Attack", "Roll");
        try {
            for (int i = 0; i < StudioWorld.ACTIONS.length; i++) {
                String action = StudioWorld.ACTIONS[i];
                String name = names.get(i);
                String binding = StudioWorld.binding(action);
                boolean enabled = StudioWorld.enabled(action);
                labels.add(name + " · " + (binding.isEmpty() ? "Original" : (enabled ? "" : "Inativo · ") + binding));
                actions.add(() -> bindingAction(action, name, binding, enabled));
            }
            chooseGameOption("Animações do jogo", labels, actions);
        } catch (IOException | RuntimeException error) { status = error.getMessage(); }
    }

    private void bindingAction(String action, String name, String binding, boolean enabled) {
        chooseGameOption(name, List.of("Associar e ativar", "Testar associação", enabled ? "Desativar" : "Ativar", "Restaurar original"), List.of(
                () -> minecraft.setScreen(new StudioDialog(this, name, List.of("Identificador exportado"), List.of(binding), fields -> {
                    try { StudioWorld.bind(action, fields.get(0)); status = name + " · associação atualizada"; }
                    catch (IOException error) { status = error.getMessage(); }
                })),
                () -> {
                    try { StudioWorld.play(binding); StudioAccess.testing(this); }
                    catch (IOException | RuntimeException error) { status = error.getMessage(); }
                },
                () -> {
                    try {
                        StudioWorld.enable(action, !enabled);
                        status = binding.isEmpty() ? "Associe uma animação primeiro" : name + " · " + (enabled ? "desativado" : "ativado");
                    } catch (IOException error) { status = error.getMessage(); }
                },
                () -> {
                    try { StudioWorld.bind(action, ""); status = name + " · animação original"; }
                    catch (IOException error) { status = error.getMessage(); }
                }));
    }

    private void chooseGameOption(String title, List<String> labels, List<Runnable> actions) {
        minecraft.setScreen(new Screen(Component.literal(title)) {
            @Override protected void init() {
                font = ArcaneFont.get();
                int top = (height - labels.size() * 17) / 2;
                for (int i = 0; i < labels.size(); i++) {
                    int option = i;
                    addRenderableWidget(new StudioButton(width / 2 - 115, top + i * 17, 230, 15,
                            font.plainSubstrByWidth(labels.get(i), 224), b -> {
                                onClose();
                                actions.get(option).run();
                            }));
                }
            }
            @Override public void onClose() { minecraft.setScreen(AnimationStudioScreen.this); }
            @Override public void render(GuiGraphics gui, int x, int y, float partial) {
                gui.fill(0, 0, width, height, 0xff18181b);
                gui.drawCenteredString(font, this.title, width / 2, (height - labels.size() * 17) / 2 - 14, GOLD);
                super.render(gui, x, y, partial);
            }
        });
    }

    private void clipMenu() {
        var clips = rig.clips();
        minecraft.setScreen(new Screen(Component.literal("Clipes do R3 · cópia editável")) {
            private int offset;
            @Override protected void init() {
                font = ArcaneFont.get();
                clearWidgets();
                int rows = Math.max(1, (height - 56) / 17);
                for (int i = 0; i < rows && i + offset < clips.size(); i++) {
                    String clip = clips.get(i + offset);
                    addRenderableWidget(new StudioButton(width / 2 - 112, 24 + i * 17, 224, 15, clip, b -> {
                        onClose();
                        discard(() -> {
                            var source = rig;
                            async(() -> source.editableClip(clip), project -> {
                                installProject(project, source, null);
                                session.recovered();
                                status = "Cópia editável · " + clip;
                            });
                        });
                    }));
                }
                addRenderableWidget(new StudioButton(width / 2 - 33, height - 24, 66, 16, "Voltar", b -> onClose()));
            }
            @Override public boolean mouseScrolled(double x, double y, double amount) {
                offset = Math.max(0, Math.min(Math.max(0, clips.size() - Math.max(1, (height - 56) / 17)),
                        offset + (amount < 0 ? 1 : -1)));
                init();
                return true;
            }
            @Override public void onClose() { minecraft.setScreen(AnimationStudioScreen.this); }
            @Override public void render(GuiGraphics gui, int x, int y, float partial) {
                gui.fill(0, 0, width, height, 0xff18181b);
                gui.drawCenteredString(font, title, width / 2, 8, GOLD);
                super.render(gui, x, y, partial);
            }
        });
    }

    private void settings() {
        if (session == null) return;
        var p = session.project;
        minecraft.setScreen(new StudioDialog(this, "Configuração", List.of("Duração em segundos", "FPS", "Referência: neutra / idle", "Modelo: classic / slim"),
                List.of(Double.toString((double) p.frames() / p.fps()), Integer.toString(p.fps()), p.idle() ? "idle" : "neutra",
                        slim ? "slim" : "classic"), fields -> {
            double seconds = Double.parseDouble(fields.get(0).replace(',', '.'));
            int fps = Integer.parseInt(fields.get(1));
            int frames = (int) Math.round(seconds * fps);
            String pose = fields.get(2).toLowerCase(Locale.ROOT);
            String model = fields.get(3).toLowerCase(Locale.ROOT);
            if (!Double.isFinite(seconds) || seconds <= 0 || seconds * fps > 7200 || frames < 1 || fps < 1 || fps > 120
                    || !List.of("neutra", "idle").contains(pose) || !List.of("classic", "slim").contains(model))
                throw new IllegalArgumentException("Revise duração, FPS, referência e modelo");
            boolean changeModel = model.equals("slim") != slim;
            if (changeModel && (!p.keys().isEmpty() || !session.edits.isEmpty()))
                throw new IllegalArgumentException("Escolha a variante em um projeto vazio");
            double newFrame = session.frame * fps / p.fps();
            if (!session.edits.isEmpty() && newFrame > frames)
                throw new IllegalArgumentException("Mova as chaves que excedem a duração");
            var adjusted = p.retime(frames, fps, pose.equals("idle"));
            if (changeModel) {
                installRig(model.equals("slim"), false);
                newProject();
                adjusted = session.project.retime(frames, fps, pose.equals("idle"));
            }
            session.checkpoint();
            session.project = adjusted;
            session.frame = Math.min(frames, newFrame);
            selectedKey = null;
            refresh();
        }));
    }

    private void save(boolean as) {
        if (session == null) return;
        if (currentFile == null || as) {
            saveCopy(as && currentFile != null);
        } else if (session.dirty()) {
            String name = currentFile;
            confirm("Substituir " + name + "?", "A versão anterior ficará em .backups.", () -> saveNamed(name, true, false));
        } else status = "Já salvo · " + currentFile + ".json";
    }
    private void saveCopy(boolean duplicate) {
        String suggested = currentFile == null ? (session.project.origin() == StudioProject.Origin.IMPORTED ? session.project.name() : "") : currentFile;
        minecraft.setScreen(new StudioDialog(this, duplicate ? "Salvar variante" : "Salvar projeto", List.of("Nome"), List.of(suggested),
                fields -> saveNamed(fields.get(0), false, duplicate)));
    }
    private void saveNamed(String name, boolean replace, boolean duplicate) {
        session.captureEdits();
        var p = session.project;
        var snapshot = p.settings(name, p.frames(), p.fps(), p.loop(), p.idle())
                .originated(duplicate ? StudioProject.Origin.DUPLICATED : p.origin());
        var model = rig;
        async(() -> { StudioFiles.validate(snapshot, model); files.write(snapshot, replace); return snapshot; }, saved -> {
            session.project = saved;
            session.saved(saved);
            currentFile = name;
            clearOwnRecovery();
            status = "Salvo · " + name + ".json";
        });
    }
    private void openManager() {
        if (session == null) return;
        async(() -> {
            var names = files.names();
            return new Library(names, files.summaries(names), !files.recoveries().isEmpty());
        }, library -> minecraft.setScreen(new StudioLibrary(this, library.names, library.summaries, library.recovery)));
    }
    void libraryOpen(String name) {
        minecraft.setScreen(this);
        discard(() -> async(() -> files.read(name), project -> {
            try {
                var candidate = projectRig(project);
                StudioFiles.validate(project, candidate);
                if (!name.equals(project.name())) project = project.settings(name, project.frames(), project.fps(), project.loop(), project.idle());
                installProject(project, candidate, name);
                status = "Aberto · " + name;
            } catch (IOException | RuntimeException error) { status = error.getMessage(); }
        }));
    }
    private StudioRig projectRig(StudioProject project) {
        boolean wanted = "towerofentropy:steve_a3_slim_wall_prototypes".equals(project.model());
        return wanted == slim ? rig : new StudioRig(wanted,
                new ResourceLocation("minecraft", "textures/entity/player/" + (wanted ? "slim" : "wide") + "/steve.png"));
    }

    private void installProject(StudioProject project, StudioRig candidate, String name) {
        clearOwnRecovery();
        rig = candidate;
        slim = candidate.resource.getPath().contains("slim");
        session = new StudioSession(project);
        currentFile = name;
        selected = rig.bones.get(0);
        viewport.solo = -1;
        selectedKey = null;
        treeScroll = trackScroll = 0;
        refresh();
    }

    void checkRecovery(boolean reportEmpty) {
        async(() -> {
            var result = new ArrayList<Recovery>();
            for (String slot : files.recoveries()) {
                if (slot.equals(recoverySlot)) continue;
                try { result.add(new Recovery(slot, files.readRecovery(slot).name())); }
                catch (IOException invalid) { result.add(new Recovery(slot, "Rascunho indisponível")); }
            }
            return result;
        }, result -> {
            if (!result.isEmpty()) recoverMenu(result, 0);
            else status = reportEmpty ? "Nenhum rascunho para recuperar" : "Novo projeto";
        });
    }

    private void recoverMenu(List<Recovery> entries, int index) {
        Recovery item = entries.get(index);
        minecraft.setScreen(new Screen(Component.literal("Recuperação de projetos")) {
            @Override protected void init() {
                font = ArcaneFont.get();
                int x = width / 2 - 65, y = height / 2 - 24;
                addRenderableWidget(new StudioButton(x, y, 130, 16, "Recuperar", b -> {
                    minecraft.setScreen(AnimationStudioScreen.this);
                    discard(() -> async(() -> files.readRecovery(item.slot), project -> {
                        try {
                            var model = projectRig(project);
                            StudioFiles.validate(project, model);
                            installProject(project, model, null);
                            recoverySlot = item.slot;
                            session.recovered();
                            status = "Rascunho recuperado · Salvar + cria um projeto";
                        } catch (IOException | RuntimeException failure) { status = failure.getMessage(); }
                    }));
                }));
                addRenderableWidget(new StudioButton(x, y + 19, 130, 16, "Ignorar", b -> onClose()));
                addRenderableWidget(new StudioButton(x, y + 38, 130, 16, "Descartar recuperação", b -> {
                    minecraft.setScreen(AnimationStudioScreen.this);
                    confirm("Descartar recuperação?", "O rascunho separado será excluído.", () ->
                            async(() -> { files.clearRecovery(item.slot); return true; }, ignored -> checkRecovery(true)));
                }));
                if (entries.size() > 1) addRenderableWidget(new StudioButton(x, y + 57, 130, 16, "Próximo rascunho",
                        b -> recoverMenu(entries, (index + 1) % entries.size())));
            }
            @Override public void onClose() {
                minecraft.setScreen(AnimationStudioScreen.this);
                status = "Recuperação disponível na biblioteca";
            }
            @Override public void render(GuiGraphics gui, int x, int y, float partial) {
                gui.fill(0, 0, width, height, 0xff18181b);
                gui.drawCenteredString(font, title, width / 2, height / 2 - 53, GOLD);
                gui.drawCenteredString(font, font.plainSubstrByWidth(item.name, width - 16), width / 2, height / 2 - 39, TEXT);
                super.render(gui, x, y, partial);
            }
        });
    }

    void libraryFolder() {
        async(files::directory, path -> { Util.getPlatform().openFile(path.toFile()); openManager(); });
    }

    void libraryCopy(String source, String name) {
        async(() -> files.read(source), project -> importProject(project, name, StudioProject.Origin.DUPLICATED));
    }

    void libraryImport(String path, String name) {
        async(() -> StudioFiles.readPath(java.nio.file.Path.of(path)), project -> importProject(project, name, StudioProject.Origin.IMPORTED));
    }

    private void importProject(StudioProject project, String name, StudioProject.Origin origin) {
        try {
            StudioFiles.validate(project, projectRig(project));
            var copy = project.settings(name, project.frames(), project.fps(), project.loop(), project.idle()).originated(origin);
            async(() -> { files.write(copy, false); return true; }, ignored -> openManager());
        } catch (IOException | RuntimeException error) { status = "Projeto: " + error.getMessage(); }
    }

    void libraryExport(String source, String path) {
        async(() -> files.read(source), project -> {
            try {
                StudioFiles.validate(project, projectRig(project));
                async(() -> { StudioFiles.export(project, java.nio.file.Path.of(path)); return true; },
                        ignored -> status = "Cópia JSON exportada");
            } catch (IOException | RuntimeException error) { status = "Projeto: " + error.getMessage(); }
        });
    }
    void libraryRename(String old, String name) {
        async(() -> { files.rename(old, name); return name; }, renamed -> {
            if (old.equals(currentFile)) currentFile = renamed;
            openManager();
        });
    }
    void libraryDelete(String name) {
        confirm("Excluir " + name + "?", "O arquivo será removido da biblioteca.", () ->
                async(() -> { files.delete(name); return name; }, deleted -> {
                    if (deleted.equals(currentFile)) currentFile = null;
                    openManager();
                }));
    }
    private interface Operation<T> { T run() throws IOException; }
    private <T> void async(Operation<T> operation, Consumer<T> success) {
        loading = true;
        status = "Aguarde…";
        CompletableFuture.supplyAsync(() -> {
            try { return operation.run(); }
            catch (IOException | RuntimeException error) { throw new java.util.concurrent.CompletionException(error); }
        }, Util.ioPool()).whenComplete((result, error) -> minecraft.execute(() -> {
            loading = false;
            if (error == null) success.accept(result);
            else {
                Throwable cause = error.getCause();
                if (cause instanceof java.nio.file.FileAlreadyExistsException) status = "Nome já existe. Escolha outro nome.";
                else status = "Projeto: " + (cause == null ? error.getMessage() : cause.getMessage());
            }
        }));
    }
}
