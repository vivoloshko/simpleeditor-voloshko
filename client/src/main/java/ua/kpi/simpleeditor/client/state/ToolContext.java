package ua.kpi.simpleeditor.client.state;

import ua.kpi.simpleeditor.client.facade.ImageEditorFacade;

public interface ToolContext {

    ImageEditorFacade facade();

    void setTool(ToolState tool);

    void redraw();

    double toScreenX(double docX);

    double toScreenY(double docY);

    double getZoom();
}
