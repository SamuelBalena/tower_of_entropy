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
import org.lwjgl.opengl.GL11;

/**
 * Borderless horror/dark-fantasy Title Screen for Tower of Entropy:
 * - Native 1280x720 @ 24 FPS real video background + looped WAV ambience audio
 * - Centered eroded transparent title at top + huge open sky center + 5 floating text options at bottom
 * - ZERO buttons/boxes/frames on main options or corner icons.
 */
public final class TowerTitleScreen extends Screen {
    private static final ResourceLocation LOGO =
            new ResourceLocation("towerofentropy", "textures/gui/menu/tower_of_entropy_logo.png");
    private static final ResourceLocation ICONS =
            new ResourceLocation("towerofentropy", "textures/gui/menu/menu_icons.png");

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
                var sprite = MenuTextCache.getOrCreate(getMessage().getString(), hovered, Math.max(14, getHeight()));
                int dx = getX() + (getWidth() - sprite.drawW()) / 2;
                int dy = getY() + (getHeight() - sprite.drawH()) / 2;
                RenderSystem.enableBlend();
                RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
                gui.blit(sprite.id(), dx, dy, sprite.drawW(), sprite.drawH(), 0, 0, sprite.texW(), sprite.texH(), sprite.texW(), sprite.texH());
            }
        };
        if (tooltip != null) btn.setTooltip(Tooltip.create(tooltip));
        addRenderableWidget(btn);
    }

    private void addBorderlessIcon(int x, int y, int iconIdx, Component tip, Runnable action) {
        var btn = new Button(x, y, 16, 16, Component.empty(), b -> action.run(), s -> tip.copy()) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                float alpha = isHoveredOrFocused() ? 0.95f : 0.55f;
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

        // Render sculpted eroded logo with smooth GL_LINEAR filtering (zero jagged spikes)
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        var tex = Minecraft.getInstance().getTextureManager().getTexture(LOGO);
        tex.bind();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        gui.blit(LOGO, layout.logoX(), layout.logoY(), layout.logoW(), layout.logoH(),
                0, 0, MenuLayoutRules.LOGO_TEX_W, MenuLayoutRules.LOGO_TEX_H,
                MenuLayoutRules.LOGO_TEX_W, MenuLayoutRules.LOGO_TEX_H);

        super.render(gui, mouseX, mouseY, partialTick);

        // Subtle, low-opacity minimalist footer (never competes with the menu)
        Component brand = Component.translatable("toe.menu.footer_brand");
        Component credits = Component.translatable("toe.menu.footer_credits");
        gui.pose().pushPose();
        float fScale = 0.78f;
        gui.pose().scale(fScale, fScale, 1.0f);
        int fy = Math.round(layout.footerY() / fScale);
        gui.drawString(font, brand, Math.round(52 / fScale), fy, 0x6EACA296, false);
        int cw = font.width(credits);
        gui.drawString(font, credits, Math.round((width - 8) / fScale) - cw, fy, 0x5E9E958A, false);
        gui.pose().popPose();
    }

    @Override
    public void removed() {
        super.removed();
        MenuTextCache.releaseAll();
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }
}
