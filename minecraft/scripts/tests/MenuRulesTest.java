import com.towerofentropy.client.ui.menu.MenuAudioRules;
import com.towerofentropy.client.ui.menu.MenuLayoutRules;
import com.towerofentropy.client.ui.menu.MenuVideoRules;
import com.towerofentropy.client.ui.menu.TowerLoadingRules;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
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
        // 1. MenuVideoRules: coverRect across 16:9, 16:10, 4:3, 21:9
        int[][] viewports = {{1280, 720}, {1920, 1080}, {1280, 800}, {1024, 768}, {2560, 1080}};
        for (int[] vp : viewports) {
            var r = MenuVideoRules.coverRect(vp[0], vp[1], 1280, 720);
            check(r.x() <= 0 && r.y() <= 0 && r.x() + r.width() >= vp[0] && r.y() + r.height() >= vp[1],
                    "coverRect fills 100% of " + vp[0] + "x" + vp[1]);
        }
        check(MenuVideoRules.frameIndex(500, 0, 24) == -1, "0 frames -> -1");
        check(MenuVideoRules.frameIndex(5000, 1, 24) == 0, "1 frame -> 0");
        check(MenuVideoRules.frameIndex(0, 192, 24) == 0, "t=0 -> frame 0");
        check(MenuVideoRules.frameIndex(1000, 192, 24) == 24, "t=1s @ 24fps -> frame 24");
        check(MenuVideoRules.frameIndex(8000, 192, 24) == 0, "t=8s @ 24fps wraps to frame 0");

        // 2. MenuAudioRules: volume clamping, mute at 0, fade-out
        check(MenuAudioRules.effectiveGain(0.0f, 1.0f, 1.0f) == 0.0f, "master=0 mutes audio");
        check(MenuAudioRules.effectiveGain(1.0f, 0.0f, 1.0f) == 0.0f, "category=0 mutes audio");
        check(MenuAudioRules.effectiveGain(1.0f, 1.0f, 1.0f) > 0.5f && MenuAudioRules.effectiveGain(2.0f, 2.0f, 1.0f) <= 1.0f, "gain clamped <= 1");
        check(MenuAudioRules.fadeOutFactor(0) == 1.0f && MenuAudioRules.fadeOutFactor(MenuAudioRules.FADE_OUT_MS) == 0.0f, "fadeOut 1 -> 0");

        // 3. MenuLayoutRules: centered horizontal alignment + balanced 8%..18% gap between title and options
        int[][] guiSizes = {{1280, 720}, {1920, 1080}, {640, 360}, {960, 540}, {854, 480}};
        for (int[] gs : guiSizes) {
            var l = MenuLayoutRules.compute(gs[0], gs[1]);
            check(Math.abs(l.logoCenterX() - gs[0] / 2) <= 2, "logo horizontally centered at " + gs[0] + "x" + gs[1]);
            check(Math.abs(l.optionCenterX() - gs[0] / 2) <= 2, "options horizontally centered at " + gs[0] + "x" + gs[1]);
            double gapPct = 100.0 * l.centralGap() / gs[1];
            check(gapPct >= 8.0 && gapPct <= 18.0, "gap in 8%..18% at " + gs[0] + "x" + gs[1] + " gap=" + gapPct + "%");
            check(l.logoY() >= 0 && l.stackBottom() <= (int) (gs[1] * 0.90f) && l.stackBottom() < l.footerY(),
                    "in bounds above footer at " + gs[0] + "x" + gs[1]);
        }

        // 4. TowerLoadingRules: progress clamping, percentage, bar fill, rotating tips
        check(TowerLoadingRules.percent(-0.5f) == 0 && TowerLoadingRules.percent(1.5f) == 100, "progress clamped 0..100%");
        check(TowerLoadingRules.percent(0.42f) == 42, "0.42 -> 42%");
        check(TowerLoadingRules.barFillWidth(200, 0.5f) == 100 && TowerLoadingRules.barFillWidth(200, Float.NaN) == 0, "barFillWidth safe");
        check("toe.loading.tip.1".equals(TowerLoadingRules.tipKey(6000)), "tip rotates");

        // 5. Source invariants: Render.Pre cancels vanilla loading screens, custom loading texts present, unified logo
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        Path menuPkg = root.resolve("src/main/java/com/towerofentropy/client/ui/menu");
        String rendererSrc = Files.readString(menuPkg.resolve("MenuBackgroundRenderer.java"));
        check(!rendererSrc.contains("renderProceduralAtmosphere"), "ZERO procedural fallback in MenuBackgroundRenderer");

        String titleSrc = Files.readString(menuPkg.resolve("TowerTitleScreen.java"));
        check(!titleSrc.contains("menu_button.png"), "ZERO menu_button.png boxes in TowerTitleScreen");
        check(titleSrc.contains("TowerTitleLogo.render(") && titleSrc.contains("ArcaneFont.get()")
                && !titleSrc.contains("MenuTextCache") && !titleSrc.contains("Palatino"),
                "TowerTitleScreen uses unified ArcaneFont & TowerTitleLogo (zero external serif font)");

        String loadingSrc = Files.readString(menuPkg.resolve("TowerLoadingRenderer.java"));
        check(loadingSrc.contains("TowerTitleLogo.render(") && loadingSrc.contains("ArcaneFont.get()"),
                "TowerLoadingRenderer uses unified ArcaneFont & TowerTitleLogo");
        check(loadingSrc.contains("stageLabel") && loadingSrc.contains("TowerLoadingRules.percent(") && loadingSrc.contains("TowerLoadingRules.tipKey("),
                "TowerLoadingRenderer keeps custom stage label, percentage, and rotating tips");

        String pauseSrc = Files.readString(menuPkg.resolve("TowerPauseScreen.java"));
        check(pauseSrc.contains("TowerTitleLogo.render(") && pauseSrc.contains("ArcaneFont.get()"),
                "TowerPauseScreen uses unified ArcaneFont & TowerTitleLogo");

        String logoHelperSrc = Files.readString(menuPkg.resolve("TowerTitleLogo.java"));
        check(logoHelperSrc.contains("ArcaneFont.get()") && logoHelperSrc.contains("TOWER OF ENTROPY")
                && !logoHelperSrc.contains("Palatino"),
                "TowerTitleLogo renders TOWER OF ENTROPY using ArcaneFont");

        String hooksSrc = Files.readString(menuPkg.resolve("DarkFantasyMenuHooks.java"));
        check(hooksSrc.contains("DarkFantasyWorldScreens.renderSelectWorld")
                && hooksSrc.contains("DarkFantasyWorldScreens.renderCreateWorld"),
                "DarkFantasyMenuHooks intercepts SelectWorldScreen and CreateWorldScreen");
        check(hooksSrc.contains("onScreenRenderPre(ScreenEvent.Render.Pre")
                && hooksSrc.contains("instanceof LevelLoadingScreen")
                && hooksSrc.contains("instanceof ReceivingLevelScreen")
                && hooksSrc.contains("instanceof GenericDirtMessageScreen")
                && hooksSrc.contains("instanceof ProgressScreen")
                && hooksSrc.contains("instanceof ConnectScreen")
                && !hooksSrc.contains("onScreenRenderPost"),
                "DarkFantasyMenuHooks cancels vanilla loading screens in ScreenEvent.Render.Pre");

        String worldScreensSrc = Files.readString(menuPkg.resolve("DarkFantasyWorldScreens.java"));
        check(worldScreensSrc.contains("MenuBackgroundRenderer.renderStatic")
                && worldScreensSrc.contains("ArcaneFont.get()")
                && !worldScreensSrc.contains("MenuTextCache"),
                "DarkFantasyWorldScreens uses cover backdrop and unified ArcaneFont typography");
        check(!Files.exists(menuPkg.resolve("MenuTextCache.java")),
                "Legacy external serif MenuTextCache.java removed");

        // 6. Real audio WAV verification (exists, valid PCM 48kHz stereo, ~8s trimmed, RMS > 0.01)
        Path res = root.resolve("src/main/resources");
        Path wavPath = res.resolve("assets/towerofentropy/sounds/menu/menu_ambience.wav");
        check(Files.exists(wavPath), "menu_ambience.wav exists");
        byte[] wav = Files.readAllBytes(wavPath);
        check(wav.length > 500_000, "menu_ambience.wav non-trivial size");
        ByteBuffer hdr = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        int ch = hdr.getShort(22) & 0xFFFF;
        int sr = hdr.getInt(24);
        int bits = hdr.getShort(34) & 0xFFFF;
        check(ch == 2 && sr == 48000 && bits == 16, "WAV is 48kHz 16-bit stereo");
        int dataBytes = wav.length - 44;
        double durSec = (double) dataBytes / (sr * ch * 2);
        check(durSec >= 7.4 && durSec <= 8.4, "Trimmed WAV duration ~8s: " + durSec);
        double sumSq = 0;
        int samples = dataBytes / 2;
        for (int i = 0; i < samples; i++) {
            short s = hdr.getShort(44 + i * 2);
            double n = s / 32768.0;
            sumSq += n * n;
        }
        double rms = Math.sqrt(sumSq / Math.max(1, samples));
        check(rms > 0.01, "WAV is not silent (RMS=" + rms + ")");

        // 7. Video frames, transparent 760x136 logo, non-dirt backgrounds, GUI textures, PT/EN parity
        Path logo = res.resolve("assets/towerofentropy/textures/gui/menu/tower_of_entropy_logo.png");
        Path bg = res.resolve("assets/towerofentropy/textures/gui/menu/menu_bg_static.png");
        Path manifest = res.resolve("assets/towerofentropy/textures/gui/menu/frames/manifest.json");
        Path frame0 = res.resolve("assets/towerofentropy/textures/gui/menu/frames/frame_000.jpg");
        Path mcGui = res.resolve("assets/minecraft/textures/gui");
        Path widgets = mcGui.resolve("widgets.png");
        Path optionsBg = mcGui.resolve("options_background.png");
        Path lightDirt = mcGui.resolve("light_dirt_background.png");
        Path headerSep = mcGui.resolve("header_separator.png");
        Path footerSep = mcGui.resolve("footer_separator.png");
        Path tabBtn = mcGui.resolve("tab_button.png");
        check(Files.exists(logo) && Files.exists(bg) && Files.exists(manifest) && Files.exists(frame0)
                && Files.exists(widgets) && Files.exists(optionsBg) && Files.exists(lightDirt)
                && Files.exists(headerSep) && Files.exists(footerSep) && Files.exists(tabBtn),
                "All menu & dark-obsidian vanilla override textures exist");

        // Verify neither options_background.png nor light_dirt_background.png is brown dirt
        for (Path bgPath : new Path[]{optionsBg, lightDirt}) {
            BufferedImage img = ImageIO.read(bgPath.toFile());
            long sumR = 0, sumG = 0, sumB = 0;
            int count = img.getWidth() * img.getHeight();
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int rgb = img.getRGB(x, y);
                    sumR += (rgb >> 16) & 0xFF;
                    sumG += (rgb >> 8) & 0xFF;
                    sumB += rgb & 0xFF;
                }
            }
            double avgR = (double) sumR / count, avgG = (double) sumG / count, avgB = (double) sumB / count;
            check(avgR < 45.0 && avgG < 45.0 && avgB < 45.0 && Math.abs(avgR - avgB) < 8.0,
                    bgPath.getFileName() + " is dark neutral obsidian (not brown dirt): RGB=(" + avgR + "," + avgG + "," + avgB + ")");
        }

        String manifestTxt = Files.readString(manifest).replaceAll("\\s+", "");
        check(manifestTxt.contains("\"frameCount\":192") && manifestTxt.contains("\"width\":1280") && manifestTxt.contains("\"height\":720"),
                "manifest has 192 trimmed native 1280x720 frames");

        BufferedImage logoImg = ImageIO.read(logo.toFile());
        check(logoImg.getWidth() == 760 && logoImg.getHeight() == 136, "logo is 760x136");
        check(((logoImg.getRGB(0, 0) >>> 24) & 0xFF) == 0, "logo corner pixel alpha == 0");

        BufferedImage wImg = ImageIO.read(widgets.toFile());
        check(wImg.getWidth() == 256 && wImg.getHeight() == 256, "widgets.png is 256x256");

        String pt = Files.readString(res.resolve("assets/towerofentropy/lang/pt_br.json"));
        String en = Files.readString(res.resolve("assets/towerofentropy/lang/en_us.json"));
        for (String key : new String[]{
                "toe.menu.title", "toe.menu.multiplayer_soon", "toe.menu.footer_brand", "toe.menu.footer_credits",
                "toe.loading.resources", "toe.loading.world", "toe.loading.entering", "toe.loading.saving", "toe.loading.connecting"
        }) {
            check(pt.contains("\"" + key + "\""), "pt_br.json has " + key);
            check(en.contains("\"" + key + "\""), "en_us.json has " + key);
        }

        System.out.println("PASS: " + checks + " MenuRules checks (192-frame 8s video/WAV, clean loading, unified logo, obsidian world screens, PT/EN)");
    }
}
