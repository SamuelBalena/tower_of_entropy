package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.towerofentropy.rpg.PassiveTreeData;
import com.towerofentropy.rpg.PassiveTreeNetwork;
import com.towerofentropy.rpg.PassiveTreeRules;
import com.towerofentropy.rpg.RpgData;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * Clean, minimalist Dark Fantasy Passive Skill Tree screen:
 * - Full-canvas circular PNG nodes + centered 8-bit category icons
 * - Direct left-click allocation (no draft buttons, no free UI refund)
 * - Smart accent/synonym-aware search bar with pulsing highlight & safe keyboard handling
 * - Zoom via mouse wheel, Ctrl+Up/Down, and discrete +/- buttons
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

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    private final Screen parent;
    private int left, top, panelW, panelH;
    private double camX = 0.0, camY = 0.0;
    private double zoom = 0.54;
    private boolean dragging;
    private double dragMoved;

    private EditBox searchBox;
    private Button clearSearchBtn;
    private String flashNodeId;
    private long flashUntilMs;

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

        // Compact dark-fantasy smart search box in top-right corner (vertically centered text & X button)
        int boxW = 118, boxH = 16;
        int boxX = left + panelW - boxW - 22;
        int boxY = top + 7;
        searchBox = new EditBox(ArcaneFont.get(), boxX + 5, boxY + 5, boxW - 8, 10, Component.literal("Buscar..."));
        searchBox.setMaxLength(48);
        searchBox.setBordered(false);
        searchBox.setTextColor(0xFFE6D5B8);
        searchBox.setHint(Component.literal("Buscar...").withStyle(s -> s.withColor(0xFF706B62)));
        addRenderableWidget(searchBox);

        clearSearchBtn = addStyledButton(boxX + boxW + 2, boxY, 16, boxH, "×", () -> {
            searchBox.setValue("");
            searchBox.setFocused(false);
        });

        // Discrete +/- zoom buttons in bottom-right corner
        addStyledButton(left + panelW - 42, top + panelH - 22, 16, 16, "+", () -> adjustZoom(1.18));
        addStyledButton(left + panelW - 22, top + panelH - 22, 16, 16, "-", () -> adjustZoom(0.84));

        var role = RpgData.role(playerRpg());
        String roleKey = role == null ? "none" : role.name().toLowerCase(Locale.ROOT);
        String file = PassiveTreeData.resourceForRole(role == null ? null : role.name());
        var g = PassiveTreeData.graphForRole(role == null ? null : role.name());
        LOGGER.info("[TOE] PassiveTree UI: role={} file={} nodes={}", roleKey, file == null ? "none" : file, g.size());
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
        return ClientRpg.rawState();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        CharacterTabs.renderBar(gui, this, CharacterTabs.Tab.ATTRIBUTES, left, top, panelW, mouseX, mouseY);

        // Outer frame
        gui.fill(left, top, left + panelW, top + panelH, 0xF2100F12);
        gui.fill(left, top, left + panelW, top + 1, 0xFF635849);
        gui.fill(left, top + panelH - 1, left + panelW, top + panelH, 0xFF635849);
        gui.fill(left, top, left + 1, top + panelH, 0xFF635849);
        gui.fill(left + panelW - 1, top, left + panelW, top + panelH, 0xFF635849);

        var data = playerRpg();
        var role = RpgData.role(data);
        var graph = PassiveTreeData.graphForRole(role == null ? null : role.name());
        var allocated = PassiveTreeData.allocated(data);
        String startId = PassiveTreeRules.startNodeId(role == null ? "" : role.name(), graph);
        int freePts = PassiveTreeRules.availablePoints(RpgData.level(data), allocated.size());

        String query = searchBox != null ? searchBox.getValue().trim() : "";
        boolean searching = !query.isEmpty();
        if (clearSearchBtn != null) clearSearchBtn.visible = searching;

        // Expanded full-interior canvas
        int viewX = left + 4, viewY = top + 4, viewW = panelW - 8, viewH = panelH - 8;
        gui.enableScissor(viewX, viewY, viewX + viewW, viewY + viewH);
        gui.fill(viewX, viewY, viewX + viewW, viewY + viewH, 0xFF080A0F);

        // Subtle dark galaxy nebula & constellation backdrop
        gui.fill(viewX + viewW / 6, viewY + viewH / 6, viewX + viewW * 5 / 6, viewY + viewH * 5 / 6, 0x22101A28);
        for (int i = 0; i < 42; i++) {
            int sx = viewX + ((i * 97 + 19) % Math.max(1, viewW));
            int sy = viewY + ((i * 53 + 11) % Math.max(1, viewH));
            gui.fill(sx, sy, sx + 1, sy + 1, (i % 4 == 0) ? 0x55B8A88A : 0x33708098);
        }

        double cx = viewX + viewW / 2.0;
        double cy = viewY + viewH / 2.0;
        long now = System.currentTimeMillis();
        float pulse = 0.55f + 0.45f * Mth.sin((now % 900L) / 900.0f * Mth.TWO_PI);

        // 1. Solid continuous connection lines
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
                int lineColor = bothAlloc ? (searching ? 0x88C29E56 : 0xFFC29E56) : 0xFF2C2925;
                drawSolidLine(gui, x1, y1, x2, y2, lineColor, bothAlloc ? 2 : 1);
            }
        }

        // 2. Uniform-size circular PNG nodes (32x32, differentiated ONLY by tiered circular border) + centered 8-bit icons
        PassiveTreeRules.Node hovered = null;
        RenderSystem.enableBlend();
        float uniformDrawSize = Math.max(10f, (float) (24.0 * Math.max(0.55, zoom * 1.15)));
        float half = uniformDrawSize / 2.0f;
        for (var node : graph.values()) {
            float sx = (float) (cx + (node.x() - camX) * zoom);
            float sy = (float) (cy + (node.y() - camY) * zoom);
            if (sx + half < viewX || sx - half > viewX + viewW || sy + half < viewY || sy - half > viewY + viewH) continue;

            boolean isKeystone = "keystone".equalsIgnoreCase(node.type()) || "chave".equalsIgnoreCase(node.type());
            boolean isNotable = "notavel".equalsIgnoreCase(node.type()) || "notável".equalsIgnoreCase(node.type());
            boolean isAlloc = allocated.contains(node.id());
            boolean isAvail = !isAlloc && PassiveTreeRules.canAllocate(graph, allocated, startId, node.id(), freePts);
            boolean isMatch = searching && PassiveTreeRules.matchesSearch(node, query);
            boolean isFlashing = node.id().equals(flashNodeId) && now < flashUntilMs;
            float dim = (searching && !isMatch) ? 0.52f : 1.0f;

            // Tight pulsing outer search ring matching the unified node size
            if (isMatch) {
                float ringSize = uniformDrawSize + 3.5f + pulse * 2.5f;
                RenderSystem.setShaderColor(0.95f, 0.85f, 0.55f, 0.45f + 0.50f * pulse);
                blitCentered(gui, NODE_KEYSTONE, sx, sy, ringSize, 32);
            }

            if (isFlashing) {
                RenderSystem.setShaderColor(0.75f, 0.28f, 0.26f, 1.0f);
            } else if (isAlloc) {
                RenderSystem.setShaderColor(0.84f * dim, 0.70f * dim, 0.44f * dim, 1.0f);
            } else if (isAvail) {
                RenderSystem.setShaderColor(0.62f * dim, 0.68f * dim, 0.74f * dim, 1.0f);
            } else if (isKeystone) {
                RenderSystem.setShaderColor(0.46f * dim, 0.42f * dim, 0.34f * dim, 0.96f);
            } else if (isNotable) {
                RenderSystem.setShaderColor(0.40f * dim, 0.35f * dim, 0.29f * dim, 0.95f);
            } else {
                RenderSystem.setShaderColor(0.28f * dim, 0.26f * dim, 0.24f * dim, 0.94f);
            }

            ResourceLocation frameTex = isKeystone ? NODE_KEYSTONE : isNotable ? NODE_NOTABLE : NODE_SMALL;
            blitCentered(gui, frameTex, sx, sy, uniformDrawSize, 32);

            // Centered 8-bit icon inside the circle (exact PoseStack float centering, zero flip)
            float iconSize = Math.max(6f, uniformDrawSize * 0.54f);
            if (isMatch) {
                RenderSystem.setShaderColor(1.0f, 0.96f, 0.86f, 1.0f);
            } else if (isAlloc) {
                RenderSystem.setShaderColor(1.0f * dim, 0.96f * dim, 0.86f * dim, 1.0f);
            } else if (isAvail) {
                RenderSystem.setShaderColor(0.82f * dim, 0.88f * dim, 0.96f * dim, 1.0f);
            } else {
                RenderSystem.setShaderColor(0.42f * dim, 0.41f * dim, 0.45f * dim, 0.85f);
            }
            blitCentered(gui, iconFor(node), sx, sy, iconSize, 16);

            if (mouseX >= viewX && mouseX <= viewX + viewW && mouseY >= viewY && mouseY <= viewY + viewH
                    && Math.hypot(mouseX - sx, mouseY - sy) <= half + 2.0) {
                hovered = node;
            }
        }
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        gui.disableScissor();

        // Dark-fantasy backdrop behind search box (exact vertical alignment with EditBox)
        if (searchBox != null) {
            int bx = searchBox.getX() - 5;
            int by = searchBox.getY() - 5;
            int bw = searchBox.getWidth() + 8;
            int bh = 16;
            gui.fill(bx, by, bx + bw, by + bh, 0xE6141317);
            int borderCol = searchBox.isFocused() ? 0xFFA88E58 : 0xFF4A453D;
            gui.fill(bx, by, bx + bw, by + 1, borderCol);
            gui.fill(bx, by + bh - 1, bx + bw, by + bh, borderCol);
            gui.fill(bx, by, bx + 1, by + bh, borderCol);
            gui.fill(bx + bw - 1, by, bx + bw, by + bh, borderCol);
        }

        super.render(gui, mouseX, mouseY, partialTick);

        if (hovered != null) {
            List<Component> tip = new ArrayList<>();
            String title = PassiveTreeRules.cleanDisplayName(hovered);
            if (!title.isEmpty()) {
                tip.add(Component.literal(title).withStyle(s -> s.withColor(0xFFE6D5B8)));
            }
            if (!hovered.effectText().isEmpty()) {
                for (String line : hovered.effectText().split("[,;\\n]+")) {
                    String trimmed = line.trim();
                    if (!trimmed.isEmpty()) {
                        tip.add(Component.literal(trimmed).withStyle(s -> s.withColor(0xFFA8D8A8)));
                    }
                }
            }
            if (!tip.isEmpty()) {
                gui.renderComponentTooltip(ArcaneFont.get(), tip, mouseX, mouseY);
            }
        }
    }

    private static void blitCentered(GuiGraphics gui, ResourceLocation texture, float cx, float cy, float size, int texSize) {
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(cx - size / 2.0f, cy - size / 2.0f, 0.0f);
        float scale = size / (float) texSize;
        pose.scale(scale, scale, 1.0f);
        gui.blit(texture, 0, 0, 0, 0, texSize, texSize, texSize, texSize);
        pose.popPose();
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
        if (searchBox != null && searchBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                if (!searchBox.getValue().isEmpty()) {
                    searchBox.setValue("");
                }
                searchBox.setFocused(false);
                return true;
            }
            if (searchBox.keyPressed(keyCode, scanCode, modifiers)) return true;
            // Consume letter keys (e.g. 'E') while typing so inventory/screen does not close
            if (keyCode >= GLFW.GLFW_KEY_A && keyCode <= GLFW.GLFW_KEY_Z) return true;
        }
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
        if (searchBox != null) searchBox.setFocused(false);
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
        if (dragging && dragMoved < 5.0 && button == 0) {
            int viewX = left + 4, viewY = top + 4, viewW = panelW - 8, viewH = panelH - 8;
            double cx = viewX + viewW / 2.0, cy = viewY + viewH / 2.0;
            var data = playerRpg();
            var role = RpgData.role(data);
            var graph = PassiveTreeData.graphForRole(role == null ? null : role.name());
            var allocated = PassiveTreeData.allocated(data);
            String startId = PassiveTreeRules.startNodeId(role == null ? "" : role.name(), graph);
            int freePts = PassiveTreeRules.availablePoints(RpgData.level(data), allocated.size());

            for (var node : graph.values()) {
                double sx = cx + (node.x() - camX) * zoom;
                double sy = cy + (node.y() - camY) * zoom;
                if (Math.hypot(mouseX - sx, mouseY - sy) <= 14.0) {
                    if (PassiveTreeRules.canAllocate(graph, allocated, startId, node.id(), freePts)) {
                        PassiveTreeNetwork.allocate(node.id());
                    } else if (!allocated.contains(node.id()) && freePts <= 0) {
                        flashNodeId = node.id();
                        flashUntilMs = System.currentTimeMillis() + 450L;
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
