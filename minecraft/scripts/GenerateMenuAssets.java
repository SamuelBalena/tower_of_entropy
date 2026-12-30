import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Deterministic offline pixel-art generator for Tower of Entropy Dark Fantasy menu assets.
 * Generates: tower_of_entropy_logo.png, menu_bg_static.png, menu_button.png, menu_divider.png,
 * menu_icons.png, frames/manifest.json, assets/minecraft/textures/gui/widgets.png (256x256),
 * and assets/minecraft/textures/gui/options_background.png (32x32).
 */
public final class GenerateMenuAssets {
    private static final int OBSIDIAN = 0xFF171310;
    private static final int OBSIDIAN_DARK = 0xFF0E0B09;
    private static final int IRON = 0xFF26201C;
    private static final int BRONZE = 0xFF857052;
    private static final int GOLD = 0xFFC2A578;
    private static final int IVORY = 0xFFE6D5B8;
    private static final int AMBER = 0xFFE09F3E;

    public static void main(String[] args) throws Exception {
        Path res = Path.of(args.length > 0 ? args[0] : "src/main/resources");
        Path menuDir = res.resolve("assets/towerofentropy/textures/gui/menu");
        Path framesDir = menuDir.resolve("frames");
        Path mcGuiDir = res.resolve("assets/minecraft/textures/gui");
        Files.createDirectories(framesDir);
        Files.createDirectories(mcGuiDir);

        generateLogo(menuDir.resolve("tower_of_entropy_logo.png"));
        generateStaticBg(menuDir.resolve("menu_bg_static.png"));
        generateButtons(menuDir.resolve("menu_button.png"));
        generateDivider(menuDir.resolve("menu_divider.png"));
        generateIcons(menuDir.resolve("menu_icons.png"));
        generateWidgets(mcGuiDir.resolve("widgets.png"));
        generateOptionsBg(mcGuiDir.resolve("options_background.png"));

        Path manifest = framesDir.resolve("manifest.json");
        if (!Files.exists(manifest)) {
            Files.writeString(manifest, """
                    {
                      "frameCount": 0,
                      "fps": 12,
                      "width": 640,
                      "height": 360,
                      "extension": "png",
                      "loopMode": "loop",
                      "recommendedScrimAlpha": 0.42
                    }
                    """);
        }
        System.out.println("Generated all Dark Fantasy menu assets in " + res);
    }

    private static void generateLogo(Path out) throws Exception {
        int w = 320, h = 64;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // Subtle obsidian plaque & bronze spire emblem behind text
        g.setColor(new Color(0x88171310, true));
        g.fillRect(10, 10, w - 20, h - 20);
        g.setColor(new Color(BRONZE, true));
        g.drawRect(10, 10, w - 21, h - 21);
        g.setColor(new Color(GOLD, true));
        g.fillRect(10, 10, 4, 4); g.fillRect(w - 14, 10, 4, 4);
        g.fillRect(10, h - 14, 4, 4); g.fillRect(w - 14, h - 14, 4, 4);

        // Pixelated serif/gothic title
        g.setFont(new Font("Serif", Font.BOLD, 24));
        String title = "TOWER OF ENTROPY";
        int tw = g.getFontMetrics().stringWidth(title);
        int tx = (w - tw) / 2;
        int ty = 40;
        // Obsidian outline
        g.setColor(new Color(OBSIDIAN_DARK, true));
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                if (dx != 0 || dy != 0) g.drawString(title, tx + dx, ty + dy);
            }
        }
        // Aged gold body + ivory top highlight
        g.setColor(new Color(GOLD, true));
        g.drawString(title, tx, ty);
        g.setColor(new Color(IVORY, true));
        g.drawString(title, tx, ty - 1);
        g.dispose();
        ImageIO.write(img, "png", out.toFile());
    }

    private static void generateStaticBg(Path out) throws Exception {
        int w = 480, h = 270;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Random rng = new Random(1337L);
        for (int y = 0; y < h; y++) {
            float t = (float) y / h;
            int r = (int) (14 + t * 14);
            int gr = (int) (13 + t * 11);
            int b = (int) (20 + t * 12);
            for (int x = 0; x < w; x++) {
                int n = rng.nextInt(5) - 2;
                img.setRGB(x, y, argb(255, clamp(r + n), clamp(gr + n), clamp(b + n)));
            }
        }
        // Distant storm clouds
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(26, 24, 34, 150));
        g.fillRect(0, 20, w, 45);
        g.setColor(new Color(18, 17, 24, 180));
        g.fillRect(0, 175, w, 95);

        // Obsidian Tower silhouette on the right
        g.setColor(new Color(12, 10, 14, 255));
        g.fillRect(348, 34, 46, 160);
        g.fillRect(340, 26, 62, 14);
        g.fillRect(356, 12, 30, 18);
        g.fillRect(367, 4, 8, 12);
        // Subtle glowing tower windows
        g.setColor(new Color(210, 155, 70, 220));
        g.fillRect(368, 56, 5, 10);
        g.fillRect(368, 92, 5, 10);
        g.fillRect(368, 128, 5, 10);

        // Warm campfire glow at bottom-left
        int fx = 96, fy = 224;
        for (int rad = 64; rad >= 6; rad -= 6) {
            int alpha = Math.min(90, 6 + (64 - rad));
            g.setColor(new Color(230, 125, 35, alpha));
            g.fillOval(fx - rad, fy - rad / 2, rad * 2, rad);
        }
        g.setColor(new Color(255, 195, 85, 255));
        g.fillRect(fx - 4, fy - 6, 8, 8);
        g.setColor(new Color(255, 240, 180, 255));
        g.fillRect(fx - 2, fy - 4, 4, 4);

        g.dispose();
        ImageIO.write(img, "png", out.toFile());
    }

    private static void generateButtons(Path out) throws Exception {
        int w = 200, h = 60;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        drawButtonSlice(img, 0, 0, 200, 20, OBSIDIAN, BRONZE, false);
        drawButtonSlice(img, 0, 20, 200, 20, 0xFF261E18, GOLD, true);
        drawButtonSlice(img, 0, 40, 200, 20, OBSIDIAN_DARK, 0xFF4A3F32, false);
        ImageIO.write(img, "png", out.toFile());
    }

    private static void drawButtonSlice(BufferedImage img, int ox, int oy, int w, int h, int bg, int border, boolean hover) {
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(bg, true));
        g.fillRect(ox, oy, w, h);
        g.setColor(new Color(border, true));
        g.drawRect(ox, oy, w - 1, h - 1);
        g.setColor(new Color(OBSIDIAN_DARK, true));
        g.drawRect(ox + 1, oy + 1, w - 3, h - 3);
        if (hover) {
            g.setColor(new Color(AMBER, true));
            g.fillRect(ox + 3, oy + h / 2 - 1, 3, 2);
            g.fillRect(ox + w - 6, oy + h / 2 - 1, 3, 2);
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
        // 0: Globe (Language)
        g.drawOval(3, 3, 10, 10); g.drawLine(8, 3, 8, 13); g.drawLine(3, 8, 13, 8);
        // 1: Accessibility
        g.fillRect(23, 3, 2, 2); g.drawLine(19, 6, 28, 6); g.drawLine(24, 6, 24, 10); g.drawLine(24, 10, 21, 13); g.drawLine(24, 10, 27, 13);
        // 2: Gear (Options)
        g.drawOval(35, 4, 8, 8); g.fillRect(38, 2, 2, 2); g.fillRect(38, 12, 2, 2); g.fillRect(33, 7, 2, 2); g.fillRect(43, 7, 2, 2);
        // 3: Crown/Sword
        g.drawLine(56, 3, 56, 12); g.drawLine(53, 9, 59, 9);
        g.dispose();
        ImageIO.write(img, "png", out.toFile());
    }

    private static void generateWidgets(Path out) throws Exception {
        // Exact 256x256 vanilla Minecraft widgets.png UV layout
        BufferedImage img = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        // Hotbar (0, 0, 182, 22)
        drawButtonSlice(img, 0, 0, 182, 22, OBSIDIAN, BRONZE, false);
        // Hotbar selection (0, 22, 24, 24)
        drawButtonSlice(img, 0, 22, 24, 24, 0x00000000, GOLD, true);
        // Offhand slot (24, 22, 29, 24)
        drawButtonSlice(img, 24, 22, 29, 24, OBSIDIAN, BRONZE, false);
        // Disabled button (0, 46, 200, 20)
        drawButtonSlice(img, 0, 46, 200, 20, OBSIDIAN_DARK, 0xFF4A3F32, false);
        // Normal button (0, 66, 200, 20)
        drawButtonSlice(img, 0, 66, 200, 20, OBSIDIAN, BRONZE, false);
        // Hovered button (0, 86, 200, 20)
        drawButtonSlice(img, 0, 86, 200, 20, IRON, GOLD, true);
        ImageIO.write(img, "png", out.toFile());
    }

    private static void generateOptionsBg(Path out) throws Exception {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Random rng = new Random(42L);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int v = 22 + rng.nextInt(7);
                if (y % 16 == 0 || (x + (y / 16) * 8) % 16 == 0) v -= 5;
                img.setRGB(x, y, argb(255, v, v - 2, v - 3));
            }
        }
        ImageIO.write(img, "png", out.toFile());
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
    private static int argb(int a, int r, int g, int b) { return (a << 24) | (r << 16) | (g << 8) | b; }
}
