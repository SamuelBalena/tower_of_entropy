package com.towerofentropy.client.ui.menu;

import com.towerofentropy.client.ui.ArcaneFont;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.ModListScreen;

/** Custom Dark Fantasy Title Screen for Tower of Entropy with animated background & Multiplayer access. */
public final class TowerTitleScreen extends Screen {
    private static final ResourceLocation LOGO =
            new ResourceLocation("towerofentropy", "textures/gui/menu/tower_of_entropy_logo.png");
    private static final ResourceLocation BUTTON_TEX =
            new ResourceLocation("towerofentropy", "textures/gui/menu/menu_button.png");
    private static final ResourceLocation ICONS =
            new ResourceLocation("towerofentropy", "textures/gui/menu/menu_icons.png");

    private MenuLayoutRules.TitleLayout layout;

    public TowerTitleScreen() {
        super(Component.translatable("toe.menu.title"));
    }

    @Override
    protected void init() {
        font = ArcaneFont.get();
        layout = MenuLayoutRules.compute(width, height);
        int x = layout.btnX(), y = layout.btnY(), w = layout.btnW(), h = layout.btnH(), step = h + layout.btnGap();

        addMenuButton(x, y, w, h, Component.translatable("menu.singleplayer"),
                () -> minecraft.setScreen(new SelectWorldScreen(this)), null);

        addMenuButton(x, y + step, w, h, Component.translatable("menu.multiplayer"),
                () -> minecraft.setScreen(new JoinMultiplayerScreen(this)),
                Component.translatable("toe.menu.multiplayer_soon"));

        addMenuButton(x, y + step * 2, w, h, Component.translatable("menu.options"),
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)), null);

        addMenuButton(x, y + step * 3, w, h, Component.translatable("fml.menu.mods"),
                () -> minecraft.setScreen(new ModListScreen(this)), null);

        addMenuButton(x, y + step * 4, w, h, Component.translatable("menu.quit"),
                () -> minecraft.stop(), null);

        // Compact corner icon buttons (Language + Accessibility)
        addIconButton(8, layout.cornerY(), 0, Component.translatable("options.language"),
                () -> minecraft.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager())));
        addIconButton(32, layout.cornerY(), 1, Component.translatable("options.accessibility.title"),
                () -> minecraft.setScreen(new AccessibilityOptionsScreen(this, minecraft.options)));
    }

    private void addMenuButton(int x, int y, int w, int h, Component label, Runnable action, Component tooltip) {
        var btn = new Button(x, y, w, h, label, b -> action.run(), Supplier -> label.copy()) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                int v = !active ? 40 : (isHoveredOrFocused() ? 20 : 0);
                gui.blit(BUTTON_TEX, getX(), getY(), getWidth(), getHeight(), 0, v, 200, 20, 200, 60);
                int color = !active ? 0xFF6B5D4D : (isHoveredOrFocused() ? 0xFFF4E6C8 : 0xFFE6D5B8);
                var f = ArcaneFont.get();
                gui.drawString(f, getMessage(), getX() + (getWidth() - f.width(getMessage())) / 2, getY() + (getHeight() - 8) / 2, color, false);
            }
        };
        if (tooltip != null) btn.setTooltip(Tooltip.create(tooltip));
        addRenderableWidget(btn);
    }

    private void addIconButton(int x, int y, int iconIdx, Component tip, Runnable action) {
        var btn = new Button(x, y, 20, 20, Component.empty(), b -> action.run(), s -> tip.copy()) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                int v = isHoveredOrFocused() ? 20 : 0;
                gui.blit(BUTTON_TEX, getX(), getY(), 20, 20, 0, v, 200, 20, 200, 60);
                gui.blit(ICONS, getX() + 2, getY() + 2, 16, 16, iconIdx * 16, 0, 16, 16, 64, 16);
            }
        };
        btn.setTooltip(Tooltip.create(tip));
        addRenderableWidget(btn);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        MenuBackgroundRenderer.renderAnimated(gui, width, height);
        // Subtle localized shadow ONLY behind the logo/buttons area — keeps campfire, rain, and tower vivid!
        int panelPad = 12;
        int sx0 = Math.max(0, layout.logoX() - panelPad);
        int sy0 = Math.max(0, layout.logoY() - 6);
        int sx1 = Math.min(width, layout.logoX() + layout.logoW() + panelPad);
        int sy1 = Math.min(height, layout.btnY() + 5 * layout.btnH() + 4 * layout.btnGap() + 10);
        gui.fillGradient(sx0, sy0, sx1, sy1, 0x260A0806, 0x180A0806);

        gui.blit(LOGO, layout.logoX(), layout.logoY(), layout.logoW(), layout.logoH(), 0, 0, 440, 96, 440, 96);
        super.render(gui, mouseX, mouseY, partialTick);

        // Minimalist Dark Fantasy footer
        Component brand = Component.translatable("toe.menu.footer_brand");
        Component credits = Component.translatable("toe.menu.footer_credits");
        gui.drawString(font, brand, 58, layout.footerY(), 0xD0C2A578, false);
        gui.drawString(font, credits, width - font.width(credits) - 8, layout.footerY(), 0xB8A6957E, false);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }
}
