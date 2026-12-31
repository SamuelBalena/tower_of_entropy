package com.towerofentropy.client.ui;

import com.towerofentropy.rpg.PassiveTreeData;
import com.towerofentropy.rpg.PassiveTreeNetwork;
import com.towerofentropy.rpg.PassiveTreeRules;
import com.towerofentropy.rpg.RpgData;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Interactive Dark Fantasy Passive Skill Tree screen (replaces the 8 legacy distributed attributes).
 * Supports mouse-wheel zoom, drag pan, hover tooltips, single-node allocate/refund, and Refund All.
 */
final class BuildAttributesScreen extends Screen {
    private final Screen parent;
    private int left, top, panelW, panelH;
    private double camX = 960.0, camY = 960.0;
    private double zoom = 0.55;
    private boolean dragging;
    private double dragMoved;

    BuildAttributesScreen(Screen parent) {
        super(Component.translatable("toe.rpg.attributes"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelW = Math.max(CharacterTabs.panelWidth(width), (int) (width * 0.72));
        panelH = Math.max(200, (int) (height * 0.74));
        left = (width - panelW) / 2;
        top = Math.max(CharacterTabs.BAR_HEIGHT + 8, (height - panelH) / 2 + 6);

        var refundBtn = new Button(left + panelW - 92, top + 6, 84, 16,
                Component.literal("Reembolsar"), ignored -> PassiveTreeNetwork.refundAll(),
                ignored -> Component.literal("Reembolsar")) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                ArcaneGraphics.button(gui, getX(), getY(), getWidth(), getHeight(), isHoveredOrFocused(), false, 1);
                ArcaneSkin.centerText(gui, ArcaneFont.get(), getMessage(),
                        getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, ArcaneTheme.IVORY);
            }
        };
        addRenderableWidget(refundBtn);
    }

    private net.minecraft.nbt.CompoundTag playerRpg() {
        if (minecraft == null || minecraft.player == null) return new net.minecraft.nbt.CompoundTag();
        return minecraft.player.getPersistentData().getCompound(RpgData.KEY);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        CharacterTabs.renderBar(gui, this, CharacterTabs.Tab.ATTRIBUTES, left, top, panelW, mouseX, mouseY);

        // Panel background & dark-fantasy border
        gui.fill(left, top, left + panelW, top + panelH, 0xF0100F12);
        gui.fill(left, top, left + panelW, top + 1, 0xFF635849);
        gui.fill(left, top + panelH - 1, left + panelW, top + panelH, 0xFF635849);
        gui.fill(left, top, left + 1, top + panelH, 0xFF635849);
        gui.fill(left + panelW - 1, top, left + panelW, top + panelH, 0xFF635849);

        var data = playerRpg();
        var graph = PassiveTreeData.graph();
        var allocated = PassiveTreeData.allocated(data);
        var role = RpgData.role(data);
        String startId = PassiveTreeRules.startNodeId(role == null ? "" : role.name(), graph);
        int freePts = PassiveTreeRules.availablePoints(RpgData.level(data), allocated.size());

        // Header text
        gui.drawString(ArcaneFont.get(),
                "Árvore de Passivas  |  Pontos: " + freePts + "  |  Alocados: " + allocated.size(),
                left + 10, top + 10, 0xFFD8D0C5, false);

        int viewX = left + 4, viewY = top + 26, viewW = panelW - 8, viewH = panelH - 30;
        gui.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);
        gui.fill(viewX, viewY, viewX + viewW, viewY + viewH, 0xFF0C0B0E);

        double cx = viewX + viewW / 2.0;
        double cy = viewY + viewH / 2.0;

        // Draw edges (deduplicated)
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
                int lineColor = bothAlloc ? 0xFFC8A86B : 0xFF2F2E34;
                drawLine(gui, x1, y1, x2, y2, lineColor);
            }
        }

        // Draw nodes & find hovered node
        PassiveTreeRules.Node hovered = null;
        for (var node : graph.values()) {
            int sx = (int) Math.round(cx + (node.x() - camX) * zoom);
            int sy = (int) Math.round(cy + (node.y() - camY) * zoom);
            boolean isKeystone = "keystone".equalsIgnoreCase(node.type()) || "chave".equalsIgnoreCase(node.type());
            boolean isNotable = "notavel".equalsIgnoreCase(node.type()) || "notável".equalsIgnoreCase(node.type());
            int r = isKeystone ? 7 : isNotable ? 5 : 3;
            if (sx + r < viewX || sx - r > viewX + viewW || sy + r < viewY || sy - r > viewY + viewH) continue;

            boolean isAlloc = allocated.contains(node.id());
            boolean isAvail = !isAlloc && PassiveTreeRules.canAllocate(graph, allocated, startId, node.id(), freePts);
            int fill = isAlloc ? 0xFFC8A86B : isAvail ? 0xFF5D7A96 : 0xFF2D2C30;
            int border = isAlloc ? 0xFFFFE5A8 : isAvail ? 0xFF9AC0E0 : 0xFF4A4850;

            gui.fill(sx - r - 1, sy - r - 1, sx + r + 1, sy + r + 1, border);
            gui.fill(sx - r, sy - r, sx + r, sy + r, fill);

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
            gui.renderComponentTooltip(ArcaneFont.get(), tip, mouseX, mouseY);
        }
    }

    private static void drawLine(GuiGraphics gui, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) return;
        int stride = Math.max(1, steps / 24);
        for (int i = 0; i <= steps; i += stride) {
            int px = x1 + (x2 - x1) * i / steps;
            int py = y1 + (y2 - y1) * i / steps;
            gui.fill(px, py, px + 1, py + 1, color);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        zoom = Mth.clamp(zoom * (delta > 0 ? 1.15 : 0.87), 0.30, 2.20);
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
            for (var node : PassiveTreeData.graph().values()) {
                int sx = (int) Math.round(cx + (node.x() - camX) * zoom);
                int sy = (int) Math.round(cy + (node.y() - camY) * zoom);
                if (Math.abs(mouseX - sx) <= 9 && Math.abs(mouseY - sy) <= 9) {
                    if (button == 0) PassiveTreeNetwork.allocate(node.id());
                    else if (button == 1) PassiveTreeNetwork.refund(node.id());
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
