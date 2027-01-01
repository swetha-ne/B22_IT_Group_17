package group17.steps.plants;

import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public final class PlantApiSteps {

    private final PlantScenarioState state;

    public PlantApiSteps(PlantScenarioState state) {
        this.state = state;
    }

    @Given("the Admin is authenticated for plant API tests")
    public void adminAuthenticatedForPlantApi() {
        state.adminApi();
    }

    @And("a valid plant sub-category exists")
    public void validPlantSubCategoryExists() {
        state.subCategoryId1 = state.adminApi().ensureSubCategoryExists();
    }

    @And("the Client is authenticated for plant API tests")
    public void clientAuthenticatedForPlantApi() {
        state.clientApi();
    }

    @Given("a plant test main category exists via API")
    public void plantMainCategoryExistsViaApi() {
        String suffix = String.valueOf(System.currentTimeMillis() % 100000);
        state.mainCategoryName = "M" + suffix;
        Response resp = state.adminApi().createCategory(state.mainCategoryName, null);
        assertEquals(201, resp.statusCode(), "Failed to create main category: " + resp.asString());
        state.mainCategoryId = resp.jsonPath().getLong("data.id");
        state.createdCategoryIds.add(state.mainCategoryId);
    }

    @Given("a plant test main category with two sub-categories each containing a plant exists")
    public void mainCategoryWithTwoSubCategoriesAndPlants() {
        long ts = System.currentTimeMillis() % 10000;
        state.mainCategoryName = "Out" + ts;
        Response mainResp = state.adminApi().createCategory(state.mainCategoryName, null);
        assertEquals(201, mainResp.statusCode(), "Failed to create main category: " + mainResp.asString());
        state.mainCategoryId = mainResp.jsonPath().getLong("data.id");
        state.createdCategoryIds.add(state.mainCategoryId);

        state.subCategoryName1 = "Hrb" + ts;
        Response sub1 = state.adminApi().createCategory(state.subCategoryName1, state.mainCategoryId);
        assertEquals(201, sub1.statusCode(), "Failed to create sub1: " + sub1.asString());
        state.subCategoryId1 = sub1.jsonPath().getLong("data.id");
        state.createdCategoryIds.add(state.subCategoryId1);

        state.subCategoryName2 = "Cac" + ts;
        Response sub2 = state.adminApi().createCategory(state.subCategoryName2, state.mainCategoryId);
        assertEquals(201, sub2.statusCode(), "Failed to create sub2: " + sub2.asString());
        state.subCategoryId2 = sub2.jsonPath().getLong("data.id");
        state.createdCategoryIds.add(state.subCategoryId2);

        state.secondPlantName = "Zebra Cactus " + ts;
        Response p2 = state.adminApi().createPlant(state.secondPlantName, state.subCategoryId2, 30.00, 8);
        assertEquals(201, p2.statusCode(), "Failed to create plant 2: " + p2.asString());
        state.createdPlantIds.add(p2.jsonPath().getLong("data.id"));

        state.currentPlantName = "Aloe Herb " + ts;
        Response p1 = state.adminApi().createPlant(state.currentPlantName, state.subCategoryId1, 20.00, 12);
        assertEquals(201, p1.statusCode(), "Failed to create plant 1: " + p1.asString());
        state.createdPlantIds.add(p1.jsonPath().getLong("data.id"));
    }

    @And("an existing test plant is created via API with price {double} and quantity {int}")
    public void existingTestPlantCreatedViaApi(double price, int quantity) {
        String name = "AutoPlant " + (System.currentTimeMillis() % 100000);
        Response resp = state.adminApi().createPlant(name, state.subCategoryId1, price, quantity);
        assertEquals(201, resp.statusCode(), "Precondition plant creation failed: " + resp.asString());
        state.currentPlantId = resp.jsonPath().getLong("data.id");
        state.currentPlantName = name;
        state.createdPlantIds.add(state.currentPlantId);
    }

    @And("a sale record exists for that test plant via API")
    public void saleRecordExistsForTestPlantViaApi() {
        Response saleResp = state.adminApi().createAdminSale(state.currentPlantId, 1);
        assertEquals(201, saleResp.statusCode(), "Precondition sale creation failed: " + saleResp.asString());
        state.createdSaleIds.add(saleResp.jsonPath().getLong("data.id"));
    }

    @When("the Admin sends GET \\/api\\/admin\\/plants filtered by that main category ID")
    public void adminGetsPlantsByMainCategory() {
        state.lastResponse = state.adminApi().getPlantsByCategory(state.mainCategoryId);
    }

    @When("the Admin sends GET \\/api\\/admin\\/plants\\/{long}")
    public void adminGetsPlantByLiteralId(long plantId) {
        state.lastResponse = state.adminApi().getPlantById(plantId);
    }

    @When("the Client sends POST \\/api\\/admin\\/plants with valid plant details")
    public void clientSendsPostPlant() {
        String name = "ClientPlant " + (System.currentTimeMillis() % 100000);
        state.lastResponse = state.clientApi().createPlant(name, state.subCategoryId1, 21.50, 6);
        trackCreatedPlantIfSuccessful();
    }

    @When("the Admin sends POST \\/api\\/admin\\/plants with an empty JSON body")
    public void adminSendsEmptyPostPlant() {
        state.lastResponse = state.adminApi().createPlantRaw("{}");
    }

    @When("the Admin sends POST \\/api\\/admin\\/plants with name {string}, price {double}, and quantity {int}")
    public void adminSendsPostPlantWithSpecificName(String name, double price, int quantity) {
        state.lastResponse = state.adminApi().createPlant(name, state.subCategoryId1, price, quantity);
        trackCreatedPlantIfSuccessful();
    }

    @When("the Admin sends POST \\/api\\/admin\\/plants using the main category ID")
    public void adminSendsPostPlantUsingMainCategory() {
        String name = "MainCatPlant " + (System.currentTimeMillis() % 100000);
        state.lastResponse = state.adminApi().createPlant(name, state.mainCategoryId, 26.00, 7);
        trackCreatedPlantIfSuccessful();
    }

    @When("the Admin sends POST \\/api\\/admin\\/plants with a unique plant name, price {double}, and decimal quantity {double}")
    public void adminSendsPostPlantWithDecimalQty(double price, double decimalQty) {
        String name = "DecQty " + (System.currentTimeMillis() % 100000);
        state.lastResponse = state.adminApi().createPlant(name, state.subCategoryId1, price, decimalQty);
        trackCreatedPlantIfSuccessful();
    }

    @When("the Admin sends POST \\/api\\/admin\\/plants with a unique plant name, price {double}, and quantity {int}")
    public void adminSendsPostPlantWithDoublePrice(double price, int quantity) {
        String name = "ApiPlant " + (System.currentTimeMillis() % 100000);
        state.currentPlantName = name;
        state.lastResponse = state.adminApi().createPlant(name, state.subCategoryId1, price, quantity);
        trackCreatedPlantIfSuccessful();
    }

    @When("the Admin sends POST \\/api\\/admin\\/plants with a unique plant name, raw price {string}, and quantity {int}")
    public void adminSendsPostPlantWithRawPrice(String rawPrice, int quantity) {
        String name = "DecPlant " + (System.currentTimeMillis() % 100000);
        String rawJson = String.format(
                "{\"name\":\"%s\",\"categoryId\":%d,\"price\":%s,\"quantity\":%d}",
                name, state.subCategoryId1, rawPrice, quantity
        );
        state.lastResponse = state.adminApi().createPlantRaw(rawJson);
        trackCreatedPlantIfSuccessful();
    }

    @When("the Admin sends POST \\/api\\/admin\\/plants with the existing plant name in uppercase")
    public void adminSendsPostPlantUppercaseDuplicate() {
        state.lastResponse = state.adminApi().createPlant(
                state.currentPlantName.toUpperCase(), state.subCategoryId1, 30.25, 4
        );
        trackCreatedPlantIfSuccessful();
    }

    @When("the Admin sends PUT \\/api\\/admin\\/plants\\/\\{id} with updated price {double}")
    public void adminSendsPutPlantWithPrice(double updatedPrice) {
        state.lastResponse = state.adminApi().updatePlant(
                state.currentPlantId, state.currentPlantName, state.subCategoryId1, updatedPrice, 14
        );
    }

    @When("the Admin sends DELETE \\/api\\/admin\\/plants\\/\\{id}")
    public void adminDeletesCurrentPlant() {
        state.lastResponse = state.adminApi().deletePlant(state.currentPlantId);
    }

    @Then("the plant API should reject with status {int} and field error {string} with message {string}")
    public void plantApiShouldRejectWithStatusAndFieldError(int expectedStatus, String field, String expectedMessage) {
        assertEquals(expectedStatus, state.lastResponse.statusCode(),
                "Unexpected HTTP status. Body: " + state.lastResponse.asString());
        assertFalse(state.lastResponse.jsonPath().getBoolean("success"),
                "Expected success=false. Body: " + state.lastResponse.asString());
        assertEquals(expectedMessage, state.lastResponse.jsonPath().getString("errors." + field),
                "Unexpected error for '" + field + "'. Body: " + state.lastResponse.asString());
    }

    @Then("the plant API response status should be {int}")
    public void plantApiResponseStatusShouldBe(int expectedStatus) {
        assertEquals(expectedStatus, state.lastResponse.statusCode(),
                "Unexpected HTTP status. Body: " + state.lastResponse.asString());
    }

    @And("the plant API response should have success true and message {string}")
    public void plantApiResponseSuccessTrueAndMessage(String expectedMessage) {
        assertTrue(state.lastResponse.jsonPath().getBoolean("success"),
                "Expected success=true. Body: " + state.lastResponse.asString());
        assertEquals(expectedMessage, state.lastResponse.jsonPath().getString("message"),
                "Unexpected message. Body: " + state.lastResponse.asString());
    }

    @And("the plant API response should have success false and message {string}")
    public void plantApiResponseSuccessFalseAndMessage(String expectedMessage) {
        assertFalse(state.lastResponse.jsonPath().getBoolean("success"),
                "Expected success=false. Body: " + state.lastResponse.asString());
        assertEquals(expectedMessage, state.lastResponse.jsonPath().getString("message"),
                "Unexpected message. Body: " + state.lastResponse.asString());
    }

    @And("the plant API response should not contain a data field")
    public void plantApiResponseShouldNotContainDataField() {
        assertNull(state.lastResponse.jsonPath().get("data"),
                "Expected no data field. Body: " + state.lastResponse.asString());
    }

    @And("the returned plants should include both sub-category plants sorted by name ascending")
    public void returnedPlantsShouldIncludeBothSorted() {
        List<String> names = state.lastResponse.jsonPath().getList("data.content.name");
        assertNotNull(names, "Expected data.content list: " + state.lastResponse.asString());
        assertEquals(List.of(state.currentPlantName, state.secondPlantName), names,
                "Expected both sub-category plants sorted ascending: " + names);
    }

    @And("the plant API response should have field error {string} with message {string}")
    public void plantApiResponseShouldHaveFieldError(String field, String expectedMessage) {
        assertFalse(state.lastResponse.jsonPath().getBoolean("success"),
                "Expected success=false. Body: " + state.lastResponse.asString());
        assertEquals(expectedMessage, state.lastResponse.jsonPath().getString("errors." + field),
                "Unexpected error for '" + field + "'. Body: " + state.lastResponse.asString());
    }

    @And("the plant API response should have only field error {string} with message {string}")
    public void plantApiResponseShouldHaveOnlyFieldError(String field, String expectedMessage) {
        Map<String, Object> errors = state.lastResponse.jsonPath().getMap("errors");
        assertNotNull(errors, "Expected errors map. Body: " + state.lastResponse.asString());
        assertEquals(1, errors.size(), "Expected only 1 field error, got: " + errors);
        assertEquals(expectedMessage, errors.get(field), "Unexpected error for '" + field + "': " + errors);
    }

    @And("the raw plant JSON response should contain {string} formatted as {string}")
    public void rawPlantJsonResponseShouldContainFormattedPrice(String field, String expectedValue) {
        String rawBody = state.lastResponse.getBody().asString();
        Pattern exactDecimalPattern = Pattern.compile(
                "\"" + Pattern.quote(field) + "\"\\s*:\\s*" + Pattern.quote(expectedValue) + "(?=[,}\\s])"
        );
        assertTrue(exactDecimalPattern.matcher(rawBody).find(),
                "Expected raw JSON field \"" + field + "\" formatted as " + expectedValue + ", got: " + rawBody);
    }

    @And("the created plant response should have price {double}, quantity {int}, and lowStock {word}")
    public void createdPlantResponseShouldMatch(double expectedPrice, int expectedQty, String expectedLowStock) {
        assertNotNull(state.lastResponse.jsonPath().getLong("data.id"));
        assertEquals(state.currentPlantName, state.lastResponse.jsonPath().getString("data.name"));
        assertEquals(expectedPrice, state.lastResponse.jsonPath().getDouble("data.price"), 0.001);
        assertEquals(expectedQty, state.lastResponse.jsonPath().getInt("data.quantity"));
        assertEquals(Boolean.parseBoolean(expectedLowStock), state.lastResponse.jsonPath().getBoolean("data.lowStock"));
    }

    @And("the updated plant response should have price {double}")
    public void updatedPlantResponseShouldHavePrice(double expectedPrice) {
        assertEquals(state.currentPlantId.longValue(), state.lastResponse.jsonPath().getLong("data.id"));
        assertEquals(expectedPrice, state.lastResponse.jsonPath().getDouble("data.price"), 0.001);
    }

    @And("sending GET \\/api\\/admin\\/plants\\/\\{id} should still return {int}")
    public void followUpGetShouldReturn(int expectedStatus) {
        Response followUp = state.adminApi().getPlantById(state.currentPlantId);
        assertEquals(expectedStatus, followUp.statusCode(), "Follow-up GET failed: " + followUp.asString());
    }

    private void trackCreatedPlantIfSuccessful() {
        if (state.lastResponse != null && state.lastResponse.statusCode() == 201) {
            Long id = state.lastResponse.jsonPath().getLong("data.id");
            if (id != null) {
                state.createdPlantIds.add(id);
            }
        }
    }
}
