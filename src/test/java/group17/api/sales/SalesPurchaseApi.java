package group17.api.sales;

import group17.base.BaseApiClient;
import io.restassured.response.Response;
import java.util.List;
import java.util.Map;

/** Purchases made by the Client, which the Admin sees as sales. */
public final class SalesPurchaseApi extends BaseApiClient {
    private static final String PURCHASES = "/api/client/purchases";

    public SalesPurchaseApi() { super("Client"); }

    /** Buys a plant and returns the ID, which is also the sale ID. */
    public long buy(long plantId, int quantity) {
        String body = SalesPayload.from("sale.json", Map.of("plantId", plantId, "quantity", quantity));
        return expect(201, request().contentType("application/json").body(body).post(PURCHASES))
                .jsonPath().getLong("data.id");
    }

    /** IDs of the newest 100 purchases that the Client can see. */
    public List<Long> purchaseIds() {
        return expect(200, request().queryParam("size", 100).get(PURCHASES)).jsonPath().getList("data.content.id", Long.class);
    }

    private static Response expect(int status, Response response) { return SalesSetupApi.expect(status, response); }
}
