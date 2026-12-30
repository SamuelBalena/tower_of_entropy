package com.towerofentropy.client.ui;

import com.towerofentropy.rpg.CharacterStatusCalculator;
import com.towerofentropy.rpg.CharacterUiNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import static com.towerofentropy.client.ui.ArcaneTheme.*;

/** Tab 1: Consolidated server-calculated Character Status sheet. */
public final class CharacterStatusScreen extends Screen {
    private int left, top, panelW, panelH;

    public CharacterStatusScreen() {
        super(Component.translatable("toe.tab.status"));
    }

    @Override
    protected void init() {
        font = ArcaneFont.get();
        panelW = CharacterTabs.panelWidth(width);
        panelH = CharacterTabs.panelHeight(height);
        left = (width - panelW) / 2;
        top = Math.max(CharacterTabs.BAR_HEIGHT + 8, (height - panelH) / 2 + 8);
        CharacterUiNetwork.requestStatus();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        CharacterTabs.renderBar(gui, this, CharacterTabs.Tab.STATUS, left, top, panelW, mouseX, mouseY);
        ArcaneGraphics.panel(gui, left, top, panelW, panelH, 1);

        var s = CharacterUiClient.status();
        int colW = (panelW - 28) / 3;
        int c1 = left + 10;
        int c2 = c1 + colW + 4;
        int c3 = c2 + colW + 4;
        int y0 = top + 10;

        // Column 1: Identity & Base
        header(gui, "toe.status.section.base", c1, y0);
        int y = y0 + 13;
        String roleText = s.roleKey().isEmpty() ? "—" : Component.translatable("toe.rpg." + s.roleKey()).getString();
        row(gui, "toe.status.class", roleText, c1, y, colW); y += 11;
        row(gui, "inventory.towerofentropy.level", String.valueOf(s.level()), c1, y, colW); y += 11;
        row(gui, "inventory.towerofentropy.xp", s.nextXp() > 0 ? s.xp() + " / " + s.nextXp() : "MAX", c1, y, colW); y += 10;
        if (s.nextXp() > 0) {
            new ArcaneGraphics(gui, 1).fillMeter(c1, y, colW, 2, HudData.fraction(s.xp(), s.nextXp()), GOLD);
            y += 6;
        }
        row(gui, "toe.status.free_points", String.valueOf(s.freePoints()), c1, y, colW); y += 13;
        row(gui, "toe.rpg.str", String.valueOf(s.str()), c1, y, colW); y += 11;
        row(gui, "toe.rpg.dex", String.valueOf(s.dex()), c1, y, colW); y += 11;
        row(gui, "toe.rpg.int", String.valueOf(s.intel()), c1, y, colW);

        // Column 2: Attack
        header(gui, "toe.status.section.attack", c2, y0);
        y = y0 + 13;
        row(gui, "toe.status.melee_phys", CharacterStatusCalculator.fmt(s.meleePhysical()), c2, y, colW); y += 11;
        row(gui, "toe.status.ranged_phys", CharacterStatusCalculator.fmt(s.rangedPhysical()), c2, y, colW); y += 11;
        row(gui, "toe.status.magic_dmg", CharacterStatusCalculator.fmt(s.magicDamage()), c2, y, colW); y += 11;
        row(gui, "toe.status.fire_dmg", CharacterStatusCalculator.fmt(s.fireDamage()), c2, y, colW); y += 11;
        row(gui, "toe.status.ice_dmg", CharacterStatusCalculator.fmt(s.iceDamage()), c2, y, colW); y += 11;
        row(gui, "toe.status.lightning_dmg", CharacterStatusCalculator.fmt(s.lightningDamage()), c2, y, colW); y += 11;
        row(gui, "toe.status.necrotic_dmg", CharacterStatusCalculator.fmt(s.necroticDamage()), c2, y, colW); y += 11;
        row(gui, "toe.status.bleed", CharacterStatusCalculator.fmtPct(s.bleedChance()) + " / " + CharacterStatusCalculator.fmt(s.bleedDamage()), c2, y, colW); y += 11;
        row(gui, "toe.status.venom", CharacterStatusCalculator.fmtPct(s.venomChance()) + " / " + CharacterStatusCalculator.fmt(s.venomDamage()), c2, y, colW); y += 11;
        row(gui, "toe.status.crit", CharacterStatusCalculator.fmtPct(s.critChance()) + " (" + CharacterStatusCalculator.fmtPct(s.critDamage()) + ")", c2, y, colW); y += 11;
        row(gui, "toe.status.atk_speed", "+" + CharacterStatusCalculator.fmtPct(s.meleeAttackSpeed()), c2, y, colW); y += 11;
        row(gui, "toe.status.pen", CharacterStatusCalculator.fmtPct(s.physicalPen()) + " / " + CharacterStatusCalculator.fmtPct(s.elementalPen()), c2, y, colW);

        // Column 3: Defense & Utility
        header(gui, "toe.status.section.defense", c3, y0);
        y = y0 + 13;
        row(gui, "inventory.towerofentropy.health", AttributeDisplay.integer(s.health()) + " / " + AttributeDisplay.integer(s.maxHealth()), c3, y, colW); y += 11;
        row(gui, "toe.status.resource", AttributeDisplay.integer(s.resource()) + " / " + AttributeDisplay.integer(s.maxResource()), c3, y, colW); y += 11;
        row(gui, "inventory.towerofentropy.armor", CharacterStatusCalculator.fmt(s.armor()), c3, y, colW); y += 11;
        row(gui, "inventory.towerofentropy.rpg_shield", AttributeDisplay.integer(s.shield()) + " / " + AttributeDisplay.integer(s.maxShield()), c3, y, colW); y += 11;
        row(gui, "inventory.towerofentropy.rpg_evasion", CharacterStatusCalculator.fmtPct(s.evasion()), c3, y, colW); y += 11;
        row(gui, "toe.status.elem_res", CharacterStatusCalculator.fmtPct(s.fireResist()) + "/" + CharacterStatusCalculator.fmtPct(s.iceResist()) + "/" + CharacterStatusCalculator.fmtPct(s.lightningResist()) + "/" + CharacterStatusCalculator.fmtPct(s.necroticResist()), c3, y, colW); y += 11;
        row(gui, "toe.status.move_speed", "+" + CharacterStatusCalculator.fmtPct(s.moveSpeedBonus()), c3, y, colW); y += 11;
        row(gui, "toe.status.harvest", "+" + CharacterStatusCalculator.fmtPct(s.harvestBonus()), c3, y, colW); y += 11;
        row(gui, "toe.status.xp_bonus", "+" + CharacterStatusCalculator.fmtPct(s.xpBonus()), c3, y, colW); y += 11;
        row(gui, "toe.status.durability_save", CharacterStatusCalculator.fmtPct(s.durabilitySave()), c3, y, colW); y += 11;
        row(gui, "toe.status.luck", CharacterStatusCalculator.fmtPct(s.luck()), c3, y, colW);

        super.render(gui, mouseX, mouseY, partialTick);
    }

    private void header(GuiGraphics gui, String key, int x, int y) {
        gui.drawString(font, Component.translatable(key), x, y, GOLD, false);
    }

    private void row(GuiGraphics gui, String key, String value, int x, int y, int colW) {
        String label = Component.translatable(key).getString();
        int vw = font.width(value);
        int maxLabelW = Math.max(24, colW - vw - 6);
        gui.drawString(font, font.plainSubstrByWidth(label, maxLabelW), x, y, MUTED, false);
        gui.drawString(font, value, x + colW - vw, y, IVORY, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (CharacterTabs.handleClick(this, CharacterTabs.Tab.STATUS, left, top, panelW, mx, my, button)) return true;
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean isPauseScreen() { return false; }
}
