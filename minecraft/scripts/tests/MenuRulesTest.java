import com.towerofentropy.client.ui.menu.MenuLayoutRules;
import com.towerofentropy.client.ui.menu.MenuVideoRules;
import com.towerofentropy.client.ui.menu.TowerLoadingRules;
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
            var r = MenuVideoRules.coverRect(vp[0], vp[1], 1280, 720);
            check(r.x() <= 0 && r.y() <= 0 && r.x() + r.width() >= vp[0] && r.y() + r.height() >= vp[1],
                    "coverRect fills 100% of " + vp[0] + "x" + vp[1]);
        }
        check(MenuVideoRules.frameIndex(500, 0, 24) == -1, "0 frames -> -1");
        check(MenuVideoRules.frameIndex(5000, 1, 24) == 0, "1 frame -> 0");
        check(MenuVideoRules.frameIndex(0, 240, 24) == 0, "t=0 -> frame 0");
        check(MenuVideoRules.frameIndex(1000, 240, 24) == 24, "t=1s @ 24fps -> frame 24");
        check(MenuVideoRules.frameIndex(10000, 240, 24) == 0, "t=10s @ 24fps wraps to frame 0");

        // 2. MenuLayoutRules: stays inside bounds AND clear of campfire (bottom-left y>=72%) and tower (right x>=66%)
        int[][] guiSizes = {{1280, 720}, {1920, 1080}, {640, 360}, {427, 240}, {320, 180}, {960, 540}, {854, 480}};
        for (int[] gs : guiSizes) {
            var l = MenuLayoutRules.compute(gs[0], gs[1]);
            int stackBottom = l.btnY() + 5 * l.btnH() + 4 * l.btnGap();
            check(l.logoX() >= 0 && l.logoX() + l.logoW() <= gs[0], "logo X in bounds " + gs[0] + "x" + gs[1]);
            check(l.logoY() >= 0 && l.logoY() + l.logoH() <= l.btnY(), "logo above buttons " + gs[0] + "x" + gs[1]);
            check(l.btnX() >= 0 && l.btnX() + l.btnW() <= gs[0], "buttons X in bounds " + gs[0] + "x" + gs[1]);
            check(stackBottom <= gs[1], "buttons stack in bounds " + gs[0] + "x" + gs[1]);
            if (gs[0] >= 427 && gs[1] >= 240) {
                check(stackBottom <= (int) (gs[1] * 0.72f), "buttons stay above campfire at " + gs[0] + "x" + gs[1] + " bottom=" + stackBottom);
                check(l.logoX() + l.logoW() <= (int) (gs[0] * 0.66f), "logo stays left of tower at " + gs[0] + "x" + gs[1]);
            }
        }

        // 3. TowerLoadingRules: progress clamping & tip selection
        check(TowerLoadingRules.percent(-0.5f) == 0 && TowerLoadingRules.percent(1.5f) == 100, "progress clamped 0..100%");
        check(TowerLoadingRules.percent(Float.NaN) == 0, "NaN progress safe");
        check(TowerLoadingRules.percent(0.42f) == 42, "0.42 -> 42%");
        check("toe.loading.tip.0".equals(TowerLoadingRules.tipKey(0)), "tip 0 at t=0");
        check("toe.loading.tip.1".equals(TowerLoadingRules.tipKey(6000)), "tip rotates after 5.5s");

        // 4. Zero procedural fallback in MenuBackgroundRenderer + real native 1280x720 video frames integrity
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        String rendererSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/client/ui/menu/MenuBackgroundRenderer.java"));
        check(!rendererSrc.contains("renderProceduralAtmosphere"), "ZERO procedural rectangle fallback in MenuBackgroundRenderer");

        Path res = root.resolve("src/main/resources");
        Path logo = res.resolve("assets/towerofentropy/textures/gui/menu/tower_of_entropy_logo.png");
        Path bg = res.resolve("assets/towerofentropy/textures/gui/menu/menu_bg_static.png");
        Path manifest = res.resolve("assets/towerofentropy/textures/gui/menu/frames/manifest.json");
        Path frame0 = res.resolve("assets/towerofentropy/textures/gui/menu/frames/frame_000.jpg");
        Path widgets = res.resolve("assets/minecraft/textures/gui/widgets.png");
        Path optBg = res.resolve("assets/minecraft/textures/gui/options_background.png");
        check(Files.exists(logo) && Files.exists(bg) && Files.exists(manifest) && Files.exists(frame0), "Menu logo, native static bg, manifest, and frame_000 exist");
        check(Files.exists(widgets) && Files.exists(optBg), "widgets.png and options_background.png exist");

        String manifestTxt = Files.readString(manifest).replaceAll("\\s+", "");
        check(manifestTxt.contains("\"frameCount\":240"), "manifest has 240 real frames");
        check(manifestTxt.contains("\"width\":1280") && manifestTxt.contains("\"height\":720"), "manifest is full native 1280x720");

        // 5. Transparent logo check (corner pixel MUST have alpha == 0, no black box!)
        BufferedImage logoImg = ImageIO.read(logo.toFile());
        int cornerAlpha = (logoImg.getRGB(0, 0) >>> 24) & 0xFF;
        check(cornerAlpha == 0, "tower_of_entropy_logo.png must have transparent background (corner alpha=" + cornerAlpha + ")");

        // Native static bg dimensions & real color variance
        BufferedImage bgImg = ImageIO.read(bg.toFile());
        check(bgImg.getWidth() == 1280 && bgImg.getHeight() == 720, "menu_bg_static.png is native 1280x720");
        int pxA = bgImg.getRGB(200, 100), pxB = bgImg.getRGB(490, 660); // dark sky vs warm campfire
        check(pxA != pxB, "menu_bg_static.png has real visual variance (not solid black)");

        BufferedImage wImg = ImageIO.read(widgets.toFile());
        check(wImg.getWidth() == 256 && wImg.getHeight() == 256, "widgets.png is exactly 256x256");

        // 6. Full PT/EN lang parity for menu + loading keys
        String pt = Files.readString(res.resolve("assets/towerofentropy/lang/pt_br.json"));
        String en = Files.readString(res.resolve("assets/towerofentropy/lang/en_us.json"));
        for (String key : new String[]{
                "toe.menu.title", "toe.menu.multiplayer_soon", "toe.menu.footer_brand", "toe.menu.footer_credits",
                "toe.loading.resources", "toe.loading.world", "toe.loading.entering", "toe.loading.saving", "toe.loading.connecting",
                "toe.loading.tip.0", "toe.loading.tip.1", "toe.loading.tip.2", "toe.loading.tip.3", "toe.loading.tip.4", "toe.loading.tip.5"
        }) {
            check(pt.contains("\"" + key + "\""), "pt_br.json has " + key);
            check(en.contains("\"" + key + "\""), "en_us.json has " + key);
        }

        System.out.println("PASS: " + checks + " MenuRules checks (native 1280x720x240 video, zero procedural, transparent logo, safe layout, loading rules, PT/EN)");
    }
}
