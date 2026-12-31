package group17.steps.plants;

import group17.config.Settings;
import group17.context.TestContext;
import group17.pages.plants.AdminPlantFormPage;
import group17.pages.plants.AdminPlantListPage;
import group17.pages.plants.AdminPlantLoginPage;
import group17.pages.plants.PlantCatalogGuestPage;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public final class PlantUiSteps {

    private final TestContext context;
    private final PlantScenarioState state;
    private AdminPlantListPage plantListPage;
    private AdminPlantFormPage plantFormPage;
    private PlantCatalogGuestPage clientCatalogPage;
    private String uniqueSearchToken;

    public PlantUiSteps(TestContext context, PlantScenarioState state) {
        this.context = context;
        this.state = state;
    }

    private void ensureSubCategory() {
        if (state.subCategoryId1 == null) {
            state.subCategoryId1 = state.adminApi().ensureSubCategoryExists();
        }
    }

    @Given("a seeded test plant exists with price {double} and quantity {int}")
    public void seededTestPlantExists(double price, int quantity) {
        ensureSubCategory();
        String name = "UiPlant " + (System.currentTimeMillis() % 100000);
        Response resp = state.adminApi().createPlant(name, state.subCategoryId1, price, quantity);
        assertEquals(201, resp.statusCode(), "Failed to seed plant: " + resp.asString());
        state.currentPlantId = resp.jsonPath().getLong("data.id");
        state.currentPlantName = name;
        state.createdPlantIds.add(state.currentPlantId);
    }

    @Given("a seeded test plant with a sale record exists")
    public void seededTestPlantWithSaleRecordExists() {
        seededTestPlantExists(45.00, 14);
        Response sale = state.adminApi().createAdminSale(state.currentPlantId, 1);
        assertEquals(201, sale.statusCode(), "Failed to seed sale: " + sale.asString());
        state.createdSaleIds.add(sale.jsonPath().getLong("data.id"));
    }

    @Given("at least {int} plants exist in the plant list")
    public void atLeastNPlantsExistInPlantList(int minPlants) {
        ensureSubCategory();
        int existing = state.adminApi().getTotalPlantCount();
        long seed = System.currentTimeMillis() % 10000;

        for (int i = existing + 1; i <= minPlants; i++) {
            String name = "PagePlant " + seed + "-" + i;
            Response resp = state.adminApi().createPlant(name, state.subCategoryId1, 15.00, 10);
            assertEquals(201, resp.statusCode(), "Failed to seed plant: " + resp.asString());
            state.createdPlantIds.add(resp.jsonPath().getLong("data.id"));
        }
        state.totalPlantsBeforeUiCheck = state.adminApi().getTotalPlantCount();
        assertTrue(state.totalPlantsBeforeUiCheck >= minPlants);
    }

    @Given("three test plants exist with quantities {int}, {int}, and {int}")
    public void threeTestPlantsExistWithQuantities(int q1, int q2, int q3) {
        ensureSubCategory();
        long ts = System.currentTimeMillis() % 100000;
        state.currentPlantName = createTrackedPlant("BadgeQ0 " + ts, 30.00, q1);
        state.secondPlantName = createTrackedPlant("BadgeQ2 " + ts, 19.50, q2);
        state.thirdPlantName = createTrackedPlant("BadgeQ5 " + ts, 15.00, q3);
    }

    @Given("two matching {string} plants and one non-matching {string} plant exist for search")
    public void twoMatchingAndOneNonMatchingExist(String matchWord, String nonMatchWord) {
        ensureSubCategory();
        long ts = System.currentTimeMillis() % 10000;
        uniqueSearchToken = matchWord.toLowerCase() + ts;
        state.currentPlantName = createTrackedPlant(matchWord + ts + " Classic", 12.50, 10);
        state.secondPlantName = createTrackedPlant("Pepper" + matchWord + ts + " Pot", 14.00, 7);
        state.thirdPlantName = createTrackedPlant(nonMatchWord + " Gold " + ts, 28.50, 8);
    }

    @Given("a plant test main category with two sub-categories exists via API")
    public void mainCategoryWithTwoSubCategoriesExists() {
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
    }

    @Given("a valid plant sub-category with known name exists via API")
    public void validPlantSubCategoryWithKnownNameExists() {
        Response subResp = state.adminApi().getSubCategories();
        subResp.then().statusCode(200);
        List<Integer> ids = subResp.jsonPath().getList("data.id");
        List<String> names = subResp.jsonPath().getList("data.name");
        if (ids != null && !ids.isEmpty()) {
            state.subCategoryId1 = ids.get(0).longValue();
            state.subCategoryName1 = names.get(0);
            return;
        }
        mainCategoryWithTwoSubCategoriesExists();
    }

    @And("the Admin is logged in for plant UI tests")
    public void adminIsLoggedInForPlantUi() {
        new AdminPlantLoginPage(context.driver()).signIn(
                Settings.credential("Admin", "USERNAME"),
                Settings.credential("Admin", "PASSWORD")
        );
    }

    @When("the Admin opens the Admin Plant List page")
    public void adminOpensPlantListPage() {
        plantListPage = new AdminPlantListPage(context.driver());
        plantListPage.openList();
    }

    @When("the Admin opens the Admin Plant List page and searches for that plant")
    public void adminOpensPlantListAndSearchesForCurrentPlant() {
        plantListPage = new AdminPlantListPage(context.driver());
        plantListPage.openList();
        plantListPage.searchByName(state.currentPlantName);
        assertTrue(plantListPage.isPlantRowVisible(state.currentPlantName),
                "Plant '" + state.currentPlantName + "' was not found after searching.");
    }

    @When("the Admin opens the Admin Plant List page and searches for the unique mint keyword")
    public void adminSearchesUniqueMintKeyword() {
        plantListPage = new AdminPlantListPage(context.driver());
        plantListPage.openList();
        plantListPage.searchByName(uniqueSearchToken);
    }

    @When("the Admin opens the Admin Plant List page and searches for {string}")
    public void adminOpensPlantListAndSearchesLiteral(String keyword) {
        plantListPage = new AdminPlantListPage(context.driver());
        plantListPage.openList();
        plantListPage.searchByName(keyword);
    }

    @Then("the Plant List table should display columns {string}, {string}, {string}, {string}, {string}")
    public void plantListShouldDisplayColumns(String c1, String c2, String c3, String c4, String c5) {
        List<String> actual = plantListPage.getColumnHeaders();
        assertEquals(List.of(c1, c2, c3, c4, c5), actual, "Unexpected table columns: " + actual);
    }

    @And("the plant row should display price {string}, quantity {string}, and Edit and Delete buttons")
    public void plantRowShouldDisplayPriceQuantityAndActions(String expectedPrice, String expectedQty) {
        assertEquals(expectedPrice, plantListPage.getRowPriceText(state.currentPlantName));
        assertTrue(plantListPage.getRowQuantityText(state.currentPlantName).startsWith(expectedQty),
                "Expected quantity '" + expectedQty + "', got: " + plantListPage.getRowQuantityText(state.currentPlantName));
        assertTrue(plantListPage.hasEditAndDeleteButtons(state.currentPlantName),
                "Expected Edit and Delete buttons on row for " + state.currentPlantName);
    }

    @Then("the visible plant names on Page 1 should be sorted alphabetically in ascending order")
    public void visiblePlantNamesShouldBeSortedAscending() {
        List<String> actual = plantListPage.getVisiblePlantNames();
        assertTrue(actual.size() >= 2, "Need at least 2 plants to verify sorting, found: " + actual.size());
        List<String> sorted = new ArrayList<>(actual);
        sorted.sort(Comparator.comparing(String::toLowerCase));
        assertEquals(sorted, actual, "Plants on Page 1 are not in A-Z order: " + actual);
    }

    @Then("the plant with quantity 0 should display a {string} stock badge")
    public void plantWithQty0ShouldDisplayBadge(String badge) {
        plantListPage.searchByName(state.currentPlantName);
        assertTrue(plantListPage.hasLowStockBadge(state.currentPlantName),
                "Expected '" + badge + "' badge for qty 0 plant: " + state.currentPlantName);
    }

    @And("the plant with quantity 2 should display a {string} stock badge")
    public void plantWithQty2ShouldDisplayBadge(String badge) {
        plantListPage.searchByName(state.secondPlantName);
        assertTrue(plantListPage.hasLowStockBadge(state.secondPlantName),
                "Expected '" + badge + "' badge for qty 2 plant: " + state.secondPlantName);
    }

    @And("the plant with quantity 5 should not display a {string} stock badge")
    public void plantWithQty5ShouldNotDisplayBadge(String badge) {
        plantListPage.searchByName(state.thirdPlantName);
        assertFalse(plantListPage.hasLowStockBadge(state.thirdPlantName),
                "Expected NO '" + badge + "' badge for qty 5 plant: " + state.thirdPlantName);
    }

    @Then("both matching plants should be visible and the non-matching plant should be excluded")
    public void matchingPlantsVisibleAndNonMatchingExcluded() {
        assertTrue(plantListPage.isPlantRowVisible(state.currentPlantName));
        assertTrue(plantListPage.isPlantRowVisible(state.secondPlantName));
        assertFalse(plantListPage.isPlantRowVisible(state.thirdPlantName));
    }

    @Then("zero plant rows should be displayed and the message {string} should appear")
    public void zeroRowsAndEmptyMessage(String expectedMessage) {
        assertEquals(0, plantListPage.getPlantRowCount());
        assertTrue(plantListPage.getPageBodyText().contains(expectedMessage),
                "Expected message '" + expectedMessage + "' on page.");
    }

    @When("the Admin opens the Add Plant page")
    public void adminOpensAddPlantPage() {
        plantFormPage = new AdminPlantFormPage(context.driver());
        plantFormPage.openAddPage();
    }

    @Then("the Category dropdown should list both sub-categories as selectable options and exclude the main category")
    public void categoryDropdownListsOnlySubCategories() {
        List<String> options = plantFormPage.getSelectableCategoryOptions();
        assertTrue(options.contains(state.subCategoryName1), "Missing sub-category 1 in: " + options);
        assertTrue(options.contains(state.subCategoryName2), "Missing sub-category 2 in: " + options);
        assertFalse(options.contains(state.mainCategoryName),
                "Main category '" + state.mainCategoryName + "' should not be a selectable option: " + options);
    }

    @When("the Admin opens the Add Plant page and clicks Save with all fields blank")
    public void adminSubmitsEmptyAddPlantForm() {
        plantFormPage = new AdminPlantFormPage(context.driver());
        plantFormPage.openAddPage();
        plantFormPage.clickSave();
    }

    @Then("the Add Plant page should show validation errors:")
    public void addPlantShowsValidationErrors(DataTable table) {
        List<String> expectedErrors = table.asList();
        plantFormPage.waitForTextOnPage(expectedErrors.get(0));
        String body = plantFormPage.getPageBodyText();
        for (String err : expectedErrors) {
            assertTrue(body.contains(err), "Expected validation error '" + err + "' on Add Plant page.");
        }
    }

    @When("the Admin submits the Add Plant form with price {string} and quantity {string}")
    public void adminSubmitsAddPlantWithPriceAndQty(String price, String qty) {
        plantFormPage = new AdminPlantFormPage(context.driver());
        plantFormPage.openAddPage();
        plantFormPage.enterName("NegQty " + (System.currentTimeMillis() % 100000));
        plantFormPage.selectCategoryByName(state.subCategoryName1);
        plantFormPage.enterPrice(price);
        plantFormPage.enterQuantity(qty);
        plantFormPage.clickSave();
    }

    @Then("the Add Plant page should display validation error {string}")
    public void addPlantDisplaysSingleError(String expectedError) {
        plantFormPage.waitForTextOnPage(expectedError);
        assertTrue(plantFormPage.getPageBodyText().contains(expectedError));
    }

    @When("the Admin submits the Add Plant form with valid name, price {string}, and quantity {string}")
    public void adminSubmitsValidAddPlantForm(String price, String qty) {
        state.currentPlantName = "Cactus " + (System.currentTimeMillis() % 100000);
        plantFormPage = new AdminPlantFormPage(context.driver());
        plantFormPage.openAddPage();
        plantFormPage.enterName(state.currentPlantName);
        plantFormPage.selectCategoryByName(state.subCategoryName1);
        plantFormPage.enterPrice(price);
        plantFormPage.enterQuantity(qty);
        plantFormPage.clickSave();
        plantFormPage.waitForRedirectToPlantList();

        Response searchResp = state.adminApi().searchPlants(state.currentPlantName);
        searchResp.then().statusCode(200);
        List<Integer> ids = searchResp.jsonPath().getList("data.content.id");
        if (ids != null && !ids.isEmpty()) {
            state.createdPlantIds.add(ids.get(0).longValue());
        }
    }

    @Then("the browser should redirect to the Plant List with message {string}")
    public void browserRedirectsToPlantListWithMessage(String expectedMessage) {
        plantListPage = new AdminPlantListPage(context.driver());
        plantListPage.waitForTextOnPage(expectedMessage);
        assertTrue(plantListPage.getPageBodyText().contains(expectedMessage));
    }

    @And("searching for the newly created plant should show price {string} and quantity {string}")
    public void searchingNewlyCreatedPlantShowsPriceAndQty(String expectedPrice, String expectedQty) {
        plantListPage.searchByName(state.currentPlantName);
        assertEquals(expectedPrice, plantListPage.getRowPriceText(state.currentPlantName));
        assertTrue(plantListPage.getRowQuantityText(state.currentPlantName).startsWith(expectedQty));
    }

    @When("the Admin edits that plant on the UI and updates the price to {string}")
    public void adminEditsPlantPriceOnUi(String newPrice) {
        plantListPage = new AdminPlantListPage(context.driver());
        plantListPage.openList();
        plantListPage.searchByName(state.currentPlantName);
        plantListPage.clickEditForPlant(state.currentPlantName);

        plantFormPage = new AdminPlantFormPage(context.driver());
        plantFormPage.enterPrice(newPrice);
        plantFormPage.clickSave();
        plantFormPage.waitForRedirectToPlantList();
    }

    @And("searching for that plant should show price {string}")
    public void searchingForPlantShowsPrice(String expectedPrice) {
        plantListPage.searchByName(state.currentPlantName);
        assertEquals(expectedPrice, plantListPage.getRowPriceText(state.currentPlantName));
    }

    @When("the Admin navigates directly to Edit Plant page for ID {long}")
    public void adminNavigatesDirectlyToEditPlantId(long id) {
        plantFormPage = new AdminPlantFormPage(context.driver());
        plantFormPage.openEditPage(id);
    }

    @Then("the Edit Plant page should display {string} and no edit form")
    public void pageDisplaysNotFoundAndNoForm(String expectedMessage) {
        plantFormPage.waitForTextOnPage(expectedMessage);
        assertTrue(plantFormPage.getPageBodyText().contains(expectedMessage));
        assertFalse(plantFormPage.isEditFormPresent(), "Expected edit form not to be rendered.");
    }

    @And("the Client Catalog is opened as Guest and searched for that plant")
    public void clientCatalogOpenedAsGuestAndSearched() {
        clientCatalogPage = new PlantCatalogGuestPage(context.driver());
        clientCatalogPage.openCatalog();
        clientCatalogPage.searchByName(state.currentPlantName);
    }

    @Then("the Client Catalog card should display price {string}")
    public void clientCatalogCardDisplaysPrice(String expectedPrice) {
        String cardText = clientCatalogPage.getCardTextForPlant(state.currentPlantName);
        assertTrue(cardText.contains(expectedPrice),
                "Expected Client Catalog card to contain price '" + expectedPrice + "', got:\n" + cardText);
    }

    @When("the Admin clicks Delete for that plant and clicks Cancel on the confirmation dialog")
    public void adminClicksDeleteAndCancels() {
        plantListPage = new AdminPlantListPage(context.driver());
        plantListPage.openList();
        plantListPage.searchByName(state.currentPlantName);
        plantListPage.clickDeleteForPlant(state.currentPlantName);
        plantListPage.cancelDeleteDialog();
    }

    @When("the Admin clicks Delete for that plant and confirms deletion")
    public void adminClicksDeleteAndConfirms() {
        plantListPage = new AdminPlantListPage(context.driver());
        plantListPage.openList();
        plantListPage.searchByName(state.currentPlantName);
        plantListPage.clickDeleteForPlant(state.currentPlantName);
        plantListPage.confirmDeleteDialog();
    }

    @Then("the Plant List page should display message {string}")
    public void plantListDisplaysMessage(String expectedMessage) {
        plantListPage.waitForTextOnPage(expectedMessage);
        assertTrue(plantListPage.getPageBodyText().contains(expectedMessage));
    }

    @Then("that plant should still be visible on the Plant List page")
    public void plantShouldStillBeVisible() {
        assertTrue(plantListPage.isPlantRowVisible(state.currentPlantName),
                "Expected plant '" + state.currentPlantName + "' to remain visible.");
    }

    @And("that plant should no longer appear on the Plant List page")
    public void plantShouldNoLongerAppear() {
        assertFalse(plantListPage.isPlantRowVisible(state.currentPlantName),
                "Expected plant '" + state.currentPlantName + "' to be removed.");
    }

    @Then("Plant List Page 1 should display {int} plant records")
    public void pageOneShouldDisplayRecords(int expectedCount) {
        assertEquals(expectedCount, plantListPage.getPlantRowCount(),
                "Expected " + expectedCount + " plants on Page 1. Summary: " + plantListPage.getSummaryText());
    }

    @When("the Admin navigates to Page {int} of the Plant List")
    public void adminNavigatesToPage(int pageNumber) {
        plantListPage.goToPage(pageNumber);
    }

    @Then("Plant List Page 2 should display all remaining plant records for that page")
    public void pageTwoShouldDisplayAllRemainingRecords() {
        int expectedOnPage2 = Math.min(10, state.totalPlantsBeforeUiCheck - 10);
        int actualOnPage2 = plantListPage.getPlantRowCount();
        String summary = plantListPage.getSummaryText();

        assertEquals(expectedOnPage2, actualOnPage2,
                "Expected " + expectedOnPage2 + " plants on Page 2 (out of " + state.totalPlantsBeforeUiCheck
                        + " total), but found " + actualOnPage2 + ". Summary: '" + summary + "'");
    }

    private String createTrackedPlant(String name, double price, int qty) {
        Response resp = state.adminApi().createPlant(name, state.subCategoryId1, price, qty);
        assertEquals(201, resp.statusCode(), "Failed to seed plant '" + name + "': " + resp.asString());
        state.createdPlantIds.add(resp.jsonPath().getLong("data.id"));
        return name;
    }
}
