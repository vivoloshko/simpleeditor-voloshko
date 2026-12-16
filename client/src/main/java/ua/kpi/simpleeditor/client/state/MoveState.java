package ua.kpi.simpleeditor.client.state;

import javafx.scene.Cursor;
import javafx.scene.input.KeyEvent;
import ua.kpi.simpleeditor.client.facade.ImageEditorFacade;
import ua.kpi.simpleeditor.client.model.LayerComponent;

public class MoveState implements ToolState {

    private boolean dragging;

    private double startX;
    private double startY;

    private int appliedX;
    private int appliedY;

    @Override
    public String getName() {
        return "Переміщення";
    }

    @Override
    public String getHint() {
        return "Виберіть шар та перетягніть його мишею";
    }

    @Override
    public Cursor getCursor() {
        return Cursor.MOVE;
    }

    @Override
    public void onPress(ToolContext ctx, double x, double y) {

        ImageEditorFacade facade = ctx.facade();

        LayerComponent layer = facade.hitTest(
                (int) Math.floor(x),
                (int) Math.floor(y)
        );

        facade.select(layer);

        dragging = layer != null;

        if (dragging) {

            startX = x;
            startY = y;

            appliedX = 0;
            appliedY = 0;

            facade.beginInteractiveChange();
        }
    }

    @Override
    public void onDrag(ToolContext ctx, double x, double y) {

        if (!dragging) {
            return;
        }

        int dx = (int) Math.round(x - startX);
        int dy = (int) Math.round(y - startY);

        ctx.facade().moveSelectedBy(
                dx - appliedX,
                dy - appliedY
        );

        appliedX = dx;
        appliedY = dy;
    }

    @Override
    public void onRelease(ToolContext ctx, double x, double y) {

        if (dragging) {
            ctx.facade().endInteractiveChange();
        }

        dragging = false;
    }

    @Override
    public boolean onKey(ToolContext ctx, KeyEvent e) {

        ImageEditorFacade facade = ctx.facade();

        if (facade.getSelection() == null) {
            return false;
        }

        int step = e.isShiftDown() ? 10 : 1;

        switch (e.getCode()) {

            case LEFT -> facade.moveSelectedBy(-step, 0);

            case RIGHT -> facade.moveSelectedBy(step, 0);

            case UP -> facade.moveSelectedBy(0, -step);

            case DOWN -> facade.moveSelectedBy(0, step);

            default -> {
                return false;
            }
        }

        return true;
    }
}