package ua.kpi.simpleeditor.client.service;

import ua.kpi.simpleeditor.client.model.LayerComponent;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

public class ImageProcessor {

    private final OperationValidator validator;

    public ImageProcessor(OperationValidator validator) {
        this.validator = validator;
    }

    public OperationValidator getValidator() {
        return validator;
    }

    public BufferedImage rotate(BufferedImage src, double degrees) {
        validator.validateAngle(degrees);

        double angle = ((degrees % 360) + 360) % 360;
        double radians = Math.toRadians(angle);

        int width = src.getWidth();
        int height = src.getHeight();

        double cos = Math.abs(Math.cos(radians));
        double sin = Math.abs(Math.sin(radians));

        int newWidth;
        int newHeight;

        if (angle == 90 || angle == 270) {
            newWidth = height;
            newHeight = width;
        } else if (angle == 0 || angle == 180) {
            newWidth = width;
            newHeight = height;
        } else {
            newWidth = (int) Math.ceil(width * cos + height * sin);
            newHeight = (int) Math.ceil(width * sin + height * cos);
        }

        validator.validateSize(newWidth, newHeight);

        BufferedImage result = new BufferedImage(
                newWidth, newHeight, BufferedImage.TYPE_INT_ARGB);

        Graphics2D graphics = result.createGraphics();
        applyQualityHints(graphics);

        AffineTransform transform = new AffineTransform();

        transform.translate(newWidth / 2.0, newHeight / 2.0);

        if (angle % 90 == 0) {
            transform.quadrantRotate((int) (angle / 90));
        } else {
            transform.rotate(radians);
        }

        transform.translate(-width / 2.0, -height / 2.0);

        graphics.drawImage(src, transform, null);
        graphics.dispose();

        return result;
    }

    public BufferedImage resize(BufferedImage src,
                                int targetWidth, int targetHeight) {

        validator.validateSize(targetWidth, targetHeight);

        BufferedImage result = new BufferedImage(
                targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);

        Graphics2D graphics = result.createGraphics();
        applyQualityHints(graphics);

        graphics.drawImage(src, 0, 0, targetWidth, targetHeight, null);
        graphics.dispose();

        return result;
    }

    public BufferedImage crop(BufferedImage src, Rectangle area) {
        Rectangle imageBounds = new Rectangle(
                0, 0, src.getWidth(), src.getHeight());

        Rectangle cropArea = area.intersection(imageBounds);

        validator.validateCropArea(
                cropArea, src.getWidth(), src.getHeight());

        BufferedImage result = new BufferedImage(
                cropArea.width, cropArea.height,
                BufferedImage.TYPE_INT_ARGB);

        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(src, -cropArea.x, -cropArea.y, null);
        graphics.dispose();

        return result;
    }

    public BufferedImage createCollage(LayerComponent layers,
                                       int width, int height) {

        validator.validateSize(width, height);

        BufferedImage result = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_ARGB);

        Graphics2D graphics = result.createGraphics();
        applyQualityHints(graphics);

        layers.render(graphics, 1f);
        graphics.dispose();

        return result;
    }

    public BufferedImage applyFilter(BufferedImage src, ImageFilter filter) {
        int width = src.getWidth();
        int height = src.getHeight();

        validator.validateSize(width, height);

        BufferedImage result = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                int pixel = src.getRGB(x, y);

                int a = (pixel >>> 24) & 255;
                int r = (pixel >>> 16) & 255;
                int g = (pixel >>> 8) & 255;
                int b = pixel & 255;

                switch (filter) {
                    case GRAYSCALE -> {
                        int gray = (int) (0.299 * r + 0.587 * g + 0.114 * b);
                        r = gray;
                        g = gray;
                        b = gray;
                    }

                    case SEPIA -> {
                        int newR = (int) (0.393 * r + 0.769 * g + 0.189 * b);
                        int newG = (int) (0.349 * r + 0.686 * g + 0.168 * b);
                        int newB = (int) (0.272 * r + 0.534 * g + 0.131 * b);

                        r = newR;
                        g = newG;
                        b = newB;
                    }

                    case WARM -> {
                        r += 25;
                        g += 5;
                        b -= 20;
                    }

                    case COOL -> {
                        r -= 20;
                        b += 25;
                    }

                    case NEGATIVE -> {
                        r = 255 - r;
                        g = 255 - g;
                        b = 255 - b;
                    }
                }

                r = clampColor(r);
                g = clampColor(g);
                b = clampColor(b);

                int newPixel = (a << 24) | (r << 16) | (g << 8) | b;

                result.setRGB(x, y, newPixel);
            }
        }

        return result;
    }

    private int clampColor(int value) {
        return Math.max(0, Math.min(255, value));
    }

    public static BufferedImage toArgb(BufferedImage src) {
        if (src.getType() == BufferedImage.TYPE_INT_ARGB) {
            return src;
        }

        return copy(src);
    }

    public static BufferedImage copy(BufferedImage src) {
        BufferedImage result = new BufferedImage(
                src.getWidth(), src.getHeight(),
                BufferedImage.TYPE_INT_ARGB);

        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(src, 0, 0, null);
        graphics.dispose();

        return result;
    }

    private static void applyQualityHints(Graphics2D graphics) {
        graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
}