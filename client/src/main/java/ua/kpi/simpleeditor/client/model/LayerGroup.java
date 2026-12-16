package ua.kpi.simpleeditor.client.model;

import ua.kpi.simpleeditor.client.service.ImageProcessor;
import ua.kpi.simpleeditor.client.service.ImageFilter;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LayerGroup extends LayerComponent {

    private List<LayerComponent> children = new ArrayList<>();

    public LayerGroup(String name) {
        super(name);
    }


    public void add(LayerComponent child) {
        children.add(child);
    }

    public void add(int index, LayerComponent child) {
        children.add(index, child);
    }

    public boolean remove(LayerComponent child) {
        return children.remove(child);
    }

    public int indexOf(LayerComponent child) {
        return children.indexOf(child);
    }

    public void swap(int i, int j) {
        Collections.swap(children, i, j);
    }

    public int size() {
        return children.size();
    }

    @Override
    public boolean isComposite() {
        return true;
    }

    @Override
    public List<LayerComponent> getChildren() {
        return Collections.unmodifiableList(children);
    }


    @Override
    public Rectangle getBounds() {
        Rectangle bounds = null;

        for (LayerComponent child : children) {
            Rectangle childBounds = child.getBounds();

            if (childBounds == null) {
                continue;
            }

            if (bounds == null) {
                bounds = childBounds;
            } else {
                bounds = bounds.union(childBounds);
            }
        }

        return bounds;
    }


    @Override
    public void render(Graphics2D g, float parentOpacity) {
        if (!visible) {
            return;
        }

        float alpha = opacity * parentOpacity;

        for (LayerComponent child : children) {
            child.render(g, alpha);
        }
    }


    @Override
    public void translate(int dx, int dy) {
        for (LayerComponent child : children) {
            child.translate(dx, dy);
        }
    }

    @Override
    public void rotate(double degrees, Point2D pivot,
                       Point2D pivotTarget,
                       ImageProcessor processor) {

        for (LayerComponent child : children) {
            child.rotate(degrees, pivot, pivotTarget, processor);
        }
    }


    @Override
    public void scale(double sx, double sy,
                      Point2D origin,
                      ImageProcessor processor) {

        for (LayerComponent child : children) {
            child.scale(sx, sy, origin, processor);
        }
    }


    @Override
    public boolean crop(Rectangle area,
                        ImageProcessor processor) {

        children.removeIf(child -> !child.crop(area, processor));

        return !children.isEmpty();
    }

    @Override
    public void applyFilter(ImageFilter filter,
                            ImageProcessor processor) {

        for (LayerComponent child : children) {
            child.applyFilter(filter, processor);
        }
    }

    @Override
    public ImageLayer hitTest(int x, int y) {
        if (!visible || opacity <= 0f) {
            return null;
        }

        for (int i = children.size() - 1; i >= 0; i--) {
            ImageLayer layer = children.get(i).hitTest(x, y);

            if (layer != null) {
                return layer;
            }
        }

        return null;
    }

    @Override
    public LayerGroup clone() {
        LayerGroup copy = (LayerGroup) super.clone();

        copy.children = new ArrayList<>();

        for (LayerComponent child : children) {
            copy.children.add(child.clone());
        }

        return copy;
    }


    public List<Integer> pathOf(LayerComponent target) {
        if (target == this) {
            return new ArrayList<>();
        }

        for (int i = 0; i < children.size(); i++) {
            LayerComponent child = children.get(i);

            if (child == target) {
                return new ArrayList<>(List.of(i));
            }

            if (child instanceof LayerGroup group) {
                List<Integer> path = group.pathOf(target);

                if (path != null) {
                    path.add(0, i);
                    return path;
                }
            }
        }

        return null;
    }


    public LayerComponent nodeAt(List<Integer> path) {
        LayerComponent node = this;

        for (int index : path) {
            if (!(node instanceof LayerGroup group)) {
                return null;
            }

            if (index < 0 || index >= group.size()) {
                return null;
            }

            node = group.children.get(index);
        }

        return node;
    }


    public LayerGroup parentOf(LayerComponent target) {
        for (LayerComponent child : children) {
            if (child == target) {
                return this;
            }

            if (child instanceof LayerGroup group) {
                LayerGroup parent = group.parentOf(target);

                if (parent != null) {
                    return parent;
                }
            }
        }

        return null;
    }


    public LayerComponent topLevelOf(LayerComponent target) {
        for (LayerComponent child : children) {
            if (child == target) {
                return child;
            }

            if (child instanceof LayerGroup group) {
                if (group.pathOf(target) != null) {
                    return child;
                }
            }
        }

        return null;
    }


    public int countImageLayers() {
        int count = 0;

        for (LayerComponent child : children) {
            if (child instanceof LayerGroup group) {
                count += group.countImageLayers();
            } else {
                count++;
            }
        }

        return count;
    }
}
