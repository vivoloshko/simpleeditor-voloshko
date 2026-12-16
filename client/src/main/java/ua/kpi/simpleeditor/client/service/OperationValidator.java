package ua.kpi.simpleeditor.client.service;

import ua.kpi.simpleeditor.common.ImageFormat;

import java.awt.Rectangle;
import java.io.File;

public class OperationValidator {

    public static final int MAX_SIDE = 8192;
    public static final long MAX_PIXELS = 25_000_000L;


    public void validateAngle(double degrees) {

        if (!Double.isFinite(degrees)) {
            throw new ValidationException(
                    "Кут повороту має бути числом."
            );
        }

        if (degrees < -360 || degrees > 360) {
            throw new ValidationException(
                    "Кут повороту має бути від -360° до 360°."
            );
        }
    }


    public void validateSize(int width, int height) {

        if (width < 1 || height < 1) {
            throw new ValidationException(
                    "Ширина та висота мають бути не менше 1 px."
            );
        }

        if (width > MAX_SIDE || height > MAX_SIDE) {
            throw new ValidationException(
                    "Максимальний розмір сторони — "
                            + MAX_SIDE + " px."
            );
        }

        if ((long) width * height > MAX_PIXELS) {
            throw new ValidationException(
                    "Зображення завелике: максимум "
                            + MAX_PIXELS / 1_000_000 + " Мп."
            );
        }
    }


    public void validateCropArea(Rectangle area,
                                 int canvasW, int canvasH) {

        if (area == null || area.width < 1 || area.height < 1) {
            throw new ValidationException(
                    "Виділіть область кадрування."
            );
        }

        Rectangle canvas = new Rectangle(
                0, 0, canvasW, canvasH
        );

        if (!canvas.intersects(area)) {
            throw new ValidationException(
                    "Область кадрування поза межами зображення."
            );
        }
    }


    public ImageFormat validateFileForOpen(File file) {

        if (file == null || !file.isFile()) {
            throw new ValidationException(
                    "Файл не знайдено."
            );
        }

        if (!file.canRead()) {
            throw new ValidationException(
                    "Немає доступу до читання файлу."
            );
        }

        return requireSupportedFormat(file.getName());
    }


    public ImageFormat requireSupportedFormat(String fileName) {

        return ImageFormat.fromFileName(fileName)
                .orElseThrow(() -> new ValidationException(
                        "Непідтримуваний формат. "
                                + "Доступні: JPEG, PNG, BMP, TIFF, GIF."
                ));
    }


    public float validateOpacity(double value) {

        if (!Double.isFinite(value) || value < 0 || value > 1) {
            throw new ValidationException(
                    "Прозорість має бути від 0 до 100%."
            );
        }

        return (float) value;
    }
}
