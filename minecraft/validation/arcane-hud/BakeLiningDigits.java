import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Replaces the old-style number cells with the Bold face's OpenType lnum forms. */
public final class BakeLiningDigits {
    private static final int CELL = 32;
    private static final int COLUMNS = 16;
    private static final int FIRST_DEFAULT_GLYPH = 2616;
    private static final int FIRST_LINING_GLYPH = 2627;

    public static void main(String[] args) throws Exception {
        Font font = Font.createFont(Font.TRUETYPE_FONT,new File(args[0])).deriveFont(25f);
        if (!font.getFontName().equals("Cormorant Garamond Bold")) {
            throw new IllegalArgumentException("Expected the bundled Cormorant Garamond Bold face");
        }
        File file = new File(args[1]);
        BufferedImage atlas = ImageIO.read(file);
        int capital = 'H'-'!';
        int capitalX = capital%COLUMNS*CELL, capitalY = capital/COLUMNS*CELL;
        int baseline = 0;
        for (int y=0; y<CELL; y++) for (int x=0; x<CELL; x++) {
            if (atlas.getRGB(capitalX+x,capitalY+y)>>>24 >= 128) baseline=y+1;
        }
        if (baseline == 0) throw new IllegalStateException("Missing reference capital");
        var graphics = atlas.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setColor(Color.WHITE);
            for (int digit=0; digit<10; digit++) {
                var context = graphics.getFontRenderContext();
                if (font.createGlyphVector(context,Integer.toString(digit)).getGlyphCode(0)!=FIRST_DEFAULT_GLYPH+digit)
                    throw new IllegalStateException("The bundled font's digit order changed");
                GlyphVector glyph=font.createGlyphVector(context,new int[]{FIRST_LINING_GLYPH+digit});
                var bounds=glyph.getPixelBounds(context,0,0);
                if (bounds.width<=0 || bounds.width>CELL || baseline+bounds.y<0
                        || baseline+bounds.y+bounds.height>CELL) throw new IllegalStateException("Digit does not fit");
                int cell='0'-'!'+digit;
                int x=cell%COLUMNS*CELL,y=cell/COLUMNS*CELL;
                atlas.setRGB(x,y,CELL,CELL,new int[CELL*CELL],0,CELL);
                graphics.drawGlyphVector(glyph,x-bounds.x,y+baseline);
            }
        } finally {
            graphics.dispose();
        }
        ImageIO.write(atlas,"PNG",file);
        System.out.println("PASS: 10 lining digits from Cormorant Garamond Bold");
    }
}
