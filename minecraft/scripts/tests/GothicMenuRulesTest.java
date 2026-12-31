import com.towerofentropy.client.ui.menu.GothicMenuRules;

public final class GothicMenuRulesTest {
    private static int checks = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) {
        // 1. Gargoyle space check: plenty of room -> true; tight margins / near hotbar -> false
        check(GothicMenuRules.hasSpaceForGargoyles(100, 40, 220, 140, 427, 240), "fits with comfortable margins");
        check(!GothicMenuRules.hasSpaceForGargoyles(20, 40, 380, 140, 427, 240), "too narrow side margin -> no gargoyles");
        check(!GothicMenuRules.hasSpaceForGargoyles(100, 10, 220, 140, 427, 240), "too narrow top margin -> no gargoyles");
        check(!GothicMenuRules.hasSpaceForGargoyles(100, 40, 220, 180, 427, 240), "too close to hotbar bottom -> no gargoyles");

        // 2. Strict exclusion of AbstractContainerScreen / inventories & third-party screens
        check(!GothicMenuRules.isStyledMenuClassName("InventoryScreen", true), "InventoryScreen excluded");
        check(!GothicMenuRules.isStyledMenuClassName("ArcaneInventory", true), "ArcaneInventory excluded");
        check(!GothicMenuRules.isStyledMenuClassName("ChestScreen", true), "ChestScreen excluded");
        check(!GothicMenuRules.isStyledMenuClassName("SodiumOptionsGUI", false), "Embeddium screen excluded");
        check(!GothicMenuRules.isStyledMenuClassName("ShaderPackScreen", false), "Oculus screen excluded");

        // 3. Gargoyle-eligible vs clean-frame-only menu classification
        check(GothicMenuRules.isStyledMenuClassName("OptionsScreen", false)
                && GothicMenuRules.allowsGargoylesByClassName("OptionsScreen", false), "OptionsScreen allows adaptive gargoyles");
        check(GothicMenuRules.isStyledMenuClassName("SoundOptionsScreen", false)
                && GothicMenuRules.allowsGargoylesByClassName("SoundOptionsScreen", false), "SoundOptionsScreen allows adaptive gargoyles");
        check(GothicMenuRules.isStyledMenuClassName("AdvancementsScreen", false)
                && !GothicMenuRules.allowsGargoylesByClassName("AdvancementsScreen", false), "AdvancementsScreen clean frame only");
        check(GothicMenuRules.isStyledMenuClassName("StatsScreen", false)
                && !GothicMenuRules.allowsGargoylesByClassName("StatsScreen", false), "StatsScreen clean frame only");
        check(GothicMenuRules.isStyledMenuClassName("HudConfigScreen", false)
                && !GothicMenuRules.allowsGargoylesByClassName("HudConfigScreen", false), "HudConfigScreen clean frame only");

        // 4. Pause frame layout stays vertically centered when room permits, and strictly above hotbar across GUI scales
        var lBig = GothicMenuRules.computePauseLayout(640, 360);
        check(Math.abs((lBig.frameY() + lBig.frameSize() / 2) - 180) <= 1, "pause frame centered on real vertical midpoint at 640x360");
        int[][] resolutions = {{640, 360}, {427, 240}, {320, 180}};
        for (int[] res : resolutions) {
            var l = GothicMenuRules.computePauseLayout(res[0], res[1]);
            check(l.frameY() + l.frameSize() <= Math.max(120, res[1] - 36) + 2, "pause frame above hotbar at " + res[0] + "x" + res[1]);
            check(l.innerW() >= 90 && l.innerH() >= 75, "pause inner rect usable at " + res[0] + "x" + res[1]);
        }

        System.out.println("PASS: " + checks + " GothicMenuRules checks");
    }
}
