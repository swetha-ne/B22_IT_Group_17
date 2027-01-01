package group17.api.sales;

import group17.base.BaseApiClient;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Prepares, reads and removes the categories and plants that the Sales tests need. */
public final class SalesSetupApi extends BaseApiClient {
    private static final String CATEGORIES = "/api/admin/categories";
    private static final String PLANTS = "/api/admin/plants";

    public SalesSetupApi() { super("Admin"); }

    public long createMainCategory(String name) {
        return create(CATEGORIES, SalesPayload.from("main-category.json", Map.of("name", name)));
    }

    public long createSubCategory(String name, long parentId) {
        return create(CATEGORIES, SalesPayload.from("sub-category.json", Map.of("name", name, "parentId", parentId)));
    }

    public long createPlant(String name, long categoryId, BigDecimal price, int quantity) {
        return create(PLANTS, SalesPayload.from("plant.json",
                Map.of("name", name, "categoryId", categoryId, "price", price, "quantity", quantity)));
    }

    /** Changes only the price. The name, category and current stock stay the same. */
    public void changePrice(long plantId, BigDecimal price) {
        var plant = expect(200, request().get(PLANTS + "/{id}", plantId)).jsonPath();
        String body = SalesPayload.from("plant.json", Map.of("name", plant.getString("data.name"),
                "categoryId", plant.getLong("data.categoryId"), "price", price, "quantity", plant.getInt("data.quantity")));
        expect(200, request().contentType("application/json").body(body).put(PLANTS + "/{id}", plantId));
    }

    public int stockOf(long plantId) {
        return expect(200, request().get(PLANTS + "/{id}", plantId)).jsonPath().getInt("data.quantity");
    }

    public int countPlants() {
        return expect(200, request().queryParam("size", 1).get(PLANTS)).jsonPath().getInt("data.totalElements");
    }

    /** The plants offered in the Sell Plant dropdown. */
    public Response plantsInStock() {
        return request().get(PLANTS + "/in-stock");
    }

    public List<Long> plantIdsInStock() {
        return expect(200, plantsInStock()).jsonPath().getList("data.id", Long.class);
    }

    public void deletePlant(long plantId) {
        expect(200, request().delete(PLANTS + "/{id}", plantId));
    }

    public void deleteCategory(long categoryId) {
        expect(200, request().delete(CATEGORIES + "/{id}", categoryId));
    }

    private long create(String path, String body) {
        return expect(201, request().contentType("application/json").body(body).post(path)).jsonPath().getLong("data.id");
    }

    // A failed preparation is not a test result, so it stops the scenario with a clear reason.
    static Response expect(int status, Response response) {
        if (response.statusCode() != status) {
            throw new IllegalStateException("Test data request returned " + response.statusCode()
                    + " instead of " + status + ": " + response.asString());
        }
        return response;
    }
}
