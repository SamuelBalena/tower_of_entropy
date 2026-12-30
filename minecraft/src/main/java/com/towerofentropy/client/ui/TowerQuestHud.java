package com.towerofentropy.client.ui;

import com.towerofentropy.client.TowerRunClient;
import com.towerofentropy.dimensions.TowerRunRules;

/**
 * Clean top-left Tower kill-quest tracker and non-modal milestone teleport prompt ([Y] Sim / [N] Não).
 * Uses ArcaneFont without drop shadow per AGENTS.md typography rules, avoiding minimap and hotbar overlap.
 */
final class TowerQuestHud {
    private TowerQuestHud() {}

    static void render(ArcaneGraphics art) {
        if (!TowerRunClient.activeInTower()) return;
        var s = TowerRunClient.state();
        var spec = TowerRunRules.specForTier(s.tier());
        var gui = art.gui;

        int x = 10;
        int y = 10;

        var font = ArcaneFont.get();
        String title = s.bossDefeated()
                ? "Torre: Boss derrotado!"
                : "Torre: Abates " + s.kills() + " / " + s.target();
        String tierLine = spec.bonusLabel();
        int width = Math.max(150, Math.max(font.width(title), font.width(tierLine)) + 16);
        int height = 30;

        gui.fill(x, y, x + width, y + height, 0xB8101218);
        int titleColor = s.bossDefeated() ? 0xFF7CE89A : 0xFFF2E6C9;
        gui.drawString(font, title, x + 8, y + 6, titleColor, false);
        gui.drawString(font, tierLine, x + 8, y + 18, spec.mapMarkerColor(), false);

        if (s.pendingPrompt() > 0 && !s.bossDefeated()) {
            int py = y + height + 6;
            boolean finalPrompt = s.pendingPrompt() >= TowerRunRules.MILESTONE_3;
            String q1 = "Meta atingida! Ir para o Boss agora?";
            String q2 = finalPrompt
                    ? "[Y] Sim  (Último aviso — apenas teleporte)"
                    : "[Y] Sim    |    [N] Não (próxima meta: "
                    + (s.pendingPrompt() == TowerRunRules.MILESTONE_1 ? TowerRunRules.MILESTONE_2 : TowerRunRules.MILESTONE_3) + ")";
            int pw = Math.max(width, Math.max(font.width(q1), font.width(q2)) + 16);
            int ph = 30;
            gui.fill(x, py, x + pw, py + ph, 0xCC181216);
            gui.drawString(font, q1, x + 8, py + 6, 0xFFFFE082, false);
            gui.drawString(font, q2, x + 8, py + 18, finalPrompt ? 0xFFFF6B81 : 0xFFDCE6F2, false);
        }
    }
}
