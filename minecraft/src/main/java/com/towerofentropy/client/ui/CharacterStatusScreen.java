package com.towerofentropy.client.ui;

import com.towerofentropy.rpg.CharacterStatusCalculator;
import com.towerofentropy.rpg.CharacterUiNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import static com.towerofentropy.client.ui.ArcaneTheme.*;

/**
 * Tab 1: Consolidated server-calculated Character Status sheet in Dark Fantasy slate & forged-iron layout:
 * - Top band: Class identity, level, mini XP bar, base STR/DEX/INT pills & free points
 * - Highlight band: 4 mini-cards (Physical, Magic, Health/Resource, Armor/Evasion)
 * - Lower body: 2 cleanly separated columns (Attack | Defense & Utility) with generous padding and zero-dimming.
 */
public final class CharacterStatusScreen extends Screen {
    private static final int LABEL_MUTED = 0xFF9B948B;
    private static final int VALUE_ACTIVE = 0xFFE6DDD0;
    private static final int VALUE_ZERO = 0xFF595550;
    private static final int SECTION_BRONZE = 0xFFC2B299;
    private static final int CARD_MAGIC = 0xFF9A8AC4;
    private static final int CARD_HEALTH = 0xFFC94A52;
    private static final int CARD_RESOURCE = 0xFF5B9A68;
    private static final int CARD_STEEL = 0xFFA9B4C2;

    // Sober dark elemental swatches
    private static final int SWATCH_FIRE = 0xFF8C352B;
    private static final int SWATCH_ICE = 0xFF3F6C8A;
    private static final int SWATCH_LIGHTNING = 0xFF8A7B3A;
    private static final int SWATCH_NECROTIC = 0xFF5F3E7A;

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
        ArcaneGraphics.gothicPanel(gui, left, top, panelW, panelH, 1f);

        var s = CharacterUiClient.status();
        int ix = left + 10;
        int iw = panelW - 20;
        int iy = top + 10;
        int ibot = top + panelH - 10;

        // 1. Top Band: Identity & Progression (full width)
        int band1H = 29;
        drawSubpanel(gui, ix, iy, iw, band1H);
        renderIdentityBand(gui, s, ix, iy, iw, band1H);

        // 2. Highlight Band: 4 Core Stat Mini-Cards
        int band2Y = iy + band1H + 5;
        int band2H = 32;
        renderHighlightCards(gui, s, ix, band2Y, iw, band2H);

        // 3. Lower Body: 2 Columns with Forged-Iron Vertical Divider & Generous Padding
        int bodyY = band2Y + band2H + 5;
        int bodyH = Math.max(96, ibot - bodyY);
        drawSubpanel(gui, ix, bodyY, iw, bodyH);

        int midX = ix + iw / 2;
        // Forged-iron vertical divider with small central diamond
        gui.fill(midX, bodyY + 5, midX + 1, bodyY + bodyH - 5, IRON_LIGHT);
        gui.fill(midX - 1, bodyY + bodyH / 2 - 1, midX + 2, bodyY + bodyH / 2 + 2, BRONZE_RIVET);
        gui.fill(midX, bodyY + bodyH / 2, midX + 1, bodyY + bodyH / 2 + 1, SILVER_ACCENT);

        int padX = 12;
        int leftColX = ix + padX;
        int leftColW = (midX - ix) - padX * 2;
        int rightColX = midX + 1 + padX;
        int rightColW = (ix + iw - (midX + 1)) - padX * 2;

        int rowStep = Math.min(13, Math.max(10, (bodyH - 22) / 10));
        float textScale = rowStep <= 10 ? 0.86f : 0.94f;

        // Left Column: Attack
        int ly = bodyY + 6;
        sectionHeader(gui, "toe.status.section.attack", leftColX, ly, leftColW);
        ly += 13;
        statRow(gui, "toe.status.fire_dmg", CharacterStatusCalculator.fmt(s.fireDamage()), leftColX, ly, leftColW, textScale, SWATCH_FIRE); ly += rowStep;
        statRow(gui, "toe.status.ice_dmg", CharacterStatusCalculator.fmt(s.iceDamage()), leftColX, ly, leftColW, textScale, SWATCH_ICE); ly += rowStep;
        statRow(gui, "toe.status.lightning_dmg", CharacterStatusCalculator.fmt(s.lightningDamage()), leftColX, ly, leftColW, textScale, SWATCH_LIGHTNING); ly += rowStep;
        statRow(gui, "toe.status.necrotic_dmg", CharacterStatusCalculator.fmt(s.necroticDamage()), leftColX, ly, leftColW, textScale, SWATCH_NECROTIC); ly += rowStep;
        gui.fill(leftColX, ly - 1, leftColX + leftColW, ly, IRON_DARK);
        ly += 3;
        statRow(gui, "toe.status.bleed", CharacterStatusCalculator.fmtPct(s.bleedChance()) + " / " + CharacterStatusCalculator.fmt(s.bleedDamage()), leftColX, ly, leftColW, textScale, 0); ly += rowStep;
        statRow(gui, "toe.status.venom", CharacterStatusCalculator.fmtPct(s.venomChance()) + " / " + CharacterStatusCalculator.fmt(s.venomDamage()), leftColX, ly, leftColW, textScale, 0); ly += rowStep;
        statRow(gui, "toe.status.crit", CharacterStatusCalculator.fmtPct(s.critChance()) + " (" + CharacterStatusCalculator.fmtPct(s.critDamage()) + ")", leftColX, ly, leftColW, textScale, 0); ly += rowStep;
        statRow(gui, "toe.status.atk_speed", "+" + CharacterStatusCalculator.fmtPct(s.meleeAttackSpeed()), leftColX, ly, leftColW, textScale, 0); ly += rowStep;
        statRow(gui, "toe.status.pen", CharacterStatusCalculator.fmtPct(s.physicalPen()) + " / " + CharacterStatusCalculator.fmtPct(s.elementalPen()), leftColX, ly, leftColW, textScale, 0);

        // Right Column: Defense & Utility
        int ry = bodyY + 6;
        sectionHeader(gui, "toe.status.section.defense", rightColX, ry, rightColW);
        ry += 13;
        String shieldVal = AttributeDisplay.integer(s.shield()) + " / " + AttributeDisplay.integer(s.maxShield());
        statRow(gui, "inventory.towerofentropy.rpg_shield", shieldVal, rightColX, ry, rightColW, textScale, 0); ry += rowStep;
        String elemResVal = CharacterStatusCalculator.fmtPct(s.fireResist()) + " / "
                + CharacterStatusCalculator.fmtPct(s.iceResist()) + " / "
                + CharacterStatusCalculator.fmtPct(s.lightningResist()) + " / "
                + CharacterStatusCalculator.fmtPct(s.necroticResist());
        statRow(gui, "toe.status.elem_res", elemResVal, rightColX, ry, rightColW, textScale, 0); ry += rowStep;

        // Subtle divider between Defense and Utility
        gui.fill(rightColX, ry + 1, rightColX + rightColW, ry + 2, IRON_DARK);
        ry += 5;

        statRow(gui, "toe.status.move_speed", "+" + CharacterStatusCalculator.fmtPct(s.moveSpeedBonus()), rightColX, ry, rightColW, textScale, 0); ry += rowStep;
        statRow(gui, "toe.status.harvest", "+" + CharacterStatusCalculator.fmtPct(s.harvestBonus()), rightColX, ry, rightColW, textScale, 0); ry += rowStep;
        statRow(gui, "toe.status.xp_bonus", "+" + CharacterStatusCalculator.fmtPct(s.xpBonus()), rightColX, ry, rightColW, textScale, 0); ry += rowStep;
        statRow(gui, "toe.status.durability_save", CharacterStatusCalculator.fmtPct(s.durabilitySave()), rightColX, ry, rightColW, textScale, 0); ry += rowStep;
        statRow(gui, "toe.status.luck", CharacterStatusCalculator.fmtPct(s.luck()), rightColX, ry, rightColW, textScale, 0);

        super.render(gui, mouseX, mouseY, partialTick);
    }

    private void renderIdentityBand(GuiGraphics gui, CharacterStatusCalculator.StatusSnapshot s, int x, int y, int w, int h) {
        String roleText = s.roleKey().isEmpty() ? "—" : Component.translatable("toe.rpg." + s.roleKey()).getString();
        String lvText = "Lv. " + s.level();
        gui.drawString(font, roleText, x + 8, y + 5, VALUE_ACTIVE, false);
        gui.drawString(font, lvText, x + 12 + font.width(roleText), y + 5, SECTION_BRONZE, false);

        // Mini forged XP bar + value
        int barX = x + 8;
        int barY = y + 18;
        int barW = Math.min(110, Math.max(58, w / 4));
        gui.fill(barX, barY, barX + barW, barY + 5, DEEP);
        gui.fill(barX + 1, barY + 1, barX + barW - 1, barY + 4, 0xFF1A1A1D);
        float xpFrac = s.nextXp() > 0 ? HudData.fraction(s.xp(), s.nextXp()) : 1f;
        int fillW = Math.round((barW - 2) * xpFrac);
        if (fillW > 0) {
            gui.fillGradient(barX + 1, barY + 1, barX + 1 + fillW, barY + 4, BRONZE_HOVER, BRONZE_RIVET);
        }
        String xpText = s.nextXp() > 0 ? s.xp() + " / " + s.nextXp() : "MAX";
        drawScaled(gui, xpText, barX + barW + 6, y + 17, 0.80f, LABEL_MUTED);

        // Right side: compact STR / DEX / INT pills + Free Points
        String[] keys = {"toe.rpg.str", "toe.rpg.dex", "toe.rpg.int"};
        int[] vals = {s.str(), s.dex(), s.intel()};
        String freeLabel = Component.translatable("toe.status.free_points").getString();
        String freeStr = freeLabel + ": " + s.freePoints();
        int freeW = Math.round(font.width(freeStr) * 0.82f);

        int pillW = Math.min(44, Math.max(34, (w - 170) / 5));
        int pillH = 17;
        int pillGap = 4;
        int pillY = y + (h - pillH) / 2;
        int rightEdge = x + w - 8;

        int freeX = rightEdge - freeW;
        drawScaled(gui, freeStr, freeX, y + (h - 7) / 2, 0.82f, s.freePoints() > 0 ? SECTION_BRONZE : VALUE_ZERO);

        int px = freeX - 8 - (pillW * 3 + pillGap * 2);
        if (px > barX + barW + 56) {
            for (int i = 0; i < 3; i++) {
                int bx = px + i * (pillW + pillGap);
                gui.fill(bx, pillY, bx + pillW, pillY + pillH, 0xFF101012);
                drawHairline(gui, bx, pillY, pillW, pillH, IRON_MID);
                String k = Component.translatable(keys[i]).getString();
                String v = String.valueOf(vals[i]);
                drawScaled(gui, k, bx + 4, pillY + 5, 0.80f, LABEL_MUTED);
                int vw = Math.round(font.width(v) * 0.86f);
                drawScaled(gui, v, bx + pillW - vw - 4, pillY + 5, 0.86f, vals[i] > 0 ? VALUE_ACTIVE : VALUE_ZERO);
            }
        }
    }

    private void renderHighlightCards(GuiGraphics gui, CharacterStatusCalculator.StatusSnapshot s, int x, int y, int w, int h) {
        int gap = 5;
        int cardW = (w - gap * 3) / 4;

        // Card 1: Physical Damage (Melee / Bow)
        int c1 = x;
        drawMiniCard(gui, c1, y, cardW, h, IRON_LIGHT);
        String physTitle = Component.translatable("toe.status.melee_phys").getString();
        String physVal = CharacterStatusCalculator.fmt(s.meleePhysical()) + " / " + CharacterStatusCalculator.fmt(s.rangedPhysical());
        drawScaledClipped(gui, physTitle, c1 + 6, y + 5, 0.78f, LABEL_MUTED, cardW - 12);
        drawScaledClipped(gui, physVal, c1 + 6, y + 17, 1.0f, isZeroValue(physVal) ? VALUE_ZERO : VALUE_ACTIVE, cardW - 12);

        // Card 2: Magic Damage
        int c2 = c1 + cardW + gap;
        drawMiniCard(gui, c2, y, cardW, h, 0xFF4B3D6B);
        String magTitle = Component.translatable("toe.status.magic_dmg").getString();
        String magVal = CharacterStatusCalculator.fmt(s.magicDamage());
        drawScaledClipped(gui, magTitle, c2 + 6, y + 5, 0.78f, LABEL_MUTED, cardW - 12);
        drawScaledClipped(gui, magVal, c2 + 6, y + 17, 1.0f, isZeroValue(magVal) ? VALUE_ZERO : CARD_MAGIC, cardW - 12);

        // Card 3: Health / Resource
        int c3 = c2 + cardW + gap;
        drawMiniCard(gui, c3, y, cardW, h, 0xFF6A2A2E);
        String hpVal = AttributeDisplay.integer(s.health()) + " / " + AttributeDisplay.integer(s.maxHealth());
        String resVal = AttributeDisplay.integer(s.resource()) + " / " + AttributeDisplay.integer(s.maxResource());
        drawScaledClipped(gui, hpVal, c3 + 6, y + 6, 0.90f, CARD_HEALTH, cardW - 12);
        drawScaledClipped(gui, resVal, c3 + 6, y + 18, 0.86f, CARD_RESOURCE, cardW - 12);

        // Card 4: Armor / Evasion
        int c4 = c3 + cardW + gap;
        int c4W = x + w - c4;
        drawMiniCard(gui, c4, y, c4W, h, 0xFF4E5663);
        String armLbl = Component.translatable("inventory.towerofentropy.armor").getString();
        String armVal = CharacterStatusCalculator.fmt(s.armor());
        String evaLbl = Component.translatable("inventory.towerofentropy.rpg_evasion").getString();
        String evaVal = CharacterStatusCalculator.fmtPct(s.evasion());
        miniPair(gui, armLbl, armVal, c4 + 6, y + 6, c4W - 12, CARD_STEEL);
        miniPair(gui, evaLbl, evaVal, c4 + 6, y + 18, c4W - 12, CARD_STEEL);
    }

    private void miniPair(GuiGraphics gui, String label, String value, int x, int y, int w, int activeColor) {
        float sc = 0.82f;
        int vw = Math.round(font.width(value) * sc);
        int maxLW = Math.max(16, w - vw - 4);
        drawScaledClipped(gui, label, x, y, sc, LABEL_MUTED, maxLW);
        drawScaled(gui, value, x + w - vw, y, sc, isZeroValue(value) ? VALUE_ZERO : activeColor);
    }

    private void sectionHeader(GuiGraphics gui, String key, int x, int y, int colW) {
        gui.drawString(font, Component.translatable(key), x, y, SECTION_BRONZE, false);
        gui.fill(x, y + 10, x + colW, y + 11, IRON_MID);
    }

    private void statRow(GuiGraphics gui, String key, String value, int x, int y, int colW, float scale, int swatchColor) {
        int textX = x;
        if (swatchColor != 0) {
            gui.fill(x, y + 2, x + 4, y + 6, swatchColor);
            textX += 7;
        }
        int vw = Math.round(font.width(value) * scale);
        int availW = (x + colW) - textX;
        int maxLabelW = Math.max(20, availW - vw - 6);
        String label = Component.translatable(key).getString();
        drawScaledClipped(gui, label, textX, y, scale, LABEL_MUTED, maxLabelW);
        int valColor = isZeroValue(value) ? VALUE_ZERO : VALUE_ACTIVE;
        drawScaled(gui, value, x + colW - vw, y, scale, valColor);
    }

    private void drawScaled(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        if (scale >= 0.99f) {
            gui.drawString(font, text, x, y, color, false);
            return;
        }
        gui.pose().pushPose();
        gui.pose().translate(x, y, 0);
        gui.pose().scale(scale, scale, 1f);
        gui.drawString(font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void drawScaledClipped(GuiGraphics gui, String text, int x, int y, float scale, int color, int maxPx) {
        int rawMax = Math.max(8, Math.round(maxPx / scale));
        String shown = font.plainSubstrByWidth(text, rawMax);
        drawScaled(gui, shown, x, y, scale, color);
    }

    private static boolean isZeroValue(String val) {
        if (val == null || val.isEmpty()) return true;
        for (int i = 0; i < val.length(); i++) {
            char c = val.charAt(i);
            if (c >= '1' && c <= '9') return false;
        }
        return true;
    }

    private static void drawSubpanel(GuiGraphics gui, int x, int y, int w, int h) {
        gui.fill(x, y, x + w, y + h, SLOT_FILL);
        drawHairline(gui, x, y, w, h, SLOT_OUTER);
    }

    private static void drawMiniCard(GuiGraphics gui, int x, int y, int w, int h, int topAccent) {
        gui.fill(x, y, x + w, y + h, SLOT_FILL);
        drawHairline(gui, x, y, w, h, SLOT_OUTER);
        gui.fill(x + 1, y, x + w - 1, y + 1, topAccent);
    }

    private static void drawHairline(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y + 1, x + 1, y + h - 1, color);
        gui.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (CharacterTabs.handleClick(this, CharacterTabs.Tab.STATUS, left, top, panelW, mx, my, button)) return true;
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean isPauseScreen() { return false; }
}
