package ua.clinic.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Application configuration wrapper backed by {@link Properties}.
 */
public class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);
    private static final String DEFAULT_RESOURCE_NAME = "app.properties";

    public static final String PATIENTS_FILE_KEY = "data.patients.file";
    public static final String MEDICAL_RECORDS_FILE_KEY = "data.medicalRecords.file";
    public static final String BROKEN_FILE_KEY = "data.broken.file";
    public static final String PATIENTS_SAVED_FILE_KEY = "data.patients.saved.file";
    public static final String MEDICAL_RECORDS_SAVED_FILE_KEY = "data.medicalRecords.saved.file";

    private final Properties properties;

    public AppConfig(Properties properties) {
        if (properties == null) {
            throw new IllegalArgumentException("Properties instance must not be null");
        }
        this.properties = new Properties();
        this.properties.putAll(properties);
    }

    public static AppConfig loadDefault() {
        InputStream stream = AppConfig.class.getClassLoader().getResourceAsStream(DEFAULT_RESOURCE_NAME);
        if (stream == null) {
            log.error("Configuration resource '{}' not found on classpath", DEFAULT_RESOURCE_NAME);
            throw new IllegalStateException("Configuration resource '" + DEFAULT_RESOURCE_NAME + "' not found");
        }
        Properties loaded = new Properties();
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            loaded.load(reader);
            log.info("Loaded application configuration from classpath resource '{}'", DEFAULT_RESOURCE_NAME);
            return new AppConfig(loaded);
        } catch (IOException e) {
            log.error("Failed to read configuration resource '{}': {}", DEFAULT_RESOURCE_NAME, e.getMessage());
            throw new IllegalStateException("Failed to read configuration resource '" + DEFAULT_RESOURCE_NAME + "'", e);
        }
    }

    public static AppConfig fromFile(Path propertiesFile) throws IOException {
        if (propertiesFile == null) {
            throw new IllegalArgumentException("Properties file path must not be null");
        }
        Properties loaded = new Properties();
        try (Reader reader = Files.newBufferedReader(propertiesFile, StandardCharsets.UTF_8)) {
            loaded.load(reader);
            log.info("Loaded application configuration from file '{}'", propertiesFile);
            return new AppConfig(loaded);
        }
    }

    public String getRequiredProperty(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Configuration property key must not be null or blank");
        }
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            String message = "Missing required configuration property for key '" + key + "'";
            log.error(message);
            throw new IllegalStateException(message);
        }
        return value.trim();
    }

    public Path getRequiredPath(String key) {
        return Path.of(getRequiredProperty(key));
    }
}
