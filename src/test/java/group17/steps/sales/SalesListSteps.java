package group17.steps.sales;

import com.fasterxml.jackson.databind.JsonNode;
import group17.config.Settings;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static group17.steps.sales.SalesChecks.*;
import static org.junit.jupiter.api.Assertions.*;

/** Listing, searching and filtering sales through the API. */
public final class SalesListSteps {
    private final SalesContext context;
    private final List<Response> searches = new ArrayList<>();
    private final Map<String, Response> byCustomerType = new HashMap<>();

    public SalesListSteps(SalesContext context) { this.context = context; }

    @When("the {word} lists the sales")
    public void list(String role) { context.receive(context.sales(role).list(Map.of())); }

    @When("the Admin searches the sales for {string}")
    public void search(String text) {
        context.receive(context.admin().list(Map.of("search", text, "size", 100)));
        searches.add(context.response);
    }

    @When("the Admin filters the sales by each of these customer types:")
    public void filterByType(List<String> types) {
        for (String type : types) {
            filter(Map.of("customerType", type));
            byCustomerType.put(type, context.response);
        }
    }

    @When("the Admin filters the sales from {string} to {string}")
    public void filterByDate(String from, String to) { filter(Map.of("soldFrom", date(from), "soldTo", date(to))); }

    @When("the Admin lists the plants in stock")
    public void plantsInStock() { context.receive(context.setup().plantsInStock()); }

    @Then("page {int} of the sales list shows up to {int} sales")
    public void page(int page, int size) {
        int shown = rows().size();
        JsonNode data = context.body().path("data");
        int total = data.path("totalElements").intValue();
        assertEquals(page, data.path("page").intValue());
        assertEquals(size, data.path("size").intValue());
        assertEquals(Math.min(size, total), shown, "Sales on the page, out of " + total);
        assertEquals((total + size - 1) / size, data.path("totalPages").intValue(), "Total pages");
        assertTrue(data.path("first").booleanValue());
        assertEquals(total <= size, data.path("last").booleanValue(), "Last page");
    }

    @Then("the newest sales are listed first")
    public void newestFirst() {
        List<Instant> dates = new ArrayList<>();
        rows().forEach(sale -> dates.add(Instant.parse(sale.path("soldDate").asText())));
        assertEquals(dates.stream().sorted(Comparator.reverseOrder()).toList(), dates);
        assertEquals(context.adminSaleIds.reversed(), ids().subList(0, context.adminSaleIds.size()), "This scenario's sales");
    }

    @Then("each search lists every Admin sale and no Client purchase")
    public void onlyAdminSales() {
        context.response = context.admin().list(Map.of("customerType", "ADMIN"));
        int adminSales = context.body().at("/data/totalElements").intValue();
        for (Response search : searches) {
            context.response = search;
            rows().forEach(sale -> assertEquals("Admin", sale.path("customer").textValue(), sale.toString()));
            assertTrue(ids().containsAll(context.adminSaleIds), "This scenario's Admin sale is missing");
            assertFalse(ids().contains(context.purchaseId), "This scenario's Client purchase is listed");
            assertEquals(adminSales, context.body().at("/data/totalElements").intValue(), "Number of Admin sales");
        }
    }

    @Then("these sales are listed for each customer type:")
    public void customers(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String type = row.get("customer type");
            String roles = row.get("sales");
            List<String> expected = new ArrayList<>();
            if (roles.contains("Client")) {
                expected.add(context.purchaseId + " CLIENT " + Settings.credential("Client", "USERNAME"));
            }
            if (roles.contains("Admin")) expected.add(context.adminSaleIds.getFirst() + " ADMIN Admin");
            context.response = byCustomerType.get(type);
            List<String> actual = new ArrayList<>();
            rows().forEach(sale -> actual.add(sale.path("id").asLong() + " " + sale.path("customerType").textValue()
                    + " " + sale.path("customer").textValue()));
            assertEquals(expected, actual, "Customer type " + type + ", newest first");
        }
    }

    @Then("only the sale of the plant is listed")
    public void onlyTheSale() {
        rows();
        assertEquals(List.of(context.saleId), ids());
    }

    @Then("the sales list is empty")
    public void empty() { assertEquals(0, rows().size()); }

    @Then("the sales of the plant show these prices, newest first:")
    public void prices(DataTable table) {
        context.response = context.admin().list(Map.of("search", context.plantName));
        JsonNode sales = rows();
        List<Map<String, String>> expected = table.asMaps();
        assertEquals(expected.size(), sales.size(), "Sales of " + context.plantName);
        for (int i = 0; i < expected.size(); i++) {
            money(new BigDecimal(expected.get(i).get("unit price")), sales.get(i).path("unitPrice"));
            money(new BigDecimal(expected.get(i).get("total price")), sales.get(i).path("totalPrice"));
        }
    }

    @Then("only these plants are offered, in this order:")
    public void offered(DataTable table) {
        envelope(context, 200, true, "In-stock plants retrieved successfully");
        List<String> expected = table.asMaps().stream()
                .map(row -> row.get("name") + " " + context.suffix + " (Stock: " + row.get("stock") + ")").toList();
        List<String> actual = new ArrayList<>();
        context.body().path("data").forEach(plant -> {
            if (context.createdPlants.containsKey(plant.path("id").asLong())) actual.add(plant.path("label").textValue());
        });
        assertEquals(expected, actual);
    }

    // When the scenario has a plant, its unique name keeps other sales out of the result.
    private void filter(Map<String, String> filters) {
        Map<String, Object> query = new HashMap<>(filters);
        if (context.plantName != null) query.put("search", context.plantName);
        context.receive(context.admin().list(query));
    }

    // The app filters by Sri Lanka calendar days (SRS 4.9).
    private static String date(String text) {
        return text.equals("today") ? LocalDate.now(ZoneId.of("Asia/Colombo")).toString() : text;
    }

    private JsonNode rows() {
        envelope(context, 200, true, "Sales retrieved successfully");
        return context.body().path("data").path("content");
    }

    private List<Long> ids() {
        List<Long> ids = new ArrayList<>();
        context.body().path("data").path("content").forEach(sale -> ids.add(sale.path("id").asLong()));
        return ids;
    }
}
