package ua.clinic.io;

import java.nio.file.Path;
import java.util.Locale;

/**
 * Supported serialization formats determined from file extensions.
 */
public enum DataFormat {
    JSON,
    YAML;

    public static DataFormat fromPath(Path file) {
        if (file == null || file.getFileName() == null) {
            throw new IllegalArgumentException("File path must not be null");
        }
        String fileName = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (fileName.endsWith(".json")) {
            return JSON;
        }
        if (fileName.endsWith(".yaml") || fileName.endsWith(".yml")) {
            return YAML;
        }
        throw new IllegalArgumentException("Unsupported file extension for path: " + file);
    }
}
