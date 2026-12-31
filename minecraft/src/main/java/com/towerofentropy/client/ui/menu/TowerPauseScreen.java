package com.towerofentropy.client.ui.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.towerofentropy.client.ui.ArcaneFont;
import com.towerofentropy.client.ui.HudConfigScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.Component;

/**
 * Gothic Riveted Iron Pause Menu (ESC) using pause_menu_frame.png with gargoyles.
 * No "TOWER OF ENTROPY" title text; 5 centered button rows including integrated HUD button.
 */
public final class TowerPauseScreen extends PauseScreen {
    private GothicMenuRules.PauseFrameLayout layout;
    private int dividerX, dividerY, dividerW;

    public TowerPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        font = ArcaneFont.get();
        layout = GothicMenuRules.computePauseLayout(width, height);

        int padX = Math.max(8, layout.innerW() / 16);
        int bx = layout.innerX() + padX;
        int bw = Math.max(100, layout.innerW() - padX * 2);
        int gap = 4;
        int dividerSpace = 9;
        // Fit 5 button rows + 4 gaps + divider cleanly centered inside innerH
        int bh = Math.min(20, Math.max(15, (layout.innerH() - 14 - gap * 4 - dividerSpace) / 5));
        int totalH = bh * 5 + gap * 4 + dividerSpace;
        int y = layout.innerY() + (layout.innerH() - totalH) / 2;

        // Row 1 (full width, primary): Back to Game
        addStyled(bx, y, bw, bh, Component.translatable("menu.returnToGame"), GothicUiRenderer.ButtonStyle.PRIMARY, () -> {
            minecraft.setScreen(null);
            minecraft.mouseHandler.grabMouse();
        });
        y += bh + gap;

        // Row 2 (2 equal columns): Advancements | Statistics
        int half = (bw - gap) / 2;
        addStyled(bx, y, half, bh, Component.translatable("gui.advancements"), GothicUiRenderer.ButtonStyle.NORMAL,
                () -> minecraft.setScreen(new AdvancementsScreen(minecraft.player.connection.getAdvancements())));
        addStyled(bx + half + gap, y, bw - half - gap, bh, Component.translatable("gui.stats"), GothicUiRenderer.ButtonStyle.NORMAL,
                () -> minecraft.setScreen(new StatsScreen(this, minecraft.player.getStats())));
        y += bh + gap;

        // Row 3 (2 equal columns): Options... | HUD
        addStyled(bx, y, half, bh, Component.translatable("menu.options"), GothicUiRenderer.ButtonStyle.NORMAL,
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        addStyled(bx + half + gap, y, bw - half - gap, bh, Component.literal("HUD"), GothicUiRenderer.ButtonStyle.NORMAL,
                () -> minecraft.setScreen(new HudConfigScreen(this)));
        y += bh + gap;

        // Row 4 (full width): Open to LAN
        boolean canLan = minecraft.hasSingleplayerServer() && !minecraft.getSingleplayerServer().isPublished();
        var lanBtn = addStyled(bx, y, bw, bh, Component.translatable("menu.shareToLan"), GothicUiRenderer.ButtonStyle.NORMAL,
                () -> minecraft.setScreen(new ShareToLanScreen(this)));
        lanBtn.active = canLan;
        y += bh + gap;

        // Thin iron divider with small center diamond
        dividerX = bx + 4;
        dividerY = y + dividerSpace / 2;
        dividerW = bw - 8;
        y += dividerSpace;

        // Row 5 (full width, danger): Save and Quit to Title / Disconnect
        Component quitLabel = minecraft.isLocalServer()
                ? Component.translatable("menu.returnToMenu")
                : Component.translatable("menu.disconnect");
        addStyled(bx, y, bw, bh, quitLabel, GothicUiRenderer.ButtonStyle.DANGER, () -> {
            minecraft.level.disconnect();
            minecraft.clearLevel();
            minecraft.setScreen(new TowerTitleScreen());
        });
    }

    private Button addStyled(int x, int y, int w, int h, Component label,
                             GothicUiRenderer.ButtonStyle style, Runnable action) {
        var btn = new Button(x, y, w, h, label, b -> action.run(), s -> label.copy()) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                GothicUiRenderer.drawButton(gui, getX(), getY(), getWidth(), getHeight(),
                        getMessage(), active, isHoveredOrFocused(), style);
            }
        };
        return addRenderableWidget(btn);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Subtle dark backdrop so pause_menu_frame.png stands out cleanly
        gui.fillGradient(0, 0, width, height, 0x880B0B0E, 0xAA08080A);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.setColor(1f, 1f, 1f, 1f);
        gui.blit(GothicUiRenderer.PAUSE_FRAME_TEX,
                layout.frameX(), layout.frameY(), layout.frameSize(), layout.frameSize(),
                0, 0, GothicUiRenderer.TEX_SIZE, GothicUiRenderer.TEX_SIZE,
                GothicUiRenderer.TEX_SIZE, GothicUiRenderer.TEX_SIZE);
        GothicUiRenderer.drawIronDivider(gui, dividerX, dividerY, dividerW);
        for (var r : renderables) r.render(gui, mouseX, mouseY, partialTick);
    }
}
