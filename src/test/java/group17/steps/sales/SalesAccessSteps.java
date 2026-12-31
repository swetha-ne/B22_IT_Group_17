package group17.steps.sales;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.junit.jupiter.api.Assertions.*;

/** Who may use the Sales API, and what a Client sees after the Admin changes a sale. */
public final class SalesAccessSteps {
    private final SalesContext context;

    public SalesAccessSteps(SalesContext context) { this.context = context; }

    @When("someone with an invalid token lists the sales")
    public void invalidToken() { context.response = context.sales("Guest").listWithToken("invalid.token.value"); }

    @Then("the sale is still recorded")
    public void stillRecorded() {
        assertTrue(context.admin().saleIds(context.plantId, context.plantName).contains(context.saleId),
                "Sale " + context.saleId + " is missing");
    }

    @Then("the purchase is no longer in the Client's purchases")
    public void purchaseRemoved() {
        assertFalse(context.purchases().purchaseIds().contains(context.purchaseId),
                "Purchase " + context.purchaseId + " is still listed");
    }
}
