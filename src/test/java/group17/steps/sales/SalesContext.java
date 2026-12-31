package group17.steps.sales;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import group17.api.sales.SalesApi;
import group17.api.sales.SalesSetupApi;
import io.restassured.response.Response;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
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
    Long saleId;
    Response response;

    private SalesApi admin;
    private SalesSetupApi setup;

    SalesApi admin() {
        if (admin == null) admin = new SalesApi("Admin");
        return admin;
    }

    SalesSetupApi setup() {
        if (setup == null) setup = new SalesSetupApi();
        return setup;
    }

    JsonNode body() {
        try {
            return JSON.readTree(response.asByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
