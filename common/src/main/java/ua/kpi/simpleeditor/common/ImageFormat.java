package ua.kpi.simpleeditor.common;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public enum ImageFormat {

    JPEG("JPEG", "jpg", true, false, "jpg", "jpeg", "jpe"),
    PNG("PNG", "png", true, true, "png"),
    BMP("BMP", "bmp", true, false, "bmp"),
    TIFF("TIFF", "tiff", true, true, "tiff", "tif"),
    GIF("GIF", "gif", true, true, "gif");

    private final String displayName;
    private final String defaultExtension;
    private final boolean nativeCodec;
    private final boolean supportsAlpha;
    private final List<String> extensions;

    ImageFormat(String displayName, String defaultExtension,
                boolean nativeCodec, boolean supportsAlpha,
                String... extensions) {

        this.displayName = displayName;
        this.defaultExtension = defaultExtension;
        this.nativeCodec = nativeCodec;
        this.supportsAlpha = supportsAlpha;
        this.extensions = List.of(extensions);
    }

    public String displayName() {
        return displayName;
    }

    public String defaultExtension() {
        return defaultExtension;
    }

    public boolean isNativeCodec() {
        return nativeCodec;
    }

    public boolean supportsAlpha() {
        return supportsAlpha;
    }

    public List<String> extensions() {
        return extensions;
    }

    public String imageIoName() {
        return this == JPEG ? "jpeg" : defaultExtension;
    }

    public static Optional<ImageFormat> fromExtension(String ext) {
        if (ext == null) {
            return Optional.empty();
        }

        String e = ext.toLowerCase(Locale.ROOT).replace(".", "");

        return Arrays.stream(values())
                .filter(f -> f.extensions.contains(e))
                .findFirst();
    }

    public static Optional<ImageFormat> fromFileName(String fileName) {
        if (fileName == null) {
            return Optional.empty();
        }

        int dot = fileName.lastIndexOf('.');

        return dot < 0
                ? Optional.empty()
                : fromExtension(fileName.substring(dot + 1));
    }
}
