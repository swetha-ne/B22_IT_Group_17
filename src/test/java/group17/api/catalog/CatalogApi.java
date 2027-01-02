package group17.api.catalog;

import group17.base.BaseApiClient;
import io.restassured.response.Response;
import java.util.Map;

public final class CatalogApi extends BaseApiClient {
    public CatalogApi(String role) { super(role); }

    public Response get(String path, String query) {
        return request().get(query.isEmpty() ? path : path + "?" + query);
    }

    public void setCedarStock(int quantity) {
        Response response = request().contentType("application/json").body(Map.of(
                "name", "Cedar", "categoryId", 4, "price", 3.25, "quantity", quantity))
                .put("/api/admin/plants/11");
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Cedar stock update expected HTTP 200 but returned " + response.statusCode());
        }
    }

    public Response submitZeroQuantity() {
        return request().contentType("application/json")
                .body(Map.of("plantId", 11, "quantity", 0)).post("/api/client/purchases");
    }
}
