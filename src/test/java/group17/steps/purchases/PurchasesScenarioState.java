package group17.steps.purchases;

import group17.api.purchases.PurchasesApi;
import io.restassured.response.Response;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// PicoContainer provides a fresh instance per scenario.
public final class PurchasesScenarioState {
    private PurchasesApi adminApi;
    private PurchasesApi clientApi;

    public Response response;
    public List<Response> concurrentResponses = new ArrayList<>();

    public final Map<String, Long> categoriesByName = new LinkedHashMap<>();
    public final Map<String, Long> plantsByName = new LinkedHashMap<>();
    public final Map<String, PlantRecord> plantRecords = new LinkedHashMap<>();
    public final List<Long> createdCategoryIds = new ArrayList<>();
    public final List<Long> createdPlantIds = new ArrayList<>();
    public final Set<Long> createdSaleIds = new LinkedHashSet<>();

    public long activePlantId;
    public String activePlantName;
    public long purchaseCountBefore;
    public long secondaryPurchaseCountBefore;
    public String secondaryClientUsername;
    public String secondaryClientToken;

    public int recordedMainCategories;
    public int recordedSubCategories;
    public int recordedTotalPlants;
    public int recordedLowStockPlants;
    public int recordedTotalSales;
    public BigDecimal recordedTotalRevenue = BigDecimal.ZERO;
    public String recordedPurchaseDateUtc;
    public List<String> orderedPurchasedPlants = new ArrayList<>();

    public PurchasesApi admin() {
        if (adminApi == null) adminApi = PurchasesApi.asAdmin();
        return adminApi;
    }

    public PurchasesApi client() {
        if (clientApi == null) clientApi = PurchasesApi.asClient();
        return clientApi;
    }

    public long plantId(String name) {
        Long id = plantsByName.get(name);
        if (id == null) throw new IllegalStateException("Unknown test plant: " + name);
        return id;
    }

    public record PlantRecord(long id, String name, long categoryId, BigDecimal price, int quantity) {}
}
