package group17.steps.purchases;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.restassured.response.Response;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PurchasesDataSteps {
    private static final String DEFAULT_MAIN = "BpdMain";
    private static final String DEFAULT_SUB = "BpdSub";

    private final PurchasesScenarioState state;

    public PurchasesDataSteps(PurchasesScenarioState state) {
        this.state = state;
    }

    @Given("the purchases test plant {string} is available at price {bigdecimal} with stock {int}")
    public void plantAvailable(String name, BigDecimal price, int stock) {
        long subId = ensureDefaultSubCategory();
        long plantId = createPlant(name, subId, price, stock);
        state.activePlantId = plantId;
        state.activePlantName = name;
    }

    @Given("the purchases buyer has recorded their current purchase count")
    public void recordClientPurchaseCount() {
        state.purchaseCountBefore = countPurchases(state.client().listMyPurchases(Map.of("page", 1, "size", 1)));
    }

    @Given("another sale reduces the stock of {string} by {int}")
    public void anotherSaleReducesStock(String plantName, int quantity) {
        long plantId = state.plantId(plantName);
        Response sale = state.admin().createAdminSale(plantId, quantity);
        sale.then().statusCode(201);
        state.createdSaleIds.add(sale.jsonPath().getLong("data.id"));
    }

    @Given("a second active purchases buyer account is ready")
    public void secondBuyerAccountReady() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String username = "bpd" + suffix;
        state.secondaryClientUsername = username;
        state.secondaryClientToken = state.admin().registerAndLoginClient(username, "Buyer@123");
        state.secondaryPurchaseCountBefore = countPurchases(
                state.client().listMyPurchasesWithToken(state.secondaryClientToken, Map.of("page", 1, "size", 1)));
    }

    @Given("the primary purchases buyer has bought {int} unit(s) of {string}")
    public void primaryBuyerBuys(int quantity, String plantName) {
        Response res = state.client().purchase(state.plantId(plantName), quantity);
        res.then().statusCode(201);
        state.createdSaleIds.add(res.jsonPath().getLong("data.id"));
        state.recordedPurchaseDateUtc = res.jsonPath().getString("data.purchaseDate");
    }

    @Given("the second purchases buyer has bought {int} unit(s) of {string}")
    public void secondaryBuyerBuys(int quantity, String plantName) {
        Response res = state.client().purchaseWithToken(state.secondaryClientToken, state.plantId(plantName), quantity);
        res.then().statusCode(201);
        state.createdSaleIds.add(res.jsonPath().getLong("data.id"));
    }

    @Given("the Admin records a direct sale of {int} unit(s) of {string} for dashboard verification")
    public void adminRecordsSale(int quantity, String plantName) {
        Response res = state.admin().createAdminSale(state.plantId(plantName), quantity);
        res.then().statusCode(201);
        state.createdSaleIds.add(res.jsonPath().getLong("data.id"));
    }

    @Given("the Admin updates the price of purchases plant {string} to {bigdecimal}")
    public void adminUpdatesPlantPrice(String plantName, BigDecimal newPrice) {
        var existing = state.plantRecords.get(plantName);
        if (existing == null) throw new IllegalStateException("Plant not found in scenario state: " + plantName);
        int currentQty = state.admin().getPlant(existing.id())
                .then().statusCode(200).extract().jsonPath().getInt("data.quantity");
        state.admin().updatePlant(existing.id(), existing.name(), existing.categoryId(), newPrice, currentQty)
                .then().statusCode(200);
        state.plantRecords.put(plantName,
                new PurchasesScenarioState.PlantRecord(existing.id(), existing.name(), existing.categoryId(), newPrice, currentQty));
    }

    @Given("the Admin records the baseline dashboard sales summary")
    public void adminRecordsBaselineSalesSummary() {
        var json = state.admin().getDashboardSummary().then().statusCode(200).extract().jsonPath();
        state.recordedTotalSales = json.getInt("data.sales.total");
        state.recordedTotalRevenue = new BigDecimal(json.getString("data.sales.revenue"));
    }

    @Given("the dashboard fixture contains these categories:")
    public void dashboardFixtureCategories(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String name = row.get("name");
            String parent = row.get("parent");
            Long parentId = (parent == null || parent.isBlank() || parent.equals("-"))
                    ? null
                    : state.categoriesByName.get(parent);
            if (parent != null && !parent.isBlank() && !parent.equals("-") && parentId == null) {
                throw new IllegalStateException("Parent category not yet created: " + parent);
            }
            createCategory(name, parentId);
        }
    }

    @Given("the dashboard fixture contains these plants:")
    public void dashboardFixturePlants(DataTable table) {
        long defaultSub = ensureDefaultSubCategory();
        for (Map<String, String> row : table.asMaps()) {
            String name = row.get("name");
            BigDecimal price = new BigDecimal(row.get("price"));
            int quantity = Integer.parseInt(row.get("quantity"));
            createPlant(name, defaultSub, price, quantity);
        }
    }

    @Given("the primary purchases buyer has {int} distinct purchases recorded in chronological order")
    public void primaryBuyerHasDistinctPurchases(int count) throws InterruptedException {
        long subId = ensureDefaultSubCategory();
        for (int i = 1; i <= count; i++) {
            String plantName = String.format("HistPlant%02d", i);
            long plantId = createPlant(plantName, subId, new BigDecimal("5.00"), 10);
            Response purchase = state.client().purchase(plantId, 1);
            purchase.then().statusCode(201);
            state.createdSaleIds.add(purchase.jsonPath().getLong("data.id"));
            state.orderedPurchasedPlants.add(plantName);
            Thread.sleep(35);
        }
    }

    private long ensureDefaultSubCategory() {
        Long existingSub = state.categoriesByName.get(DEFAULT_SUB);
        if (existingSub != null) return existingSub;
        long mainId = createCategory(DEFAULT_MAIN, null);
        return createCategory(DEFAULT_SUB, mainId);
    }

    private long createCategory(String name, Long parentId) {
        Response res = state.admin().createCategory(name, parentId);
        res.then().statusCode(201);
        long id = res.jsonPath().getLong("data.id");
        state.categoriesByName.put(name, id);
        state.createdCategoryIds.add(id);
        return id;
    }

    private long createPlant(String name, long categoryId, BigDecimal price, int quantity) {
        Response res = state.admin().createPlant(name, categoryId, price, quantity);
        res.then().statusCode(201);
        long id = res.jsonPath().getLong("data.id");
        state.plantsByName.put(name, id);
        state.plantRecords.put(name, new PurchasesScenarioState.PlantRecord(id, name, categoryId, price, quantity));
        state.createdPlantIds.add(id);
        return id;
    }

    private static long countPurchases(Response response) {
        response.then().statusCode(200);
        return response.jsonPath().getLong("data.totalElements");
    }
}
