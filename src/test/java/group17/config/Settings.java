package group17.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Properties;

public final class Settings {
    private static final Properties DEFAULTS = new Properties();

    static {
        try (var file = Settings.class.getResourceAsStream("/config.properties")) {
            if (file == null) throw new IllegalStateException("Missing config.properties");
            DEFAULTS.load(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Settings() {}

    public static String value(String key) {
        String env = "QA_" + key.replace('.', '_').toUpperCase(java.util.Locale.ROOT);
        return System.getProperty(key, System.getenv().getOrDefault(env, DEFAULTS.getProperty(key)));
    }

    public static String baseUrl() {
        return value("base.url").replaceAll("/+$", "");
    }

    public static String credential(String role, String field) {
        String key = "QA_" + role.toUpperCase(java.util.Locale.ROOT) + "_" + field;
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Set the environment variable " + key);
        }
        return value;
    }
}
