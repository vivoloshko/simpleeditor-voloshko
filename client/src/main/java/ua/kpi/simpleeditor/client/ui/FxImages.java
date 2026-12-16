package ua.kpi.simpleeditor.client.ui;

import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

final class FxImages {

    private FxImages() {
    }

    static WritableImage toFx(BufferedImage img, WritableImage reuse) {

        int width = img.getWidth();
        int height = img.getHeight();

        WritableImage result = reuse;

        if (result == null
                || result.getWidth() != width
                || result.getHeight() != height) {

            result = new WritableImage(width, height);
        }

        int[] pixels = img.getRGB(
                0, 0, width, height, null, 0, width
        );

        result.getPixelWriter().setPixels(
                0, 0, width, height,
                PixelFormat.getIntArgbInstance(),
                pixels, 0, width
        );

        return result;
    }

    static Image thumbnail(BufferedImage img, int size) {

        double scale = Math.min(
                (double) size / img.getWidth(),
                (double) size / img.getHeight()
        );

        int width = Math.max(
                1, (int) Math.round(img.getWidth() * scale)
        );

        int height = Math.max(
                1, (int) Math.round(img.getHeight() * scale)
        );

        BufferedImage thumbnail = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D graphics = thumbnail.createGraphics();

        graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );

        graphics.drawImage(img, 0, 0, width, height, null);

        graphics.dispose();

        return toFx(thumbnail, null);
    }
}