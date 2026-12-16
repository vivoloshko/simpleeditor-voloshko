package ua.kpi.simpleeditor.client.facade;

import ua.kpi.simpleeditor.client.history.HistoryManager;
import ua.kpi.simpleeditor.client.model.DocumentMemento;
import ua.kpi.simpleeditor.client.model.ImageDocument;
import ua.kpi.simpleeditor.client.model.ImageLayer;
import ua.kpi.simpleeditor.client.model.LayerComponent;
import ua.kpi.simpleeditor.client.model.LayerGroup;
import ua.kpi.simpleeditor.client.service.FileManager;
import ua.kpi.simpleeditor.client.service.ImageProcessor;
import ua.kpi.simpleeditor.client.service.LayerManager;
import ua.kpi.simpleeditor.client.service.OperationValidator;
import ua.kpi.simpleeditor.client.service.ValidationException;
import ua.kpi.simpleeditor.common.ImageFormat;
import ua.kpi.simpleeditor.client.service.ImageFilter;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;


public class ImageEditorFacade {

    private static final int HISTORY_LIMIT = 20;

    private final OperationValidator validator =
            new OperationValidator();

    private final ImageProcessor processor =
            new ImageProcessor(validator);

    private final FileManager fileManager =
            new FileManager(validator);

    private final HistoryManager history =
            new HistoryManager(HISTORY_LIMIT);

    private final Executor io;
    private final Executor ui;

    private final List<Runnable> listeners =
            new ArrayList<>();

    private ImageDocument document;
    private LayerManager layerManager;
    private LayerComponent selection;

    private File currentFile;
    private boolean dirty;

    private long version;
    private long renderedVersion = -1;

    private BufferedImage renderCache;

    private DocumentMemento pendingInteractive;
    private boolean interactiveChange;

    public ImageEditorFacade(
            Executor io, Executor ui) {

        this.io = io;
        this.ui = ui;
    }

    public void addChangeListener(Runnable listener) {
        listeners.add(listener);
    }


    public void newDocument(
            int width, int height, boolean whiteBackground) {

        validator.validateSize(width, height);

        ImageDocument doc =
                new ImageDocument("Колаж", width, height);

        if (whiteBackground) {

            BufferedImage background = new BufferedImage(
                    width, height, BufferedImage.TYPE_INT_ARGB
            );

            Graphics2D graphics = background.createGraphics();

            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.dispose();

            doc.getRoot().add(
                    new ImageLayer("Фон", background, 0, 0)
            );
        }

        setDocument(doc, null);
    }


    public CompletableFuture<Void> openImage(File file) {

        return CompletableFuture
                .supplyAsync(() -> fileManager.open(file), io)
                .thenAcceptAsync(image -> {

                    ImageDocument doc = ImageDocument.fromImage(
                            baseName(file), image
                    );

                    setDocument(doc, file);

                }, ui);
    }


    public CompletableFuture<Void> addImageLayer(File file) {

        requireDocument();

        ImageDocument activeDocument = document;

        return CompletableFuture
                .supplyAsync(() -> fileManager.open(file), io)
                .thenAcceptAsync(image -> {

                    if (document != activeDocument) {
                        return;
                    }

                    mutate(() -> {

                        int x = (document.getWidth()
                                - image.getWidth()) / 2;

                        int y = (document.getHeight()
                                - image.getHeight()) / 2;

                        ImageLayer layer = new ImageLayer(
                                baseName(file), image, x, y
                        );

                        layerManager.addLayer(layer);
                        selection = layer;
                    });

                }, ui);
    }


    public CompletableFuture<Void> saveImage(
            File file, ImageFormat format) {

        requireDocument();

        BufferedImage image = render();

        ImageDocument activeDocument = document;
        long savedVersion = version;

        return CompletableFuture
                .runAsync(() -> {
                    fileManager.save(image, file, format);
                }, io)
                .thenRunAsync(() -> {

                    if (document == activeDocument) {

                        currentFile = file;

                        if (version == savedVersion) {
                            dirty = false;
                        }

                        fireChanged();
                    }

                }, ui);
    }

    public void rotate(double degrees) {

        requireDocument();
        validator.validateAngle(degrees);

        LayerComponent layer = target();

        requireBounds(layer);

        mutate(() -> {

            if (layer == document.getRoot()) {

                rotateCanvas(degrees);

            } else {

                layer.rotate(
                        degrees,
                        center(layer.getBounds()),
                        processor
                );
            }
        });
    }

    public void resize(int width, int height) {

        requireDocument();
        validator.validateSize(width, height);

        LayerComponent layer = target();

        mutate(() -> {

            if (layer == document.getRoot()) {

                double sx =
                        (double) width / document.getWidth();

                double sy =
                        (double) height / document.getHeight();

                layer.scale(
                        sx, sy,
                        new Point2D.Double(0, 0),
                        processor
                );

                document.setSize(width, height);

            } else {

                Rectangle bounds = requireBounds(layer);

                double sx = (double) width / bounds.width;
                double sy = (double) height / bounds.height;

                layer.scale(
                        sx, sy,
                        new Point2D.Double(bounds.x, bounds.y),
                        processor
                );
            }
        });
    }

    public void crop(Rectangle area) {

        requireDocument();

        validator.validateCropArea(
                area,
                document.getWidth(),
                document.getHeight()
        );

        Rectangle croppedArea = area.intersection(
                new Rectangle(
                        0, 0,
                        document.getWidth(),
                        document.getHeight()
                )
        );

        mutate(() -> {

            document.getRoot().crop(croppedArea, processor);

            document.setSize(
                    croppedArea.width,
                    croppedArea.height
            );

            if (selection != null
                    && document.getRoot().pathOf(selection) == null) {

                selection = null;
            }
        });
    }

    public void applyFilter(ImageFilter filter) {

        requireDocument();

        LayerComponent layer = target();

        requireBounds(layer);

        mutate(() -> {
            layer.applyFilter(filter, processor);
        });
    }


    public void deleteSelected() {

        LayerComponent layer = requireLayerSelection();

        mutate(() -> {
            layerManager.removeLayer(layer);
            selection = null;
        });
    }

    public void duplicateSelected() {

        LayerComponent layer = requireLayerSelection();

        mutate(() -> {
            selection = layerManager.duplicate(layer);
        });
    }

    public void moveSelected(int delta) {

        LayerComponent layer = requireLayerSelection();

        LayerGroup parent =
                document.getRoot().parentOf(layer);

        int newIndex = parent.indexOf(layer) + delta;

        if (newIndex < 0 || newIndex >= parent.size()) {
            return;
        }

        mutate(() -> {
            layerManager.moveLayer(layer, delta);
        });
    }

    public void groupSelected() {

        LayerComponent layer = requireLayerSelection();

        mutate(() -> {
            selection = layerManager.groupWithBelow(layer);
        });
    }

    public void ungroupSelected() {

        LayerComponent layer = requireLayerSelection();

        if (!(layer instanceof LayerGroup group)) {
            throw new ValidationException("Виберіть групу.");
        }

        mutate(() -> {
            layerManager.ungroup(group);
            selection = null;
        });
    }

    public void setVisible(
            LayerComponent layer, boolean visible) {

        requireDocument();

        if (layer.isVisible() == visible) {
            return;
        }

        mutate(() -> {
            layer.setVisible(visible);
        });
    }

    public void rename(LayerComponent layer, String name) {

        requireDocument();

        if (name == null || name.isBlank()
                || name.trim().equals(layer.getName())) {
            return;
        }

        mutate(() -> {
            layer.setName(name.trim());
        });
    }


    public void beginInteractiveChange() {

        if (document != null) {
            interactiveChange = true;
            pendingInteractive = snapshot();
        }
    }

    public void endInteractiveChange() {

        interactiveChange = false;
        pendingInteractive = null;
    }

    public void moveSelectedBy(int dx, int dy) {

        if (document == null || selection == null) {
            return;
        }

        if (dx == 0 && dy == 0) {
            return;
        }

        commitPendingInteractive();

        selection.translate(dx, dy);

        changed();
    }

    public void setSelectedOpacity(double value) {

        if (document == null || selection == null) {
            return;
        }

        float opacity = validator.validateOpacity(value);

        if (opacity == selection.getOpacity()) {
            return;
        }

        commitPendingInteractive();

        selection.setOpacity(opacity);

        changed();
    }


    public void undo() {

        if (document == null) {
            return;
        }

        DocumentMemento memento = history.undo(snapshot());

        if (memento != null) {
            restore(memento);
        }
    }

    public void redo() {

        if (document == null) {
            return;
        }

        DocumentMemento memento = history.redo(snapshot());

        if (memento != null) {
            restore(memento);
        }
    }

    public boolean canUndo() {
        return history.canUndo();
    }

    public boolean canRedo() {
        return history.canRedo();
    }


    public boolean hasDocument() {
        return document != null;
    }

    public ImageDocument getDocument() {
        return document;
    }

    public LayerComponent getSelection() {
        return selection;
    }

    public boolean isDirty() {
        return dirty;
    }

    public File getCurrentFile() {
        return currentFile;
    }

    public long getVersion() {
        return version;
    }

    public List<ImageFormat> getSupportedFormats() {
        return fileManager.getSupportedFormats();
    }

    public void select(LayerComponent layer) {

        if (document != null && layer == document.getRoot()) {
            layer = null;
        }

        if (layer == selection) {
            return;
        }

        selection = layer;

        fireChanged();
    }

    public LayerComponent hitTest(int x, int y) {

        if (document == null) {
            return null;
        }

        ImageLayer layer =
                document.getRoot().hitTest(x, y);

        if (layer == null) {
            return null;
        }

        return document.getRoot().topLevelOf(layer);
    }


    public BufferedImage render() {

        requireDocument();

        if (renderedVersion != version || renderCache == null) {

            renderCache = processor.createCollage(
                    document.getRoot(),
                    document.getWidth(),
                    document.getHeight()
            );

            renderedVersion = version;
        }

        return renderCache;
    }

    public String getTitle() {

        if (document == null) {
            return "Simple Editor";
        }

        String prefix = dirty ? "• " : "";

        String name = currentFile != null
                ? currentFile.getName()
                : document.getName();

        return prefix + name + " — Simple Editor";
    }


    private void mutate(Runnable change) {

        DocumentMemento before = snapshot();

        try {

            change.run();

        } catch (RuntimeException e) {

            restoreSilently(before);

            version++;
            fireChanged();

            throw e;
        }

        history.push(before);

        changed();
    }

    private void rotateCanvas(double degrees) {

        int width = document.getWidth();
        int height = document.getHeight();

        double angle = ((degrees % 360) + 360) % 360;

        int newWidth;
        int newHeight;

        if (angle == 90 || angle == 270) {

            newWidth = height;
            newHeight = width;

        } else if (angle == 0 || angle == 180) {

            newWidth = width;
            newHeight = height;

        } else {

            double radians = Math.toRadians(angle);

            double cos = Math.abs(Math.cos(radians));
            double sin = Math.abs(Math.sin(radians));

            newWidth = (int) Math.ceil(
                    width * cos + height * sin
            );

            newHeight = (int) Math.ceil(
                    width * sin + height * cos
            );
        }

        validator.validateSize(newWidth, newHeight);

        document.getRoot().rotate(
                degrees,
                new Point2D.Double(width / 2.0, height / 2.0),
                new Point2D.Double(
                        newWidth / 2.0, newHeight / 2.0
                ),
                processor
        );

        document.setSize(newWidth, newHeight);
    }

    private void commitPendingInteractive() {

        if (pendingInteractive != null) {

            history.push(pendingInteractive);
            pendingInteractive = null;

        } else if (!interactiveChange) {

            history.push(snapshot());
        }
    }

    private void setDocument(ImageDocument doc, File file) {

        document = doc;
        layerManager = new LayerManager(doc);

        if (doc.getRoot().getChildren().size() == 1) {

            selection = doc.getRoot().getChildren().get(0);

        } else {

            selection = null;
        }

        currentFile = file;

        history.clear();

        pendingInteractive = null;
        interactiveChange = false;

        dirty = false;

        version++;

        fireChanged();
    }

    private DocumentMemento snapshot() {

        List<Integer> path = null;

        if (selection != null) {
            path = document.getRoot().pathOf(selection);
        }

        return document.createMemento(path);
    }

    private void restore(DocumentMemento memento) {

        endInteractiveChange();

        restoreSilently(memento);

        changed();
    }

    private void restoreSilently(DocumentMemento memento) {

        List<Integer> path = document.restore(memento);

        selection = path == null
                ? null
                : document.getRoot().nodeAt(path);
    }

    private void changed() {

        dirty = true;
        version++;

        fireChanged();
    }

    private void fireChanged() {

        for (Runnable listener : listeners) {
            listener.run();
        }
    }

    private LayerComponent target() {

        if (selection == null) {
            return document.getRoot();
        }

        return selection;
    }

    private void requireDocument() {

        if (document == null) {

            throw new ValidationException(
                    "Спершу відкрийте зображення або створіть колаж."
            );
        }
    }

    private LayerComponent requireLayerSelection() {

        requireDocument();

        if (selection == null
                || selection == document.getRoot()) {

            throw new ValidationException(
                    "Виберіть шар у панелі шарів."
            );
        }

        return selection;
    }

    private static Rectangle requireBounds(
            LayerComponent layer) {

        Rectangle bounds = layer.getBounds();

        if (bounds == null) {
            throw new ValidationException("Шар порожній.");
        }

        return bounds;
    }

    private static Point2D center(Rectangle bounds) {

        return new Point2D.Double(
                bounds.x + bounds.width / 2.0,
                bounds.y + bounds.height / 2.0
        );
    }

    private static String baseName(File file) {

        String name = file.getName();

        int dot = name.lastIndexOf('.');

        if (dot > 0) {
            return name.substring(0, dot);
        }

        return name;
    }
}

