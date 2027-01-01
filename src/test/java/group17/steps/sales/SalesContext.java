package group17.steps.sales;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import group17.api.sales.SalesApi;
import group17.api.sales.SalesPurchaseApi;
import group17.api.sales.SalesSetupApi;
import io.restassured.response.Response;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

// PicoContainer supplies a fresh instance to the Sales hooks and steps of each scenario.
public final class SalesContext {
    private static final ObjectMapper JSON = new ObjectMapper();

    // Six random characters keep the names unique, so a test can run again in any order.
    final String suffix = Long.toString(ThreadLocalRandom.current().nextLong(60_466_176L, 2_176_782_336L), 36);

    // Everything created for the scenario, so the hook can delete it.
    final Map<Long, String> createdPlants = new LinkedHashMap<>();
    final Deque<Long> createdCategories = new ArrayDeque<>();

    long plantId;
    String plantName;
    BigDecimal unitPrice;
    int soldQuantity;

    // The last answer of the API, and every refused request in the order it was sent.
    Response response;
    final List<Response> refusals = new ArrayList<>();

    // The newest sale or purchase, then the Admin's sales in the order they were made.
    Long saleId;
    final List<Long> adminSaleIds = new ArrayList<>();
    Long purchaseId;

    private final Map<String, SalesApi> sales = new HashMap<>();
    private SalesSetupApi setup;
    private SalesPurchaseApi purchases;

    /** The Sales API as Admin, Client or Guest. Each role logs in once per scenario. */
    SalesApi sales(String role) { return sales.computeIfAbsent(role, SalesApi::new); }

    SalesApi admin() { return sales("Admin"); }

    SalesPurchaseApi purchases() {
        if (purchases == null) purchases = new SalesPurchaseApi();
        return purchases;
    }

    SalesSetupApi setup() {
        if (setup == null) setup = new SalesSetupApi();
        return setup;
    }

    void receive(Response answer) {
        response = answer;
        if (answer.statusCode() >= 400) refusals.add(answer);
    }

    void sell(String role, int quantity) {
        soldQuantity = quantity;
        receive(sales(role).sell(plantId, quantity));
        if (response.statusCode() == 201) {
            saleId = body().at("/data/id").asLong();
            adminSaleIds.add(saleId);
        }
    }

    JsonNode body() { return body(response); }

    static JsonNode body(Response answer) {
        try {
            return JSON.readTree(answer.asByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
