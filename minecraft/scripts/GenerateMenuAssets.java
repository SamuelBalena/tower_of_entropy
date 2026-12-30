import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Deterministic offline generator for Tower of Entropy Dark Fantasy menu UI sprites:
 * - Transparent sculpted metallic logo (tower_of_entropy_logo.png, zero opaque box!)
 * - Ornate chamfered dark-fantasy buttons (menu_button.png)
 * - Filigree divider (menu_divider.png), corner icons (menu_icons.png), loading bar (loading_bar.png)
 * - Vanilla widgets.png (256x256) and options_background.png (32x32).
 * NEVER touches real video frames or menu_bg_static.png.
 */
public final class GenerateMenuAssets {
    private static final int OBSIDIAN_DARK = 0xFF0C0907;
    private static final int BRONZE = 0xFF857052;
    private static final int BRONZE_DARK = 0xFF4F412F;
    private static final int GOLD = 0xFFC2A578;
    private static final int IVORY = 0xFFE6D5B8;
    private static final int AMBER = 0xFFE8A446;

    public static void main(String[] args) throws Exception {
        Path res = Path.of(args.length > 0 ? args[0] : "src/main/resources");
        Path menuDir = res.resolve("assets/towerofentropy/textures/gui/menu");
        Path mcGuiDir = res.resolve("assets/minecraft/textures/gui");
        Files.createDirectories(menuDir);
        Files.createDirectories(mcGuiDir);

        generateTransparentLogo(menuDir.resolve("tower_of_entropy_logo.png"));
        generateOrnateButtons(menuDir.resolve("menu_button.png"));
        generateDivider(menuDir.resolve("menu_divider.png"));
        generateIcons(menuDir.resolve("menu_icons.png"));
        generateWidgets(mcGuiDir.resolve("widgets.png"));
        generateOptionsBg(mcGuiDir.resolve("options_background.png"), 21);
        generateOptionsBg(mcGuiDir.resolve("light_dirt_background.png"), 26);
        generateSeparator(mcGuiDir.resolve("header_separator.png"), true);
        generateSeparator(mcGuiDir.resolve("footer_separator.png"), false);
        generateTabButton(mcGuiDir.resolve("tab_button.png"));
        System.out.println("Generated unified Dark Fantasy logo, refined buttons, obsidian backgrounds, and GUI textures.");
    }

    /**
     * Transparent 760x136 noble medieval dark-fantasy logo (Dark Souls / Elden Ring aesthetic):
     * clean classical serif ("Palatino Linotype", balanced proportions, zero horror cracks/erosion),
     * smaller integrated "OF", smooth pale-parchment -> aged-bronze metallic gradient
     * (#EFE6D5 -> #C6B28E -> #7C6D56), soft dark halo — ZERO "+", ZERO golden bar, ZERO opaque box.
     */
    private static void generateTransparentLogo(Path out) throws Exception {
        int w = 760, h = 136;
        BufferedImage glyphMask = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gm = glyphMask.createGraphics();
        gm.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        gm.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gm.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        String fontName = pickDarkFantasySerifFont();
        var unifiedTransform = java.awt.geom.AffineTransform.getScaleInstance(0.95, 1.06);
        Font mainFont = new Font(fontName, Font.PLAIN, 54).deriveFont(unifiedTransform);
        Font smallFont = new Font(fontName, Font.PLAIN, 34).deriveFont(unifiedTransform);

        String leftWord = "TOWER";
        String midWord = "OF";
        String rightWord = "ENTROPY";
        float trackingMain = 5.5f;
        float trackingSmall = 4.0f;
        float wordGap = 20.0f;

        float wLeft = measureTracked(gm, mainFont, leftWord, trackingMain);
        float wMid = measureTracked(gm, smallFont, midWord, trackingSmall);
        float wRight = measureTracked(gm, mainFont, rightWord, trackingMain);
        float totalW = wLeft + wordGap + wMid + wordGap + wRight;
        float startX = (w - totalW) / 2.0f;
        float baseMainY = 88.0f;
        float baseSmallY = 80.0f;

        gm.setColor(Color.WHITE);
        float cursor = startX;
        drawTracked(gm, mainFont, leftWord, cursor, baseMainY, trackingMain);
        cursor += wLeft + wordGap;
        drawTracked(gm, smallFont, midWord, cursor, baseSmallY, trackingSmall);
        cursor += wMid + wordGap;
        drawTracked(gm, mainFont, rightWord, cursor, baseMainY, trackingMain);
        gm.dispose();

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. Soft dark shadow halo behind letters (clean readability over stormy sky, alpha=0 at edges)
        BufferedImage shadowLayer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = (glyphMask.getRGB(x, y) >>> 24) & 0xFF;
                if (a > 0) shadowLayer.setRGB(x, y, (a << 24) | 0x090706);
            }
        }
        int[][] haloOffsets = {{-4, 2}, {4, 2}, {0, 5}, {-2, -1}, {2, -1}, {-2, 2}, {2, 2}, {0, 2}};
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.28f));
        for (int[] o : haloOffsets) g.drawImage(shadowLayer, o[0], o[1], null);
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.72f));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) g.drawImage(shadowLayer, dx, dy, null);
            }
        }
        g.dispose();

        // 2. Smooth pale-parchment -> aged-bronze gradient: #F2E9D8 (top) -> #C6B28E (bottom), clean intact strokes
        for (int y = 1; y < h - 1; y++) {
            float gy = Math.max(0.0f, Math.min(1.0f, (y - 36.0f) / 56.0f));
            int baseR = (int) (242 + (198 - 242) * gy);
            int baseG = (int) (233 + (178 - 233) * gy);
            int baseB = (int) (216 + (142 - 216) * gy);
            for (int x = 1; x < w - 1; x++) {
                int a = (glyphMask.getRGB(x, y) >>> 24) & 0xFF;
                if (a < 10) continue;
                int nUp = (glyphMask.getRGB(x, y - 1) >>> 24) & 0xFF;
                int sheen = (nUp < 110 && gy < 0.45f) ? 14 : 0;

                int r = Math.min(252, baseR + sheen);
                int gr = Math.min(246, baseG + sheen);
                int b = Math.min(234, baseB + sheen);

                int dst = img.getRGB(x, y);
                int da = (dst >>> 24) & 0xFF;
                float sa = a / 255.0f;
                float inv = 1.0f - sa;
                int outA = Math.min(255, (int) (a + da * inv));
                int outR = outA == 0 ? 0 : Math.min(255, (int) ((r * sa + ((dst >> 16) & 0xFF) * (da / 255.0f) * inv) / (outA / 255.0f)));
                int outG = outA == 0 ? 0 : Math.min(255, (int) ((gr * sa + ((dst >> 8) & 0xFF) * (da / 255.0f) * inv) / (outA / 255.0f)));
                int outB = outA == 0 ? 0 : Math.min(255, (int) ((b * sa + (dst & 0xFF) * (da / 255.0f) * inv) / (outA / 255.0f)));
                img.setRGB(x, y, (outA << 24) | (outR << 16) | (outG << 8) | outB);
            }
        }
        ImageIO.write(img, "png", out.toFile());
    }

    private static String pickDarkFantasySerifFont() {
        var installed = java.util.Set.of(java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String pref : new String[]{"Palatino Linotype", "Constantia", "Sylfaen", "Georgia", "Times New Roman"}) {
            if (installed.contains(pref)) return pref;
        }
        return Font.SERIF;
    }

    private static float measureTracked(Graphics2D g, Font f, String s, float tracking) {
        var fm = g.getFontMetrics(f);
        float total = 0;
        for (int i = 0; i < s.length(); i++) {
            total += fm.charWidth(s.charAt(i));
            if (i + 1 < s.length()) total += tracking;
        }
        return total;
    }

    private static void drawTracked(Graphics2D g, Font f, String s, float x, float y, float tracking) {
        g.setFont(f);
        var fm = g.getFontMetrics(f);
        float cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            g.drawString(ch, cx, y);
            cx += fm.charWidth(s.charAt(i)) + tracking;
        }
    }

    private static void generateOrnateButtons(Path out) throws Exception {
        BufferedImage img = new BufferedImage(200, 60, BufferedImage.TYPE_INT_ARGB);
        drawOrnateButtonSlice(img, 0, 0, 200, 20, 0xB8171310, 0xCC1F1915, BRONZE, BRONZE_DARK, false);
        drawOrnateButtonSlice(img, 0, 20, 200, 20, 0xD2271D15, 0xDC35261A, GOLD, AMBER, true);
        drawOrnateButtonSlice(img, 0, 40, 200, 20, 0x99100D0B, 0x9914100E, 0xFF4A3F32, 0xFF2B241D, false);
        ImageIO.write(img, "png", out.toFile());
    }

    private static void drawOrnateButtonSlice(BufferedImage img, int ox, int oy, int w, int h,
                                              int bgTop, int bgBot, int outerBorder, int accent, boolean hover) {
        Graphics2D g = img.createGraphics();
        // Sleek semi-translucent dark obsidian gradient
        g.setPaint(new GradientPaint(ox, oy, new Color(bgTop, true), ox, oy + h, new Color(bgBot, true)));
        g.fillRect(ox + 1, oy + 1, w - 2, h - 2);

        // Clean thin 1px aged-bronze/gold border (refined, zero chunky pixelated corners)
        g.setColor(new Color(outerBorder, true));
        g.drawRect(ox, oy, w - 1, h - 1);

        // Subtle inner top metallic highlight on hover
        g.setColor(new Color(hover ? 0x48F0C882 : 0x1CC2A578, true));
        g.fillRect(ox + 2, oy + 1, w - 4, 1);

        // Subtle bottom inner shadow
        g.setColor(new Color(0x40060504, true));
        g.fillRect(ox + 1, oy + h - 2, w - 2, 1);
        g.dispose();
    }

    private static void generateDivider(Path out) throws Exception {
        BufferedImage img = new BufferedImage(180, 9, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(BRONZE, true));
        g.fillRect(4, 4, 172, 1);
        g.setColor(new Color(GOLD, true));
        g.fillRect(87, 2, 6, 5);
        g.setColor(new Color(IVORY, true));
        g.fillRect(89, 3, 2, 3);
        g.dispose();
        ImageIO.write(img, "png", out.toFile());
    }

    private static void generateIcons(Path out) throws Exception {
        BufferedImage img = new BufferedImage(64, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(GOLD, true));
        g.drawOval(3, 3, 10, 10); g.drawLine(8, 3, 8, 13); g.drawLine(3, 8, 13, 8);
        g.fillRect(23, 3, 2, 2); g.drawLine(19, 6, 28, 6); g.drawLine(24, 6, 24, 10); g.drawLine(24, 10, 21, 13); g.drawLine(24, 10, 27, 13);
        g.drawOval(35, 4, 8, 8); g.fillRect(38, 2, 2, 2); g.fillRect(38, 12, 2, 2); g.fillRect(33, 7, 2, 2); g.fillRect(43, 7, 2, 2);
        g.drawLine(56, 3, 56, 12); g.drawLine(53, 9, 59, 9);
        g.dispose();
        ImageIO.write(img, "png", out.toFile());
    }

    private static void generateWidgets(Path out) throws Exception {
        BufferedImage img = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        drawOrnateButtonSlice(img, 0, 0, 182, 22, 0xE0171310, 0xE01E1814, BRONZE, BRONZE_DARK, false);
        drawOrnateButtonSlice(img, 0, 22, 24, 24, 0x00000000, 0x00000000, GOLD, AMBER, true);
        drawOrnateButtonSlice(img, 24, 22, 29, 24, 0xE0171310, 0xE01E1814, BRONZE, BRONZE_DARK, false);
        drawOrnateButtonSlice(img, 0, 46, 200, 20, 0xD0100D0B, 0xD014100E, 0xFF4A3F32, 0xFF2B241D, false);
        drawOrnateButtonSlice(img, 0, 66, 200, 20, 0xE0171310, 0xE81F1915, BRONZE, BRONZE_DARK, false);
        drawOrnateButtonSlice(img, 0, 86, 200, 20, 0xEB271D15, 0xF235261A, GOLD, AMBER, true);
        ImageIO.write(img, "png", out.toFile());
    }

    private static void generateOptionsBg(Path out, int baseTone) throws Exception {
        // Dark neutral obsidian-slate stone texture (zero vanilla brown dirt!)
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Random rng = new Random(42L + baseTone);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int v = baseTone + rng.nextInt(5);
                if (y % 16 == 0 || (x + (y / 16) * 8) % 16 == 0) v -= 3;
                int r = Math.max(8, v);
                int g = Math.max(8, v - 1);
                int b = Math.max(9, v);
                img.setRGB(x, y, (255 << 24) | (r << 16) | (g << 8) | b);
            }
        }
        ImageIO.write(img, "png", out.toFile());
    }

    private static void generateSeparator(Path out, boolean header) throws Exception {
        BufferedImage img = new BufferedImage(32, 2, BufferedImage.TYPE_INT_ARGB);
        int top = header ? 0xCC857052 : 0xD0090706;
        int bot = header ? 0xD0090706 : 0xCC857052;
        for (int x = 0; x < 32; x++) {
            img.setRGB(x, 0, top);
            img.setRGB(x, 1, bot);
        }
        ImageIO.write(img, "png", out.toFile());
    }

    private static void generateTabButton(Path out) throws Exception {
        // 256x256 with 4 TabButton slices (130x24): v=0 selected, v=24 sel+hover, v=48 unsel, v=72 unsel+hover
        BufferedImage img = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        drawTabSlice(img, 0, 0xCC241C14, 0xD817120D, GOLD, true);
        drawTabSlice(img, 24, 0xDC2C2218, 0xE21D1610, IVORY, true);
        drawTabSlice(img, 48, 0x99120E0B, 0xAA0C0907, BRONZE_DARK, false);
        drawTabSlice(img, 72, 0xB81C1611, 0xC4140F0B, BRONZE, false);
        ImageIO.write(img, "png", out.toFile());
    }

    private static void drawTabSlice(BufferedImage img, int oy, int bgTop, int bgBot, int border, boolean selected) {
        Graphics2D g = img.createGraphics();
        int w = 130, h = 24;
        g.setPaint(new GradientPaint(0, oy, new Color(bgTop, true), 0, oy + h, new Color(bgBot, true)));
        g.fillRect(1, oy + 1, w - 2, h - 1);
        g.setColor(new Color(border, true));
        g.fillRect(0, oy, w, 1);
        g.fillRect(0, oy, 1, h);
        g.fillRect(w - 1, oy, 1, h);
        if (selected) {
            g.setColor(new Color(0xFFD4B684, true));
            g.fillRect(2, oy + h - 2, w - 4, 2);
        } else {
            g.setColor(new Color(0x88857052, true));
            g.fillRect(0, oy + h - 1, w, 1);
        }
        g.dispose();
    }
}
