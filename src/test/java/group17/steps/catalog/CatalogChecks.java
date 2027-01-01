package group17.steps.catalog;

import java.util.Objects;

/** Explicit expected/actual checks for the catalog scenarios. */
final class CatalogChecks {
    private CatalogChecks() {}

    static void checkEqual(Object expected, Object actual, String description) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(mismatch(description, expected, actual));
        }
    }

    static void checkCondition(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }

    static String mismatch(String description, Object expected, Object actual) {
        return description + " ==> expected: <" + expected + "> but was: <" + actual + ">";
    }
}
