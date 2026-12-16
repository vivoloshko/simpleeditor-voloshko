package ua.kpi.simpleeditor.client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ua.kpi.simpleeditor.client.facade.ImageEditorFacade;
import ua.kpi.simpleeditor.client.ui.EditorController;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class App extends Application {

    private ExecutorService io;
    private ImageEditorFacade facade;

    @Override
    public void start(Stage stage) {
        io = Executors.newFixedThreadPool(2);

        facade = new ImageEditorFacade(io, Platform::runLater);

        EditorController controller = new EditorController(facade, stage);

        Scene scene = new Scene(controller.getRoot(), 1000, 650);

        var css = getClass().getResource(
                "/ua/kpi/simpleeditor/client/style.css");

        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(500);
        stage.setMaximized(true);
        stage.show();
    }

    ImageEditorFacade getFacade() {
        return facade;
    }

    @Override
    public void stop() {
        if (io != null) {
            io.shutdownNow();
        }
    }
}