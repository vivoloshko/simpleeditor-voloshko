package ua.kpi.simpleeditor.client.model;

import java.util.List;

public final class DocumentMemento {

    private final String name;
    private final int width;
    private final int height;
    private final LayerGroup root;
    private final List<Integer> selectionPath;

    DocumentMemento(String name, int width, int height,
                    LayerGroup root, List<Integer> selectionPath) {

        this.name = name;
        this.width = width;
        this.height = height;
        this.root = root;

        if (selectionPath == null) {
            this.selectionPath = null;
        } else {
            this.selectionPath = List.copyOf(selectionPath);
        }
    }

    String name() {
        return name;
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    LayerGroup root() {
        return root;
    }

    List<Integer> selectionPath() {
        return selectionPath;
    }
}
