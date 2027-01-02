package group17.steps.sales;

import group17.context.TestContext;
import group17.pages.sales.PageText;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/** The application name, and how the pages show big numbers. */
public final class PageTextUiSteps {
    private final TestContext browser;
    private final SalesContext context;
    private final List<String> summaries = new ArrayList<>();

    public PageTextUiSteps(TestContext browser, SalesContext context) {
        this.browser = browser;
        this.context = context;
    }

    // In Jenkins, 224168a.sql adds these plants. Creating them through the API would be too slow.
    @Given("there are {int} or more plants")
    public void manyPlants(int minimum) {
        int plants = context.setup().countPlants();
        if (plants < minimum) {
            throw new IllegalStateException("This test needs " + minimum + " plants, but the app has only " + plants);
        }
    }

    @When("the Admin opens the Dashboard")
    public void openDashboard() { page().openDashboard(); }

    @When("the Admin opens the Plants page")
    public void openPlants() {
        page().openPlants();
        summaries.add(page().summary());
    }

    @When("a visitor opens the Plant Catalog")
    public void openCatalog() {
        page().openCatalog();
        summaries.add(page().summary());
    }

    @Then("the browser tab shows {string}")
    public void browserTab(String title) { assertEquals(title, page().browserTab()); }

    @Then("the top bar shows {string}")
    public void applicationName(String name) { assertEquals(name, page().applicationName()); }

    // The Plants page lists 10 plants per page, and the Plant Catalog 12.
    @Then("both pages show the total number of plants with a thousands separator")
    public void plantTotals() {
        String total = String.format(Locale.UK, "%,d plants", context.setup().countPlants());
        assertEquals(List.of("Showing 1–10 of " + total, "Showing 1–12 of " + total), summaries);
    }

    private PageText page() { return new PageText(browser.driver()); }
}
