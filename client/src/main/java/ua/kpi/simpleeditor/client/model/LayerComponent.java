package ua.kpi.simpleeditor.client.model;

import ua.kpi.simpleeditor.client.service.ImageProcessor;
import ua.kpi.simpleeditor.client.service.ImageFilter;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.util.List;

public abstract class LayerComponent implements Cloneable {

    protected String name;
    protected boolean visible = true;
    protected float opacity = 1f;

    protected LayerComponent(String name) {
        this.name = name;
    }

    public abstract Rectangle getBounds();

    public abstract void render(Graphics2D g, float parentOpacity);

    public abstract void translate(int dx, int dy);

    public void rotate(double degrees, Point2D pivot,
                       ImageProcessor processor) {
        rotate(degrees, pivot, pivot, processor);
    }

    public abstract void rotate(double degrees, Point2D pivot,
                                Point2D pivotTarget,
                                ImageProcessor processor);

    public abstract void scale(double sx, double sy,
                               Point2D origin,
                               ImageProcessor processor);

    public abstract boolean crop(Rectangle area,
                                 ImageProcessor processor);

    public abstract void applyFilter(ImageFilter filter,
                                     ImageProcessor processor);

    public abstract ImageLayer hitTest(int x, int y);


    public boolean isComposite() {
        return false;
    }

    public List<LayerComponent> getChildren() {
        return List.of();
    }


    @Override
    public LayerComponent clone() {
        try {
            return (LayerComponent) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }


    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public float getOpacity() {
        return opacity;
    }

    public void setOpacity(float opacity) {
        this.opacity = Math.max(0f, Math.min(1f, opacity));
    }

    @Override
    public String toString() {
        return name;
    }
}
