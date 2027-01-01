package group17.utils;

import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class CategoryChecks {
    private CategoryChecks() {}

    public static void expectEqual(Object expected, Object actual, String detail) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(detail + " ==> " + difference(expected, actual));
        }
    }

    public static void checkStatus(Response response, int expected) {
        int actual = response.statusCode();
        if (actual != expected) {
            throw new AssertionError(response.asString() + " ==> " + difference(expected, actual));
        }
    }

    public static void checkAll(Runnable... checks) {
        List<String> failures = new ArrayList<>();
        for (Runnable check : checks) {
            try {
                check.run();
            } catch (AssertionError failure) {
                failures.add(failure.getMessage());
            }
        }
        if (!failures.isEmpty()) {
            String label = failures.size() == 1 ? " failure" : " failures";
            throw new AssertionError("Multiple Failures (" + failures.size() + label + ")\n\t"
                    + String.join("\n\t", failures));
        }
    }

    private static String difference(Object expected, Object actual) {
        return "expected: <" + expected + "> but was: <" + actual + ">";
    }
}
