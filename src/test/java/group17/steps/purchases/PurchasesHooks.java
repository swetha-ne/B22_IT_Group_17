package group17.steps.purchases;

import io.cucumber.java.After;
import io.cucumber.java.Scenario;
import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertTrue;

public final class PurchasesHooks {
    private final PurchasesScenarioState state;

    public PurchasesHooks(PurchasesScenarioState state) {
        this.state = state;
    }

    @After(value = "@purchases", order = 5)
    public void cleanupPurchasesFixtures(Scenario scenario) {
        if (scenario.isFailed() && state.response != null) {
            scenario.attach("HTTP " + state.response.statusCode() + "\n" + state.response.asPrettyString(),
                    "text/plain", "Purchases API response");
        }

        List<String> failures = new ArrayList<>();

        // Discover any sales created for our test plants (including via UI or concurrent calls).
        if (!state.createdPlantIds.isEmpty()) {
            try {
                Set<Long> plantIdSet = Set.copyOf(state.createdPlantIds);
                for (Map<String, Object> sale : state.admin().allSales()) {
                    long plantId = ((Number) sale.get("plantId")).longValue();
                    if (plantIdSet.contains(plantId)) {
                        state.createdSaleIds.add(((Number) sale.get("id")).longValue());
                    }
                }
            } catch (RuntimeException | AssertionError ex) {
                failures.add("List sales for cleanup: " + ex.getMessage());
            }
        }

        for (long saleId : new ArrayList<>(state.createdSaleIds).reversed()) {
            remove(() -> state.admin().deleteSale(saleId), "sale " + saleId, failures);
        }
        for (long plantId : state.createdPlantIds.reversed()) {
            remove(() -> state.admin().deletePlant(plantId), "plant " + plantId, failures);
        }
        for (long categoryId : state.createdCategoryIds.reversed()) {
            remove(() -> state.admin().deleteCategory(categoryId), "category " + categoryId, failures);
        }

        assertTrue(failures.isEmpty(), () -> "Purchases fixture cleanup failed: " + String.join(" | ", failures));
    }

    private static void remove(Supplier<Response> action, String label, List<String> failures) {
        try {
            int status = action.get().statusCode();
            if (status != 200 && status != 204 && status != 404) {
                failures.add("Delete " + label + " returned HTTP " + status);
            }
        } catch (RuntimeException | AssertionError ex) {
            failures.add("Delete " + label + ": " + ex.getMessage());
        }
    }
}
