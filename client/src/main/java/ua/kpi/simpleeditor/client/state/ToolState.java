package ua.kpi.simpleeditor.client.state;

import javafx.scene.Cursor;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyEvent;

public interface ToolState {

    String getName();

    String getHint();

    default Cursor getCursor() {
        return Cursor.DEFAULT;
    }

    default void onPress(ToolContext ctx, double x, double y) {
    }

    default void onDrag(ToolContext ctx, double x, double y) {
    }

    default void onRelease(ToolContext ctx, double x, double y) {
    }

    default boolean onKey(ToolContext ctx, KeyEvent e) {
        return false;
    }

    default void drawOverlay(ToolContext ctx, GraphicsContext gc) {
    }

    default boolean canApply() {
        return false;
    }

    default void apply(ToolContext ctx) {
    }
}