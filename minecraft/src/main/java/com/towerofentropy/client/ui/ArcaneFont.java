package com.towerofentropy.client.ui;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.joml.Matrix4f;

/** Font for Tower surfaces, including vanilla widgets embedded in those surfaces. */
public final class ArcaneFont extends Font {
    public static final ResourceLocation ID = new ResourceLocation("towerofentropy", "arcane");
    private static final ResourceLocation ACTIVE_FONT = Style.DEFAULT_FONT;
    private static final Field FONT_SETS = ObfuscationReflectionHelper.findField(Font.class,"f_92713_");
    private static ArcaneFont instance;

    private ArcaneFont(Function<ResourceLocation,FontSet> sets) {
        super(ignored -> sets.apply(ACTIVE_FONT),false);
    }

    @SuppressWarnings("unchecked")
    public static ArcaneFont get() {
        if (instance == null) {
            try {
                // Use the same resolver as the game so resource reloads replace the active font sets.
                instance = new ArcaneFont((Function<ResourceLocation,FontSet>) FONT_SETS.get(Minecraft.getInstance().font));
            } catch (IllegalAccessException failure) {
                throw new IllegalStateException("Cannot resolve the Tower font",failure);
            }
        }
        return instance;
    }

    private static Style style(Style style) {
        return style.withFont(ACTIVE_FONT).withBold(false).withObfuscated(false);
    }

    private static FormattedText styled(FormattedText text) {
        return new FormattedText() {
            @Override public <T> Optional<T> visit(ContentConsumer<T> visitor) { return text.visit(visitor); }
            @Override public <T> Optional<T> visit(StyledContentConsumer<T> visitor,Style base) {
                return text.visit((style,part)->visitor.accept(style(style),part),base);
            }
        };
    }

    private static FormattedCharSequence styled(FormattedCharSequence text) {
        return sink -> text.accept((index,style,codepoint)->sink.accept(index,style(style),codepoint));
    }

    public static FormattedCharSequence layout(Component text) {
        return Language.getInstance().getVisualOrder(styled((FormattedText) text));
    }

    void drawRegionTitle(net.minecraft.client.gui.GuiGraphics gui, Component label, float x, float y, int color) {
        drawOutlined(gui, label, x, y, color, 0.6f);
    }

    /** Draws text with a thin 4-direction dark outline for legibility over bright world backgrounds. */
    void drawOutlined(net.minecraft.client.gui.GuiGraphics gui, Component label, float x, float y, int color, float offset) {
        FormattedCharSequence seq = layout(label);
        Matrix4f pose = gui.pose().last().pose();
        MultiBufferSource buffers = gui.bufferSource();
        int alpha = color & 0xFF000000;
        int outline = alpha | 0x14100C;
        int light = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
        super.drawInBatch(seq, x - offset, y, outline, false, pose, buffers, DisplayMode.NORMAL, 0, light);
        super.drawInBatch(seq, x + offset, y, outline, false, pose, buffers, DisplayMode.NORMAL, 0, light);
        super.drawInBatch(seq, x, y - offset, outline, false, pose, buffers, DisplayMode.NORMAL, 0, light);
        super.drawInBatch(seq, x, y + offset, outline, false, pose, buffers, DisplayMode.NORMAL, 0, light);
        super.drawInBatch(seq, x, y, color, false, pose, buffers, DisplayMode.NORMAL, 0, light);
        gui.flush();
    }

    @Override public int drawInBatch(String text,float x,float y,int color,boolean shadow,Matrix4f matrix,
                                     MultiBufferSource buffers,DisplayMode mode,int background,int light) {
        return drawInBatch(Component.literal(text),x,y,color,false,matrix,buffers,mode,background,light);
    }

    @Override public int drawInBatch(String text,float x,float y,int color,boolean shadow,Matrix4f matrix,
                                     MultiBufferSource buffers,DisplayMode mode,int background,int light,boolean bidi) {
        return drawInBatch(text,x,y,color,false,matrix,buffers,mode,background,light);
    }

    @Override public int drawInBatch(Component text,float x,float y,int color,boolean shadow,Matrix4f matrix,
                                     MultiBufferSource buffers,DisplayMode mode,int background,int light) {
        return drawInBatch(layout(text),x,y,color,false,matrix,buffers,mode,background,light);
    }

    @Override public int drawInBatch(FormattedCharSequence text,float x,float y,int color,boolean shadow,Matrix4f matrix,
                                     MultiBufferSource buffers,DisplayMode mode,int background,int light) {
        return super.drawInBatch(styled(text),x,y,color,false,matrix,buffers,mode,background,light);
    }

    @Override public void drawInBatch8xOutline(FormattedCharSequence text,float x,float y,int color,int outline,
                                              Matrix4f matrix,MultiBufferSource buffers,int light) {
        drawInBatch(text,x,y,color,false,matrix,buffers,DisplayMode.NORMAL,0,light);
    }

    @Override public int width(String text) { return width(layout(Component.literal(text))); }
    @Override public int width(FormattedText text) { return super.width(styled(text)); }
    @Override public int width(FormattedCharSequence text) { return super.width(styled(text)); }
    @Override public List<FormattedCharSequence> split(FormattedText text,int width) { return super.split(styled(text),width); }
}
