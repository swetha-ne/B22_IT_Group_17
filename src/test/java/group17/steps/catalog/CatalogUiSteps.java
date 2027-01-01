package group17.steps.catalog;

import group17.api.catalog.CatalogApi;
import group17.context.TestContext;
import group17.pages.catalog.*;
import io.cucumber.java.*;
import io.cucumber.java.en.*;
import java.util.*;
import java.util.regex.Pattern;
import static group17.steps.catalog.CatalogChecks.checkCondition;
import static group17.steps.catalog.CatalogChecks.checkEqual;
import static group17.steps.catalog.CatalogChecks.mismatch;

public final class CatalogUiSteps {
    private static final Map<String,String> COLORS = Map.of("orange","#fd7e14", "green","#198754", "red","#dc3545");
    private final TestContext context;
    private CatalogPage catalog;
    private DetailsPage details;
    private List<String> previousNames;
    private CatalogApi fixtureOperator;
    private boolean restoreCedar;

    public CatalogUiSteps(TestContext context) { this.context = context; }

    @Before(value = "@ui and @catalog", order = 10)
    public void preparePages() {
        catalog = new CatalogPage(context.driver());
        details = new DetailsPage(context.driver());
    }

    @After(value = "@ui and @catalog", order = 10)
    public void restoreFixture() {
        if (restoreCedar) fixtureOperator.setCedarStock(4);
    }

    @When("I open {string}")
    public void open(String path) {
        catalog.open(path);
        if (path.equals("/client") || path.equals("/client/plants")) catalog.ready();
    }

    @Then("the path is {string}")
    public void path(String path) { checkEqual(path, catalog.path(), "Browser path"); }

    @Then("the header shows Login and Register")
    public void guestLinks() { checkEqual(List.of("Login","Register"), catalog.guestLinks(), "Guest links"); }

    @Then("the cards are {string}")
    public void names(String names) { checkEqual(List.of(names.split(",")), catalog.names(), "Catalog card names"); }

    @Then("Aster shows Ferns and price 7.50")
    public void asterCard() {
        String category = catalog.category("Aster");
        checkCondition(Set.of("Ferns", "Indoor > Ferns").contains(category),
                "Aster category must be Ferns or Indoor > Ferns; observed " + category);
        checkEqual("7.50", catalog.price("Aster"), "Aster price");
    }

    private void checkStock(StockView view, String label, String color, String state) {
        List<String> failures = new ArrayList<>();
        String expectedColor = COLORS.get(color);
        boolean expectedEnabled = state.equals("enabled");
        if (!Objects.equals(label, view.label())) {
            failures.add(mismatch("Stock label", label, view.label()));
        }
        if (!Objects.equals(expectedColor, view.background())) {
            failures.add(mismatch("Badge colour", expectedColor, view.background()));
        }
        if (!view.buyVisible()) {
            failures.add(mismatch("Buy button is visible", true, view.buyVisible()));
        }
        if (expectedEnabled != view.buyEnabled()) {
            failures.add(mismatch("Buy enabled", expectedEnabled, view.buyEnabled()));
        }
        if (!failures.isEmpty()) {
            throw new AssertionError("Multiple Failures (" + failures.size() + " failures)\n"
                    + String.join("\n", failures));
        }
    }

    @Then("the {string} card shows {string} in {word} with Buy {word}")
    public void cardStock(String name, String label, String color, String state) {
        checkStock(catalog.stock(name), label, color, state);
    }

    @Then("the {string} details show {string} in {word} with Buy {word}")
    public void detailsStock(String name, String label, String color, String state) {
        checkEqual(name, details.name(), "Plant details name");
        checkStock(details.stock(), label, color, state);
    }

    private void checkQuantityHidden(StockView view, int units) {
        // Match a separately displayed quantity; a price such as 7.50 contains digits too.
        Pattern quantity = Pattern.compile("(?<![\\d.,])" + units + "(?![\\d.,])");
        checkCondition(!quantity.matcher(view.visibleText()).find(),
                "Exact quantity should be hidden; visible text: " + view.visibleText());
    }

    @Then("the exact quantity is hidden on the {string} card")
    public void cardQuantity(String name) {
        checkQuantityHidden(catalog.stock(name), name.equals("Aster") ? 0 : 5);
    }

    @Then("the exact quantity is hidden on the details page")
    public void detailsQuantity() { checkQuantityHidden(details.stock(), 5); }

    @When("I remember the first page and select page two")
    public void pageTwo() { previousNames = catalog.names(); catalog.nextPage(); }

    @Then("no first-page plant appears")
    public void noOverlap() {
        checkCondition(Collections.disjoint(previousNames, catalog.names()), "No first-page plant should appear on page two");
    }

    @When("I search for {string}")
    public void search(String text) { catalog.search(text); }

    @Then("the catalog shows No plants found and zero cards")
    public void empty() {
        checkEqual("No plants found", catalog.emptyMessage(), "Empty catalog message");
        checkCondition(catalog.names().isEmpty(), "Expected zero catalog cards");
    }

    @When("I open the category filter")
    public void openFilter() { catalog.openFilter(); }

    @Then("Indoor groups Ferns and Vines and Outdoor groups Herbs")
    public void groups() {
        checkEqual(Map.of("Indoor",List.of("All Indoor","Ferns","Vines"),
                "Outdoor",List.of("All Outdoor","Herbs")), catalog.groups(), "Category filter groups");
    }

    @When("I choose category {string}")
    public void filter(String category) { catalog.chooseCategory(category); }

    @When("I sort by ascending price")
    public void sort() { catalog.sortByLowestPrice(); }

    @Then("their prices are {string}")
    public void prices(String prices) { checkEqual(List.of(prices.split(",")), catalog.prices(), "Catalog card prices"); }

    @When("I open the plant named {string}")
    public void openPlant(String name) { catalog.openPlant(name); }

    @Then("the details category path is {string}")
    public void categoryPath(String path) { checkEqual(path, details.category(), "Details category path"); }

    @Then("the missing-plant message is {string}")
    public void missing(String message) { checkEqual(message, details.missingMessage(), "Missing-plant message"); }

    @When("the fixture operator changes Cedar stock from four to five")
    public void changeStock() {
        fixtureOperator = new CatalogApi("Admin");
        var before = fixtureOperator.get("/api/admin/plants/11", "");
        checkEqual(200, before.statusCode(), "Cedar fixture lookup HTTP status");
        var plant = before.jsonPath();
        checkEqual("Cedar", plant.getString("data.name"), "Cedar fixture name");
        checkEqual(4, plant.getInt("data.categoryId"), "Cedar fixture category ID");
        checkEqual(3.25, plant.getDouble("data.price"), "Cedar fixture price");
        checkEqual(4, plant.getInt("data.quantity"), "Cedar fixture quantity");
        restoreCedar = true;
        fixtureOperator.setCedarStock(5);
    }

    @When("I refresh the catalog")
    public void refresh() { catalog.refresh(); }

    @Then("the catalog resolves to page {int} with {string} and {string}")
    public void pageResult(int page, String summary, String names) {
        checkEqual("page=" + page + " | active=" + page + " | " + summary + " | " + names,
                catalog.pageResult(), "Catalog pagination state");
    }

    @When("I enter zero on Cedar's Buy form and confirm")
    public void confirmZero() {
        var form = new CatalogBuyPage(context.driver());
        form.open("/client/plants/11/buy");
        checkEqual("Cedar", form.plantName(), "Buy form plant name");
        form.confirmZero();
    }

    @Then("the Buy form quantity error is {string}")
    public void quantityError(String message) {
        checkEqual(message, new CatalogBuyPage(context.driver()).error(), "Buy form quantity error");
    }
}
