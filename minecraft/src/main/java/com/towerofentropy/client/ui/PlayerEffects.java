package com.towerofentropy.client.ui;

import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;

final class PlayerEffects {
    private final ArrayList<MobEffectInstance> effects = new ArrayList<>();
    private static final int CELL = 24;

    void render(Minecraft mc, ArcaneGraphics art, HudData data, int width, int height, float scale, int mapBottom) {
        if (mc.screen instanceof EffectRenderingInventoryScreen inventory && inventory.canSeeEffects()) return;
        var active = data.player.getActiveEffects();
        if (active.isEmpty()) return;
        effects.clear();
        effects.addAll(active);
        effects.sort(Comparator.reverseOrder());
        int margin = ArcaneTheme.MARGIN;
        int columns = Math.max(1, (int)((width / 2f - margin) / (CELL * scale)));
        int rowWidth = columns * CELL;
        int helpful = 0;
        int harmful = 0;
        var pose = art.gui.pose();
        pose.pushPose();
        try {
            GuiAnchor.TOP_RIGHT.place(pose, width, height, rowWidth, CELL, scale, margin);
            int top = Math.max(mc.isDemo() ? 15 : 0, (int) Math.ceil(mapBottom / scale));
            for (var effect : effects) {
                var extension = IClientMobEffectExtensions.of(effect);
                if (!effect.showIcon() || !extension.isVisibleInGui(effect)) continue;
                boolean beneficial = effect.getEffect().isBeneficial();
                int index = beneficial ? helpful++ : harmful++;
                int x = rowWidth - CELL * (index % columns + 1);
                int y = top + (index / columns * 2 + (beneficial ? 0 : 1)) * CELL;
                art.slot(x, y, !effect.isAmbient() && effect.endsWithin(100), false);
                if (!extension.renderGuiIcon(effect, mc.gui, art.gui, x, y, 0, 1)) {
                    art.gui.blit(x + 2, y + 2, 0, 18, 18, mc.getMobEffectTextures().get(effect.getEffect()));
                }
            }
        } finally {
            pose.popPose();
            effects.clear();
        }
    }
}
