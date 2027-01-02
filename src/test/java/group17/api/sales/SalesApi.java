package group17.api.sales;

import group17.base.BaseApiClient;
import io.restassured.response.Response;
import java.util.List;
import java.util.Map;

/** The Sales endpoints, called with the token of the given role. */
public final class SalesApi extends BaseApiClient {
    private static final String SALES = "/api/admin/sales";

    public SalesApi(String role) { super(role); }

    public Response list(Map<String, ?> query) {
        return request().queryParams(query).get(SALES);
    }

    /** Use with the Guest role, which sends no token of its own. */
    public Response listWithToken(String token) {
        return request().header("Authorization", "Bearer " + token).get(SALES);
    }

    public Response sell(long plantId, int quantity) {
        return create(SalesPayload.from("sale.json", Map.of("plantId", plantId, "quantity", quantity)));
    }

    public Response sellWithEmptyBody() {
        return create(SalesPayload.from("empty-sale.json", Map.of()));
    }

    public Response delete(long saleId) {
        return request().delete(SALES + "/{id}", saleId);
    }

    /** IDs of every sale of one plant. */
    public List<Long> saleIds(long plantId, String plantName) {
        Response response = list(Map.of("search", plantName, "size", 100));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Could not list sales: " + response.asString());
        }
        return response.jsonPath().getList("data.content.findAll { it.plantId == " + plantId + " }.id", Long.class);
    }

    /** Number of purchases by one client, over all pages of the list. */
    public int countSalesTo(String client) {
        int count = 0;
        boolean last = false;
        for (int page = 1; !last; page++) {
            Response response = list(Map.of("customerType", "CLIENT", "size", 100, "page", page));
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Could not list sales: " + response.asString());
            }
            count += response.jsonPath().getList("data.content.findAll { it.customer == '" + client + "' }").size();
            last = response.jsonPath().getBoolean("data.last");
        }
        return count;
    }

    private Response create(String body) {
        return request().contentType("application/json").body(body).post(SALES);
    }
}
