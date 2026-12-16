package ua.kpi.simpleeditor.client.service;

import ua.kpi.simpleeditor.common.ImageFormat;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

public class FileManager {

    private final OperationValidator validator;

    public FileManager(OperationValidator validator) {
        this.validator = validator;
    }

    public List<ImageFormat> getSupportedFormats() {
        return List.of(ImageFormat.values());
    }


    public BufferedImage open(File file) {

        validator.validateFileForOpen(file);

        try {
            BufferedImage image = ImageIO.read(file);

            return prepareImage(image);

        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Не вдалося відкрити файл: "
                            + file.getName(), e
            );
        }
    }


    private BufferedImage prepareImage(BufferedImage image) {

        if (image == null) {
            throw new ValidationException(
                    "Файл пошкоджений або має непідтримуваний формат."
            );
        }

        validator.validateSize(
                image.getWidth(),
                image.getHeight()
        );

        return ImageProcessor.toArgb(image);
    }


    public void save(BufferedImage image,
                     File target,
                     ImageFormat format) {

        try {
            byte[] bytes = encode(image, format);

            File directory = target.getAbsoluteFile()
                    .getParentFile();

            File tempFile = File.createTempFile(
                    ".simple-editor-", ".tmp", directory
            );

            try {
                Files.write(tempFile.toPath(), bytes);

                Files.move(
                        tempFile.toPath(),
                        target.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                );

            } finally {
                Files.deleteIfExists(tempFile.toPath());
            }

        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Не вдалося зберегти файл: "
                            + target.getName(), e
            );
        }
    }


    public byte[] encode(BufferedImage image,
                         ImageFormat format) throws IOException {

        validator.validateSize(
                image.getWidth(),
                image.getHeight()
        );

        BufferedImage result = image;

        if (format == ImageFormat.JPEG
                || format == ImageFormat.BMP) {

            result = flattenOnWhite(image);
        }

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        boolean success = ImageIO.write(
                result,
                format.imageIoName(),
                output
        );

        if (!success) {
            throw new IOException(
                    "Не вдалося записати формат: "
                            + format.displayName()
            );
        }

        return output.toByteArray();
    }


    private static BufferedImage flattenOnWhite(
            BufferedImage source) {

        BufferedImage result = new BufferedImage(
                source.getWidth(),
                source.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = result.createGraphics();

        graphics.setColor(Color.WHITE);

        graphics.fillRect(
                0, 0,
                result.getWidth(),
                result.getHeight()
        );

        graphics.drawImage(source, 0, 0, null);

        graphics.dispose();

        return result;
    }
}
