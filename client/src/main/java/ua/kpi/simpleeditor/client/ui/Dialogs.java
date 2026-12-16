package ua.kpi.simpleeditor.client.ui;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;

import ua.kpi.simpleeditor.client.service.OperationValidator;
import ua.kpi.simpleeditor.client.service.ValidationException;

import java.util.Optional;

final class Dialogs {

    private static final OperationValidator validator =
            new OperationValidator();

    private Dialogs() {
    }


    static Optional<Double> askAngle(Window owner) {

        TextInputDialog dialog = new TextInputDialog("45");

        init(dialog, owner, "Поворот",
                "Введіть кут від -360 до 360 градусів:");

        guardOk(dialog, () -> {

            double angle = parseDouble(
                    dialog.getEditor().getText(), "Кут"
            );

            validator.validateAngle(angle);
        });

        return dialog.showAndWait()
                .map(text -> parseDouble(text, "Кут"));
    }

    static Optional<int[]> askSize(
            Window owner, String title,
            int w, int h, boolean withLock) {

        Dialog<int[]> dialog = new Dialog<>();

        init(dialog, owner, title, null);

        TextField width = new TextField(String.valueOf(w));
        TextField height = new TextField(String.valueOf(h));

        CheckBox lock = new CheckBox("Зберігати пропорції");

        lock.setSelected(withLock);
        lock.setVisible(withLock);
        lock.setManaged(withLock);

        double ratio = (double) w / h;

        width.textProperty().addListener((obs, old, value) -> {

            if (lock.isSelected()) {
                updateDimension(value, height, 1 / ratio);
            }
        });

        height.setDisable(withLock);

        lock.selectedProperty().addListener((obs, old, selected) -> {

            height.setDisable(selected);

            if (selected) {
                updateDimension(width.getText(), height, 1 / ratio);
            }
        });

        GridPane grid = createGrid();

        grid.addRow(0, new Label("Ширина, px:"), width);
        grid.addRow(1, new Label("Висота, px:"), height);
        grid.add(lock, 1, 2);

        dialog.getDialogPane().setContent(grid);

        dialog.getDialogPane().getButtonTypes()
                .addAll(ButtonType.OK, ButtonType.CANCEL);

        guardOk(dialog, () -> {

            int newWidth = parseInt(width.getText(), "Ширина");
            int newHeight = parseInt(height.getText(), "Висота");

            validator.validateSize(newWidth, newHeight);
        });

        dialog.setResultConverter(button -> {

            if (button == ButtonType.OK) {

                return new int[]{
                        parseInt(width.getText(), "Ширина"),
                        parseInt(height.getText(), "Висота")
                };
            }

            return null;
        });

        return dialog.showAndWait();
    }


    static Optional<int[]> askNewCollage(Window owner) {

        Dialog<int[]> dialog = new Dialog<>();

        init(dialog, owner, "Новий колаж",
                "Вкажіть розміри полотна");

        TextField width = new TextField("1920");
        TextField height = new TextField("1080");

        CheckBox white = new CheckBox("Білий фон");

        white.setSelected(true);

        GridPane grid = createGrid();

        grid.addRow(0, new Label("Ширина, px:"), width);
        grid.addRow(1, new Label("Висота, px:"), height);
        grid.add(white, 1, 2);

        dialog.getDialogPane().setContent(grid);

        dialog.getDialogPane().getButtonTypes()
                .addAll(ButtonType.OK, ButtonType.CANCEL);

        guardOk(dialog, () -> {

            int w = parseInt(width.getText(), "Ширина");
            int h = parseInt(height.getText(), "Висота");

            validator.validateSize(w, h);
        });

        dialog.setResultConverter(button -> {

            if (button == ButtonType.OK) {

                return new int[]{
                        parseInt(width.getText(), "Ширина"),
                        parseInt(height.getText(), "Висота"),
                        white.isSelected() ? 1 : 0
                };
            }

            return null;
        });

        return dialog.showAndWait();
    }

    static Optional<String> askText(
            Window owner, String title,
            String prompt, String initial) {

        TextInputDialog dialog = new TextInputDialog(initial);

        init(dialog, owner, title, prompt);

        return dialog.showAndWait()
                .map(String::trim)
                .filter(text -> !text.isEmpty());
    }


    static boolean confirm(Window owner, String message) {

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION,
                message,
                ButtonType.OK,
                ButtonType.CANCEL
        );

        init(alert, owner, "Підтвердження", null);

        return alert.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .isPresent();
    }


    static void error(Window owner, Throwable error) {

        String message = error.getMessage();

        if (message == null || message.isBlank()) {
            message = error.getClass().getSimpleName();
        }

        if (error instanceof ValidationException) {

            warning(owner, message);

        } else {

            Alert alert = new Alert(Alert.AlertType.ERROR);

            init(alert, owner, "Помилка", null);

            alert.setContentText(message);

            alert.showAndWait();
        }
    }


    static void warning(Window owner, String message) {

        Alert alert = new Alert(Alert.AlertType.WARNING);

        init(alert, owner, "Попередження", null);

        alert.setContentText(message);

        alert.showAndWait();
    }

    private static void guardOk(
            Dialog<?> dialog, Runnable validate) {

        Button ok = (Button) dialog.getDialogPane()
                .lookupButton(ButtonType.OK);

        ok.addEventFilter(ActionEvent.ACTION, event -> {

            try {

                validate.run();

            } catch (ValidationException ex) {

                event.consume();

                error(dialog.getDialogPane().getScene().getWindow(), ex);
            }
        });
    }


    private static void init(
            Dialog<?> dialog, Window owner,
            String title, String header) {

        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.setHeaderText(header);
    }


    private static GridPane createGrid() {

        GridPane grid = new GridPane();

        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        return grid;
    }


    private static void updateDimension(
            String value, TextField target, double scale) {

        try {

            int number = Integer.parseInt(value.trim());

            if (number > 0) {

                long result = Math.max(
                        1, Math.round(number * scale)
                );

                target.setText(String.valueOf(result));

            } else {

                target.clear();
            }

        } catch (NumberFormatException ex) {

            target.clear();
        }
    }


    private static int parseInt(String text, String field) {

        try {

            return Integer.parseInt(text.trim());

        } catch (NumberFormatException ex) {

            throw new ValidationException(
                    field + ": введіть ціле число."
            );
        }
    }


    private static double parseDouble(String text, String field) {

        try {

            return Double.parseDouble(
                    text.trim().replace(',', '.')
            );

        } catch (NumberFormatException ex) {

            throw new ValidationException(
                    field + ": введіть число."
            );
        }
    }
}