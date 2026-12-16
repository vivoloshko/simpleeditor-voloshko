package ua.kpi.simpleeditor.client.model;

import ua.kpi.simpleeditor.client.service.ImageProcessor;
import ua.kpi.simpleeditor.client.service.ImageFilter;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.Objects;

public class ImageLayer extends LayerComponent {

    private BufferedImage image;
    private int x;
    private int y;

    public ImageLayer(String name, BufferedImage image, int x, int y) {
        super(name);
        this.image = Objects.requireNonNull(image);
        this.x = x;
        this.y = y;
    }


    @Override
    public Rectangle getBounds() {
        return new Rectangle(
                x, y, image.getWidth(), image.getHeight()
        );
    }


    @Override
    public void render(Graphics2D g, float parentOpacity) {
        if (!visible) {
            return;
        }

        float alpha = opacity * parentOpacity;

        if (alpha <= 0f) {
            return;
        }

        Composite oldComposite = g.getComposite();

        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        g.drawImage(image, x, y, null);
        g.setComposite(oldComposite);
    }


    @Override
    public void translate(int dx, int dy) {
        x += dx;
        y += dy;
    }

    @Override
    public void rotate(double degrees, Point2D pivot,
                       Point2D pivotTarget,
                       ImageProcessor processor) {

        Point2D center = new Point2D.Double(
                x + image.getWidth() / 2.0,
                y + image.getHeight() / 2.0
        );

        AffineTransform transform =
                AffineTransform.getTranslateInstance(
                        pivotTarget.getX(),
                        pivotTarget.getY()
                );

        transform.rotate(Math.toRadians(degrees));
        transform.translate(-pivot.getX(), -pivot.getY());

        Point2D newCenter = transform.transform(center, null);

        image = processor.rotate(image, degrees);

        x = (int) Math.round(
                newCenter.getX() - image.getWidth() / 2.0
        );

        y = (int) Math.round(
                newCenter.getY() - image.getHeight() / 2.0
        );
    }

    @Override
    public void scale(double sx, double sy,
                      Point2D origin,
                      ImageProcessor processor) {

        int newWidth = Math.max(
                1, (int) Math.round(image.getWidth() * sx)
        );

        int newHeight = Math.max(
                1, (int) Math.round(image.getHeight() * sy)
        );

        image = processor.resize(image, newWidth, newHeight);

        x = (int) Math.round(
                origin.getX() + (x - origin.getX()) * sx
        );

        y = (int) Math.round(
                origin.getY() + (y - origin.getY()) * sy
        );
    }

    @Override
    public boolean crop(Rectangle area,
                        ImageProcessor processor) {

        Rectangle intersection = getBounds().intersection(area);

        if (intersection.isEmpty()) {
            return false;
        }

        Rectangle cropArea = new Rectangle(
                intersection.x - x,
                intersection.y - y,
                intersection.width,
                intersection.height
        );

        image = processor.crop(image, cropArea);

        x = intersection.x - area.x;
        y = intersection.y - area.y;

        return true;
    }

    @Override
    public void applyFilter(ImageFilter filter,
                            ImageProcessor processor) {

        image = processor.applyFilter(image, filter);
    }


    @Override
    public ImageLayer hitTest(int px, int py) {

        if (!visible || opacity <= 0f) {
            return null;
        }

        if (getBounds().contains(px, py)) {
            return this;
        }

        return null;
    }


    @Override
    public ImageLayer clone() {
        return (ImageLayer) super.clone();
    }

    // Отримання властивостей

    public BufferedImage getImage() {
        return image;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }
}
