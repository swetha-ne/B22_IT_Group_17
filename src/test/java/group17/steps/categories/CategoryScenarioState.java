package group17.steps.categories;

import group17.api.categories.CategoryApi;
import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CategoryScenarioState {
    record CategoryKey(String name, Long parentId) {}

    private CategoryApi api;
    final Map<String, Long> categoryIds = new LinkedHashMap<>();
    final Set<Long> createdIds = new LinkedHashSet<>();
    final List<Long> plants = new ArrayList<>();
    final Set<CategoryKey> possibleUiCreations = new LinkedHashSet<>();
    Response response;
    Long initialCount;

    CategoryApi api() {
        if (api == null) {
            api = new CategoryApi();
        }
        return api;
    }

    long id(String name) {
        Long id = categoryIds.get(name);
        if (id == null) {
            throw new AssertionError("Missing category fixture: " + name);
        }
        return id;
    }

    void recordCreated(Response result) {
        if (result.statusCode() == 201) {
            createdIds.add(result.jsonPath().getLong("data.id"));
        }
    }
}
