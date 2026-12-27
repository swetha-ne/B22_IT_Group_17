package group17.config;

public final class Settings {
    private Settings() {}

    public static String baseUrl() {
        return System.getenv().getOrDefault("QA_BASE_URL", "http://localhost:8080").replaceAll("/+$", "");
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
