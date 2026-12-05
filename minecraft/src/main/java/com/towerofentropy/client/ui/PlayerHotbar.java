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

    void render(Minecraft mc, ArcaneGraphics art, HudData data, float partialTick) {
        LocalPlayer player = data.player;
        ArcaneSkin.inset(art.gui, OFFSET + 2, 5, HOTBAR - 4, 26);
        ArcaneSkin.Sprite.HOTBAR_RAIL.draw(art.gui, OFFSET - 8, 5, HOTBAR + 16, 26);
        boolean jumping = player.jumpableVehicle() != null;
        if (jumping) art.bar(OFFSET + 8, -5, HOTBAR - 16, player.getJumpRidingScale(), 0, AMBER);

        int selected = player.getInventory().selected;
        int first = OFFSET + 3;
        for (int i = 0; i < QuickSlots.COUNT; i++) {
            int x = first + i * SLOT;
            (i == selected ? ArcaneSkin.Sprite.SELECTED : ArcaneSkin.Sprite.SLOT).draw(art.gui, x, 7, SLOT, SLOT);
            item(art, player, player.getInventory().getItem(i), x + 3, 10, partialTick, i + 1);
            if (HudConfig.KEYS.get() && mc.gameMode.canHurtPlayer() && player.getVehicle() == null) {
                String key = mc.options.keyHotbarSlots[i].getTranslatedKeyMessage().getString();
                if (art.font.width(key) <= 18) art.centered(key, x + 11, -15, MUTED);
            }
        }

        boolean offhandLeft = player.getMainArm() == HumanoidArm.RIGHT;
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty()) {
            int x = offhandLeft ? 4 : FOOTPRINT - SLOT - 4;
            art.slot(x, 7, false, false);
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
            SlotItemScale.shrink(gui, x, y);
            gui.renderItem(player, stack, x, y, seed);
            gui.renderItemDecorations(art.font, stack, x, y, "");
            if(stack.getCount()>1) {
                var count=net.minecraft.network.chat.Component.literal(Integer.toString(stack.getCount()));
                gui.pose().pushPose();
                try {
                    gui.pose().translate(0,0,260);
                    gui.drawString(art.font,count,x+17-art.font.width(count),y+8,IVORY,false);
                } finally { gui.pose().popPose(); }
            }
        } finally {
            gui.pose().popPose();
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }
}
