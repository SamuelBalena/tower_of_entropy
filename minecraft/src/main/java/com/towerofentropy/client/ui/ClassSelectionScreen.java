package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.towerofentropy.rpg.RpgData.Role;
import com.towerofentropy.rpg.RpgNetwork;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

final class ClassSelectionScreen extends Screen {
    private static final int GAP = 8, INSET = 7, LINE = 9, HEADER = 17;

    // Compact Dark Fantasy obsidian & aged-bronze palette
    private static final int PANEL_BG = 0xEB0E0C0B;
    private static final int CARD_BG = 0xFF151210;
    private static final int BORDER_DIM = 0xFF5C4D3A;
    private static final int BORDER_HOVER = 0xFF857052;
    private static final int BORDER_SELECTED = 0xFFD8C39E;
    private static final int TITLE_BONE = 0xFFC4BCB0;
    private static final int TEXT_LIGHT = 0xFFD6CEBF;
    private static final int TEXT_BODY = 0xFFB8AEA0;
    private static final int TEXT_MUTED = 0xFF6A6258;

    private record ClassCard(Role role, String key, int accent, int header) {
        Component description() { return Component.translatable("toe.rpg.selection." + key + ".lore"); }
        ResourceLocation texture() { return new ResourceLocation("towerofentropy", "textures/gui/classes/" + key + ".png"); }
    }

    private final List<ClassCard> cards = List.of(
            new ClassCard(Role.WARRIOR, "warrior", 0xFF8E4A42, 0xFF4A1F1D),
            new ClassCard(Role.ARCHER, "archer", 0xFF4E7A5E, 0xFF1E3327),
            new ClassCard(Role.MAGE, "mage", 0xFF6B5694, 0xFF2A1F3D));

    private final CardButton[] buttons = new CardButton[3];
    private int left, panelWidth, top, panelHeight, viewTop, viewBottom, cardWidth, cardHeight, artHeight, scroll;
    private float bodyScale;
    private Role selection;
    private boolean pending;
    private Button confirm;

    ClassSelectionScreen() { super(Component.translatable("toe.rpg.choose")); }

    @Override
    protected void init() {
        font = ArcaneFont.get();

        // Compact modal (~65%-72% width, ~60%-72% height at 1280x720) leaving breathing room around it
        int targetPanelW = Mth.clamp((int) (width * 0.70f), 320, 468);
        cardWidth = Math.max(96, (targetPanelW - 20 - 2 * GAP) / 3);
        panelWidth = 3 * cardWidth + 2 * GAP + 20;
        left = (width - panelWidth) / 2;

        bodyScale = height < 280 ? 0.82f : 0.90f;
        int bodyLine = Math.max(8, Math.round(LINE * bodyScale));
        int textWidth = Math.max(60, (int) ((cardWidth - 2 * INSET) / bodyScale));
        var descriptions = cards.stream().map(c -> font.split(c.description(), textWidth)).toList();
        int maxLines = descriptions.stream().mapToInt(List::size).max().orElse(3);
        int textBlockH = 8 + bodyLine * maxLines + 6;

        artHeight = Mth.clamp((int) (height * 0.23f), 46, 84);
        cardHeight = HEADER + artHeight + textBlockH;

        int maxPanelH = Math.min(height - 24, Math.max(180, (int) (height * 0.74f)));
        panelHeight = Math.min(maxPanelH, cardHeight + 58);
        top = (height - panelHeight) / 2;
        viewTop = top + 24;
        viewBottom = top + panelHeight - 32;
        scroll = Mth.clamp(scroll, 0, maxScroll());

        for (int i = 0; i < cards.size(); i++) {
            var card = cards.get(i);
            buttons[i] = addRenderableWidget(new CardButton(left + 10 + i * (cardWidth + GAP), card, descriptions.get(i)));
        }

        int btnW = 124, btnH = 19;
        confirm = addRenderableWidget(new Button(width / 2 - btnW / 2, viewBottom + 7, btnW, btnH,
                Component.translatable("toe.rpg.confirm"), ignored -> submit(), label -> label.get()) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                int bx = getX(), by = getY(), bw = getWidth(), bh = getHeight();
                boolean hl = active && isHoveredOrFocused();
                int bgTop = !active ? 0xAA0C0A09 : (hl ? 0xE6261D15 : 0xD8171310);
                int bgBot = !active ? 0xAA090807 : (hl ? 0xEE18120D : 0xE00E0B09);
                int border = !active ? 0xFF44392D : (hl ? BORDER_SELECTED : BORDER_HOVER);

                gui.fillGradient(bx, by, bx + bw, by + bh, bgTop, bgBot);
                drawHairlineRect(gui, bx, by, bw, bh, border);
                if (hl) {
                    gui.fill(bx + 2, by + 1, bx + bw - 2, by + 2, 0x40E0C290);
                }
                center(gui, getMessage(), bx + bw / 2, by + (bh - 8) / 2, !active ? TEXT_MUTED : (hl ? TEXT_LIGHT : TITLE_BONE));
            }
        });
        updateButtons();
    }

    private void submit() {
        if (selection == null || pending) return;
        pending = true;
        updateButtons();
        RpgNetwork.choose(selection.ordinal());
    }

    private void updateButtons() {
        confirm.active = selection != null && !pending;
        for (var button : buttons) button.active = !pending;
    }

    private int maxScroll() { return Math.max(0, cardHeight - (viewBottom - viewTop)); }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (x < left || x >= left + panelWidth || y < viewTop || y >= viewBottom || maxScroll() == 0) return false;
        scrollBy(-(int) Math.signum(delta) * LINE * 2);
        return true;
    }

    private void scrollBy(int delta) {
        scroll = Mth.clamp(scroll + delta, 0, maxScroll());
        for (var button : buttons) button.setY(viewTop - scroll);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (maxScroll() > 0 && (key == org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN || key == org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_UP)) {
            scrollBy(key == org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN ? LINE * 3 : -LINE * 3);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics gui, int x, int y, float partial) {
        // Subtle dark atmospheric scrim + vignette around the compact modal
        gui.fill(0, 0, width, height, 0x9E080605);
        gui.fillGradient(0, 0, width, Math.max(36, height / 4), 0x80050404, 0x00050404);
        gui.fillGradient(0, height - Math.max(36, height / 4), width, height, 0x00050404, 0x99050404);

        // Compact obsidian modal with thin aged-bronze border
        gui.fill(left, top, left + panelWidth, top + panelHeight, PANEL_BG);
        drawHairlineRect(gui, left, top, panelWidth, panelHeight, BORDER_DIM);
        gui.fill(left + 1, top + 1, left + panelWidth - 1, top + 2, 0x33857052);

        // Modal title in unified ArcaneFont
        center(gui, title, width / 2, top + 8, TITLE_BONE);

        // Cards viewport
        gui.enableScissor(left + 8, viewTop, left + panelWidth - 8, viewBottom);
        for (var button : buttons) button.render(gui, x, y, partial);
        gui.disableScissor();

        if (maxScroll() > 0) {
            int thumb = Math.max(8, (viewBottom - viewTop) * (viewBottom - viewTop) / cardHeight);
            int thumbY = viewTop + (viewBottom - viewTop - thumb) * scroll / maxScroll();
            gui.fill(left + panelWidth - 6, viewTop, left + panelWidth - 4, viewBottom, 0xFF1F1915);
            gui.fill(left + panelWidth - 6, thumbY, left + panelWidth - 4, thumbY + thumb, BORDER_HOVER);
        }

        confirm.render(gui, x, y, partial);
    }

    private static void drawHairlineRect(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y + 1, x + 1, y + h - 1, color);
        gui.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private void center(GuiGraphics gui, Component label, int x, int y, int color) {
        gui.drawString(font, label, x - font.width(label) / 2, y, color, false);
    }

    private final class CardButton extends Button {
        private final ClassCard card;
        private final List<FormattedCharSequence> descriptionLines;
        private final ResourceLocation texture;

        CardButton(int x, ClassCard card, List<FormattedCharSequence> descriptionLines) {
            super(x, viewTop - scroll, cardWidth, cardHeight, ClientRpg.title(card.role()), ignored -> {
                selection = card.role();
                updateButtons();
            }, Button.DEFAULT_NARRATION);
            this.card = card;
            this.descriptionLines = descriptionLines;
            this.texture = card.texture();
        }

        @Override
        public boolean isMouseOver(double x, double y) {
            return y >= viewTop && y < viewBottom && super.isMouseOver(x, y);
        }

        @Override
        protected boolean clicked(double x, double y) { return isMouseOver(x, y); }

        @Override
        protected void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partial) {
            int x = getX(), y = getY();
            boolean selected = selection == card.role();
            boolean highlighted = isMouseOver(mouseX, mouseY) || isFocused();
            int border = selected ? BORDER_SELECTED : (highlighted ? BORDER_HOVER : BORDER_DIM);

            // Card obsidian body + crisp thin border
            gui.fill(x, y, x + cardWidth, y + cardHeight, CARD_BG);
            drawHairlineRect(gui, x, y, cardWidth, cardHeight, border);

            // Dark desaturated class header band
            gui.fill(x + 1, y + 1, x + cardWidth - 1, y + HEADER, card.header());
            if (highlighted) gui.fill(x + 1, y + 1, x + cardWidth - 1, y + HEADER, 0x16FFFFFF);
            if (selected) {
                gui.fill(x + 1, y + 1, x + cardWidth - 1, y + 2, card.accent());
                gui.fill(x + 3, y + 4, x + 5, y + HEADER - 3, card.accent());
                gui.fill(x + cardWidth - 5, y + 4, x + cardWidth - 3, y + HEADER - 3, card.accent());
            }
            center(gui, getMessage(), x + cardWidth / 2, y + 5, selected || highlighted ? TEXT_LIGHT : TITLE_BONE);

            // Darkened / mood-matched class portrait with soft vignette into card body
            int imageWidth = cardWidth - 2;
            int imageTop = y + HEADER;
            float sourceHeight = Math.min(256, 384f * artHeight / imageWidth);
            float sourceWidth = Math.min(384, 256f * imageWidth / artHeight);
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(0.76f, 0.74f, 0.72f, 1.0f);
            gui.blit(texture, x + 1, imageTop, imageWidth, artHeight,
                    (384 - sourceWidth) / 2, (256 - sourceHeight) * 0.16f,
                    Math.round(sourceWidth), Math.round(sourceHeight), 384, 256);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

            // Soft dark scrim + bottom fade so bright sky/grass/magic blends into the dark-fantasy card
            gui.fill(x + 1, imageTop, x + cardWidth - 1, imageTop + artHeight, selected ? 0x26080605 : 0x3D080605);
            gui.fillGradient(x + 1, imageTop + artHeight - 16, x + cardWidth - 1, imageTop + artHeight, 0x00151210, 0xD8151210);
            gui.fill(x + 1, imageTop + artHeight, x + cardWidth - 1, imageTop + artHeight + 1, selected ? card.accent() : 0x555C4D3A);

            // Clean concise description (zero "Lore", "Playstyle", or "Weapons" headers/icons)
            gui.pose().pushPose();
            gui.pose().translate(x + INSET, imageTop + artHeight + 6, 0);
            gui.pose().scale(bodyScale, bodyScale, 1.0f);
            int row = 0;
            for (var line : descriptionLines) {
                gui.drawString(font, line, 0, row, TEXT_BODY, false);
                row += LINE;
            }
            gui.pose().popPose();
        }
    }
}
