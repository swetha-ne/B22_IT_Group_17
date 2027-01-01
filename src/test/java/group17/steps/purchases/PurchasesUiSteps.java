package group17.steps.purchases;

import group17.config.Settings;
import group17.context.TestContext;
import group17.pages.purchases.AdminDashboardPage;
import group17.pages.purchases.AdminSummaryListsPage;
import group17.pages.purchases.BuyPlantPage;
import group17.pages.purchases.MyPurchasesPage;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public final class PurchasesUiSteps {
    private static final DateTimeFormatter SRI_LANKA_DATE_TIME = DateTimeFormatter
            .ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH)
            .withZone(ZoneId.of("Asia/Colombo"));

    private final TestContext context;
    private final PurchasesScenarioState state;

    public PurchasesUiSteps(TestContext context, PurchasesScenarioState state) {
        this.context = context;
        this.state = state;
    }

    private BuyPlantPage buyPage() {
        return new BuyPlantPage(context.driver());
    }

    private MyPurchasesPage purchasesPage() {
        return new MyPurchasesPage(context.driver());
    }

    private AdminDashboardPage dashboardPage() {
        return new AdminDashboardPage(context.driver());
    }

    private AdminSummaryListsPage adminListsPage() {
        return new AdminSummaryListsPage(context.driver());
    }

    @When("the buyer opens the Buy Plant page for {string}")
    public void openBuyPage(String plantName) {
        buyPage().openForPlant(state.plantId(plantName));
    }

    @When("the buyer changes the Buy Plant quantity to {string}")
    public void changeBuyQuantity(String quantity) {
        buyPage().setQuantity(quantity);
    }

    @When("the buyer clears the Buy Plant quantity and confirms purchase")
    public void clearQuantityAndConfirm() {
        BuyPlantPage page = buyPage();
        page.setQuantity("");
        page.confirmPurchase();
    }

    @When("the buyer enters quantity {string} and confirms purchase")
    public void enterQuantityAndConfirm(String quantity) {
        BuyPlantPage page = buyPage();
        page.setQuantity(quantity);
        page.confirmPurchase();
    }

    @When("the buyer enters quantity {string} and clicks Cancel on the Buy Plant page")
    public void enterQuantityAndCancel(String quantity) {
        BuyPlantPage page = buyPage();
        page.setQuantity(quantity);
        page.cancelPurchase();
    }

    @When("the guest opens the Buy Plant URL for {string} directly and signs in as the active Client")
    public void guestOpensBuyUrlAndSignsIn(String plantName) {
        BuyPlantPage page = buyPage();
        page.openDirectlyWithoutWaitingForCard(state.plantId(plantName));
        page.waitForRedirectToLoginAndSignIn(
                Settings.credential("Client", "USERNAME"),
                Settings.credential("Client", "PASSWORD"));
    }

    @Then("the Buy Plant page shows name {string}, unit price {string}, available stock {string}, and default quantity {string}")
    public void verifyBuyPageInitialState(String name, String unitPrice, String stock, String defaultQty) {
        BuyPlantPage page = buyPage();
        assertAll(
                () -> assertEquals(name, page.plantName(), "plant name"),
                () -> assertEquals(unitPrice, page.unitPrice(), "unit price"),
                () -> assertEquals(stock, page.availableStock(), "available stock"),
                () -> assertEquals(defaultQty, page.quantityValue(), "default quantity"));
    }

    @Then("the Buy Plant total price displays {string}")
    public void verifyBuyTotalPrice(String expectedTotal) {
        assertEquals(expectedTotal, buyPage().totalPrice(), "displayed total price");
    }

    @Then("the Buy Plant page shows out-of-stock message {string} with Confirm Purchase disabled")
    public void verifyOutOfStockDisabled(String expectedMessage) {
        BuyPlantPage page = buyPage();
        assertAll(
                () -> assertTrue(page.isOutOfStockMessageVisible(), "out-of-stock banner visible"),
                () -> assertEquals(expectedMessage, page.outOfStockMessage(), "out-of-stock text"),
                () -> assertFalse(page.isConfirmEnabled(), "Confirm Purchase should be disabled"));
    }

    @Then("the browser remains on the Buy Plant page for {string} with quantity error {string}")
    public void verifyBuyPageQuantityError(String plantName, String expectedError) {
        BuyPlantPage page = buyPage();
        String actualError = page.waitForQuantityError();
        assertAll(
                () -> assertEquals("/client/plants/" + state.plantId(plantName) + "/buy", page.path(), "current path"),
                () -> assertEquals(expectedError, actualError, "quantity validation error"));
    }

    @Then("the browser redirects to My Purchases with message {string} and lists {string} with quantity {string} and total {string}")
    public void verifyPurchaseRedirectAndRow(String expectedFlash, String plantName, String qty, String total) {
        MyPurchasesPage page = purchasesPage();
        page.waitUntilLoaded();
        String flash = page.flashMessage();
        MyPurchasesPage.PurchaseRow row = page.rowForPlant(plantName);
        assertAll(
                () -> assertEquals("/client/purchases", page.path(), "redirected path"),
                () -> assertEquals(expectedFlash, flash, "success flash message"),
                () -> assertEquals(qty, row.quantity(), "purchase row quantity"),
                () -> assertEquals(total, row.totalPrice(), "purchase row total"));
    }

    @Then("the browser opens the Plant Details page for {string}, no purchase is recorded, and stock stays {int}")
    public void verifyCancelledPurchase(String plantName, int expectedStock) {
        long plantId = state.plantId(plantName);
        BuyPlantPage page = buyPage();
        page.waitForPlantDetailsPath(plantId);

        long countAfter = state.client().listMyPurchases(Map.of("page", 1, "size", 1))
                .then().statusCode(200).extract().jsonPath().getLong("data.totalElements");
        Response buyInfo = state.client().getBuyInfo(plantId);
        buyInfo.then().statusCode(200);

        assertAll(
                () -> assertEquals("/client/plants/" + plantId, page.path(), "plant details path"),
                () -> assertEquals(state.purchaseCountBefore, countAfter, "no purchase recorded"),
                () -> assertEquals(expectedStock, buyInfo.jsonPath().getInt("data.availableStock"), "stock unchanged"));
    }

    @Then("the browser returns to the Buy Plant page for {string}")
    public void verifyReturnedToBuyPage(String plantName) {
        BuyPlantPage page = buyPage();
        assertAll(
                () -> assertEquals("/client/plants/" + state.plantId(plantName) + "/buy", page.path(), "returned path"),
                () -> assertEquals(plantName, page.plantName(), "returned plant name"));
    }

    @When("the buyer opens the My Purchases history page")
    public void openMyPurchasesHistory() {
        purchasesPage().openPage();
    }

    @When("the buyer goes to My Purchases page {int}")
    public void goToMyPurchasesPage(int pageNumber) {
        purchasesPage().goToPage(pageNumber);
    }

    @Then("the My Purchases page displays empty message {string}")
    public void verifyEmptyPurchasesMessage(String expectedMessage) {
        assertEquals(expectedMessage, purchasesPage().emptyMessage(), "empty purchases message");
    }

    @Then("the My Purchases row for {string} shows quantity {string}, unit price {string}, total {string}, and the purchase date in Sri Lanka time")
    public void verifyPurchaseRowDetailsAndLocalTime(String plantName, String qty, String unitPrice, String total) {
        MyPurchasesPage.PurchaseRow row = purchasesPage().rowForPlant(plantName);
        String expectedSriLankaDate = SRI_LANKA_DATE_TIME.format(Instant.parse(state.recordedPurchaseDateUtc));
        assertAll(
                () -> assertEquals(qty, row.quantity(), "purchase quantity"),
                () -> assertEquals(unitPrice, row.unitPrice(), "original unit price preserved"),
                () -> assertEquals(total, row.totalPrice(), "purchase total"),
                () -> assertEquals(expectedSriLankaDate, row.purchaseDate(),
                        "Purchase date should display in Sri Lanka time (UTC+05:30), not UTC"));
    }

    @Then("the My Purchases table has no edit or cancel purchase actions")
    public void verifyPurchasesReadOnly() {
        MyPurchasesPage page = purchasesPage();
        assertAll(
                () -> assertFalse(page.rows().isEmpty(), "expected at least one purchase row"),
                () -> assertFalse(page.hasEditOrCancelActions(), "purchase history must be read-only with no edit/cancel actions"));
    }

    @Then("My Purchases page 1 displays the {int} newest purchases")
    public void verifyMyPurchasesPageOne(int expectedCount) {
        List<String> actualPlants = purchasesPage().rows().stream()
                .map(MyPurchasesPage.PurchaseRow::plantName)
                .toList();
        List<String> newestFirst = state.orderedPurchasedPlants.reversed();
        List<String> expectedPageOne = newestFirst.subList(0, expectedCount);
        assertEquals(expectedPageOne, actualPlants, "Page 1 should show the newest purchases in descending date order");
    }

    @Then("My Purchases page 2 displays the oldest purchase")
    public void verifyMyPurchasesPageTwo() {
        List<String> actualPlants = purchasesPage().rows().stream()
                .map(MyPurchasesPage.PurchaseRow::plantName)
                .toList();
        List<String> expectedPageTwo = List.of(state.orderedPurchasedPlants.getFirst());
        assertEquals(expectedPageTwo, actualPlants, "Page 2 should show only the oldest purchase");
    }

    @When("the Admin counts main and sub-categories on the Admin Categories list and opens the Admin Dashboard")
    public void adminCountsCategoriesAndOpensDashboard() {
        AdminSummaryListsPage.CategoryCounts counts = adminListsPage().readCategoryListCounts();
        state.recordedMainCategories = counts.mainCategories();
        state.recordedSubCategories = counts.subCategories();
        dashboardPage().openPage();
    }

    @When("the Admin counts total and low-stock plants on the Admin Plants list and opens the Admin Dashboard")
    public void adminCountsPlantsAndOpensDashboard() {
        AdminSummaryListsPage.PlantCounts counts = adminListsPage().readPlantListCounts();
        state.recordedTotalPlants = counts.totalPlants();
        state.recordedLowStockPlants = counts.lowStockPlants();
        dashboardPage().openPage();
    }

    @When("the Admin inspects the Admin Sales list and opens the Admin Dashboard")
    public void adminInspectsSalesAndOpensDashboard() {
        AdminSummaryListsPage.SalesCounts counts = adminListsPage().readSalesListCounts();
        assertTrue(counts.hasAdminSale() && counts.hasClientSale(),
                "Expected both an Admin sale and a Client purchase on /admin/sales");
        state.recordedTotalSales = counts.totalSales();
        state.recordedTotalRevenue = counts.totalRevenue();
        dashboardPage().openPage();
    }

    @Then("the Admin Dashboard displays {int} main categories and {int} sub-categories matching the category list")
    public void verifyDashboardCategoriesUi(int expectedMain, int expectedSub) {
        AdminDashboardPage page = dashboardPage();
        assertAll(
                () -> assertEquals(expectedMain, page.mainCategories(), "dashboard main categories"),
                () -> assertEquals(expectedSub, page.subCategories(), "dashboard sub-categories"),
                () -> assertEquals(state.recordedMainCategories, page.mainCategories(), "matches /admin/categories main count"),
                () -> assertEquals(state.recordedSubCategories, page.subCategories(), "matches /admin/categories sub count"));
    }

    @Then("the Admin Dashboard displays {int} total plants and {int} low-stock plants matching the plant list")
    public void verifyDashboardPlantsUi(int expectedTotal, int expectedLowStock) {
        AdminDashboardPage page = dashboardPage();
        assertAll(
                () -> assertEquals(expectedTotal, page.totalPlants(), "dashboard total plants"),
                () -> assertEquals(expectedLowStock, page.lowStockPlants(), "dashboard low-stock plants"),
                () -> assertEquals(state.recordedTotalPlants, page.totalPlants(), "matches /admin/plants total count"),
                () -> assertEquals(state.recordedLowStockPlants, page.lowStockPlants(), "matches /admin/plants low-stock count"));
    }

    @Then("the Admin Dashboard displays {int} sales and revenue {string} matching the sales list")
    public void verifyDashboardSalesUi(int expectedSales, String expectedRevenue) {
        AdminDashboardPage page = dashboardPage();
        String actualRevenueText = page.totalRevenueText();
        BigDecimal actualRevenue = new BigDecimal(actualRevenueText.replace(",", ""));
        assertAll(
                () -> assertEquals(expectedSales, page.totalSales(), "dashboard total sales"),
                () -> assertEquals(expectedRevenue, actualRevenueText, "dashboard revenue formatted to 2 decimal places"),
                () -> assertEquals(state.recordedTotalSales, page.totalSales(), "matches /admin/sales row count"),
                () -> assertEquals(0, state.recordedTotalRevenue.compareTo(actualRevenue), "matches /admin/sales revenue sum"));
    }
}
