package com.towerofentropy.client.ui.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.towerofentropy.client.ui.ArcaneFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.client.gui.ModListScreen;

/**
 * Borderless Dark Fantasy Title Screen for Tower of Entropy:
 * - Native 1280x720 @ 24 FPS real video background (trimmed 2s -> 8s loop) + looped WAV ambience audio
 * - Unified {@link ArcaneFont} typography matching the inventory and entire game
 * - Restrained darker-white / mist-gray suspense palette (#989086 normal -> #D6CEBF hover)
 * - ZERO buttons/boxes/frames on main options or corner icons.
 */
public final class TowerTitleScreen extends Screen {
    private static final ResourceLocation ICONS =
            new ResourceLocation("towerofentropy", "textures/gui/menu/menu_icons.png");

    private static final int OPTION_NORMAL = 0xFF989086;
    private static final int OPTION_HOVER = 0xFFD6CEBF;
    private static final int OPTION_HALO = 0xA8080606;
    private static final int FLOURISH_COLOR = 0x99B8AEA0;

    private MenuLayoutRules.TitleLayout layout;
    private Button lastHovered;

    public TowerTitleScreen() {
        super(Component.translatable("toe.menu.title"));
    }

    @Override
    protected void init() {
        font = ArcaneFont.get();
        layout = MenuLayoutRules.compute(width, height);
        int x = layout.btnX(), y = layout.btnY(), w = layout.btnW(), h = layout.btnH(), step = h + layout.btnGap();

        addFloatingTextOption(x, y, w, h, Component.translatable("menu.singleplayer"),
                () -> minecraft.setScreen(new SelectWorldScreen(this)), null);

        addFloatingTextOption(x, y + step, w, h, Component.translatable("menu.multiplayer"),
                () -> minecraft.setScreen(new JoinMultiplayerScreen(this)),
                Component.translatable("toe.menu.multiplayer_soon"));

        addFloatingTextOption(x, y + step * 2, w, h, Component.translatable("menu.options"),
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)), null);

        addFloatingTextOption(x, y + step * 3, w, h, Component.translatable("fml.menu.mods"),
                () -> minecraft.setScreen(new ModListScreen(this)), null);

        addFloatingTextOption(x, y + step * 4, w, h, Component.translatable("menu.quit"),
                () -> minecraft.stop(), null);

        // Minimalist borderless corner icons (Language + Accessibility — zero box!)
        addBorderlessIcon(8, layout.cornerY(), 0, Component.translatable("options.language"),
                () -> minecraft.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager())));
        addBorderlessIcon(28, layout.cornerY(), 1, Component.translatable("options.accessibility.title"),
                () -> minecraft.setScreen(new AccessibilityOptionsScreen(this, minecraft.options)));
    }

    private void addFloatingTextOption(int x, int y, int w, int h, Component label, Runnable action, Component tooltip) {
        var btn = new Button(x, y, w, h, label, b -> action.run(), s -> label.copy()) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                boolean hovered = isHoveredOrFocused();
                if (hovered && lastHovered != this) {
                    lastHovered = this;
                    Minecraft.getInstance().getSoundManager().play(
                            SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.get(), 1.35f, 0.18f));
                } else if (!hovered && lastHovered == this) {
                    lastHovered = null;
                }
                var f = ArcaneFont.get();
                String text = getMessage().getString();
                int tw = f.width(text);
                int tx = getX() + (getWidth() - tw) / 2;
                int ty = getY() + (getHeight() - 8) / 2;

                // Soft 4-direction dark outline (dropShadow = false) for crisp reading over lightning/campfire
                gui.drawString(f, text, tx - 1, ty, OPTION_HALO, false);
                gui.drawString(f, text, tx + 1, ty, OPTION_HALO, false);
                gui.drawString(f, text, tx, ty - 1, OPTION_HALO, false);
                gui.drawString(f, text, tx, ty + 1, OPTION_HALO, false);
                gui.drawString(f, text, tx, ty, hovered ? OPTION_HOVER : OPTION_NORMAL, false);

                // Subtle thin horizontal hover ticks (zero box/border)
                if (hovered) {
                    int cy = ty + 4;
                    gui.fill(tx - 12, cy, tx - 5, cy + 1, FLOURISH_COLOR);
                    gui.fill(tx + tw + 5, cy, tx + tw + 12, cy + 1, FLOURISH_COLOR);
                }
            }
        };
        if (tooltip != null) btn.setTooltip(Tooltip.create(tooltip));
        addRenderableWidget(btn);
    }

    private void addBorderlessIcon(int x, int y, int iconIdx, Component tip, Runnable action) {
        var btn = new Button(x, y, 16, 16, Component.empty(), b -> action.run(), s -> tip.copy()) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                float alpha = isHoveredOrFocused() ? 0.90f : 0.50f;
                RenderSystem.enableBlend();
                RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
                gui.blit(ICONS, getX(), getY(), 16, 16, iconIdx * 16, 0, 16, 16, 64, 16);
                RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            }
        };
        btn.setTooltip(Tooltip.create(tip));
        addRenderableWidget(btn);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        MenuBackgroundRenderer.renderAnimated(gui, width, height);

        // Unified ArcaneFont title in muted darker-white suspense tone
        TowerTitleLogo.render(gui, layout.logoX(), layout.logoY(), layout.logoW(), layout.logoH());

        super.render(gui, mouseX, mouseY, partialTick);

        // Subtle, low-opacity minimalist footer in ArcaneFont
        Component brand = Component.translatable("toe.menu.footer_brand");
        Component credits = Component.translatable("toe.menu.footer_credits");
        gui.pose().pushPose();
        float fScale = 0.78f;
        gui.pose().scale(fScale, fScale, 1.0f);
        int fy = Math.round(layout.footerY() / fScale);
        gui.drawString(font, brand, Math.round(52 / fScale), fy, 0x6E9E968C, false);
        int cw = font.width(credits);
        gui.drawString(font, credits, Math.round((width - 8) / fScale) - cw, fy, 0x5E90887E, false);
        gui.pose().popPose();
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }
}
