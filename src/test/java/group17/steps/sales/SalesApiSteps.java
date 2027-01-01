package group17.steps.sales;

import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static group17.steps.sales.SalesChecks.*;
import static org.junit.jupiter.api.Assertions.*;

public final class SalesApiSteps {
    private final SalesContext context;

    public SalesApiSteps(SalesContext context) { this.context = context; }

    @Given("the Admin is logged in to the Sales API")
    public void login() { context.admin(); }

    @When("the {word} sells {int} of the plant")
    public void sell(String role, int quantity) { context.sell(role, quantity); }

    @When("the Admin sells without giving a plant or a quantity")
    public void sellNothing() { context.receive(context.admin().sellWithEmptyBody()); }

    @When("the {word} deletes the sale")
    public void delete(String role) {
        if (context.saleId == null) throw new IllegalStateException("There is no sale to delete");
        context.receive(context.sales(role).delete(context.saleId));
    }

    @Then("the sale is accepted with a total price of {bigdecimal}")
    public void accepted(BigDecimal total) {
        envelope(context, 201, true, "Sale completed successfully");
        JsonNode sale = context.body().path("data");
        assertEquals(context.plantName, sale.path("plantName").textValue());
        assertEquals(context.soldQuantity, sale.path("quantity").intValue());
        money(context.unitPrice, sale.path("unitPrice"));
        money(total, sale.path("totalPrice"));
        assertEquals("Admin", sale.path("customer").textValue());
        assertEquals("ADMIN", sale.path("customerType").textValue());
        assertTrue(sale.path("soldDate").asText().endsWith("Z"), "Sold date is not in UTC: " + sale.path("soldDate"));
    }

    @Then("the sale is deleted")
    public void deleted() {
        envelope(context, 200, true, "Sale deleted successfully");
        assertFalse(context.body().has("data"), "A delete must not return data");
    }

    // One row for each refused request, in the order they were sent. An empty cell means no such error.
    @Then("the API answers with these errors:")
    public void errors(DataTable table) {
        List<Map<String, String>> expected = table.asMaps();
        Set<String> columns = expected.getFirst().keySet();
        assertEquals(expected, context.refusals.stream().map(refusal -> describe(refusal, columns)).toList());
    }

    @Then("the plant is not on the in-stock list")
    public void notInStock() {
        assertFalse(context.setup().plantIdsInStock().contains(context.plantId), context.plantName + " is still listed");
    }

    private static Map<String, String> describe(Response refusal, Set<String> columns) {
        JsonNode body = SalesContext.body(refusal);
        assertFalse(body.path("success").booleanValue(), refusal.asString());
        Map<String, String> answer = new HashMap<>();
        for (String column : columns) {
            answer.put(column, switch (column) {
                case "status" -> String.valueOf(refusal.statusCode());
                case "message" -> body.path("message").textValue();
                default -> body.path("errors").path(column.replace(" error", "")).textValue();
            });
        }
        return answer;
    }
}
