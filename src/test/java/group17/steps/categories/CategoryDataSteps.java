package group17.steps.categories;

import io.cucumber.java.en.Given;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static group17.utils.CategoryChecks.checkStatus;
import static group17.utils.CategoryChecks.expectEqual;

public final class CategoryDataSteps {
    private final CategoryScenarioState state;

    public CategoryDataSteps(CategoryScenarioState state) {
        this.state = state;
    }

    @Given("the category list is empty")
    public void emptyCategoryList() {
        expectEqual(0L, state.api().count(), "Use an isolated category test database without existing categories");
    }

    @Given("these main categories exist in order: {string}")
    public void createMainCategories(String names) {
        for (String name : names(names)) {
            createCategory(name, null);
        }
    }

    @Given("the category {string} exists under {string}")
    public void createChild(String name, String parent) {
        createCategory(name, state.id(parent));
    }

    @Given("no category named {string} exists at the main level")
    public void assertAbsentAtMainLevel(String name) {
        assertAbsent(name, null);
    }

    @Given("no category named {string} exists under {string}")
    public void assertAbsentUnderParent(String name, String parent) {
        assertAbsent(name, state.id(parent));
    }

    @Given("a plant named {string} costing {bigdecimal} with quantity {int} exists in category {string}")
    public void createPlant(String name, BigDecimal price, int quantity, String category) {
        var result = state.api().createPlant(name, price, quantity, state.id(category));
        checkStatus(result, 201);
        state.plants.add(result.jsonPath().getLong("data.id"));
    }

    private void createCategory(String name, Long parentId) {
        assertAbsent(name, parentId);
        var result = state.api().create(name, parentId);
        checkStatus(result, 201);
        state.recordCreated(result);
        state.categoryIds.put(name, result.jsonPath().getLong("data.id"));
    }

    private void assertAbsent(String name, Long parentId) {
        if (!state.api().exactIds(name, parentId).isEmpty()) {
            throw new AssertionError("Category fixture already exists: " + name + ". Use an isolated test database.");
        }
    }

    static List<String> names(String list) {
        return Arrays.stream(list.split(",")).map(String::trim).toList();
    }
}
