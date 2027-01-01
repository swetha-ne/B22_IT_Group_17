package group17.steps.sales;

import group17.config.Settings;
import group17.context.TestContext;
import group17.pages.sales.MyPurchasesPage;
import group17.pages.sales.SalesPage;
import group17.pages.sales.SellPlantPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static group17.steps.sales.SalesChecks.*;
import static org.junit.jupiter.api.Assertions.*;

/** Deleting on the Sales page, and what the Client then sees on My Purchases. */
public final class DeleteSaleUiSteps {
    private record AfterCancel(List<Long> sales, int stock, boolean hasMessage) {}

    private final TestContext browser;
    private final SalesContext context;
    private final List<String> questions = new ArrayList<>();
    private AfterCancel afterCancel;

    public DeleteSaleUiSteps(TestContext browser, SalesContext context) {
        this.browser = browser;
        this.context = context;
    }

    @Given("the Client sees the purchase on the My Purchases page")
    public void seesPurchase() { assertTrue(purchases().contains(context.purchaseId), "The new purchase is not listed"); }

    @When("the Admin clicks Delete on the sale and chooses {string}")
    public void delete(String button) {
        page().open();
        page().search(context.suffix);
        questions.add(page().clickDelete(context.saleId));
        switch (button) {
            case "Cancel" -> {
                page().cancelDelete();
                afterCancel = new AfterCancel(page().rows().stream().map(SalesPage.Row::id).toList(),
                        context.setup().stockOf(context.plantId), page().hasMessage());
            }
            case "Delete" -> page().confirmDelete();
            default -> throw new IllegalArgumentException("No button called " + button);
        }
    }

    @Then("the Admin is asked each time to confirm deleting {int} of the plant sold to {string}")
    public void question(int quantity, String customer) {
        String question = "Are you sure you want to delete the sale of " + quantity + " × \"" + context.plantName
                + "\" to " + customer + "? The quantity will be returned to stock.";
        assertEquals(Collections.nCopies(questions.size(), question), questions);
    }

    @Then("Cancel keeps the sale and the stock of {int}, and shows no message")
    public void cancelled(int stock) {
        assertEquals(new AfterCancel(List.of(context.saleId), stock, false), afterCancel);
    }

    @Then("the Sales page shows the message {string}")
    public void message(String message) { assertEquals(message, page().message()); }

    @Then("the purchase is gone from the My Purchases page")
    public void purchaseGone() { assertFalse(purchases().contains(context.purchaseId), "The purchase is still listed"); }

    // The page is still on My Purchases. Both checks always run, so one bug cannot hide the other.
    @Then("the Client sees only their own purchases, and the Plant list has {int} of the plant in stock")
    public void ownPurchasesAndStock(int stock) {
        String client = Settings.credential("Client", "USERNAME");
        int purchasesShown = purchasesPage().total();
        SellPlantPage sellPlantPage = new SellPlantPage(browser.driver());
        sellPlantPage.open();
        assertAll(
                () -> assertEquals(context.admin().countSalesTo(client), purchasesShown, "Number of purchases of " + client),
                () -> plantListStock(context, sellPlantPage, stock));
    }

    private List<Long> purchases() {
        purchasesPage().open();
        return purchasesPage().purchaseIds();
    }

    private SalesPage page() { return new SalesPage(browser.driver()); }

    private MyPurchasesPage purchasesPage() { return new MyPurchasesPage(browser.driver()); }
}
