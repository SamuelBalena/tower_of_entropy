import com.towerofentropy.client.ui.menu.MenuLayoutRules;
import com.towerofentropy.client.ui.menu.MenuVideoRules;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

public final class MenuRulesTest {
    private static int checks;
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError("FAIL: " + msg);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        // 1. MenuVideoRules: coverRect across 16:9, 16:10, 4:3, 21:9 (zero black bars)
        int[][] viewports = {{1280, 720}, {1920, 1080}, {1280, 800}, {1024, 768}, {2560, 1080}};
        for (int[] vp : viewports) {
            var r = MenuVideoRules.coverRect(vp[0], vp[1], 640, 360);
            check(r.x() <= 0 && r.y() <= 0 && r.x() + r.width() >= vp[0] && r.y() + r.height() >= vp[1],
                    "coverRect fills 100% of " + vp[0] + "x" + vp[1]);
        }
        // Frame loop wrap & 0/1 frame fallback
        check(MenuVideoRules.frameIndex(500, 0, 12) == -1, "0 frames -> -1");
        check(MenuVideoRules.frameIndex(5000, 1, 12) == 0, "1 frame -> 0");
        check(MenuVideoRules.frameIndex(0, 24, 12) == 0, "t=0 -> frame 0");
        check(MenuVideoRules.frameIndex(1000, 24, 12) == 12, "t=1s @ 12fps -> frame 12");
        check(MenuVideoRules.frameIndex(2000, 24, 12) == 0, "t=2s @ 12fps wraps to frame 0");
        check(MenuVideoRules.clampScrimAlpha(2.0f) <= 0.85f && MenuVideoRules.clampScrimAlpha(-1.0f) == 0.0f, "scrimAlpha clamped");

        // 2. MenuLayoutRules: no overlap & strictly inside bounds across resolutions and GUI scales 1..4
        int[][] guiSizes = {{1280, 720}, {640, 360}, {427, 240}, {320, 180}, {960, 540}, {854, 480}};
        for (int[] gs : guiSizes) {
            var l = MenuLayoutRules.compute(gs[0], gs[1]);
            int stackBottom = l.btnY() + 5 * l.btnH() + 4 * l.btnGap();
            check(l.logoX() >= 0 && l.logoX() + l.logoW() <= gs[0], "logo X in bounds " + gs[0] + "x" + gs[1]);
            check(l.logoY() >= 0 && l.logoY() + l.logoH() <= l.btnY(), "logo above buttons " + gs[0] + "x" + gs[1]);
            check(l.btnX() >= 0 && l.btnX() + l.btnW() <= gs[0], "buttons X in bounds " + gs[0] + "x" + gs[1]);
            check(stackBottom <= gs[1], "buttons stack in bounds " + gs[0] + "x" + gs[1]);
        }

        // 3. Generated assets presence & exact dimensions
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        Path res = root.resolve("src/main/resources");
        Path logo = res.resolve("assets/towerofentropy/textures/gui/menu/tower_of_entropy_logo.png");
        Path bg = res.resolve("assets/towerofentropy/textures/gui/menu/menu_bg_static.png");
        Path manifest = res.resolve("assets/towerofentropy/textures/gui/menu/frames/manifest.json");
        Path widgets = res.resolve("assets/minecraft/textures/gui/widgets.png");
        Path optBg = res.resolve("assets/minecraft/textures/gui/options_background.png");
        check(Files.exists(logo) && Files.exists(bg) && Files.exists(manifest), "Menu logo, static bg, and manifest exist");
        check(Files.exists(widgets) && Files.exists(optBg), "widgets.png and options_background.png exist");
        BufferedImage wImg = ImageIO.read(widgets.toFile());
        check(wImg.getWidth() == 256 && wImg.getHeight() == 256, "widgets.png is exactly 256x256");

        // 4. PT/EN lang parity for menu keys
        String pt = Files.readString(res.resolve("assets/towerofentropy/lang/pt_br.json"));
        String en = Files.readString(res.resolve("assets/towerofentropy/lang/en_us.json"));
        for (String key : new String[]{"toe.menu.title", "toe.menu.multiplayer_soon", "toe.menu.footer_brand", "toe.menu.footer_credits"}) {
            check(pt.contains("\"" + key + "\""), "pt_br.json has " + key);
            check(en.contains("\"" + key + "\""), "en_us.json has " + key);
        }

        System.out.println("PASS: " + checks + " MenuRules checks (cover-fit, loop, layout, assets, 256x256 widgets, PT/EN)");
    }
}
