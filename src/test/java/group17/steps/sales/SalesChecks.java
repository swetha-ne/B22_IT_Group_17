package group17.steps.sales;

import com.fasterxml.jackson.databind.JsonNode;
import group17.pages.sales.SellPlantPage;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Checks that several Then steps share. */
final class SalesChecks {
    private SalesChecks() {}

    static void envelope(SalesContext context, int status, boolean success, String message) {
        assertEquals(status, context.response.statusCode(), context.response.asString());
        assertEquals(success, context.body().path("success").booleanValue());
        assertEquals(message, context.body().path("message").textValue());
    }

    // 37.5 and 37.50 are the same amount.
    static void money(BigDecimal expected, JsonNode actual) {
        assertTrue(actual.isNumber() && expected.compareTo(actual.decimalValue()) == 0,
                "Expected " + expected + " but was " + actual);
    }

    static void plantListStock(SalesContext context, SellPlantPage page, int stock) {
        assertEquals(List.of(label(context.plantName, String.valueOf(stock))), page.plantsWith(context.plantName));
    }

    /** How the Plant list shows a plant (SRS 6.5.2). */
    static String label(String plant, String stock) { return plant + " (Stock: " + stock + ")"; }
}
