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

    /** Transparent 440x96 sculpted metallic/aged-gold logo with gothic underline filigree — ZERO background box! */
    private static void generateTransparentLogo(Path out) throws Exception {
        int w = 440, h = 96;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Two-tier regal dark fantasy typography: "TOWER OF" (smaller spaced) + "ENTROPY" (bold monumental)
        // Or single monumental line "TOWER OF ENTROPY" with gothic emblem above & filigree below
        String mainTitle = "TOWER OF ENTROPY";
        g.setFont(new Font("Georgia", Font.BOLD, 34));
        int tw = g.getFontMetrics().stringWidth(mainTitle);
        int tx = (w - tw) / 2;
        int ty = 56;

        // Soft dark drop glow for readability over bright lightning flashes (no opaque box!)
        for (int rad = 5; rad >= 1; rad--) {
            g.setColor(new Color(8, 6, 5, 34));
            for (int dx = -rad; dx <= rad; dx += Math.max(1, rad)) {
                for (int dy = -rad; dy <= rad; dy += Math.max(1, rad)) {
                    g.drawString(mainTitle, tx + dx, ty + dy + 2);
                }
            }
        }
        // Crisp 2px obsidian outline
        g.setColor(new Color(OBSIDIAN_DARK, true));
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                if (dx != 0 || dy != 0) g.drawString(mainTitle, tx + dx, ty + dy);
            }
        }
        // Sculpted vertical metallic gold-bronze gradient
        g.setPaint(new GradientPaint(0, ty - 28, new Color(0xF6EAD2), 0, ty + 2, new Color(0x8E6C3E)));
        g.drawString(mainTitle, tx, ty);
        // Subtle top bevel glint
        g.setColor(new Color(255, 248, 232, 95));
        g.drawString(mainTitle, tx, ty - 1);

        // Ornamental gothic filigree line + central diamond rune below title
        int cy = 72;
        int lineHalf = 148;
        int cx = w / 2;
        g.setPaint(new GradientPaint(cx - lineHalf, cy, new Color(133, 112, 82, 0), cx - 14, cy, new Color(194, 165, 120, 235)));
        g.fillRect(cx - lineHalf, cy, lineHalf - 12, 2);
        g.setPaint(new GradientPaint(cx + 12, cy, new Color(194, 165, 120, 235), cx + lineHalf, cy, new Color(133, 112, 82, 0)));
        g.fillRect(cx + 12, cy, lineHalf - 12, 2);

        // Central rune diamond
        int[] px = {cx, cx + 8, cx, cx - 8};
        int[] py = {cy - 6, cy + 1, cy + 8, cy + 1};
        g.setColor(new Color(OBSIDIAN_DARK, true));
        g.fillPolygon(px, py, 4);
        g.setColor(new Color(GOLD, true));
        g.drawPolygon(px, py, 4);
        int[] ix = {cx, cx + 4, cx, cx - 4};
        int[] iy = {cy - 3, cy + 1, cy + 5, cy + 1};
        g.setColor(new Color(IVORY, true));
        g.fillPolygon(ix, iy, 4);

        // Small crown/spire tick above center
        g.setColor(new Color(GOLD, true));
        g.fillRect(cx - 1, 14, 2, 8);
        g.fillRect(cx - 4, 18, 8, 2);

        g.dispose();
        ImageIO.write(img, "png", out.toFile());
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
