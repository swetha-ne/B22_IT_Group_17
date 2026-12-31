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

    public int stockOf(long plantId) {
        return expect(200, request().get(PLANTS + "/{id}", plantId)).jsonPath().getInt("data.quantity");
    }

    /** IDs of the plants offered in the Sell Plant dropdown. */
    public List<Long> plantIdsInStock() {
        return expect(200, request().get(PLANTS + "/in-stock")).jsonPath().getList("data.id", Long.class);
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
    private static Response expect(int status, Response response) {
        if (response.statusCode() != status) {
            throw new IllegalStateException("Test data request returned " + response.statusCode()
                    + " instead of " + status + ": " + response.asString());
        }
        return response;
    }
}
