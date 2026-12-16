package ua.kpi.simpleeditor.client.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

import ua.kpi.simpleeditor.client.facade.ImageEditorFacade;
import ua.kpi.simpleeditor.client.model.ImageDocument;
import ua.kpi.simpleeditor.client.model.LayerComponent;
import ua.kpi.simpleeditor.client.state.*;

import java.awt.Rectangle;
import java.util.function.Consumer;

public class EditorCanvas extends Pane implements ToolContext {

    private static final double MIN_ZOOM = 0.02;
    private static final double MAX_ZOOM = 32;

    private static final Color BACKGROUND = Color.web("#ded7cc");
    private static final Color ACCENT = Color.web("#b49b80");

    private final ImageEditorFacade facade;
    private final Canvas canvas = new Canvas();
    private final WritableImage checker = createChecker();

    private ToolState tool = new IdleState();
    private Consumer<Throwable> errorHandler = Throwable::printStackTrace;
    private Runnable onViewChanged = () -> {};

    private double zoom = 1;
    private double offX;
    private double offY;
    private boolean autoFit = true;

    private ImageDocument lastDocument;
    private int lastDocW = -1;
    private int lastDocH = -1;

    private WritableImage fxImage;
    private long fxVersion = -1;

    private double panStartX;
    private double panStartY;
    private boolean panning;

    public EditorCanvas(ImageEditorFacade facade) {
        this.facade = facade;

        getStyleClass().add("editor-canvas");
        getChildren().add(canvas);

        setFocusTraversable(true);
        setMinSize(200, 200);

        widthProperty().addListener((o, a, b) -> onResize());
        heightProperty().addListener((o, a, b) -> onResize());

        addEventHandler(MouseEvent.MOUSE_PRESSED, this::onPressed);
        addEventHandler(MouseEvent.MOUSE_DRAGGED, this::onDragged);
        addEventHandler(MouseEvent.MOUSE_RELEASED, this::onReleased);
        addEventHandler(ScrollEvent.SCROLL, this::onScroll);

        setOnKeyPressed(e -> {
            if (!facade.hasDocument()) return;

            safely(() -> {
                if (tool.onKey(this, e)) {
                    e.consume();
                    onViewChanged.run();
                }
            });
        });
    }

    public void setErrorHandler(Consumer<Throwable> handler) {
        errorHandler = handler;
    }

    public void setOnViewChanged(Runnable action) {
        onViewChanged = action;
    }

    public ToolState getTool() {
        return tool;
    }


    public void refresh() {
        if (!facade.hasDocument()) {
            lastDocument = null;
            lastDocW = -1;
            lastDocH = -1;
            fxImage = null;
            fxVersion = -1;

            if (!(tool instanceof IdleState)) {
                setTool(new IdleState());
            } else {
                redraw();
            }
            return;
        }

        ImageDocument doc = facade.getDocument();

        boolean newDocument = doc != lastDocument;
        boolean sizeChanged = doc.getWidth() != lastDocW
                || doc.getHeight() != lastDocH;

        lastDocument = doc;
        lastDocW = doc.getWidth();
        lastDocH = doc.getHeight();

        if (newDocument || tool instanceof IdleState) {
            setTool(new MoveState());
        }

        if (newDocument || sizeChanged) {
            fitToWindow();
        } else {
            redraw();
        }
    }


    public void fitToWindow() {
        autoFit = true;
        applyFit();
        redraw();
        onViewChanged.run();
    }

    public void zoomTo(double value) {
        if (!facade.hasDocument()
                || !Double.isFinite(value)
                || value <= 0) return;

        autoFit = false;

        double newZoom = Math.max(MIN_ZOOM,
                Math.min(MAX_ZOOM, value));

        double centerX = getWidth() / 2;
        double centerY = getHeight() / 2;

        double ratio = newZoom / zoom;

        offX = centerX - (centerX - offX) * ratio;
        offY = centerY - (centerY - offY) * ratio;

        zoom = newZoom;

        redraw();
        onViewChanged.run();
    }

    public void zoomBy(double factor) {
        zoomTo(zoom * factor);
    }

    private void applyFit() {
        if (!facade.hasDocument()
                || getWidth() <= 0
                || getHeight() <= 0) return;

        ImageDocument doc = facade.getDocument();

        double scaleX = (getWidth() - 32) / doc.getWidth();
        double scaleY = (getHeight() - 32) / doc.getHeight();

        zoom = Math.max(MIN_ZOOM,
                Math.min(1, Math.min(scaleX, scaleY)));

        offX = (getWidth() - doc.getWidth() * zoom) / 2;
        offY = (getHeight() - doc.getHeight() * zoom) / 2;
    }


    @Override
    public ImageEditorFacade facade() {
        return facade;
    }

    @Override
    public void setTool(ToolState newTool) {
        facade.endInteractiveChange();

        tool = newTool;
        setCursor(tool.getCursor());

        redraw();
        onViewChanged.run();
    }

    @Override
    public double getZoom() {
        return zoom;
    }

    @Override
    public double toScreenX(double docX) {
        return offX + docX * zoom;
    }

    @Override
    public double toScreenY(double docY) {
        return offY + docY * zoom;
    }

    private double toDocX(double screenX) {
        return (screenX - offX) / zoom;
    }

    private double toDocY(double screenY) {
        return (screenY - offY) / zoom;
    }


    @Override
    public void redraw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();

        gc.setFill(BACKGROUND);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        if (!facade.hasDocument()) {
            drawEmptyMessage(gc);
            return;
        }

        if (fxImage == null || fxVersion != facade.getVersion()) {
            fxImage = FxImages.toFx(facade.render(), fxImage);
            fxVersion = facade.getVersion();
        }

        ImageDocument doc = facade.getDocument();

        double width = doc.getWidth() * zoom;
        double height = doc.getHeight() * zoom;

        gc.setFill(new ImagePattern(
                checker, offX, offY, 16, 16, false));

        gc.fillRect(offX, offY, width, height);

        gc.setImageSmoothing(zoom < 2);
        gc.drawImage(fxImage, offX, offY, width, height);

        drawSelection(gc);
        tool.drawOverlay(this, gc);
    }

    private void drawEmptyMessage(GraphicsContext gc) {
        gc.setFill(Color.web("#857361"));
        gc.setFont(Font.font("Segoe UI", 16));
        gc.setTextAlign(TextAlignment.CENTER);

        gc.fillText(
                "Відкрийте зображення або створіть колаж",
                canvas.getWidth() / 2,
                canvas.getHeight() / 2
        );
    }

    private void drawSelection(GraphicsContext gc) {
        LayerComponent selected = facade.getSelection();

        if (selected == null) return;

        Rectangle bounds = selected.getBounds();

        if (bounds == null) return;

        gc.save();

        gc.setStroke(ACCENT);
        gc.setLineWidth(1.5);
        gc.setLineDashes(5, 4);

        gc.strokeRect(
                toScreenX(bounds.x),
                toScreenY(bounds.y),
                bounds.width * zoom,
                bounds.height * zoom
        );

        gc.restore();
    }


    private void onPressed(MouseEvent e) {
        requestFocus();

        if (!facade.hasDocument()) return;

        if (e.getButton() == MouseButton.MIDDLE
                || e.getButton() == MouseButton.SECONDARY) {

            panning = true;
            panStartX = e.getX() - offX;
            panStartY = e.getY() - offY;
            return;
        }

        if (e.getButton() == MouseButton.PRIMARY) {
            safely(() -> tool.onPress(
                    this, toDocX(e.getX()), toDocY(e.getY())));

            onViewChanged.run();
        }
    }

    private void onDragged(MouseEvent e) {
        if (!facade.hasDocument()) return;

        if (panning) {
            autoFit = false;
            offX = e.getX() - panStartX;
            offY = e.getY() - panStartY;

            redraw();
            return;
        }

        if (e.isPrimaryButtonDown()) {
            safely(() -> tool.onDrag(
                    this, toDocX(e.getX()), toDocY(e.getY())));

            onViewChanged.run();
        }
    }

    private void onReleased(MouseEvent e) {
        if (e.getButton() == MouseButton.MIDDLE
                || e.getButton() == MouseButton.SECONDARY) {

            panning = false;
            return;
        }

        if (facade.hasDocument()
                && e.getButton() == MouseButton.PRIMARY) {

            safely(() -> tool.onRelease(
                    this, toDocX(e.getX()), toDocY(e.getY())));

            onViewChanged.run();
        }
    }

    private void onScroll(ScrollEvent e) {
        if (!facade.hasDocument() || e.getDeltaY() == 0) return;

        zoomBy(e.getDeltaY() > 0 ? 1.15 : 1 / 1.15);
        e.consume();
    }


    private void onResize() {
        canvas.setWidth(getWidth());
        canvas.setHeight(getHeight());

        if (autoFit) {
            applyFit();
        }

        redraw();
        onViewChanged.run();
    }


    private void safely(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            errorHandler.accept(e);
        }
    }

    private static WritableImage createChecker() {
        WritableImage image = new WritableImage(16, 16);

        Color light = Color.web("#fffdf9");
        Color dark = Color.web("#e8e0d5");

        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean isLight = (x / 8 + y / 8) % 2 == 0;

                image.getPixelWriter().setColor(
                        x, y, isLight ? light : dark);
            }
        }

        return image;
    }
}