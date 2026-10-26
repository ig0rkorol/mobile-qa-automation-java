package io.github.ig0rkorol.qa.visual;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

/** Deterministic WCAG text-contrast check on element screenshots (no AI, no baseline images). */
public final class ContrastChecker {

    /** WCAG 2.x minimum contrast for normal-size text (AA). */
    public static final double WCAG_AA_TEXT = 4.5;

    private ContrastChecker() {
    }

    /**
     * Contrast between text and background inside an element screenshot. The most common
     * colour is the background; the colour that differs from it the most is the text —
     * robust to anti-aliasing, unlike plain min/max pixels.
     */
    public static double textContrastRatio(byte[] png) {
        BufferedImage image = read(png);
        Map<Integer, Integer> counts = new HashMap<>();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                counts.merge(image.getRGB(x, y) & 0xFFFFFF, 1, Integer::sum);
            }
        }
        int background = counts.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
        double bg = luminance(background);
        double text = counts.keySet().stream()
                .map(ContrastChecker::luminance)
                .max((a, b) -> Double.compare(Math.abs(a - bg), Math.abs(b - bg)))
                .orElse(bg);
        double lighter = Math.max(bg, text);
        double darker = Math.min(bg, text);
        return (lighter + 0.05) / (darker + 0.05);
    }

    static double luminance(int rgb) {
        double r = channel((rgb >> 16) & 0xFF);
        double g = channel((rgb >> 8) & 0xFF);
        double b = channel(rgb & 0xFF);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double channel(int c) {
        double v = c / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static BufferedImage read(byte[] png) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
            if (image == null) {
                throw new IllegalArgumentException("Not an image");
            }
            return image;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
