package io.github.ig0rkorol.qa.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import io.github.ig0rkorol.qa.visual.ContrastChecker;

/** Device-free tests for the WCAG contrast check. */
class ContrastCheckerTest {

    /** A small "text" sample: background with a block of foreground pixels. */
    private static byte[] label(Color bg, Color fg) throws IOException {
        BufferedImage image = new BufferedImage(120, 40, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(bg);
        g.fillRect(0, 0, 120, 40);
        g.setColor(fg);
        g.fillRect(10, 12, 50, 16);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    @Test
    void blackOnWhiteIsMaximumContrast() throws IOException {
        assertThat(ContrastChecker.textContrastRatio(label(Color.WHITE, Color.BLACK))).isCloseTo(21, within(0.2));
    }

    @Test
    void nearBlackOnDarkBackgroundIsUnreadable() throws IOException {
        // The BUG-7 situation: black text on the dark-theme background #121212.
        assertThat(ContrastChecker.textContrastRatio(label(new Color(18, 18, 18), Color.BLACK))).isLessThan(1.5);
    }

    @Test
    void whiteOnDarkBackgroundPassesWcag() throws IOException {
        assertThat(ContrastChecker.textContrastRatio(label(new Color(18, 18, 18), Color.WHITE)))
                .isGreaterThan(ContrastChecker.WCAG_AA_TEXT);
    }

    @Test
    void resultDoesNotDependOnWhichColourIsText() throws IOException {
        assertThat(ContrastChecker.textContrastRatio(label(Color.BLACK, Color.WHITE)))
                .isCloseTo(ContrastChecker.textContrastRatio(label(Color.WHITE, Color.BLACK)), within(0.01));
    }
}
