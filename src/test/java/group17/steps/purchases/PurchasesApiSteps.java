package group17.steps.purchases;

import group17.config.Settings;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public final class PurchasesApiSteps {
    private final PurchasesScenarioState state;

    public PurchasesApiSteps(PurchasesScenarioState state) {
        this.state = state;
    }

    @When("the buyer requests buy-info for {string}")
    public void requestBuyInfo(String plantName) {
        state.response = state.client().getBuyInfo(state.plantId(plantName));
    }

    @When("the buyer submits a purchase of {int} unit(s) for {string}")
    public void submitWholePurchase(int quantity, String plantName) {
        state.response = state.client().purchase(state.plantId(plantName), quantity);
        if (state.response.statusCode() == 201) {
            state.createdSaleIds.add(state.response.jsonPath().getLong("data.id"));
        }
    }

    @When("the buyer submits a fractional purchase of {bigdecimal} units for {string}")
    public void submitFractionalPurchase(BigDecimal quantity, String plantName) {
        state.response = state.client().purchase(state.plantId(plantName), quantity);
    }

    @When("both active buyers submit concurrent purchases of {int} unit for {string}")
    public void submitConcurrentPurchases(int quantity, String plantName) throws Exception {
        long plantId = state.plantId(plantName);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Response> first = pool.submit(() -> {
                ready.countDown();
                go.await(5, TimeUnit.SECONDS);
                return state.client().purchase(plantId, quantity);
            });
            Future<Response> second = pool.submit(() -> {
                ready.countDown();
                go.await(5, TimeUnit.SECONDS);
                return state.client().purchaseWithToken(state.secondaryClientToken, plantId, quantity);
            });
            assertTrue(ready.await(5, TimeUnit.SECONDS), "Concurrent buyer threads failed to start");
            go.countDown();

            Response r1 = first.get(15, TimeUnit.SECONDS);
            Response r2 = second.get(15, TimeUnit.SECONDS);
            state.concurrentResponses = new ArrayList<>(List.of(r1, r2));
            state.response = r1;
            for (Response r : state.concurrentResponses) {
                if (r.statusCode() == 201) {
                    state.createdSaleIds.add(r.jsonPath().getLong("data.id"));
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Then("the purchases API responds with status {int}, success {word}, and message {string}")
    public void verifyEnvelope(int status, String success, String message) {
        var json = state.response.jsonPath();
        assertAll(
                () -> assertEquals(status, state.response.statusCode(), () -> "HTTP status: " + state.response.asString()),
                () -> assertEquals(Boolean.parseBoolean(success), json.getBoolean("success"), "success flag"),
                () -> assertEquals(message, json.getString("message"), "response message"));
    }

    @Then("the buy-info details show unit price {bigdecimal}, available stock {int}, and outOfStock {word}")
    public void verifyBuyInfo(BigDecimal unitPrice, int stock, String outOfStock) {
        var json = state.response.jsonPath();
        assertAll(
                () -> assertEquals(0, unitPrice.compareTo(new BigDecimal(json.getString("data.unitPrice"))), "unitPrice"),
                () -> assertEquals(stock, json.getInt("data.availableStock"), "availableStock"),
                () -> assertEquals(Boolean.parseBoolean(outOfStock), json.getBoolean("data.outOfStock"), "outOfStock"));
    }

    @Then("the purchase response shows quantity {int}, unit price {bigdecimal}, and total price {bigdecimal}")
    public void verifyPurchaseReceipt(int quantity, BigDecimal unitPrice, BigDecimal totalPrice) {
        var json = state.response.jsonPath();
        assertAll(
                () -> assertEquals(quantity, json.getInt("data.quantity"), "quantity"),
                () -> assertEquals(0, unitPrice.compareTo(new BigDecimal(json.getString("data.unitPrice"))), "unitPrice"),
                () -> assertEquals(0, totalPrice.compareTo(new BigDecimal(json.getString("data.totalPrice"))), "totalPrice"));
    }

    @Then("the Admin sales list records the buyer's purchase of {string} and buy-info stock becomes {int}")
    public void verifyAdminSaleAndReducedStock(String plantName, int expectedStock) {
        long saleId = state.response.jsonPath().getLong("data.id");
        String expectedCustomer = Settings.credential("Client", "USERNAME");
        Map<String, Object> matchingSale = state.admin().allSales().stream()
                .filter(row -> ((Number) row.get("id")).longValue() == saleId)
                .findFirst()
                .orElse(null);

        Response buyInfo = state.client().getBuyInfo(state.plantId(plantName));
        buyInfo.then().statusCode(200);
        int actualStock = buyInfo.jsonPath().getInt("data.availableStock");

        assertAll(
                () -> assertNotNull(matchingSale, "Expected sale ID " + saleId + " in Admin sales list"),
                () -> assertEquals(expectedCustomer, matchingSale == null ? null : matchingSale.get("customer"), "Admin sales customer"),
                () -> assertEquals(expectedStock, actualStock,
                        "Expected availableStock of " + plantName + " after purchase to drop to " + expectedStock));
    }

    @Then("the purchases API rejects the request with status {int} and quantity error {string}")
    public void verifyQuantityFieldError(int status, String expectedError) {
        var json = state.response.jsonPath();
        assertAll(
                () -> assertEquals(status, state.response.statusCode(), () -> "HTTP status: " + state.response.asString()),
                () -> assertFalse(json.getBoolean("success"), "success should be false"),
                () -> assertEquals(expectedError, json.getString("errors.quantity"), "errors.quantity"));
    }

    @Then("buy-info for {string} still shows stock {int} and no purchase was added for the buyer")
    public void verifyStockAndNoNewPurchase(String plantName, int expectedStock) {
        Response buyInfo = state.client().getBuyInfo(state.plantId(plantName));
        buyInfo.then().statusCode(200);
        long countAfter = state.client().listMyPurchases(Map.of("page", 1, "size", 1))
                .then().statusCode(200).extract().jsonPath().getLong("data.totalElements");
        assertAll(
                () -> assertEquals(expectedStock, buyInfo.jsonPath().getInt("data.availableStock"), "remaining stock"),
                () -> assertEquals(state.purchaseCountBefore, countAfter, "buyer purchase count unchanged"));
    }

    @Then("no purchase was added for the buyer")
    public void verifyNoNewPurchase() {
        long countAfter = state.client().listMyPurchases(Map.of("page", 1, "size", 1))
                .then().statusCode(200).extract().jsonPath().getLong("data.totalElements");
        assertEquals(state.purchaseCountBefore, countAfter, "buyer purchase count unchanged");
    }

    @Then("exactly one concurrent purchase succeeds with 201, the other gets 409 out of stock, and stock of {string} becomes 0")
    public void verifySingleConcurrentWinner(String plantName) {
        List<Response> created = state.concurrentResponses.stream()
                .filter(r -> r.statusCode() == 201)
                .toList();
        List<Response> conflicts = state.concurrentResponses.stream()
                .filter(r -> r.statusCode() == 409)
                .toList();
        long plantId = state.plantId(plantName);
        Response buyInfo = state.client().getBuyInfo(plantId);
        buyInfo.then().statusCode(200);
        int actualStock = buyInfo.jsonPath().getInt("data.availableStock");

        long salesForPlant = state.admin().allSales().stream()
                .filter(row -> ((Number) row.get("plantId")).longValue() == plantId)
                .count();

        assertAll(
                () -> assertEquals(1, created.size(),
                        () -> "Expected exactly one 201 Created response, got statuses: "
                                + state.concurrentResponses.stream().map(Response::statusCode).toList()),
                () -> assertEquals(1, conflicts.size(),
                        () -> "Expected exactly one 409 Conflict response, got statuses: "
                                + state.concurrentResponses.stream().map(Response::statusCode).toList()),
                () -> {
                    if (created.size() == 1) {
                        assertEquals("Purchase completed successfully.", created.getFirst().jsonPath().getString("message"));
                    }
                },
                () -> {
                    if (conflicts.size() == 1) {
                        assertEquals("This plant is out of stock", conflicts.getFirst().jsonPath().getString("message"));
                    }
                },
                () -> assertEquals(0, actualStock, "Expected final unit stock to drop to 0"),
                () -> assertEquals(1L, salesForPlant, "Expected exactly 1 purchase record created across both buyers"));
    }

    @When("the buyer requests their purchase history")
    public void requestPurchaseHistory() {
        state.response = state.client().listMyPurchases(Map.of("page", 1, "size", 20));
    }

    @When("the buyer requests their purchase history sorted by {string} in {string} order")
    public void requestPurchaseHistorySorted(String sortBy, String sortDir) {
        state.response = state.client().listMyPurchases(Map.of("sortBy", sortBy, "sortDir", sortDir));
    }

    @When("the buyer requests the Admin dashboard summary")
    public void buyerRequestsDashboardSummary() {
        state.response = state.client().getDashboardSummary();
    }

    @When("the Admin requests the Admin dashboard summary")
    public void adminRequestsDashboardSummary() {
        state.response = state.admin().getDashboardSummary();
    }

    @Then("the purchase history lists only the primary buyer's purchase of {string} and excludes {string}")
    public void verifyBuyerPurchaseIsolation(String expectedPlant, String excludedPlant) {
        List<Map<String, Object>> rows = state.response.jsonPath().getList("data.content");
        List<String> plantNames = rows.stream().map(r -> (String) r.get("plantName")).toList();
        assertAll(
                () -> assertEquals(List.of(expectedPlant), plantNames,
                        () -> "Expected only primary buyer's purchase [" + expectedPlant + "] but got " + plantNames),
                () -> assertFalse(plantNames.contains(excludedPlant),
                        () -> "Another customer's purchase (" + excludedPlant + ") leaked into purchase history: " + plantNames));
    }

    @Then("the purchase history shows total {bigdecimal} before total {bigdecimal}")
    public void verifyPurchaseHistorySortedTotals(BigDecimal firstTotal, BigDecimal secondTotal) {
        List<Map<String, Object>> rows = state.response.jsonPath().getList("data.content");
        List<BigDecimal> totals = rows.stream()
                .map(r -> new BigDecimal(String.valueOf(r.get("totalPrice"))))
                .toList();
        assertAll(
                () -> assertEquals(2, totals.size(), () -> "Expected 2 purchases, got " + totals),
                () -> assertEquals(0, firstTotal.compareTo(totals.get(0)), () -> "First total: " + totals),
                () -> assertEquals(0, secondTotal.compareTo(totals.get(1)), () -> "Second total: " + totals));
    }

    @Then("the dashboard summary reports {int} main categories and {int} sub-categories matching the category list")
    public void verifyDashboardCategories(int expectedMain, int expectedSub) {
        var json = state.response.jsonPath();
        List<Map<String, Object>> categories = state.admin().allCategories();
        long listMain = categories.stream().filter(c -> c.get("parentId") == null).count();
        long listSub = categories.stream().filter(c -> c.get("parentId") != null).count();
        assertAll(
                () -> assertEquals(expectedMain, json.getInt("data.categories.mainCategories"), "summary mainCategories"),
                () -> assertEquals(expectedSub, json.getInt("data.categories.subCategories"), "summary subCategories"),
                () -> assertEquals(listMain, json.getLong("data.categories.mainCategories"), "matches category list main"),
                () -> assertEquals(listSub, json.getLong("data.categories.subCategories"), "matches category list sub"));
    }

    @Then("the dashboard summary reports {int} total plants and {int} low-stock plants matching the plant list")
    public void verifyDashboardPlants(int expectedTotal, int expectedLowStock) {
        var json = state.response.jsonPath();
        List<Map<String, Object>> plants = state.admin().allPlants();
        long listTotal = plants.size();
        long listLow = plants.stream().filter(p -> ((Number) p.get("quantity")).intValue() < 5).count();
        assertAll(
                () -> assertEquals(expectedTotal, json.getInt("data.plants.total"), "summary plants.total"),
                () -> assertEquals(expectedLowStock, json.getInt("data.plants.lowStock"), "summary plants.lowStock"),
                () -> assertEquals(listTotal, json.getLong("data.plants.total"), "matches plant list total"),
                () -> assertEquals(listLow, json.getLong("data.plants.lowStock"), "matches plant list lowStock"));
    }

    @Then("the dashboard summary reports {int} sales and revenue {bigdecimal} matching the sales list")
    public void verifyDashboardSales(int expectedSales, BigDecimal expectedRevenue) {
        var json = state.response.jsonPath();
        List<Map<String, Object>> sales = state.admin().allSales();
        BigDecimal listRevenue = sales.stream()
                .map(s -> new BigDecimal(String.valueOf(s.get("totalPrice"))))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal summaryRevenue = new BigDecimal(json.getString("data.sales.revenue"));
        assertAll(
                () -> assertEquals(expectedSales, json.getInt("data.sales.total"), "summary sales.total"),
                () -> assertEquals(0, expectedRevenue.compareTo(summaryRevenue),
                        () -> "summary sales.revenue expected " + expectedRevenue + " but was " + summaryRevenue),
                () -> assertEquals(sales.size(), json.getInt("data.sales.total"), "matches sales list count"),
                () -> assertEquals(0, listRevenue.compareTo(summaryRevenue), "matches sales list revenue sum"));
    }

    @Then("the dashboard summary reports {int} total client, {int} active client, and {int} inactive clients excluding Admin accounts")
    public void verifyDashboardUsers(int expectedTotal, int expectedActive, int expectedInactive) {
        var json = state.response.jsonPath();
        List<Map<String, Object>> users = state.admin().allUsers();
        long listActive = users.stream().filter(u -> "ACTIVE".equals(u.get("status"))).count();
        long listInactive = users.stream().filter(u -> "INACTIVE".equals(u.get("status"))).count();
        assertAll(
                () -> assertEquals(expectedTotal, json.getInt("data.users.total"), "summary users.total"),
                () -> assertEquals(expectedActive, json.getInt("data.users.active"), "summary users.active"),
                () -> assertEquals(expectedInactive, json.getInt("data.users.inactive"), "summary users.inactive"),
                () -> assertEquals(users.size(), json.getInt("data.users.total"), "matches Admin Users list total"),
                () -> assertEquals(listActive, json.getLong("data.users.active"), "matches Admin Users active"),
                () -> assertEquals(listInactive, json.getLong("data.users.inactive"), "matches Admin Users inactive"));
    }

    @Then("the dashboard summary sales figures remain {int} sales and revenue {bigdecimal} matching the baseline")
    public void verifyDashboardHistoricalRevenue(int expectedSales, BigDecimal expectedRevenue) {
        var json = state.response.jsonPath();
        BigDecimal summaryRevenue = new BigDecimal(json.getString("data.sales.revenue"));
        assertAll(
                () -> assertEquals(expectedSales, json.getInt("data.sales.total"), "sales.total unchanged"),
                () -> assertEquals(0, expectedRevenue.compareTo(summaryRevenue),
                        () -> "sales.revenue expected " + expectedRevenue + " but was " + summaryRevenue),
                () -> assertEquals(state.recordedTotalSales, json.getInt("data.sales.total"), "matches baseline count"),
                () -> assertEquals(0, state.recordedTotalRevenue.compareTo(summaryRevenue), "matches baseline revenue"));
    }
}
