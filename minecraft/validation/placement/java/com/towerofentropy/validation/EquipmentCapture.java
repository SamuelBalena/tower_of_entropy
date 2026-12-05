package com.towerofentropy.validation;

import com.mojang.logging.LogUtils;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.metadata.IIOMetadataNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

public final class EquipmentCapture {
    private final ArrayList<BufferedImage> frames = new ArrayList<>();

    public void sample(Minecraft minecraft) {
        try (var source = Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
            var frame = new BufferedImage(source.getWidth() / 2, source.getHeight() / 2, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < frame.getHeight(); y++) {
                for (int x = 0; x < frame.getWidth(); x++) {
                    int abgr = source.getPixelRGBA(x * 2, y * 2);
                    frame.setRGB(x, y, (abgr & 0x0000ff) << 16 | abgr & 0x00ff00 | (abgr >>> 16) & 0x0000ff);
                }
            }
            frames.add(frame);
        }
    }

    public void save(Minecraft minecraft, String name) {
        if (frames.isEmpty()) return;
        var target = new File(new File(minecraft.gameDirectory, "screenshots"), name);
        var writer = ImageIO.getImageWritersByFormatName("gif").next();
        try (var file = new java.io.FileOutputStream(target);
             var output = ImageIO.createImageOutputStream(file)) {
            writer.setOutput(output);
            writer.prepareWriteSequence(null);
            var type = ImageTypeSpecifier.createFromBufferedImageType(BufferedImage.TYPE_INT_RGB);
            for (var frame : frames) {
                var metadata = writer.getDefaultImageMetadata(type, writer.getDefaultWriteParam());
                String format = metadata.getNativeMetadataFormatName();
                var tree = (IIOMetadataNode) metadata.getAsTree(format);
                var control = (IIOMetadataNode) tree.getElementsByTagName("GraphicControlExtension").item(0);
                if (control == null) {
                    control = new IIOMetadataNode("GraphicControlExtension");
                    control.setAttribute("disposalMethod", "none");
                    control.setAttribute("userInputFlag", "FALSE");
                    control.setAttribute("transparentColorFlag", "FALSE");
                    control.setAttribute("transparentColorIndex", "0");
                    tree.appendChild(control);
                }
                control.setAttribute("delayTime", "10");
                metadata.setFromTree(format, tree);
                writer.writeToSequence(new IIOImage(frame, null, metadata), null);
            }
            writer.endWriteSequence();
            LogUtils.getLogger().info("TOE_EQUIPMENT_CAPTURE file={} frames={}", target, frames.size());
        } catch (IOException error) {
            LogUtils.getLogger().error("Failed to write equipment QA recording", error);
        } finally {
            writer.dispose();
            frames.clear();
        }
    }
}
