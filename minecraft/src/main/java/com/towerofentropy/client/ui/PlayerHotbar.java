package com.towerofentropy.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.towerofentropy.inventory.QuickSlots;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

final class PlayerHotbar {
    static final int FOOTPRINT = HOTBAR + 64;
    static final int HEIGHT = 32;
    private static final int OFFSET = (FOOTPRINT - HOTBAR) / 2;

    void render(Minecraft mc, ArcaneGraphics art, HudData data, HudMotion motion, float partialTick) {
        LocalPlayer player = data.player;
        art.panel(OFFSET, 5, HOTBAR, 26);
        boolean jumping = player.jumpableVehicle() != null;
        if (jumping) art.bar(OFFSET + 8, -5, HOTBAR - 16, player.getJumpRidingScale(), 0, AMBER);

        int selected = player.getInventory().selected;
        int first = OFFSET + 3;
        for (int i = 0; i < QuickSlots.COUNT; i++) {
            int x = first + i * SLOT;
            art.slot(x, 7, i == selected, false);
            item(art, player, player.getInventory().getItem(i), x + 3, 10, partialTick, i + 1);
            if (HudConfig.KEYS.get() && mc.gameMode.canHurtPlayer() && player.getVehicle() == null) {
                String key = mc.options.keyHotbarSlots[i].getTranslatedKeyMessage().getString();
                if (art.font.width(key) <= 18) art.centered(key, x + 11, -15, MUTED);
            }
        }
        art.crystal(first + Math.round(motion.selection() * SLOT) + 6, 25);

        boolean offhandLeft = player.getMainArm() == HumanoidArm.RIGHT;
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty()) {
            int x = offhandLeft ? 4 : FOOTPRINT - SLOT - 4;
            art.slot(x, 7, false, false);
            art.icon(ArcaneGraphics.OFFHAND, x + 6, -4, SILVER);
            item(art, player, offhand, x + 3, 10, partialTick, 10);
        }
        if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
            float attack = player.getAttackStrengthScale(0);
            if (attack < 1) {
                int x = offhandLeft ? FOOTPRINT - SLOT - 4 : 4;
                art.icon(ArcaneGraphics.GAIN, x + 6, 8, GOLD);
                art.bar(x + 1, 19, 20, attack, 0, SILVER);
            }
        }
    }

    private void item(ArcaneGraphics art, LocalPlayer player, ItemStack stack, int x, int y, float tick, int seed) {
        if (stack.isEmpty()) return;
        var gui = art.gui;
        float pop = HudConfig.REDUCED.get() ? 0 : (stack.getPopTime() - tick) * HudConfig.MOTION.get().floatValue();
        gui.pose().pushPose();
        try {
            if (pop > 0) {
                float factor = 1 + pop / 5;
                gui.pose().translate(x + 8, y + 12, 0);
                gui.pose().scale(1 / factor, (factor + 1) / 2, 1);
                gui.pose().translate(-x - 8, -y - 12, 0);
            }
            gui.renderItem(player, stack, x, y, seed);
        } finally {
            gui.pose().popPose();
        }
        gui.renderItemDecorations(art.font, stack, x, y);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }
}
