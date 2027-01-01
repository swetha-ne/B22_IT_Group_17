package group17.steps.catalog;

import group17.api.catalog.CatalogApi;
import group17.context.TestContext;
import group17.pages.catalog.*;
import io.cucumber.java.*;
import io.cucumber.java.en.*;
import java.util.*;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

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
    public void path(String path) { assertEquals(path, catalog.path()); }

    @Then("the header shows Login and Register")
    public void guestLinks() { assertEquals(List.of("Login","Register"), catalog.guestLinks()); }

    @Then("the cards are {string}")
    public void names(String names) { assertEquals(List.of(names.split(",")), catalog.names()); }

    @Then("Aster shows Ferns and price 7.50")
    public void asterCard() {
        assertTrue(Set.of("Ferns", "Indoor > Ferns").contains(catalog.category("Aster")));
        assertEquals("7.50", catalog.price("Aster"));
    }

    private void assertStock(StockView view, String label, String color, String state) {
        assertAll(() -> assertEquals(label, view.label(), "Stock label"),
                () -> assertEquals(COLORS.get(color), view.background(), "Badge colour"),
                () -> assertTrue(view.buyVisible(), "Buy button is visible"),
                () -> assertEquals(state.equals("enabled"), view.buyEnabled(), "Buy enabled"));
    }

    @Then("the {string} card shows {string} in {word} with Buy {word}")
    public void cardStock(String name, String label, String color, String state) {
        assertStock(catalog.stock(name), label, color, state);
    }

    @Then("the {string} details show {string} in {word} with Buy {word}")
    public void detailsStock(String name, String label, String color, String state) {
        assertEquals(name, details.name());
        assertStock(details.stock(), label, color, state);
    }

    private void assertQuantityHidden(StockView view, int units) {
        // Match a separately displayed quantity; a price such as 7.50 contains digits too.
        Pattern quantity = Pattern.compile("(?<![\\d.,])" + units + "(?![\\d.,])");
        assertFalse(quantity.matcher(view.visibleText()).find(), view.visibleText());
    }

    @Then("the exact quantity is hidden on the {string} card")
    public void cardQuantity(String name) {
        assertQuantityHidden(catalog.stock(name), name.equals("Aster") ? 0 : 5);
    }

    @Then("the exact quantity is hidden on the details page")
    public void detailsQuantity() { assertQuantityHidden(details.stock(), 5); }

    @When("I remember the first page and select page two")
    public void pageTwo() { previousNames = catalog.names(); catalog.nextPage(); }

    @Then("no first-page plant appears")
    public void noOverlap() { assertTrue(Collections.disjoint(previousNames, catalog.names())); }

    @When("I search for {string}")
    public void search(String text) { catalog.search(text); }

    @Then("the catalog shows No plants found and zero cards")
    public void empty() {
        assertEquals("No plants found", catalog.emptyMessage());
        assertTrue(catalog.names().isEmpty());
    }

    @When("I open the category filter")
    public void openFilter() { catalog.openFilter(); }

    @Then("Indoor groups Ferns and Vines and Outdoor groups Herbs")
    public void groups() {
        assertEquals(Map.of("Indoor",List.of("All Indoor","Ferns","Vines"),
                "Outdoor",List.of("All Outdoor","Herbs")), catalog.groups());
    }

    @When("I choose category {string}")
    public void filter(String category) { catalog.chooseCategory(category); }

    @When("I sort by ascending price")
    public void sort() { catalog.sortByLowestPrice(); }

    @Then("their prices are {string}")
    public void prices(String prices) { assertEquals(List.of(prices.split(",")), catalog.prices()); }

    @When("I open the plant named {string}")
    public void openPlant(String name) { catalog.openPlant(name); }

    @Then("the details category path is {string}")
    public void categoryPath(String path) { assertEquals(path, details.category()); }

    @Then("the missing-plant message is {string}")
    public void missing(String message) { assertEquals(message, details.missingMessage()); }

    @When("the fixture operator changes Cedar stock from four to five")
    public void changeStock() {
        fixtureOperator = new CatalogApi("Admin");
        var before = fixtureOperator.get("/api/admin/plants/11", "");
        before.then().statusCode(200);
        var plant = before.jsonPath();
        assertEquals("Cedar", plant.getString("data.name"));
        assertEquals(4, plant.getInt("data.categoryId"));
        assertEquals(3.25, plant.getDouble("data.price"));
        assertEquals(4, plant.getInt("data.quantity"));
        restoreCedar = true;
        fixtureOperator.setCedarStock(5);
    }

    @When("I refresh the catalog")
    public void refresh() { catalog.refresh(); }

    @Then("the catalog resolves to page {int} with {string} and {string}")
    public void pageResult(int page, String summary, String names) {
        assertEquals("page=" + page + " | active=" + page + " | " + summary + " | " + names,
                catalog.pageResult());
    }

    @When("I enter zero on Cedar's Buy form and confirm")
    public void confirmZero() {
        var form = new CatalogBuyPage(context.driver());
        form.open("/client/plants/11/buy");
        assertEquals("Cedar", form.plantName());
        form.confirmZero();
    }

    @Then("the Buy form quantity error is {string}")
    public void quantityError(String message) {
        assertEquals(message, new CatalogBuyPage(context.driver()).error());
    }
}
