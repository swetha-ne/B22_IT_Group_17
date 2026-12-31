package group17.steps.sales;

import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public final class SalesApiSteps {
    private final SalesContext context;

    public SalesApiSteps(SalesContext context) { this.context = context; }

    @Given("the Admin is logged in to the Sales API")
    public void login() { context.admin(); }

    @When("the Admin sells {int} of the plant")
    public void sell(int quantity) {
        context.soldQuantity = quantity;
        context.response = context.admin().sell(context.plantId, quantity);
        context.saleId = context.response.statusCode() == 201 ? context.body().at("/data/id").asLong() : null;
    }

    @When("the Admin sells without giving a plant or a quantity")
    public void sellNothing() { context.response = context.admin().sellWithEmptyBody(); }

    @When("the Admin deletes the sale")
    public void delete() {
        if (context.saleId == null) throw new IllegalStateException("There is no sale to delete");
        context.response = context.admin().delete(context.saleId);
    }

    @Then("the sale is accepted with a total price of {bigdecimal}")
    public void accepted(BigDecimal total) {
        status(201, true, "Sale completed successfully");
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
        status(200, true, "Sale deleted successfully");
        assertFalse(context.body().has("data"), "A delete must not return data");
    }

    @Then("the request is refused with status {int} and message {string}")
    public void refused(int status, String message) { status(status, false, message); }

    @Then("the {string} field error is {string}")
    public void fieldError(String field, String message) {
        assertEquals(message, context.body().path("errors").path(field).textValue(), context.response.asString());
    }

    @Then("the plant is not on the in-stock list")
    public void notInStock() {
        assertFalse(context.setup().plantIdsInStock().contains(context.plantId), context.plantName + " is still listed");
    }

    private void status(int status, boolean success, String message) {
        assertEquals(status, context.response.statusCode(), context.response.asString());
        assertEquals(success, context.body().path("success").booleanValue());
        assertEquals(message, context.body().path("message").textValue());
    }

    // 37.5 and 37.50 are the same amount.
    private static void money(BigDecimal expected, JsonNode actual) {
        assertTrue(actual.isNumber() && expected.compareTo(actual.decimalValue()) == 0,
                "Expected " + expected + " but was " + actual);
    }
}
