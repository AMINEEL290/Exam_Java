package ma.reservation.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class AppConfig {
    private static final String CONFIG_PATH_PROPERTY = "reservation.config";
    private static final Properties VALUES = load();

    private AppConfig() {
    }

    public static String get(String key, String fallback) {
        String override = System.getProperty(key);
        if (override != null) {
            return override;
        }
        return VALUES.getProperty(key, fallback);
    }

    public static String require(String key) {
        String value = get(key, null);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "La propriété '" + key + "' doit être définie dans config.properties.");
        }
        return value;
    }

    private static Properties load() {
        String configuredPath = System.getProperty(CONFIG_PATH_PROPERTY, "config.properties");
        Path file = Path.of(configuredPath);
        Properties properties = new Properties();
        if (!Files.exists(file)) {
            return properties;
        }
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
            return properties;
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(
                    "Impossible de lire " + file.toAbsolutePath() + ": " + ex.getMessage());
        }
    }
}
