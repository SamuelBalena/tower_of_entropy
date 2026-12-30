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
        check(MenuVideoRules.frameIndex(0, 240, 24) == 0, "t=0 -> frame 0");
        check(MenuVideoRules.frameIndex(1000, 240, 24) == 24, "t=1s @ 24fps -> frame 24");
        check(MenuVideoRules.frameIndex(10000, 240, 24) == 0, "t=10s @ 24fps wraps to frame 0");

        // 2. MenuAudioRules: volume clamping, mute at 0, fade-out
        check(MenuAudioRules.effectiveGain(0.0f, 1.0f, 1.0f) == 0.0f, "master=0 mutes audio");
        check(MenuAudioRules.effectiveGain(1.0f, 0.0f, 1.0f) == 0.0f, "category=0 mutes audio");
        check(MenuAudioRules.effectiveGain(1.0f, 1.0f, 1.0f) > 0.5f && MenuAudioRules.effectiveGain(2.0f, 2.0f, 1.0f) <= 1.0f, "gain clamped <= 1");
        check(MenuAudioRules.fadeOutFactor(0) == 1.0f && MenuAudioRules.fadeOutFactor(MenuAudioRules.FADE_OUT_MS) == 0.0f, "fadeOut 1 -> 0");

        // 3. MenuLayoutRules: centered top/bottom split with >= 28% central gap
        int[][] guiSizes = {{1280, 720}, {1920, 1080}, {640, 360}, {960, 540}, {854, 480}};
        for (int[] gs : guiSizes) {
            var l = MenuLayoutRules.compute(gs[0], gs[1]);
            check(Math.abs(l.logoCenterX() - gs[0] / 2) <= 2, "logo horizontally centered at " + gs[0] + "x" + gs[1]);
            check(Math.abs(l.optionCenterX() - gs[0] / 2) <= 2, "options horizontally centered at " + gs[0] + "x" + gs[1]);
            check(l.logoY() >= 0 && l.logoY() + l.logoH() <= (int) (gs[1] * 0.30f), "logo in upper band <=30% at " + gs[0] + "x" + gs[1]);
            check(l.btnY() >= (int) (gs[1] * 0.55f), "options start >=55% at " + gs[0] + "x" + gs[1]);
            check(l.stackBottom() <= (int) (gs[1] * 0.93f) && l.stackBottom() < l.footerY(), "options end <=93% above footer at " + gs[0] + "x" + gs[1]);
            check(l.centralGap() >= (int) (gs[1] * 0.28f), "central gap >= 28% at " + gs[0] + "x" + gs[1] + " gap=" + l.centralGap());
        }

        // 4. TowerLoadingRules
        check(TowerLoadingRules.percent(-0.5f) == 0 && TowerLoadingRules.percent(1.5f) == 100, "progress clamped 0..100%");
        check(TowerLoadingRules.percent(0.42f) == 42, "0.42 -> 42%");
        check("toe.loading.tip.1".equals(TowerLoadingRules.tipKey(6000)), "tip rotates");

        // 5. Source invariants: zero procedural fallback & zero menu_button.png in TowerTitleScreen
        Path root = Path.of(args.length > 0 ? args[0] : ".");
        String rendererSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/client/ui/menu/MenuBackgroundRenderer.java"));
        check(!rendererSrc.contains("renderProceduralAtmosphere"), "ZERO procedural fallback in MenuBackgroundRenderer");
        String titleSrc = Files.readString(root.resolve("src/main/java/com/towerofentropy/client/ui/menu/TowerTitleScreen.java"));
        check(!titleSrc.contains("menu_button.png"), "ZERO menu_button.png boxes in TowerTitleScreen");

        // 6. Real audio WAV verification (exists, valid PCM 48kHz stereo, ~10s, RMS > 0.01)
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
        check(durSec >= 9.0 && durSec <= 10.5, "WAV duration ~10s: " + durSec);
        double sumSq = 0;
        int samples = dataBytes / 2;
        for (int i = 0; i < samples; i++) {
            short s = hdr.getShort(44 + i * 2);
            double n = s / 32768.0;
            sumSq += n * n;
        }
        double rms = Math.sqrt(sumSq / Math.max(1, samples));
        check(rms > 0.01, "WAV is not silent (RMS=" + rms + ")");

        // 7. Video frames, transparent 760x136 horror logo, widgets.png, PT/EN parity
        Path logo = res.resolve("assets/towerofentropy/textures/gui/menu/tower_of_entropy_logo.png");
        Path bg = res.resolve("assets/towerofentropy/textures/gui/menu/menu_bg_static.png");
        Path manifest = res.resolve("assets/towerofentropy/textures/gui/menu/frames/manifest.json");
        Path frame0 = res.resolve("assets/towerofentropy/textures/gui/menu/frames/frame_000.jpg");
        Path widgets = res.resolve("assets/minecraft/textures/gui/widgets.png");
        check(Files.exists(logo) && Files.exists(bg) && Files.exists(manifest) && Files.exists(frame0) && Files.exists(widgets),
                "All menu visual assets exist");

        String manifestTxt = Files.readString(manifest).replaceAll("\\s+", "");
        check(manifestTxt.contains("\"frameCount\":240") && manifestTxt.contains("\"width\":1280") && manifestTxt.contains("\"height\":720"),
                "manifest has 240 native 1280x720 frames");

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

        System.out.println("PASS: " + checks + " MenuRules checks (native 1280x720x240 video, 48kHz looped WAV, borderless horror UI, centered split, PT/EN)");
    }
}
