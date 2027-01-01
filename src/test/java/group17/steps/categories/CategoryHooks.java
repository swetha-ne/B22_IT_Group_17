package group17.steps.categories;

import io.cucumber.java.After;
import io.cucumber.java.Scenario;
import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertTrue;

public final class CategoryHooks {
    private final CategoryScenarioState state;

    public CategoryHooks(CategoryScenarioState state) {
        this.state = state;
    }

    @After(value = "@categories", order = 5)
    public void finish(Scenario scenario) {
        if (scenario.isFailed() && state.response != null) {
            scenario.attach("HTTP " + state.response.statusCode() + "\n" + state.response.asPrettyString(),
                    "text/plain", "Category API response");
        }

        List<String> failures = new ArrayList<>();
        for (var key : state.possibleUiCreations) {
            try {
                state.createdIds.addAll(state.api().exactIds(key.name(), key.parentId()));
            } catch (RuntimeException | AssertionError ex) {
                failures.add("Find created category " + key.name() + ": " + ex.getMessage());
            }
        }

        for (long plantId : state.plants.reversed()) {
            remove(() -> state.api().deletePlant(plantId), "plant " + plantId, failures);
        }
        for (long categoryId : new ArrayList<>(state.createdIds).reversed()) {
            remove(() -> state.api().delete(categoryId), "category " + categoryId, failures);
        }

        assertTrue(failures.isEmpty(), () -> "Category fixture cleanup failed: " + String.join(" | ", failures));
    }

    private static void remove(Supplier<Response> action, String fixture, List<String> failures) {
        try {
            int status = action.get().statusCode();
            if (status != 200 && status != 204 && status != 404) {
                failures.add("Delete " + fixture + " returned HTTP " + status);
            }
        } catch (RuntimeException | AssertionError ex) {
            failures.add("Delete " + fixture + ": " + ex.getMessage());
        }
    }
}
