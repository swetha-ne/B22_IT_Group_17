package group17.steps.sales;

import group17.config.Settings;
import group17.context.TestContext;
import group17.pages.sales.MyPurchasesPage;
import group17.pages.sales.SalesPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Deleting on the Sales page, and what the Client then sees on My Purchases. */
public final class DeleteSaleUiSteps {
    private final TestContext browser;
    private final SalesContext context;
    private String question;

    public DeleteSaleUiSteps(TestContext browser, SalesContext context) {
        this.browser = browser;
        this.context = context;
    }

    @Given("the Client sees the purchase on the My Purchases page")
    public void seesPurchase() { assertTrue(purchases().contains(context.purchaseId), "The new purchase is not listed"); }

    @When("the Admin clicks Delete on the sale")
    public void clickDelete() {
        page().open();
        page().search(context.suffix);
        question = page().clickDelete(context.saleId);
    }

    @When("the Admin chooses {string}")
    public void choose(String button) {
        switch (button) {
            case "Cancel" -> page().cancelDelete();
            case "Delete" -> page().confirmDelete();
            default -> throw new IllegalArgumentException("No button called " + button);
        }
    }

    @When("the Client opens the My Purchases page")
    public void openPurchases() { purchasesPage().open(); }

    @Then("the Admin is asked to confirm deleting {int} of the plant sold to {string}")
    public void question(int quantity, String customer) {
        assertEquals("Are you sure you want to delete the sale of " + quantity + " × \"" + context.plantName + "\" to "
                + customer + "? The quantity will be returned to stock.", question);
    }

    @Then("the sale is still listed and no message is shown")
    public void stillListed() {
        assertEquals(List.of(context.saleId), page().rows().stream().map(SalesPage.Row::id).toList());
        assertFalse(page().hasMessage(), "A message is shown");
    }

    @Then("the Sales page shows the message {string}")
    public void message(String message) { assertEquals(message, page().message()); }

    @Then("the purchase is gone from the My Purchases page")
    public void purchaseGone() { assertFalse(purchases().contains(context.purchaseId), "The purchase is still listed"); }

    @Then("the My Purchases page shows only the Client's own purchases")
    public void onlyOwnPurchases() {
        String client = Settings.credential("Client", "USERNAME");
        assertEquals(context.admin().countSalesTo(client), purchasesPage().total(), "Number of purchases of " + client);
    }

    private List<Long> purchases() {
        purchasesPage().open();
        return purchasesPage().purchaseIds();
    }

    private SalesPage page() { return new SalesPage(browser.driver()); }

    private MyPurchasesPage purchasesPage() { return new MyPurchasesPage(browser.driver()); }
}
