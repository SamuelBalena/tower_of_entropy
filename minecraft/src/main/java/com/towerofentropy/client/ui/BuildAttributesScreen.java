package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * PoE-style circular Passive Skill Tree screen with PNG circular node frames,
 * 8-bit category icon sprites, solid continuous connection lines, batch draft (Confirm/Cancel),
 * BFS refund, and full zoom (scroll + Ctrl+Up/Down + +/-).
 */
final class BuildAttributesScreen extends Screen {
    private static final ResourceLocation NODE_SMALL = tex("node_small.png");
    private static final ResourceLocation NODE_NOTABLE = tex("node_notable.png");
    private static final ResourceLocation NODE_KEYSTONE = tex("node_keystone.png");

    private static final ResourceLocation ICON_SKULL = tex("icon_skull.png");
    private static final ResourceLocation ICON_BOOK = tex("icon_book.png");
    private static final ResourceLocation ICON_BOW = tex("icon_bow.png");
    private static final ResourceLocation ICON_SWORD = tex("icon_sword.png");
    private static final ResourceLocation ICON_SHIELD = tex("icon_shield.png");
    private static final ResourceLocation ICON_HEART = tex("icon_heart.png");
    private static final ResourceLocation ICON_BOOT = tex("icon_boot.png");
    private static final ResourceLocation ICON_STAR = tex("icon_star.png");

    private static ResourceLocation tex(String file) {
        return new ResourceLocation("towerofentropy", "textures/gui/passive_tree/" + file);
    }

    private final Screen parent;
    private int left, top, panelW, panelH;
    private double camX = 0.0, camY = 0.0;
    private double zoom = 0.38;
    private boolean dragging;
    private double dragMoved;

    private final List<String> draft = new ArrayList<>();
    private Button confirmBtn, cancelBtn;

    BuildAttributesScreen(Screen parent) {
        super(Component.translatable("toe.rpg.attributes"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelW = Math.max(CharacterTabs.panelWidth(width), (int) (width * 0.80));
        panelH = Math.max(210, (int) (height * 0.80));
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
        zoom = Mth.clamp(zoom * factor, 0.22, 1.80);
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

        int viewX = left + 4, viewY = top + 26, viewW = panelW - 8, viewH = panelH - 46;
        gui.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);
        gui.fill(viewX, viewY, viewX + viewW, viewY + viewH, 0xFF080A0F);

        // Subtle dark galaxy nebula & constellation backdrop (matches ref_passive_tree.png)
        gui.fill(viewX + viewW / 6, viewY + viewH / 6, viewX + viewW * 5 / 6, viewY + viewH * 5 / 6, 0x22101A28);
        for (int i = 0; i < 42; i++) {
            int sx = viewX + ((i * 97 + 19) % Math.max(1, viewW));
            int sy = viewY + ((i * 53 + 11) % Math.max(1, viewH));
            gui.fill(sx, sy, sx + 1, sy + 1, (i % 4 == 0) ? 0x55B8A88A : 0x33708098);
        }

        double cx = viewX + viewW / 2.0;
        double cy = viewY + viewH / 2.0;
        float pulse = 0.72f + 0.28f * Mth.sin((System.currentTimeMillis() % 1400L) / 1400.0f * Mth.TWO_PI);
        int draftLineCol = ((int) (pulse * 255) << 24) | 0xDFB864;

        // 1. Solid continuous connection lines (aged iron locked, muted antique gold allocated)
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
                int lineColor = bothAlloc ? 0xFFC29E56 : inDraft ? draftLineCol : 0xFF2C2925;
                int thickness = (bothAlloc || inDraft) ? 2 : 1;
                drawSolidLine(gui, x1, y1, x2, y2, lineColor, thickness);
            }
        }

        // 2. Circular PNG nodes + 8-bit category icons
        PassiveTreeRules.Node hovered = null;
        RenderSystem.enableBlend();
        for (var node : graph.values()) {
            int sx = (int) Math.round(cx + (node.x() - camX) * zoom);
            int sy = (int) Math.round(cy + (node.y() - camY) * zoom);
            boolean isKeystone = "keystone".equalsIgnoreCase(node.type()) || "chave".equalsIgnoreCase(node.type());
            boolean isNotable = "notavel".equalsIgnoreCase(node.type()) || "notável".equalsIgnoreCase(node.type());
            int texSize = isKeystone ? 40 : isNotable ? 30 : 20;
            int drawSize = Math.max(8, (int) Math.round(texSize * Math.max(0.55, zoom * 1.15)));
            int half = drawSize / 2;
            if (sx + half < viewX || sx - half > viewX + viewW || sy + half < viewY || sy - half > viewY + viewH) continue;

            boolean isAlloc = allocated.contains(node.id());
            boolean isDraft = draft.contains(node.id());
            boolean isAvail = !effective.contains(node.id())
                    && PassiveTreeRules.canAllocate(graph, effective, startId, node.id(), remainingAfterDraft);

            // Matte dark-fantasy palette: aged iron locked, antique silver available, muted aged gold allocated
            if (isAlloc) {
                RenderSystem.setShaderColor(0.82f, 0.68f, 0.42f, 1.0f);
            } else if (isDraft) {
                RenderSystem.setShaderColor(0.92f, 0.76f * pulse + 0.14f, 0.44f, 1.0f);
            } else if (isAvail) {
                RenderSystem.setShaderColor(0.62f, 0.68f, 0.74f, 1.0f);
            } else {
                RenderSystem.setShaderColor(0.28f, 0.26f, 0.24f, 0.94f);
            }

            ResourceLocation frameTex = isKeystone ? NODE_KEYSTONE : isNotable ? NODE_NOTABLE : NODE_SMALL;
            gui.blit(frameTex, sx - half, sy - half, drawSize, drawSize, 0, 0, texSize, texSize, texSize, texSize);

            // 8-bit icon inside the circle
            int iconSize = Math.max(6, (int) Math.round(drawSize * 0.56));
            int iHalf = iconSize / 2;
            if (isAlloc || isDraft) {
                RenderSystem.setShaderColor(1.0f, 0.96f, 0.86f, 1.0f);
            } else if (isAvail) {
                RenderSystem.setShaderColor(0.82f, 0.88f, 0.96f, 1.0f);
            } else {
                RenderSystem.setShaderColor(0.42f, 0.41f, 0.45f, 0.85f);
            }
            gui.blit(iconFor(node), sx - iHalf, sy - iHalf, iconSize, iconSize, 0, 0, 16, 16, 16, 16);

            if (mouseX >= viewX && mouseX <= viewX + viewW && mouseY >= viewY && mouseY <= viewY + viewH
                    && Math.hypot(mouseX - sx, mouseY - sy) <= half + 2) {
                hovered = node;
            }
        }
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        // Class sector labels rendered ABOVE lines & nodes in empty breathing gaps (matches reference Z-order)
        drawWorldLabel(gui, cx, cy, 0, -235, "Guerreiro", 0xFFD8CCB8);
        drawWorldLabel(gui, cx, cy, -210, 125, "Arqueiro", 0xFFD8CCB8);
        drawWorldLabel(gui, cx, cy, 210, 125, "Mago", 0xFFD8CCB8);
        gui.disableScissor();

        // Bottom live stat summary bar (matches ref_passive_tree.png)
        var sum = PassiveTreeRules.aggregate(graph, effective);
        String summary = String.format("+%d FOR  |  +%d DES  |  +%d INT  |  +%d%% Dano  |  +%d%% Vida",
                sum.str(), sum.dex(), sum.intel(), Math.round(sum.damageInc() * 100), Math.round(sum.hpPct() * 100));
        gui.fill(left + 4, top + panelH - 18, left + panelW - 50, top + panelH - 4, 0xCC141317);
        ArcaneSkin.centerText(gui, ArcaneFont.get(), Component.literal(summary),
                left + (panelW - 46) / 2, top + panelH - 15, 0xFFD0C5B2);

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

    private void drawWorldLabel(GuiGraphics gui, double cx, double cy, double wx, double wy, String text, int color) {
        int sx = (int) Math.round(cx + (wx - camX) * zoom);
        int sy = (int) Math.round(cy + (wy - camY) * zoom);
        ArcaneSkin.centerText(gui, ArcaneFont.get(), Component.literal(text), sx, sy, color);
    }

    private static ResourceLocation iconFor(PassiveTreeRules.Node node) {
        String t = ((node.effectText() == null ? "" : node.effectText()) + " "
                + (node.name() == null ? "" : node.name())).toLowerCase(Locale.ROOT);
        if (t.contains("crit") || t.contains("crít") || t.contains("feroc")) return ICON_SKULL;
        if (t.contains("mag") || t.contains("element") || t.contains("mana") || t.contains("intelig")) return ICON_BOOK;
        if (t.contains("arco") || t.contains("proj") || t.contains("flecha") || t.contains("destreza")) return ICON_BOW;
        if (t.contains("dano") || t.contains("ataque") || t.contains("forca") || t.contains("força")) return ICON_SWORD;
        if (t.contains("armadura") || t.contains("escudo") || t.contains("bloqueio") || t.contains("resist")) return ICON_SHIELD;
        if (t.contains("vida") || t.contains("regen") || t.contains("hp")) return ICON_HEART;
        if (t.contains("veloc") || t.contains("evas") || t.contains("movim")) return ICON_BOOT;
        return ICON_STAR;
    }

    private static void drawSolidLine(GuiGraphics gui, int x1, int y1, int x2, int y2, int color, int thickness) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) return;
        for (int i = 0; i <= steps; i++) {
            int px = x1 + (x2 - x1) * i / steps;
            int py = y1 + (y2 - y1) * i / steps;
            gui.fill(px, py, px + thickness, py + thickness, color);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (hasControlDown()) {
            if (keyCode == GLFW.GLFW_KEY_UP) { adjustZoom(1.18); return true; }
            if (keyCode == GLFW.GLFW_KEY_DOWN) { adjustZoom(0.84); return true; }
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
                if (Math.hypot(mouseX - sx, mouseY - sy) <= 14.0) {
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
