package group17.steps.sales;

import group17.context.TestContext;
import group17.pages.sales.SalesPage;
import group17.pages.sales.SellPlantPage;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static group17.steps.sales.SalesChecks.*;
import static org.junit.jupiter.api.Assertions.*;

/** Selling on the Sell Plant page. */
public final class SellPlantUiSteps {
    private final TestContext browser;
    private final SalesContext context;
    private final List<Map<String, String>> quantityErrors = new ArrayList<>();

    public SellPlantUiSteps(TestContext browser, SalesContext context) {
        this.browser = browser;
        this.context = context;
    }

    @Given("the Admin fills in {string} of the plant on the Sell Plant page")
    public void fillIn(String quantity) {
        page().open();
        page().fillIn(context.plantId, quantity);
    }

    @Given("a second browser tab sells {string} of the plant")
    public void sellInSecondTab(String quantity) {
        page().inSecondTab(() -> {
            sell(quantity);
            assertEquals("Sale completed successfully", salesPage().message(), "Sale in the second tab");
        });
    }

    @When("the Admin sells {string} of the plant on the Sell Plant page")
    public void sell(String quantity) {
        fillIn(quantity);
        page().submit();
    }

    // The page must stay open after each error, because the next quantity is typed into the same form.
    @When("the Admin tries to sell these quantities of the plant on the Sell Plant page:")
    public void tryQuantities(List<String> quantities) {
        page().open();
        for (String quantity : quantities) {
            page().fillIn(context.plantId, quantity);
            page().submit();
            String error = page().error("Quantity") + (page().isErrorRed("Quantity") ? "" : " (not red)");
            quantityErrors.add(Map.of("quantity", quantity, "error", error));
        }
    }

    @When("the Admin submits the Sell Plant page")
    public void submit() { page().submit(); }

    @When("the Admin opens the Sell Plant page")
    public void open() { page().open(); }

    @Then("the Plant list offers these plants, in this order:")
    public void plants(DataTable table) {
        List<String> expected = table.asMaps().stream()
                .map(row -> label(row.get("name") + " " + context.suffix, row.get("stock"))).toList();
        assertEquals(expected, page().plantsWith(context.suffix));
    }

    @Then("the Sell Plant button opens a Plant list with {int} of the plant in stock")
    public void plantStock(int stock) {
        salesPage().clickSellPlant();
        plantListStock(context, page(), stock);
    }

    @Then("the newest sale listed is {int} of the plant for {string} to {string}")
    public void newestSale(int quantity, String total, String customer) {
        SalesPage.Row row = salesPage().rows().getFirst();
        assertEquals(List.of(context.plantName, String.valueOf(quantity), total, customer),
                List.of(row.plant(), row.quantity(), row.total(), row.customer()));
    }

    @Then("the Sell Plant page shows the {word} error {string}")
    public void error(String field, String message) {
        assertEquals(message, page().error(field));
        assertTrue(page().isErrorRed(field), "The " + field + " error is not red");
    }

    @Then("the Sell Plant page shows these Quantity errors in red:")
    public void quantityErrors(DataTable table) { assertEquals(table.asMaps(), quantityErrors); }

    @Then("the Sell Plant page shows the message {string}")
    public void message(String message) { assertEquals(message, page().message()); }

    @Then("the Sell Plant page stays open")
    public void staysOpen() { assertEquals(SellPlantPage.PATH, page().path()); }

    @Then("only {int} sale is recorded for the plant")
    public void salesRecorded(int count) {
        assertEquals(count, context.admin().saleIds(context.plantId, context.plantName).size());
    }

    private SellPlantPage page() { return new SellPlantPage(browser.driver()); }

    private SalesPage salesPage() { return new SalesPage(browser.driver()); }
}
