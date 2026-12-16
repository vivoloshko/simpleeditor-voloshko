package ua.kpi.simpleeditor.client.service;

import ua.kpi.simpleeditor.client.model.ImageDocument;
import ua.kpi.simpleeditor.client.model.LayerComponent;
import ua.kpi.simpleeditor.client.model.LayerGroup;

import java.util.ArrayList;
import java.util.List;

public class LayerManager {

    private static final int DUPLICATE_OFFSET = 20;

    private final ImageDocument document;

    private int groupCounter = 1;

    public LayerManager(ImageDocument document) {
        this.document = document;
    }

    public void addLayer(LayerComponent layer) {
        document.getRoot().add(layer);
    }

    public void removeLayer(LayerComponent layer) {
        LayerGroup parent = requireParent(layer);
        parent.remove(layer);
    }


    public boolean moveLayer(LayerComponent layer, int delta) {

        LayerGroup parent = requireParent(layer);

        int currentIndex = parent.indexOf(layer);
        int newIndex = currentIndex + delta;

        if (newIndex < 0 || newIndex >= parent.size()) {
            return false;
        }

        parent.swap(currentIndex, newIndex);

        return true;
    }


    public LayerComponent duplicate(LayerComponent layer) {

        LayerGroup parent = requireParent(layer);

        LayerComponent copy = layer.clone();

        copy.setName(layer.getName() + " (копія)");

        copy.translate(DUPLICATE_OFFSET, DUPLICATE_OFFSET);

        int index = parent.indexOf(layer);
        parent.add(index + 1, copy);

        return copy;
    }


    public LayerGroup groupWithBelow(LayerComponent layer) {

        LayerGroup parent = requireParent(layer);

        int index = parent.indexOf(layer);

        if (index == 0) {
            throw new ValidationException(
                    "Під цим шаром немає іншого шару для групування."
            );
        }

        LayerComponent below = parent.getChildren()
                .get(index - 1);

        LayerGroup group = new LayerGroup(
                "Група " + groupCounter++
        );

        parent.remove(layer);
        parent.remove(below);

        group.add(below);
        group.add(layer);

        parent.add(index - 1, group);

        return group;
    }


    public void ungroup(LayerGroup group) {

        LayerGroup parent = requireParent(group);

        int index = parent.indexOf(group);

        List<LayerComponent> children =
                new ArrayList<>(group.getChildren());

        parent.remove(group);

        for (LayerComponent child : children) {

            child.setOpacity(
                    child.getOpacity() * group.getOpacity()
            );

            if (!group.isVisible()) {
                child.setVisible(false);
            }

            parent.add(index, child);

            index++;
        }
    }


    private LayerGroup requireParent(LayerComponent layer) {

        if (layer == null || layer == document.getRoot()) {
            throw new ValidationException(
                    "Виберіть шар у панелі шарів."
            );
        }

        LayerGroup parent = document.getRoot().parentOf(layer);

        if (parent == null) {
            throw new ValidationException(
                    "Шар не належить документу."
            );
        }

        return parent;
    }
}
