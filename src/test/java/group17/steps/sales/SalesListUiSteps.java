package group17.steps.sales;

import group17.config.Settings;
import group17.context.TestContext;
import group17.pages.sales.SalesPage;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Viewing, searching, filtering and sorting on the Sales page. */
public final class SalesListUiSteps {
    // Pages show dates in Sri Lanka time, for example "26 Nov 2026, 09:42" (SRS 2.5).
    private static final ZoneId SRI_LANKA = ZoneId.of("Asia/Colombo");
    private static final DateTimeFormatter SOLD_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.UK);

    // What the page listed after each choice, such as a search text, a customer type or a date.
    private record View(String choice, List<SalesPage.Row> rows, String emptyMessage) {}

    private final TestContext browser;
    private final SalesContext context;
    private final List<View> views = new ArrayList<>();
    private final List<String> redirects = new ArrayList<>();
    private final List<SalesPage.Row> salesShownToVisitor = new ArrayList<>();

    public SalesListUiSteps(TestContext browser, SalesContext context) {
        this.browser = browser;
        this.context = context;
    }

    // Every plant name of the scenario ends with the same unique text.
    @Given("the Admin opens the Sales page and finds this test's sales")
    public void onlyTestSales() {
        page().open();
        page().search(context.suffix);
        remember(page().customerType());
    }

    @When("the Admin opens the Sales page")
    public void openPage() { page().open(); }

    @When("the Admin searches the Sales page for {string}")
    public void search(String text) {
        page().search(text);
        remember(text);
    }

    @When("the Admin searches the Sales page by plant name for {string}")
    public void searchPlant(String part) {
        page().search(part + " " + context.suffix.toUpperCase(Locale.ROOT));
        remember(part);
    }

    @When("the Admin selects the customer type {string}")
    public void selectType(String type) {
        page().filterByCustomerType(type);
        remember(type);
    }

    @When("the Admin selects sold dates from {string} to {string}")
    public void selectDates(String from, String to) {
        page().filterByDate(date(from), date(to));
        remember(from);
    }

    @When("the Admin sorts the sales by {string} in {word} order")
    public void sort(String column, String direction) {
        page().clickColumn(column);
        remember(direction);
    }

    @When("the Admin goes to page {int} of the Sales page")
    public void goToPage(int number) {
        page().goToPage(number);
        remember("page " + number);
    }

    @When("the visitor opens {string}")
    public void visit(String path) {
        page().open(path);
        redirects.add(page().redirectedTo());
        salesShownToVisitor.addAll(page().rows());
    }

    @Then("the Sales page has these columns:")
    public void columns(List<String> expected) { assertEquals(expected, page().columns()); }

    @Then("the Sales page lists these sales:")
    public void sales(DataTable table) {
        assertEquals(table.asMaps().stream().map(this::expectedSale).toList(),
                page().rows().stream().map(SalesListUiSteps::shownSale).toList());
    }

    // The choices are in the order they were made. An empty list shows its message in the plant column.
    @Then("the Sales page lists these sales for each choice:")
    public void salesForEachChoice(DataTable table) {
        List<String> choices = table.asMaps().stream().map(row -> row.get("choice")).toList();
        List<String> expected = table.asMaps().stream().map(row -> row.get("choice") + ": "
                + (row.get("quantity") == null ? row.get("plant") : expectedSale(row))).toList();
        List<String> actual = new ArrayList<>();
        for (View view : views) {
            if (!choices.contains(view.choice())) continue;
            if (view.rows().isEmpty()) actual.add(view.choice() + ": " + view.emptyMessage());
            view.rows().forEach(row -> actual.add(view.choice() + ": " + shownSale(row)));
        }
        assertEquals(expected, actual);
    }

    @Then("the total prices in {word} order are {string}")
    public void totals(String direction, String expected) {
        assertEquals(List.of(expected.split(", ")), rowsFor(direction).stream().map(SalesPage.Row::total).toList());
    }

    @Then("each sale shows when it was sold, in Sri Lanka time")
    public void soldDates() {
        for (SalesPage.Row row : page().rows()) {
            LocalDateTime sold = LocalDateTime.parse(row.soldDate(), SOLD_DATE);
            long minutes = Duration.between(sold, LocalDateTime.now(SRI_LANKA)).toMinutes();
            assertTrue(minutes >= 0 && minutes < 5, "Sold just now, but the page shows " + row.soldDate());
        }
    }

    @Then("each sale has a Delete button")
    public void deleteButtons() {
        List<SalesPage.Row> rows = page().rows();
        assertFalse(rows.isEmpty(), "No sales are listed");
        assertTrue(rows.stream().allMatch(SalesPage.Row::canDelete), "A Delete button is missing");
    }

    @Then("the {string} button is shown")
    public void sellButton(String label) { assertEquals(label, page().sellButton()); }

    @Then("{string} is highlighted in the menu")
    public void menu(String item) { assertEquals(List.of(item), page().highlightedMenuItems()); }

    @Then("page {int} lists the newest {int} sales, newest first")
    public void newest(int page, int count) {
        assertEquals(context.adminSaleIds.reversed().subList(0, count), ids(views.get(page - 1).rows()));
    }

    @Then("page {int} lists the oldest {int} sales")
    public void oldest(int page, int count) {
        assertEquals(context.adminSaleIds.subList(0, count).reversed(), ids(views.get(page - 1).rows()));
    }

    @Then("the search for {string} lists only Admin sales")
    public void onlyAdminSales(String text) {
        rowsFor(text).forEach(row -> assertEquals("Admin", row.customer(), row.toString()));
        assertTrue(ids(rowsFor(text)).containsAll(context.adminSaleIds), "This test's Admin sale is missing");
    }

    @Then("the Sales page shows {string} and no sales")
    public void empty(String message) {
        assertEquals(message, page().emptyMessage());
        assertEquals(List.of(), page().rows());
    }

    @Then("the Sold to error is {string}")
    public void dateError(String message) { assertEquals(message, page().soldToError()); }

    @Then("the visitor is sent to {string} each time")
    public void redirected(String path) { assertEquals(Collections.nCopies(redirects.size(), path), redirects); }

    @Then("no sales are shown")
    public void noSales() { assertEquals(List.of(), salesShownToVisitor); }

    private SalesPage page() { return new SalesPage(browser.driver()); }

    private void remember(String choice) {
        List<SalesPage.Row> rows = page().rows();
        views.add(new View(choice, rows, rows.isEmpty() ? page().emptyMessage() : ""));
    }

    private List<SalesPage.Row> rowsFor(String choice) {
        return views.stream().filter(view -> view.choice().equals(choice)).findFirst().orElseThrow().rows();
    }

    private static List<Long> ids(List<SalesPage.Row> rows) { return rows.stream().map(SalesPage.Row::id).toList(); }

    private List<String> expectedSale(Map<String, String> row) {
        return List.of(row.get("plant") + " " + context.suffix, row.get("quantity"), row.get("total price"),
                customer(row.get("customer")));
    }

    private static List<String> shownSale(SalesPage.Row row) {
        return List.of(row.plant(), row.quantity(), row.total(), row.customer());
    }

    // The page shows a client's username, and "Admin" for every Admin.
    private static String customer(String role) {
        return role.equals("Client") ? Settings.credential("Client", "USERNAME") : role;
    }

    private static String date(String text) {
        LocalDate today = LocalDate.now(SRI_LANKA);
        return switch (text) {
            case "today" -> today.toString();
            case "tomorrow" -> today.plusDays(1).toString();
            default -> text;
        };
    }
}
