package group17.steps.categories;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public final class CategoryApiSteps {
    private final CategoryScenarioState state;

    public CategoryApiSteps(CategoryScenarioState state) {
        this.state = state;
    }

    @Given("the Admin records the category count")
    public void recordCount() {
        state.initialCount = state.api().count();
    }

    @When("the Admin requests the default category list")
    public void list() {
        state.response = state.api().list(Map.of());
    }

    @When("the Admin searches the category API for {string}")
    public void search(String text) {
        state.response = state.api().list(Map.of("search", text));
    }

    @When("the Admin filters the category API by {string}")
    public void filter(String parent) {
        state.response = state.api().list(Map.of("parentId", state.id(parent)));
    }

    @When("the Admin requests category API page {int}")
    public void page(int number) {
        state.response = state.api().list(Map.of("page", number));
    }

    @When("the Admin submits the main category name {string}")
    public void createMain(String name) {
        create(name, null);
    }

    @When("the Admin submits category name {string} under {string}")
    public void createChild(String name, String parent) {
        create(name, state.id(parent));
    }

    @When("the Admin submits JSON number {int} as the category name")
    public void createWithNumericName(int name) {
        create(name, null);
    }

    private void create(Object name, Long parentId) {
        state.response = state.api().create(name, parentId);
        state.recordCreated(state.response);
    }

    @When("the Admin updates category {string} to {string} under {string}")
    public void updateChild(String existing, String name, String parent) {
        state.response = state.api().update(state.id(existing), name, state.id(parent));
    }

    @When("the Admin updates category {string} to main category {string}")
    public void updateMain(String existing, String name) {
        state.response = state.api().update(state.id(existing), name, null);
    }

    @When("the Admin deletes category {string} through the API")
    public void delete(String name) {
        state.response = state.api().delete(state.id(name));
    }

    @Then("the category API returns {int} with success {word} and message {string}")
    public void checkResponse(int status, String success, String message) {
        checkEnvelope(state.response, status, Boolean.parseBoolean(success), message);
    }

    @Then("the category results are exactly {string} in order")
    public void checkRows(String expected) {
        List<String> names = CategoryDataSteps.names(expected);
        assertEquals(names, state.response.jsonPath().getList("data.content.name", String.class));
        assertEquals(names.stream().map(state::id).toList(),
                state.response.jsonPath().getList("data.content.id", Long.class));
    }

    @Then("the category response has page {int}, size {int}, {long} records and {int} pages")
    public void checkPage(int page, int size, long count, int pages) {
        var json = state.response.jsonPath();
        assertAll(
                () -> assertEquals(page, json.getInt("data.page")),
                () -> assertEquals(size, json.getInt("data.size")),
                () -> assertEquals(count, json.getLong("data.totalElements")),
                () -> assertEquals(pages, json.getInt("data.totalPages")));
    }

    @Then("the category result count is {long}")
    public void resultCount(long count) {
        assertEquals(count, state.response.jsonPath().getLong("data.totalElements"));
    }

    @Then("the first category result has parent {string}")
    public void checkParent(String name) {
        var json = state.response.jsonPath();
        assertEquals(state.id(name), json.getLong("data.content[0].parentId"));
        assertEquals(name, json.getString("data.content[0].parentName"));
    }

    @Then("the category API field {string} has error {string}")
    public void fieldError(String field, String message) {
        assertEquals(message, state.response.jsonPath().getString("errors." + field));
    }

    @Then("the category API rejects the numeric name without creating a category")
    public void rejectNumericName() {
        assertAll(
                () -> checkEnvelope(state.response, 400, false, "Validation failed"),
                () -> {
                    String message = state.response.jsonPath().getString("errors.name");
                    assertNotNull(message, "Missing field error for name");
                    assertFalse(message.isBlank(), "Blank field error for name");
                },
                this::countUnchanged);
    }

    @Then("the stored category count is unchanged")
    public void countUnchanged() {
        assertEquals(state.initialCount.longValue(), state.api().count());
    }

    @Then("the created category is named {string} with no parent")
    public void checkCreated(String name) {
        long id = state.response.jsonPath().getLong("data.id");
        assertTrue(id > 0);
        checkData(state.response, id, name, null);
    }

    @Then("its saved category name is {string} with no parent")
    public void checkSavedCreation(String name) {
        checkSaved(state.response.jsonPath().getLong("data.id"), name, null);
    }

    @Then("the category response retains the ID of {string} with name {string} and parent {string}")
    public void checkUpdatedChild(String original, String name, String parent) {
        checkData(state.response, state.id(original), name, parent);
    }

    @Then("the category API saves {string} as the new main name of {string}")
    public void checkUpdatedMain(String name, String original) {
        checkEnvelope(state.response, 200, true, "Category updated successfully");
        long id = state.id(original);
        checkData(state.response, id, name, null);
        checkSaved(id, name, null);
    }

    @Then("category {string} is stored as {string} under {string}")
    public void checkStoredChild(String original, String name, String parent) {
        checkSaved(state.id(original), name, parent);
    }

    @Then("category {string} is stored as {string} with no parent")
    public void checkStoredMain(String original, String name) {
        checkSaved(state.id(original), name, null);
    }

    @Then("the category response omits the data field")
    public void noData() {
        assertFalse(state.response.jsonPath().getMap("").containsKey("data"));
    }

    @Then("the category API returns {int} with {string} for the old ID of {string}")
    public void checkDeleted(int status, String message, String name) {
        Response lookup = state.api().get(state.id(name));
        checkEnvelope(lookup, status, false, message);
    }

    private void checkSaved(long id, String name, String parent) {
        Response stored = state.api().get(id);
        stored.then().statusCode(200);
        checkData(stored, id, name, parent);
    }

    private void checkData(Response response, long id, String name, String parent) {
        var json = response.jsonPath();
        assertEquals(id, json.getLong("data.id"));
        assertEquals(name, json.getString("data.name"));
        if (parent == null) {
            assertNull(json.get("data.parentId"));
            assertNull(json.get("data.parentName"));
        } else {
            assertEquals(state.id(parent), json.getLong("data.parentId"));
            assertEquals(parent, json.getString("data.parentName"));
        }
    }

    private static void checkEnvelope(Response response, int status, boolean success, String message) {
        var json = response.jsonPath();
        assertAll(
                () -> assertEquals(status, response.statusCode(), response::asString),
                () -> assertEquals(success, json.get("success")),
                () -> assertEquals(message, json.getString("message")));
    }
}
