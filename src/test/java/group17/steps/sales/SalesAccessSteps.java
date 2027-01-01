package group17.steps.sales;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Who may use the Sales API, and what a Client sees after the Admin changes a sale. */
public final class SalesAccessSteps {
    private final SalesContext context;

    public SalesAccessSteps(SalesContext context) { this.context = context; }

    @When("someone with an invalid token lists the sales")
    public void invalidToken() { context.receive(context.sales("Guest").listWithToken("invalid.token.value")); }

    @Then("the Admin's sale is still the only sale of the plant")
    public void stillRecorded() {
        assertEquals(List.of(context.saleId), context.admin().saleIds(context.plantId, context.plantName),
                "Sale IDs of " + context.plantName);
    }

    @Then("the purchase is no longer in the Client's purchases")
    public void purchaseRemoved() {
        assertFalse(context.purchases().purchaseIds().contains(context.purchaseId),
                "Purchase " + context.purchaseId + " is still listed");
    }
}
