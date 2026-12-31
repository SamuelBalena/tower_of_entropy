package com.towerofentropy.client.ui;

import com.towerofentropy.rpg.PassiveTreeData;
import com.towerofentropy.rpg.PassiveTreeNetwork;
import com.towerofentropy.rpg.PassiveTreeRules;
import com.towerofentropy.rpg.RpgData;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * PoE-style radial Passive Skill Tree screen with 8-bit icons, class medallions,
 * batch draft allocation (Confirm/Cancel), BFS refund, and full zoom (scroll + Ctrl+Up/Down + +/-).
 */
final class BuildAttributesScreen extends Screen {
    private final Screen parent;
    private int left, top, panelW, panelH;
    private double camX = 1000.0, camY = 1000.0;
    private double zoom = 0.55;
    private boolean dragging;
    private double dragMoved;

    /** Local pre-selected draft nodes pending Confirm/Cancel. */
    private final List<String> draft = new ArrayList<>();

    private Button confirmBtn, cancelBtn;

    BuildAttributesScreen(Screen parent) {
        super(Component.translatable("toe.rpg.attributes"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelW = Math.max(CharacterTabs.panelWidth(width), (int) (width * 0.78));
        panelH = Math.max(210, (int) (height * 0.78));
        left = (width - panelW) / 2;
        top = Math.max(CharacterTabs.BAR_HEIGHT + 8, (height - panelH) / 2 + 6);

        confirmBtn = addStyledButton(left + panelW - 234, top + 6, 72, 16, "Confirmar", () -> {
            if (!draft.isEmpty()) {
                PassiveTreeNetwork.allocateBatch(draft);
                draft.clear();
            }
        });
        cancelBtn = addStyledButton(left + panelW - 158, top + 6, 66, 16, "Cancelar", draft::clear);
        addStyledButton(left + panelW - 88, top + 6, 80, 16, "Reembolsar", () -> {
            draft.clear();
            PassiveTreeNetwork.refundAll();
        });

        // Accessible +/- zoom buttons in bottom-right corner
        addStyledButton(left + panelW - 44, top + panelH - 22, 16, 16, "+", () -> adjustZoom(1.18));
        addStyledButton(left + panelW - 24, top + panelH - 22, 16, 16, "-", () -> adjustZoom(0.84));
    }

    private Button addStyledButton(int x, int y, int w, int h, String label, Runnable action) {
        var btn = new Button(x, y, w, h, Component.literal(label), ignored -> action.run(),
                ignored -> Component.literal(label)) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                ArcaneGraphics.button(gui, getX(), getY(), getWidth(), getHeight(), isHoveredOrFocused() && active, false, 1);
                ArcaneSkin.centerText(gui, ArcaneFont.get(), getMessage(),
                        getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2,
                        active ? ArcaneTheme.IVORY : ArcaneTheme.MUTED);
            }
        };
        return addRenderableWidget(btn);
    }

    private void adjustZoom(double factor) {
        zoom = Mth.clamp(zoom * factor, 0.28, 2.20);
    }

    private net.minecraft.nbt.CompoundTag playerRpg() {
        if (minecraft == null || minecraft.player == null) return new net.minecraft.nbt.CompoundTag();
        return minecraft.player.getPersistentData().getCompound(RpgData.KEY);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        CharacterTabs.renderBar(gui, this, CharacterTabs.Tab.ATTRIBUTES, left, top, panelW, mouseX, mouseY);

        gui.fill(left, top, left + panelW, top + panelH, 0xF2100F12);
        gui.fill(left, top, left + panelW, top + 1, 0xFF635849);
        gui.fill(left, top + panelH - 1, left + panelW, top + panelH, 0xFF635849);
        gui.fill(left, top, left + 1, top + panelH, 0xFF635849);
        gui.fill(left + panelW - 1, top, left + panelW, top + panelH, 0xFF635849);

        var data = playerRpg();
        var graph = PassiveTreeData.graph();
        var allocated = PassiveTreeData.allocated(data);
        draft.removeIf(allocated::contains);

        Set<String> effective = new LinkedHashSet<>(allocated);
        effective.addAll(draft);

        var role = RpgData.role(data);
        String startId = PassiveTreeRules.startNodeId(role == null ? "" : role.name(), graph);
        int freePts = PassiveTreeRules.availablePoints(RpgData.level(data), allocated.size());
        int remainingAfterDraft = Math.max(0, freePts - draft.size());

        if (confirmBtn != null) confirmBtn.active = !draft.isEmpty();
        if (cancelBtn != null) cancelBtn.active = !draft.isEmpty();

        String hdr = "Árvore de Passivas  |  Pontos: " + remainingAfterDraft
                + (draft.isEmpty() ? "" : " (+" + draft.size() + " pendentes)");
        gui.drawString(ArcaneFont.get(), hdr, left + 10, top + 10, 0xFFD8D0C5, false);

        int viewX = left + 4, viewY = top + 26, viewW = panelW - 8, viewH = panelH - 30;
        gui.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);
        gui.fill(viewX, viewY, viewX + viewW, viewY + viewH, 0xFF0B0A0E);

        // Subtle deterministic starry backdrop (32 muted stars, zero allocation)
        for (int i = 0; i < 32; i++) {
            int sx = viewX + ((i * 97 + 19) % Math.max(1, viewW));
            int sy = viewY + ((i * 53 + 11) % Math.max(1, viewH));
            gui.fill(sx, sy, sx + 1, sy + 1, (i % 3 == 0) ? 0x44C8B898 : 0x337A8294);
        }

        double cx = viewX + viewW / 2.0;
        double cy = viewY + viewH / 2.0;

        // 4 matte 8-bit sector medallions (Center, Warrior North, Archer SW, Mage SE)
        drawMedallion(gui, cx, cy, 1000, 1000, 0xFF5A4E3C, 0xFF8C7A5B, "C");
        drawMedallion(gui, cx, cy, 1000, 740, 0xFF5C2626, 0xFF9C4A42, "G");
        drawMedallion(gui, cx, cy, 775, 1130, 0xFF244A34, 0xFF4C8A62, "A");
        drawMedallion(gui, cx, cy, 1225, 1130, 0xFF263A5C, 0xFF5278B0, "M");

        // Pulsing alpha for drafted path
        float pulse = 0.72f + 0.28f * Mth.sin((System.currentTimeMillis() % 1400L) / 1400.0f * Mth.TWO_PI);
        int draftLineCol = ((int) (pulse * 255) << 24) | 0xF0C86E;

        // Draw edges
        Set<String> drawnEdges = new HashSet<>();
        for (var node : graph.values()) {
            int x1 = (int) Math.round(cx + (node.x() - camX) * zoom);
            int y1 = (int) Math.round(cy + (node.y() - camY) * zoom);
            for (String nbId : node.connections()) {
                String edgeKey = node.id().compareTo(nbId) < 0 ? node.id() + ":" + nbId : nbId + ":" + node.id();
                if (!drawnEdges.add(edgeKey)) continue;
                var nb = graph.get(nbId);
                if (nb == null) continue;
                int x2 = (int) Math.round(cx + (nb.x() - camX) * zoom);
                int y2 = (int) Math.round(cy + (nb.y() - camY) * zoom);
                boolean bothAlloc = allocated.contains(node.id()) && allocated.contains(nbId);
                boolean inDraft = effective.contains(node.id()) && effective.contains(nbId) && !bothAlloc;
                int lineColor = bothAlloc ? 0xFFC8A86B : inDraft ? draftLineCol : 0xFF2A2930;
                drawLine(gui, x1, y1, x2, y2, lineColor);
            }
        }

        // Draw nodes with circular-stepped frames and 8-bit icons
        PassiveTreeRules.Node hovered = null;
        for (var node : graph.values()) {
            int sx = (int) Math.round(cx + (node.x() - camX) * zoom);
            int sy = (int) Math.round(cy + (node.y() - camY) * zoom);
            boolean isKeystone = "keystone".equalsIgnoreCase(node.type()) || "chave".equalsIgnoreCase(node.type());
            boolean isNotable = "notavel".equalsIgnoreCase(node.type()) || "notável".equalsIgnoreCase(node.type());
            int r = isKeystone ? 9 : isNotable ? 7 : 5;
            if (sx + r < viewX || sx - r > viewX + viewW || sy + r < viewY || sy - r > viewY + viewH) continue;

            boolean isAlloc = allocated.contains(node.id());
            boolean isDraft = draft.contains(node.id());
            boolean isAvail = !effective.contains(node.id())
                    && PassiveTreeRules.canAllocate(graph, effective, startId, node.id(), remainingAfterDraft);

            int fill = isAlloc ? 0xFF8C6E38 : isDraft ? 0xFFB88C38 : isAvail ? 0xFF33495E : 0xFF1F1E24;
            int border = isAlloc ? 0xFFE8C982 : isDraft ? draftLineCol : isAvail ? 0xFF7CA4C8 : 0xFF42404A;
            int iconCol = isAlloc ? 0xFFFFF0C4 : isDraft ? 0xFFFFE8A6 : isAvail ? 0xFFD2E4F5 : 0xFF6B6874;

            // Circular-stepped frame (chamfered corners)
            gui.fill(sx - r + 1, sy - r - 1, sx + r, sy + r + 2, border);
            gui.fill(sx - r - 1, sy - r + 1, sx + r + 2, sy + r, border);
            gui.fill(sx - r + 1, sy - r, sx + r, sy + r + 1, fill);
            gui.fill(sx - r, sy - r + 1, sx + r + 1, sy + r, fill);

            drawNodeIcon(gui, sx, sy, node.effectText(), iconCol);

            if (mouseX >= viewX && mouseX <= viewX + viewW && mouseY >= viewY && mouseY <= viewY + viewH
                    && Math.abs(mouseX - sx) <= r + 3 && Math.abs(mouseY - sy) <= r + 3) {
                hovered = node;
            }
        }
        gui.disableScissor();

        super.render(gui, mouseX, mouseY, partialTick);

        if (hovered != null) {
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(hovered.name()).withStyle(s -> s.withColor(0xFFE6D5B8)));
            tip.add(Component.literal("Tipo: " + hovered.type() + "  |  Custo: " + hovered.cost() + " pt")
                    .withStyle(s -> s.withColor(0xFF9A958C)));
            if (!hovered.effectText().isEmpty()) {
                tip.add(Component.literal(hovered.effectText()).withStyle(s -> s.withColor(0xFFA8D8A8)));
            }
            if (draft.contains(hovered.id())) {
                tip.add(Component.literal("[Pré-selecionado — clique em Confirmar]").withStyle(s -> s.withColor(0xFFF0C86E)));
            }
            gui.renderComponentTooltip(ArcaneFont.get(), tip, mouseX, mouseY);
        }
    }

    private void drawMedallion(GuiGraphics gui, double cx, double cy, double wx, double wy, int bg, int rim, String glyph) {
        int sx = (int) Math.round(cx + (wx - camX) * zoom);
        int sy = (int) Math.round(cy + (wy - camY) * zoom);
        int r = Math.max(8, (int) Math.round(22 * zoom));
        gui.fill(sx - r + 2, sy - r, sx + r - 1, sy + r + 1, rim);
        gui.fill(sx - r, sy - r + 2, sx + r + 1, sy + r - 1, rim);
        gui.fill(sx - r + 3, sy - r + 1, sx + r - 2, sy + r, bg);
        gui.fill(sx - r + 1, sy - r + 3, sx + r, sy + r - 2, bg);
        ArcaneSkin.centerText(gui, ArcaneFont.get(), Component.literal(glyph), sx, sy - 4, 0xFFE6D5B8);
    }

    private static void drawNodeIcon(GuiGraphics gui, int sx, int sy, String effectText, int col) {
        String t = effectText == null ? "" : effectText.toLowerCase(Locale.ROOT);
        if (t.contains("vida") || t.contains("hp")) {
            // Heart
            gui.fill(sx - 2, sy - 1, sx, sy + 1, col);
            gui.fill(sx + 1, sy - 1, sx + 3, sy + 1, col);
            gui.fill(sx - 1, sy, sx + 2, sy + 2, col);
            gui.fill(sx, sy + 2, sx + 1, sy + 3, col);
        } else if (t.contains("armadura") || t.contains("escudo") || t.contains("bloqueio") || t.contains("resist")) {
            // Shield
            gui.fill(sx - 2, sy - 2, sx + 3, sy + 1, col);
            gui.fill(sx - 1, sy + 1, sx + 2, sy + 2, col);
            gui.fill(sx, sy + 2, sx + 1, sy + 3, col);
        } else if (t.contains("crit") || t.contains("crít") || t.contains("precis")) {
            // Star / Crit
            gui.fill(sx, sy - 2, sx + 1, sy + 3, col);
            gui.fill(sx - 2, sy, sx + 3, sy + 1, col);
        } else if (t.contains("dano") || t.contains("ataque") || t.contains("poder")) {
            // Sword diagonal
            gui.fill(sx - 2, sy + 1, sx, sy + 3, col);
            gui.fill(sx - 1, sy, sx + 1, sy + 2, col);
            gui.fill(sx, sy - 1, sx + 2, sy + 1, col);
            gui.fill(sx + 1, sy - 2, sx + 3, sy, col);
        } else if (t.contains("movimento") || t.contains("velocidade") || t.contains("evas")) {
            // Boot / Wing
            gui.fill(sx - 1, sy - 2, sx + 1, sy + 2, col);
            gui.fill(sx - 1, sy + 1, sx + 3, sy + 3, col);
        } else {
            // Attribute diamond
            gui.fill(sx, sy - 2, sx + 1, sy + 3, col);
            gui.fill(sx - 1, sy - 1, sx + 2, sy + 2, col);
            gui.fill(sx - 2, sy, sx + 3, sy + 1, col);
        }
    }

    private static void drawLine(GuiGraphics gui, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) return;
        int stride = Math.max(1, steps / 28);
        for (int i = 0; i <= steps; i += stride) {
            int px = x1 + (x2 - x1) * i / steps;
            int py = y1 + (y2 - y1) * i / steps;
            gui.fill(px, py, px + 1, py + 1, color);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (hasControlDown()) {
            if (keyCode == GLFW.GLFW_KEY_UP) {
                adjustZoom(1.18);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_DOWN) {
                adjustZoom(0.84);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        adjustZoom(delta > 0 ? 1.15 : 0.87);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (CharacterTabs.handleClick(this, CharacterTabs.Tab.ATTRIBUTES, left, top, panelW, mouseX, mouseY, button)) return true;
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        dragging = true;
        dragMoved = 0.0;
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging) {
            camX -= dx / zoom;
            camY -= dy / zoom;
            dragMoved += Math.hypot(dx, dy);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging && dragMoved < 5.0) {
            int viewX = left + 4, viewY = top + 26, viewW = panelW - 8, viewH = panelH - 30;
            double cx = viewX + viewW / 2.0, cy = viewY + viewH / 2.0;
            var data = playerRpg();
            var graph = PassiveTreeData.graph();
            var allocated = PassiveTreeData.allocated(data);
            var role = RpgData.role(data);
            String startId = PassiveTreeRules.startNodeId(role == null ? "" : role.name(), graph);
            int freePts = PassiveTreeRules.availablePoints(RpgData.level(data), allocated.size());

            for (var node : graph.values()) {
                int sx = (int) Math.round(cx + (node.x() - camX) * zoom);
                int sy = (int) Math.round(cy + (node.y() - camY) * zoom);
                if (Math.abs(mouseX - sx) <= 10 && Math.abs(mouseY - sy) <= 10) {
                    if (button == 0) {
                        Set<String> eff = new LinkedHashSet<>(allocated);
                        eff.addAll(draft);
                        int rem = Math.max(0, freePts - draft.size());
                        if (PassiveTreeRules.canAllocate(graph, eff, startId, node.id(), rem)) {
                            draft.add(node.id());
                        }
                    } else if (button == 1) {
                        int idx = draft.indexOf(node.id());
                        if (idx >= 0) {
                            // Remove this drafted node and any subsequent drafted nodes depending on it
                            draft.subList(idx, draft.size()).clear();
                        } else if (allocated.contains(node.id())) {
                            PassiveTreeNetwork.refund(node.id());
                        }
                    }
                    break;
                }
            }
        }
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
