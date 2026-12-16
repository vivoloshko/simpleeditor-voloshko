package ua.kpi.simpleeditor.client.state;

import javafx.scene.Cursor;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyEvent;
import javafx.scene.paint.Color;
import ua.kpi.simpleeditor.client.model.ImageDocument;

import java.awt.Rectangle;

public class CropState implements ToolState {

    private double startX;
    private double startY;

    private Rectangle area;

    @Override
    public String getName() {
        return "Кадрування";
    }

    @Override
    public String getHint() {

        if (area == null) {
            return "Виділіть область кадрування мишею";
        }

        return "Розмір: " + area.width + " × " + area.height
                + ". Enter — застосувати, Esc — скасувати";
    }

    @Override
    public Cursor getCursor() {
        return Cursor.CROSSHAIR;
    }

    @Override
    public void onPress(ToolContext ctx, double x, double y) {

        ImageDocument doc = ctx.facade().getDocument();

        if (doc == null) {
            return;
        }

        startX = clamp(x, doc.getWidth());
        startY = clamp(y, doc.getHeight());

        area = null;

        ctx.redraw();
    }

    @Override
    public void onDrag(ToolContext ctx, double x, double y) {

        ImageDocument doc = ctx.facade().getDocument();

        if (doc == null) {
            return;
        }

        double endX = clamp(x, doc.getWidth());
        double endY = clamp(y, doc.getHeight());

        int left = (int) Math.round(Math.min(startX, endX));
        int top = (int) Math.round(Math.min(startY, endY));

        int right = (int) Math.round(Math.max(startX, endX));
        int bottom = (int) Math.round(Math.max(startY, endY));

        int width = right - left;
        int height = bottom - top;

        if (width > 0 && height > 0) {

            area = new Rectangle(left, top, width, height);

        } else {

            area = null;
        }

        ctx.redraw();
    }

    @Override
    public boolean onKey(ToolContext ctx, KeyEvent e) {

        switch (e.getCode()) {

            case ENTER -> {

                if (canApply()) {
                    apply(ctx);
                }

                return true;
            }

            case ESCAPE -> {

                area = null;

                ctx.setTool(new MoveState());

                return true;
            }

            default -> {
                return false;
            }
        }
    }

    @Override
    public boolean canApply() {
        return area != null;
    }

    @Override
    public void apply(ToolContext ctx) {

        if (!canApply()) {
            return;
        }

        ctx.facade().crop(area);

        ctx.setTool(new MoveState());
    }

    @Override
    public void drawOverlay(ToolContext ctx, GraphicsContext gc) {

        if (area == null) {
            return;
        }

        ImageDocument doc = ctx.facade().getDocument();

        if (doc == null) {
            return;
        }

        double left = ctx.toScreenX(0);
        double top = ctx.toScreenY(0);

        double right = ctx.toScreenX(doc.getWidth());
        double bottom = ctx.toScreenY(doc.getHeight());

        double x = ctx.toScreenX(area.x);
        double y = ctx.toScreenY(area.y);

        double x2 = ctx.toScreenX(area.x + area.width);
        double y2 = ctx.toScreenY(area.y + area.height);

        gc.save();

        // Затемнення області поза рамкою

        gc.setFill(Color.rgb(0, 0, 0, 0.5));

        gc.fillRect(left, top, right - left, y - top);

        gc.fillRect(left, y2, right - left, bottom - y2);

        gc.fillRect(left, y, x - left, y2 - y);

        gc.fillRect(x2, y, right - x2, y2 - y);


        gc.setStroke(Color.WHITE);
        gc.setLineWidth(1);
        gc.setLineDashes(5, 3);

        gc.strokeRect(x, y, x2 - x, y2 - y);

        gc.restore();
    }

    private static double clamp(double value, int max) {

        return Math.max(0, Math.min(max, value));
    }
}