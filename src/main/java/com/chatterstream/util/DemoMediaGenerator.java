package com.chatterstream.util;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Generates local showcase PNG photos and animated GIF reels for the Demo Account experience.
 */
public final class DemoMediaGenerator {
    private DemoMediaGenerator() {
    }

    public static Path generateShowcaseImage(Path targetFile,
                                             String title,
                                             String subtitle,
                                             String badge,
                                             Color startColor,
                                             Color endColor) throws IOException {
        Files.createDirectories(targetFile.getParent());
        int width = 880;
        int height = 500;
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        enableQuality(g);

        g.setPaint(new GradientPaint(0, 0, startColor, width, height, endColor));
        g.fillRect(0, 0, width, height);

        // Decorative glowing orbs
        g.setColor(new Color(255, 255, 255, 26));
        g.fillOval(580, -60, 340, 340);
        g.fillOval(-70, 290, 290, 290);

        // Floating glass card
        g.setColor(new Color(15, 23, 42, 115));
        g.fill(new RoundRectangle2D.Double(48, 52, width - 96, height - 104, 34, 34));
        g.setColor(new Color(255, 255, 255, 55));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(48, 52, width - 96, height - 104, 34, 34));

        // Pill badge
        g.setColor(new Color(255, 255, 255, 38));
        g.fill(new RoundRectangle2D.Double(86, 92, 185, 36, 999, 999));
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.drawString(badge, 108, 116);

        // Title & Subtitle
        g.setFont(new Font("SansSerif", Font.BOLD, 40));
        g.drawString(title, 86, 204);

        g.setColor(new Color(226, 232, 240));
        g.setFont(new Font("SansSerif", Font.PLAIN, 22));
        g.drawString(subtitle, 86, 250);

        // Mini UI metric bars at bottom
        int barX = 86;
        int[] widths = {210, 175, 240};
        String[] labels = {"JavaFX 21 UI", "SQLite WAL", "BCrypt Auth"};
        for (int i = 0; i < 3; i++) {
            g.setColor(new Color(255, 255, 255, 28));
            g.fill(new RoundRectangle2D.Double(barX, 326, widths[i], 68, 20, 20));
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 17));
            g.drawString(labels[i], barX + 20, 366);
            barX += widths[i] + 18;
        }

        g.dispose();
        ImageIO.write(img, "png", targetFile.toFile());
        return targetFile;
    }

    public static Path generateAnimatedReel(Path targetFile,
                                            String reelTitle,
                                            String reelCaption,
                                            Color bgStart,
                                            Color bgEnd,
                                            Color accent) throws IOException {
        Files.createDirectories(targetFile.getParent());
        int width = 540;
        int height = 420;
        int totalFrames = 18;
        List<BufferedImage> frames = new ArrayList<>(totalFrames);

        for (int f = 0; f < totalFrames; f++) {
            double progress = (double) f / totalFrames;
            double wave = Math.sin(progress * Math.PI * 2.0);
            BufferedImage frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = frame.createGraphics();
            enableQuality(g);

            g.setPaint(new GradientPaint(0, 0, bgStart, width, height, bgEnd));
            g.fillRect(0, 0, width, height);

            // Animated floating rings
            int orbX = (int) (310 + wave * 36);
            int orbY = (int) (40 + Math.cos(progress * Math.PI * 2.0) * 20);
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 85));
            g.fillOval(orbX, orbY, 210, 210);

            // Animated equalizer / waveform bars
            for (int b = 0; b < 14; b++) {
                double barPhase = progress * Math.PI * 2.0 + b * 0.55;
                int barHeight = (int) (26 + Math.abs(Math.sin(barPhase)) * 78);
                int x = 52 + b * 31;
                int y = 265 - barHeight / 2;
                g.setColor(new Color(255, 255, 255, 205));
                g.fill(new RoundRectangle2D.Double(x, y, 18, barHeight, 12, 12));
            }

            // Reel title & caption
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 28));
            g.drawString(reelTitle, 44, 88);

            g.setColor(new Color(226, 232, 240));
            g.setFont(new Font("SansSerif", Font.PLAIN, 17));
            g.drawString(reelCaption, 44, 122);

            // Animated timeline progress bar at bottom
            g.setColor(new Color(255, 255, 255, 65));
            g.fill(new RoundRectangle2D.Double(44, height - 44, width - 88, 8, 8, 8));
            int fillWidth = (int) ((width - 88) * ((f + 1.0) / totalFrames));
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Double(44, height - 44, fillWidth, 8, 8, 8));

            g.dispose();
            frames.add(frame);
        }

        writeAnimatedGif(targetFile, frames, 9);
        return targetFile;
    }

    private static void writeAnimatedGif(Path targetFile, List<BufferedImage> frames, int delayCentiseconds) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("gif");
        if (!writers.hasNext()) {
            throw new IOException("No GIF ImageWriter available");
        }
        ImageWriter writer = writers.next();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(targetFile.toFile())) {
            writer.setOutput(ios);
            writer.prepareWriteSequence(null);

            ImageWriteParam params = writer.getDefaultWriteParam();
            for (int i = 0; i < frames.size(); i++) {
                BufferedImage frame = frames.get(i);
                ImageTypeSpecifier type = ImageTypeSpecifier.createFromBufferedImageType(frame.getType());
                IIOMetadata metadata = writer.getDefaultImageMetadata(type, params);
                configureGifFrameMetadata(metadata, delayCentiseconds, i == 0);
                writer.writeToSequence(new IIOImage(frame, null, metadata), params);
            }
            writer.endWriteSequence();
        } finally {
            writer.dispose();
        }
    }

    private static void configureGifFrameMetadata(IIOMetadata metadata, int delayCs, boolean includeLoop) throws IOException {
        String formatName = metadata.getNativeMetadataFormatName();
        IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree(formatName);

        IIOMetadataNode gce = getOrCreateChild(root, "GraphicControlExtension");
        gce.setAttribute("disposalMethod", "none");
        gce.setAttribute("userInputFlag", "FALSE");
        gce.setAttribute("transparentColorFlag", "FALSE");
        gce.setAttribute("delayTime", String.valueOf(delayCs));
        gce.setAttribute("transparentColorIndex", "0");

        if (includeLoop) {
            IIOMetadataNode appExts = getOrCreateChild(root, "ApplicationExtensions");
            IIOMetadataNode appExt = new IIOMetadataNode("ApplicationExtension");
            appExt.setAttribute("applicationID", "NETSCAPE");
            appExt.setAttribute("authenticationCode", "2.0");
            appExt.setUserObject(new byte[]{0x1, 0x0, 0x0});
            appExts.appendChild(appExt);
        }

        metadata.setFromTree(formatName, root);
    }

    private static IIOMetadataNode getOrCreateChild(IIOMetadataNode parent, String name) {
        for (int i = 0; i < parent.getLength(); i++) {
            if (parent.item(i).getNodeName().equals(name)) {
                return (IIOMetadataNode) parent.item(i);
            }
        }
        IIOMetadataNode child = new IIOMetadataNode(name);
        parent.appendChild(child);
        return child;
    }

    private static void enableQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }
}
