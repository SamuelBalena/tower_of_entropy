package com.towerofentropy.client.ui.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Single source of truth for rendering the unified "TOWER OF ENTROPY" transparent title logo
 * (Palatino Linotype, 760x136, smooth GL_LINEAR filtering) across TitleScreen, all loading screens,
 * and PauseScreen so typography is 100% identical everywhere in the mod.
 */
public final class TowerTitleLogo {
    public static final ResourceLocation TEXTURE =
            new ResourceLocation("towerofentropy", "textures/gui/menu/tower_of_entropy_logo.png");

    private TowerTitleLogo() {}

    public static void render(GuiGraphics gui, int x, int y, int width, int height) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        var tex = Minecraft.getInstance().getTextureManager().getTexture(TEXTURE);
        tex.bind();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        gui.blit(TEXTURE, x, y, width, height,
                0, 0, MenuLayoutRules.LOGO_TEX_W, MenuLayoutRules.LOGO_TEX_H,
                MenuLayoutRules.LOGO_TEX_W, MenuLayoutRules.LOGO_TEX_H);
    }

    public static void renderCentered(GuiGraphics gui, int centerX, int y, int width) {
        int height = Math.max(20, Math.round(width * ((float) MenuLayoutRules.LOGO_TEX_H / MenuLayoutRules.LOGO_TEX_W)));
        render(gui, centerX - width / 2, y, width, height);
    }
}
