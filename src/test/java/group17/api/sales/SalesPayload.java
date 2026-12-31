package group17.api.sales;

import com.fasterxml.jackson.databind.ObjectMapper;
import group17.utils.TestDataUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

/** Builds request bodies from the JSON files in data/sales by filling in their {{placeholders}}. */
final class SalesPayload {
    private static final ObjectMapper JSON = new ObjectMapper();

    private SalesPayload() {}

    static String from(String file, Map<String, ?> values) {
        try {
            String body = TestDataUtils.read("sales/" + file);
            for (var entry : values.entrySet()) {
                // The quotes are replaced too, so a number is sent as a number and not as text.
                body = body.replace("\"{{" + entry.getKey() + "}}\"", JSON.writeValueAsString(entry.getValue()));
            }
            if (body.contains("{{")) throw new IllegalStateException("Unfilled placeholder in " + file + ": " + body);
            return body;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
