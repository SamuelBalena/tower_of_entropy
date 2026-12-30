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
        generateOptionsBg(mcGuiDir.resolve("options_background.png"));
        System.out.println("Generated transparent Dark Fantasy logo, ornate buttons, and GUI textures.");
    }

    /**
     * Transparent 760x136 horror/dark-fantasy sculpted & weathered logo:
     * tall condensed sharp-serif lettering ("TOWER  OF  ENTROPY", slightly smaller "OF"),
     * organic stone/iron erosion, pale-bone -> oxidized-silver -> charcoal gradient,
     * soft dark shadow halo — ZERO "+", ZERO golden bar/diamond, ZERO opaque box.
     */
    private static void generateTransparentLogo(Path out) throws Exception {
        int w = 760, h = 136;
        // Render crisp glyph mask first so we can apply organic stone/iron erosion + metallic bone-silver gradient
        BufferedImage glyphMask = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gm = glyphMask.createGraphics();
        gm.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        gm.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gm.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        String fontName = pickHorrorSerifFont();
        var tallStretch = java.awt.geom.AffineTransform.getScaleInstance(0.68, 1.44);
        Font mainFont = new Font(fontName, Font.PLAIN, 56).deriveFont(tallStretch);
        Font smallFont = new Font(fontName, Font.PLAIN, 36).deriveFont(tallStretch);

        String leftWord = "TOWER";
        String midWord = "OF";
        String rightWord = "ENTROPY";
        float trackingMain = 7.0f;
        float trackingSmall = 5.0f;
        float wordGap = 24.0f;

        float wLeft = measureTracked(gm, mainFont, leftWord, trackingMain);
        float wMid = measureTracked(gm, smallFont, midWord, trackingSmall);
        float wRight = measureTracked(gm, mainFont, rightWord, trackingMain);
        float totalW = wLeft + wordGap + wMid + wordGap + wRight;
        float startX = (w - totalW) / 2.0f;
        float baseMainY = 98.0f;
        float baseSmallY = 89.0f;

        gm.setColor(Color.WHITE);
        float cursor = startX;
        drawTracked(gm, mainFont, leftWord, cursor, baseMainY, trackingMain);
        cursor += wLeft + wordGap;
        drawTracked(gm, smallFont, midWord, cursor, baseSmallY, trackingSmall);
        cursor += wMid + wordGap;
        drawTracked(gm, mainFont, rightWord, cursor, baseMainY, trackingMain);
        gm.dispose();

        // Build final composited transparent image: soft dark mist halo + outline + weathered bone-silver fill
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. Soft diffused dark mist/shadow behind glyphs (keeps title readable over lightning flashes, 0 alpha at edges)
        BufferedImage shadowLayer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = (glyphMask.getRGB(x, y) >>> 24) & 0xFF;
                if (a > 0) shadowLayer.setRGB(x, y, (a << 24) | 0x070606);
            }
        }
        int[][] haloOffsets = {{-5, 3}, {5, 3}, {0, 6}, {-3, -2}, {3, -2}, {-2, 3}, {2, 3}, {0, 3}};
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.28f));
        for (int[] o : haloOffsets) g.drawImage(shadowLayer, o[0], o[1], null);
        // Tight crisp obsidian outline
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.72f));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) g.drawImage(shadowLayer, dx, dy, null);
            }
        }
        g.dispose();

        // 2. Organic erosion + pale-bone -> oxidized-silver -> charcoal-ash gradient onto glyphs
        Random rng = new Random(90210L);
        for (int y = 1; y < h - 1; y++) {
            float gy = Math.max(0.0f, Math.min(1.0f, (y - 32.0f) / 68.0f));
            // Vertical gradient: #ECE6DC (top) -> #A8A095 (mid) -> #5A544E (bottom)
            int baseR, baseG, baseB;
            if (gy < 0.55f) {
                float t = gy / 0.55f;
                baseR = (int) (236 + (168 - 236) * t);
                baseG = (int) (230 + (160 - 230) * t);
                baseB = (int) (220 + (149 - 220) * t);
            } else {
                float t = (gy - 0.55f) / 0.45f;
                baseR = (int) (168 + (90 - 168) * t);
                baseG = (int) (160 + (84 - 160) * t);
                baseB = (int) (149 + (78 - 149) * t);
            }
            for (int x = 1; x < w - 1; x++) {
                int a = (glyphMask.getRGB(x, y) >>> 24) & 0xFF;
                if (a < 20) continue;

                // Subtle organic stone/iron erosion (edge chipping + fine weathered grain/cracks)
                int nLeft = (glyphMask.getRGB(x - 1, y) >>> 24) & 0xFF;
                int nRight = (glyphMask.getRGB(x + 1, y) >>> 24) & 0xFF;
                int nUp = (glyphMask.getRGB(x, y - 1) >>> 24) & 0xFF;
                int nDown = (glyphMask.getRGB(x, y + 1) >>> 24) & 0xFF;
                boolean edge = (nLeft < 140 || nRight < 140 || nUp < 140 || nDown < 140);

                // Deterministic multi-frequency weathered hash
                int h1 = ((x * 374761393 + y * 668265263) ^ ((x >> 1) * 1274126177)) >>> 16;
                double noise = (h1 & 0xFF) / 255.0;
                double crack = Math.sin(x * 0.19 + y * 0.31) * Math.cos(x * 0.07 - y * 0.23);

                // Occasional tiny weathered edge chip
                if (edge && noise < 0.16) {
                    a = (int) (a * 0.35);
                }
                // Subtle hairline fissure/pitting darkens tone without destroying legibility
                int shade = (int) ((noise - 0.5) * 26.0);
                if (crack > 0.86) shade -= 46;
                else if (nUp < 100 && gy < 0.45f) shade += 18; // faint upper bevel sheen

                int r = Math.max(20, Math.min(250, baseR + shade));
                int gr = Math.max(18, Math.min(246, baseG + shade));
                int b = Math.max(16, Math.min(240, baseB + shade));

                // Alpha-composite over existing shadow pixel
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

    private static String pickHorrorSerifFont() {
        var installed = java.util.Set.of(java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String pref : new String[]{"Sylfaen", "Palatino Linotype", "Constantia", "Times New Roman", "Georgia"}) {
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
        // Semi-translucent dark obsidian vertical gradient
        g.setPaint(new GradientPaint(ox, oy, new Color(bgTop, true), ox, oy + h, new Color(bgBot, true)));
        g.fillRect(ox + 1, oy + 1, w - 2, h - 2);

        // Outer beveled bronze/gold border
        g.setColor(new Color(outerBorder, true));
        g.drawRect(ox, oy, w - 1, h - 1);
        // Inner dark recess hairline
        g.setColor(new Color(OBSIDIAN_DARK, true));
        g.drawRect(ox + 1, oy + 1, w - 3, h - 3);
        // Subtle top metallic sheen inside
        g.setColor(new Color(hover ? 0x55F0C070 : 0x28C2A578, true));
        g.fillRect(ox + 3, oy + 2, w - 6, 1);

        // 4 gothic corner rivets / brackets
        g.setColor(new Color(hover ? IVORY : GOLD, true));
        g.fillRect(ox + 1, oy + 1, 3, 1); g.fillRect(ox + 1, oy + 1, 1, 3);
        g.fillRect(ox + w - 4, oy + 1, 3, 1); g.fillRect(ox + w - 2, oy + 1, 1, 3);
        g.fillRect(ox + 1, oy + h - 2, 3, 1); g.fillRect(ox + 1, oy + h - 4, 1, 3);
        g.fillRect(ox + w - 4, oy + h - 2, 3, 1); g.fillRect(ox + w - 2, oy + h - 4, 1, 3);

        // Hover amber glow + diamond side markers
        if (hover) {
            g.setColor(new Color(0x40E8A446, true));
            g.drawRect(ox + 2, oy + 2, w - 5, h - 5);
            g.setColor(new Color(accent, true));
            int my = oy + h / 2;
            g.fillPolygon(new int[]{ox + 7, ox + 10, ox + 7, ox + 4}, new int[]{my - 3, my, my + 3, my}, 4);
            g.fillPolygon(new int[]{ox + w - 8, ox + w - 5, ox + w - 8, ox + w - 11}, new int[]{my - 3, my, my + 3, my}, 4);
        }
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

    private static void generateOptionsBg(Path out) throws Exception {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Random rng = new Random(42L);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int v = 22 + rng.nextInt(7);
                if (y % 16 == 0 || (x + (y / 16) * 8) % 16 == 0) v -= 5;
                img.setRGB(x, y, (255 << 24) | (v << 16) | ((v - 2) << 8) | (v - 3));
            }
        }
        ImageIO.write(img, "png", out.toFile());
    }
}
