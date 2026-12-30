package com.towerofentropy.client.ui.menu;

import com.towerofentropy.client.ui.ArcaneFont;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Compact Dark Fantasy Pause Menu preserving all vanilla pause actions. */
public final class TowerPauseScreen extends PauseScreen {
    private static final ResourceLocation LOGO =
            new ResourceLocation("towerofentropy", "textures/gui/menu/tower_of_entropy_logo.png");
    private static final ResourceLocation BUTTON_TEX =
            new ResourceLocation("towerofentropy", "textures/gui/menu/menu_button.png");

    private int left, top, panelW, panelH;

    public TowerPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        font = ArcaneFont.get();
        panelW = 216;
        panelH = 196;
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;

        int bx = left + 16, bw = panelW - 32, bh = 20, y = top + 46, step = 23;
        addStyled(bx, y, bw, bh, Component.translatable("menu.returnToGame"), () -> {
            minecraft.setScreen(null);
            minecraft.mouseHandler.grabMouse();
        });
        int half = (bw - 4) / 2;
        addStyled(bx, y + step, half, bh, Component.translatable("gui.advancements"),
                () -> minecraft.setScreen(new AdvancementsScreen(minecraft.player.connection.getAdvancements())));
        addStyled(bx + half + 4, y + step, half, bh, Component.translatable("gui.stats"),
                () -> minecraft.setScreen(new StatsScreen(this, minecraft.player.getStats())));
        addStyled(bx, y + step * 2, bw, bh, Component.translatable("menu.options"),
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));

        boolean canLan = minecraft.hasSingleplayerServer() && !minecraft.getSingleplayerServer().isPublished();
        var lanBtn = addStyled(bx, y + step * 3, bw, bh, Component.translatable("menu.shareToLan"),
                () -> minecraft.setScreen(new ShareToLanScreen(this)));
        lanBtn.active = canLan;

        Component quitLabel = minecraft.isLocalServer()
                ? Component.translatable("menu.returnToMenu")
                : Component.translatable("menu.disconnect");
        addStyled(bx, y + step * 4 + 4, bw, bh, quitLabel, () -> {
            boolean local = minecraft.isLocalServer();
            minecraft.level.disconnect();
            if (local) minecraft.clearLevel();
            else minecraft.clearLevel();
            minecraft.setScreen(new TowerTitleScreen());
        });
    }

    private Button addStyled(int x, int y, int w, int h, Component label, Runnable action) {
        var btn = new Button(x, y, w, h, label, b -> action.run(), s -> label.copy()) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                int v = !active ? 40 : (isHoveredOrFocused() ? 20 : 0);
                gui.blit(BUTTON_TEX, getX(), getY(), getWidth(), getHeight(), 0, v, 200, 20, 200, 60);
                int color = !active ? 0xFF6B5D4D : (isHoveredOrFocused() ? 0xFFF4E6C8 : 0xFFE6D5B8);
                var f = ArcaneFont.get();
                gui.drawString(f, getMessage(), getX() + (getWidth() - f.width(getMessage())) / 2, getY() + (getHeight() - 8) / 2, color, false);
            }
        };
        return addRenderableWidget(btn);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        gui.fillGradient(0, 0, width, height, 0x99100C09, 0xBB0A0806);
        gui.fill(left, top, left + panelW, top + panelH, 0xEB171310);
        gui.fill(left, top, left + panelW, top + 1, 0xFFC2A578);
        gui.fill(left, top + panelH - 1, left + panelW, top + panelH, 0xFF857052);
        gui.fill(left, top, left + 1, top + panelH, 0xFF857052);
        gui.fill(left + panelW - 1, top, left + panelW, top + panelH, 0xFF857052);
        gui.blit(LOGO, left + (panelW - 192) / 2, top + 6, 192, 34, 0, 0, MenuLayoutRules.LOGO_TEX_W, MenuLayoutRules.LOGO_TEX_H, MenuLayoutRules.LOGO_TEX_W, MenuLayoutRules.LOGO_TEX_H);
        for (var r : renderables) r.render(gui, mouseX, mouseY, partialTick);
    }
}
