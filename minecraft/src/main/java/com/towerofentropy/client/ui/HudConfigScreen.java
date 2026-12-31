package com.towerofentropy.client.ui;

import com.mojang.brigadier.Command;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

/**
 * Interactive dark-fantasy HUD configuration screen with live in-game preview,
 * direct drag-and-drop positioning, arrow-key fine-tuning, scale/opacity sliders,
 * bar number/frame toggles, and persistent JSON saving.
 */
public final class HudConfigScreen extends Screen {
    private enum Target {
        STATUS("Status"),
        HOTBAR("Hotbar"),
        MINIMAP("Minimapa");

        final String label;
        Target(String label) { this.label = label; }
    }

    private final Screen parent;
    private HudLayoutConfig draft;
    private Target selected = Target.STATUS;

    // Drag state
    private boolean draggingElement;
    private double dragStartMouseX, dragStartMouseY;
    private float dragStartOffX, dragStartOffY;

    // Slider drag state
    private int draggingSlider = 0; // 1 = scale, 2 = opacity

    // Compact dark-fantasy control panel bounds (centered near top so bottom HUD stays clear)
    private int panelX, panelY, panelW, panelH;

    public HudConfigScreen(Screen parent) {
        super(Component.literal("Configurar HUD"));
        this.parent = parent;
        this.draft = HudLayoutConfig.saved().copy();
        HudLayoutConfig.setPreviewDraft(this.draft);
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new HudConfigScreen(mc.screen));
    }

    @Override
    protected void init() {
        panelW = 286;
        panelH = 148;
        panelX = (width - panelW) / 2;
        panelY = Math.max(12, Math.min(height / 2 - panelH / 2 - 22, height - panelH - 86));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        HudLayoutConfig.setPreviewDraft(null);
        Minecraft.getInstance().setScreen(parent);
    }

    private HudLayoutConfig.ElementLayout currentElem() {
        return switch (selected) {
            case STATUS -> draft.status;
            case HOTBAR -> draft.hotbar;
            case MINIMAP -> draft.minimap;
        };
    }

    private float[] elementRect(Target t) {
        float scale = Math.min(HudConfig.SCALE.get().floatValue(), Math.max(.05f, (width - 14f) / PlayerHotbar.FOOTPRINT));
        float lowerScale = Math.min(scale, width * .235f / ArcaneTheme.HOTBAR);
        int margin = ArcaneTheme.MARGIN;
        return switch (t) {
            case STATUS -> {
                float baseScale = Math.min(scale, width * .19f / PlayerResources.BASE_WIDTH);
                float s = baseScale * draft.status.scale;
                float w = PlayerResources.WIDTH * s;
                float h = PlayerResources.HEIGHT * s;
                float x = HudLayoutConfig.clampScreenX(2f + draft.status.offsetX, w, width);
                float y = HudLayoutConfig.clampScreenY((height - margin - h) + draft.status.offsetY, h, height);
                yield new float[]{x, y, w, h};
            }
            case HOTBAR -> {
                float s = lowerScale * draft.hotbar.scale;
                float w = PlayerHotbar.FOOTPRINT * s;
                float h = PlayerHotbar.HEIGHT * s;
                float x = HudLayoutConfig.clampScreenX((width - w) * 0.5f + draft.hotbar.offsetX, w, width);
                float y = HudLayoutConfig.clampScreenY((height - margin - h) + draft.hotbar.offsetY, h, height);
                yield new float[]{x, y, w, h};
            }
            case MINIMAP -> {
                int size = Math.round(Math.min(width * .17f, height * .255f) * HudConfig.MAP_SCALE.get().floatValue() * draft.minimap.scale);
                size = Mth.clamp(size, 32, Math.min(width / 3, height / 2));
                float x = HudLayoutConfig.clampScreenX(width - size - 9 + draft.minimap.offsetX, size, width);
                float y = HudLayoutConfig.clampScreenY(10 + draft.minimap.offsetY, size, height);
                yield new float[]{x, y, size, size};
            }
        };
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        var font = ArcaneFont.get();

        // Highlight boxes around the 3 live HUD elements
        for (Target t : Target.values()) {
            float[] r = elementRect(t);
            int rx = Math.round(r[0]), ry = Math.round(r[1]), rw = Math.round(r[2]), rh = Math.round(r[3]);
            boolean isSel = (t == selected);
            boolean hovered = !inPanel(mouseX, mouseY) && mouseX >= rx && mouseX <= rx + rw && mouseY >= ry && mouseY <= ry + rh;
            int border = isSel ? BRONZE_HOVER : hovered ? IRON_LIGHT : 0x804A4850;
            gui.fill(rx - 1, ry - 1, rx + rw + 1, ry, border);
            gui.fill(rx - 1, ry + rh, rx + rw + 1, ry + rh + 1, border);
            gui.fill(rx - 1, ry, rx, ry + rh, border);
            gui.fill(rx + rw, ry, rx + rw + 1, ry + rh, border);
            if (isSel || hovered) {
                gui.drawString(font, Component.literal(t.label), rx + 2, Math.max(2, ry - 10), isSel ? SILVER_ACCENT : IVORY, false);
            }
        }

        // Main dark-fantasy control panel
        ArcaneGraphics.panel(gui, panelX, panelY, panelW, panelH, 0.94f);
        gui.drawString(font, Component.literal("Configurar HUD  (Arraste elementos ou use Setas)"), panelX + 8, panelY + 6, IVORY, false);

        // Element selector tabs
        int tabY = panelY + 19;
        int tabW = (panelW - 20) / 3;
        for (int i = 0; i < Target.values().length; i++) {
            Target t = Target.values()[i];
            int tx = panelX + 8 + i * (tabW + 2);
            boolean hov = hit(mouseX, mouseY, tx, tabY, tabW, 15);
            ArcaneGraphics.button(gui, tx, tabY, tabW, 15, hov, t == selected, 1f);
            ArcaneSkin.centerText(gui, font, Component.literal(t.label), tx + tabW / 2, tabY + 4, t == selected ? SILVER_ACCENT : IVORY);
        }

        HudLayoutConfig.ElementLayout el = currentElem();

        // Scale slider (0.50x .. 1.50x)
        int slX = panelX + 8;
        int slW = panelW - 16;
        int scaleY = panelY + 40;
        drawSlider(gui, slX, scaleY, slW, "Tamanho",
                String.format(Locale.ROOT, "%.2fx", el.scale),
                (el.scale - HudLayoutConfig.MIN_SCALE) / (HudLayoutConfig.MAX_SCALE - HudLayoutConfig.MIN_SCALE),
                mouseX, mouseY);

        // Opacity slider (30% .. 100%)
        int opY = panelY + 61;
        drawSlider(gui, slX, opY, slW, "Opacidade",
                Math.round(el.opacity * 100f) + "%",
                (el.opacity - HudLayoutConfig.MIN_OPACITY) / (HudLayoutConfig.MAX_OPACITY - HudLayoutConfig.MIN_OPACITY),
                mouseX, mouseY);

        // Status toggles row (or Quick Align info for Hotbar/Minimap)
        int togY = panelY + 83;
        if (selected == Target.STATUS) {
            int bw = (slW - 8) / 5;
            drawToggle(gui, slX, togY, bw, 15, "Vida", draft.showHealthNumbers, mouseX, mouseY);
            drawToggle(gui, slX + (bw + 2), togY, bw, 15, "Fome", draft.showFoodNumbers, mouseX, mouseY);
            drawToggle(gui, slX + (bw + 2) * 2, togY, bw, 15, "Rec.", draft.showResourceNumbers, mouseX, mouseY);
            drawToggle(gui, slX + (bw + 2) * 3, togY, bw, 15, "Borda", draft.showBarFrame, mouseX, mouseY);
            drawToggle(gui, slX + (bw + 2) * 4, togY, slW - (bw + 2) * 4, 15, "Anim.", draft.animateBars, mouseX, mouseY);
        } else {
            String info = String.format(Locale.ROOT, "Offset: X=%d  Y=%d  (Shift+Setas = 5px)",
                    Math.round(el.offsetX), Math.round(el.offsetY));
            gui.drawString(font, Component.literal(info), slX + 2, togY + 4, MUTED, false);
        }

        // Quick align + Reset row
        int midY = panelY + 103;
        int alignW = 108;
        drawActionButton(gui, slX, midY, alignW, 15, "Alinhar a Hotbar", mouseX, mouseY, false);
        int resetW = (slW - alignW - 4) / 2;
        drawActionButton(gui, slX + alignW + 2, midY, resetW, 15, "Resetar", mouseX, mouseY, false);
        drawActionButton(gui, slX + alignW + 4 + resetW, midY, resetW, 15, "Resetar Tudo", mouseX, mouseY, false);

        // Footer: Cancelar / Salvar
        int footY = panelY + 124;
        int footW = (slW - 4) / 2;
        drawActionButton(gui, slX, footY, footW, 17, "Cancelar", mouseX, mouseY, false);
        drawActionButton(gui, slX + footW + 4, footY, footW, 17, "Salvar", mouseX, mouseY, true);
    }

    private void drawSlider(GuiGraphics gui, int x, int y, int w, String label, String valText, float norm, int mx, int my) {
        var font = ArcaneFont.get();
        boolean hov = hit(mx, my, x, y, w, 16);
        gui.fill(x, y, x + w, y + 16, hov ? 0xFF28282D : 0xFF1A1A1E);
        gui.fill(x, y, x + w, y + 1, IRON_DARK);
        gui.fill(x, y + 15, x + w, y + 16, DEEP);
        int fillW = Math.round((w - 2) * Mth.clamp(norm, 0f, 1f));
        if (fillW > 0) {
            gui.fill(x + 1, y + 1, x + 1 + fillW, y + 15, 0xFF4A443C);
            gui.fill(x + 1 + fillW - 1, y + 1, x + 1 + fillW, y + 15, BRONZE_HOVER);
        }
        gui.drawString(font, Component.literal(label), x + 5, y + 4, IVORY, false);
        int vw = font.width(valText);
        gui.drawString(font, Component.literal(valText), x + w - vw - 5, y + 4, SILVER_ACCENT, false);
    }

    private void drawToggle(GuiGraphics gui, int x, int y, int w, int h, String label, boolean on, int mx, int my) {
        var font = ArcaneFont.get();
        boolean hov = hit(mx, my, x, y, w, h);
        ArcaneGraphics.button(gui, x, y, w, h, hov, on, 1f);
        String txt = (on ? "[x] " : "[ ] ") + label;
        ArcaneSkin.centerText(gui, font, Component.literal(txt), x + w / 2, y + 4, on ? SILVER_ACCENT : MUTED);
    }

    private void drawActionButton(GuiGraphics gui, int x, int y, int w, int h, String label, int mx, int my, boolean primary) {
        var font = ArcaneFont.get();
        boolean hov = hit(mx, my, x, y, w, h);
        ArcaneGraphics.button(gui, x, y, w, h, hov, primary && !hov, 1f);
        ArcaneSkin.centerText(gui, font, Component.literal(label), x + w / 2, y + (h - 7) / 2, primary ? SILVER_ACCENT : IVORY);
    }

    private boolean inPanel(double mx, double my) {
        return mx >= panelX && mx <= panelX + panelW && my >= panelY && my <= panelY + panelH;
    }

    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);

        int slX = panelX + 8;
        int slW = panelW - 16;

        // Tabs
        int tabY = panelY + 19;
        int tabW = (panelW - 20) / 3;
        for (int i = 0; i < Target.values().length; i++) {
            int tx = panelX + 8 + i * (tabW + 2);
            if (hit(mx, my, tx, tabY, tabW, 15)) {
                selected = Target.values()[i];
                return true;
            }
        }

        // Sliders
        if (hit(mx, my, slX, panelY + 40, slW, 16)) {
            draggingSlider = 1;
            updateSlider(mx, slX, slW);
            return true;
        }
        if (hit(mx, my, slX, panelY + 61, slW, 16)) {
            draggingSlider = 2;
            updateSlider(mx, slX, slW);
            return true;
        }

        // Status toggles
        if (selected == Target.STATUS) {
            int togY = panelY + 83;
            int bw = (slW - 8) / 5;
            if (hit(mx, my, slX, togY, bw, 15)) { draft.showHealthNumbers = !draft.showHealthNumbers; return true; }
            if (hit(mx, my, slX + (bw + 2), togY, bw, 15)) { draft.showFoodNumbers = !draft.showFoodNumbers; return true; }
            if (hit(mx, my, slX + (bw + 2) * 2, togY, bw, 15)) { draft.showResourceNumbers = !draft.showResourceNumbers; return true; }
            if (hit(mx, my, slX + (bw + 2) * 3, togY, bw, 15)) { draft.showBarFrame = !draft.showBarFrame; return true; }
            if (hit(mx, my, slX + (bw + 2) * 4, togY, slW - (bw + 2) * 4, 15)) { draft.animateBars = !draft.animateBars; return true; }
        }

        // Mid buttons: Align / Reset / Reset All
        int midY = panelY + 103;
        int alignW = 108;
        int resetW = (slW - alignW - 4) / 2;
        if (hit(mx, my, slX, midY, alignW, 15)) {
            draft.status.offsetX = 0f;
            draft.status.offsetY = draft.hotbar.offsetY;
            return true;
        }
        if (hit(mx, my, slX + alignW + 2, midY, resetW, 15)) {
            switch (selected) {
                case STATUS -> {
                    draft.status = HudLayoutConfig.defaultStatus();
                    draft.showHealthNumbers = true;
                    draft.showFoodNumbers = true;
                    draft.showResourceNumbers = true;
                    draft.showBarFrame = true;
                    draft.animateBars = true;
                }
                case HOTBAR -> draft.hotbar = HudLayoutConfig.defaultHotbar();
                case MINIMAP -> draft.minimap = HudLayoutConfig.defaultMinimap();
            }
            return true;
        }
        if (hit(mx, my, slX + alignW + 4 + resetW, midY, resetW, 15)) {
            draft = HudLayoutConfig.defaults();
            HudLayoutConfig.setPreviewDraft(draft);
            return true;
        }

        // Footer: Cancel / Save
        int footY = panelY + 124;
        int footW = (slW - 4) / 2;
        if (hit(mx, my, slX, footY, footW, 17)) {
            onClose();
            return true;
        }
        if (hit(mx, my, slX + footW + 4, footY, footW, 17)) {
            HudLayoutConfig.applyAndSave(draft);
            Minecraft.getInstance().setScreen(parent);
            return true;
        }

        // Direct drag on live HUD elements outside panel
        if (!inPanel(mx, my)) {
            for (Target t : Target.values()) {
                float[] r = elementRect(t);
                if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
                    selected = t;
                    draggingElement = true;
                    dragStartMouseX = mx;
                    dragStartMouseY = my;
                    HudLayoutConfig.ElementLayout el = currentElem();
                    dragStartOffX = el.offsetX;
                    dragStartOffY = el.offsetY;
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void updateSlider(double mx, int slX, int slW) {
        float norm = Mth.clamp((float) ((mx - slX) / Math.max(1, slW)), 0f, 1f);
        HudLayoutConfig.ElementLayout el = currentElem();
        if (draggingSlider == 1) {
            float raw = HudLayoutConfig.MIN_SCALE + norm * (HudLayoutConfig.MAX_SCALE - HudLayoutConfig.MIN_SCALE);
            el.scale = Math.round(raw * 20f) / 20f; // 0.05x steps
            el.clampSelf();
        } else if (draggingSlider == 2) {
            float raw = HudLayoutConfig.MIN_OPACITY + norm * (HudLayoutConfig.MAX_OPACITY - HudLayoutConfig.MIN_OPACITY);
            el.opacity = Math.round(raw * 20f) / 20f; // 5% steps
            el.clampSelf();
        }
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingSlider != 0) {
            updateSlider(mx, panelX + 8, panelW - 16);
            return true;
        }
        if (draggingElement) {
            HudLayoutConfig.ElementLayout el = currentElem();
            el.offsetX = Math.round(dragStartOffX + (float) (mx - dragStartMouseX));
            el.offsetY = Math.round(dragStartOffY + (float) (my - dragStartMouseY));
            el.clampSelf();
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        draggingElement = false;
        draggingSlider = 0;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        int step = hasShiftDown() ? 5 : 1;
        HudLayoutConfig.ElementLayout el = currentElem();
        if (keyCode == GLFW.GLFW_KEY_LEFT)  { el.offsetX -= step; el.clampSelf(); return true; }
        if (keyCode == GLFW.GLFW_KEY_RIGHT) { el.offsetX += step; el.clampSelf(); return true; }
        if (keyCode == GLFW.GLFW_KEY_UP)    { el.offsetY -= step; el.clampSelf(); return true; }
        if (keyCode == GLFW.GLFW_KEY_DOWN)  { el.offsetY += step; el.clampSelf(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT)
    public static final class Hooks {
        @SubscribeEvent
        public static void registerCommands(RegisterClientCommandsEvent event) {
            event.getDispatcher().register(
                    Commands.literal("toe")
                            .then(Commands.literal("hud").executes(ctx -> {
                                Minecraft mc = Minecraft.getInstance();
                                mc.tell(() -> mc.setScreen(new HudConfigScreen(null)));
                                return Command.SINGLE_SUCCESS;
                            })));
        }

        @SubscribeEvent
        public static void onPauseScreenInit(ScreenEvent.Init.Post event) {
            if (!(event.getScreen() instanceof PauseScreen pause)) return;
            int bx = pause.width - 74;
            int by = pause.height - 26;
            event.addListener(Button.builder(Component.literal("HUD"), b ->
                    Minecraft.getInstance().setScreen(new HudConfigScreen(pause)))
                    .bounds(bx, by, 66, 20)
                    .build());
        }
    }
}
