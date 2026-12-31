package group17.steps.sales;

import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.math.BigDecimal;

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
    public void sellNothing() { context.response = context.admin().sellWithEmptyBody(); }

    @When("the {word} deletes the sale")
    public void delete(String role) {
        if (context.saleId == null) throw new IllegalStateException("There is no sale to delete");
        context.response = context.sales(role).delete(context.saleId);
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

    @Then("the request is refused with status {int} and message {string}")
    public void refused(int status, String message) { envelope(context, status, false, message); }

    @Then("the request is refused with status {int}")
    public void refused(int status) {
        assertEquals(status, context.response.statusCode(), context.response.asString());
        assertFalse(context.body().path("success").booleanValue());
    }

    @Then("the {string} field error is {string}")
    public void fieldError(String field, String message) {
        assertEquals(message, context.body().path("errors").path(field).textValue(), context.response.asString());
    }

    @Then("the plant is not on the in-stock list")
    public void notInStock() {
        assertFalse(context.setup().plantIdsInStock().contains(context.plantId), context.plantName + " is still listed");
    }
}
