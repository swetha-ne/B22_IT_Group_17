package group17.utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class TestDataUtils {
    private TestDataUtils() {}

    public static String read(String relativePath) throws IOException {
        try (var stream = TestDataUtils.class.getResourceAsStream("/data/" + relativePath)) {
            if (stream == null) throw new IOException("Missing test data: " + relativePath);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
