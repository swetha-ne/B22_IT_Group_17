package group17.pages.sales;

import group17.base.BasePage;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import static org.openqa.selenium.support.ui.ExpectedConditions.*;

/** The Sales list in the Admin App: /admin/sales. */
public final class SalesPage extends BasePage {
    private static final String ROWS = "#sales-body tr[data-id]";
    private static final String EMPTY = "[data-testid=sales-empty]";
    private static final String LOADED = ROWS + ", " + EMPTY;
    private static final String SEARCH = "[data-testid=sale-search]";
    private static final String SEARCH_BUTTON = "[data-testid=sale-search-button]";
    private static final String CUSTOMER_TYPE = "[data-testid=sale-customer-type]";
    private static final String SOLD_FROM = "[data-testid=sale-sold-from]";
    private static final String SOLD_TO = "[data-testid=sale-sold-to]";
    private static final String SOLD_TO_ERROR = "[data-testid=sale-sold-to-error]";
    private static final String SELL_PLANT = "[data-testid=sell-plant]";
    private static final String MESSAGE = "[data-testid=page-alert] .alert-text";
    private static final String DIALOG = "[data-testid=confirm-dialog]";

    /** One sale, as the page shows it. */
    public record Row(long id, String plant, String quantity, String total, String soldDate, String customer, boolean canDelete) {}

    public SalesPage(WebDriver driver) { super(driver); }

    public void open() {
        open("/admin/sales");
        visible(LOADED);
    }

    public void search(String text) {
        WebElement box = visible(SEARCH);
        box.clear();
        box.sendKeys(text);
        reload(() -> visible(SEARCH_BUTTON).click());
    }

    public void filterByCustomerType(String type) {
        reload(() -> customerTypes().selectByVisibleText(type));
    }

    /** Dates are yyyy-MM-dd. The page either reloads the list or shows an error. */
    public void filterByDate(String from, String to) {
        setDate(SOLD_FROM, from);
        setDate(SOLD_TO, to);
        WebElement oldRow = visible(LOADED);
        visible(SEARCH_BUTTON).click();
        wait.until(or(stalenessOf(oldRow), visibilityOfElementLocated(By.cssSelector(SOLD_TO_ERROR))));
        visible(LOADED);
    }

    /** The first click on a column sorts it ascending, and the second descending (SRS 2.4). */
    public void sortBy(String column, String direction) {
        By header = By.xpath("//table[@id='sales-table']//th[normalize-space()='" + column + "']/button");
        int clicks = direction.equals("descending") ? 2 : 1;
        for (int i = 0; i < clicks; i++) reload(() -> driver.findElement(header).click());
    }

    public void goToPage(int page) {
        reload(() -> visible("[data-testid=pagination] button[aria-label='Page " + page + "']").click());
    }

    public void clickSellPlant() { visible(SELL_PLANT).click(); }

    /** Opens the confirmation dialog and returns its question. */
    public String clickDelete(long saleId) {
        visible("#sales-body tr[data-id='" + saleId + "'] .btn-delete").click();
        WebElement dialog = visible(DIALOG);
        // The dialog ignores its buttons until it is fully open. Then it takes the focus.
        wait.until(d -> d.switchTo().activeElement().equals(dialog));
        return visible("[data-testid=confirm-message]").getText();
    }

    public void cancelDelete() {
        visible("[data-testid=confirm-cancel]").click();
        wait.until(invisibilityOfElementLocated(By.cssSelector(DIALOG)));
    }

    public void confirmDelete() { reload(() -> visible("[data-testid=confirm-ok]").click()); }

    public String message() { return visible(MESSAGE).getText(); }

    public boolean hasMessage() { return !driver.findElements(By.cssSelector(MESSAGE)).isEmpty(); }

    public List<String> columns() { return texts("#sales-table thead th"); }

    public List<Row> rows() {
        return driver.findElements(By.cssSelector(ROWS)).stream().map(row -> new Row(
                Long.parseLong(row.getAttribute("data-id")), text(row, ".sale-plant"), text(row, ".sale-quantity"),
                text(row, ".sale-total"), text(row, ".sale-date"), text(row, ".sale-customer"),
                row.findElement(By.cssSelector(".btn-delete")).isDisplayed())).toList();
    }

    public String emptyMessage() { return visible(EMPTY).getText(); }

    public String customerType() { return customerTypes().getFirstSelectedOption().getText(); }

    public String soldToError() { return visible(SOLD_TO_ERROR).getText(); }

    public String sellButton() { return visible(SELL_PLANT).getText(); }

    public List<String> highlightedMenuItems() { return texts("#admin-menu .nav-link.active"); }

    /** Where a visitor ends up after being sent away from the Sales pages. */
    public String redirectedTo() {
        wait.until(not(urlContains("/admin/sales")));
        return path();
    }

    private Select customerTypes() { return new Select(visible(CUSTOMER_TYPE)); }

    // The page draws new rows after every change, so the old row disappears when the new list is ready.
    private void reload(Runnable action) {
        WebElement oldRow = visible(LOADED);
        action.run();
        wait.until(stalenessOf(oldRow));
        visible(LOADED);
    }

    // The order for typing day, month and year depends on the computer's language, so set the date directly.
    private void setDate(String css, String date) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].value = arguments[1]", visible(css), date);
    }

    private static String text(WebElement row, String css) { return row.findElement(By.cssSelector(css)).getText(); }
}
