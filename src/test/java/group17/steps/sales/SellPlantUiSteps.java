package group17.steps.sales;

import group17.context.TestContext;
import group17.pages.sales.SalesPage;
import group17.pages.sales.SellPlantPage;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Selling on the Sell Plant page. */
public final class SellPlantUiSteps {
    private final TestContext browser;
    private final SalesContext context;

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

    @When("the Admin submits the Sell Plant page")
    public void submit() { page().submit(); }

    @When("the Admin opens the Sell Plant page")
    public void open() { page().open(); }

    @When("the Admin clicks Sell Plant on the Sales page")
    public void openFromSalesPage() { salesPage().clickSellPlant(); }

    @Then("the Plant list offers these plants, in this order:")
    public void plants(DataTable table) {
        List<String> expected = table.asMaps().stream()
                .map(row -> label(row.get("name") + " " + context.suffix, row.get("stock"))).toList();
        assertEquals(expected, page().plantsWith(context.suffix));
    }

    @Then("the Plant list shows the plant with {int} in stock")
    public void plantStock(int stock) {
        assertEquals(List.of(label(context.plantName, String.valueOf(stock))), page().plantsWith(context.plantName));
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

    private static String label(String plant, String stock) { return plant + " (Stock: " + stock + ")"; }
}
