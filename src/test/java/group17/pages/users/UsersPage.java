package group17.pages.users;

import group17.base.BasePage;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

/** Admin App: User Management (/admin/users). */
public final class UsersPage extends BasePage {
    private static final String SEARCH = "[data-testid=user-search]";
    private static final String STATUS = "[data-testid=user-status-filter]";
    private static final String NEXT = "[data-testid=pagination] [aria-label='Next page']";

    public UsersPage(WebDriver driver) {
        super(driver);
    }

    public void openFromMenu() {
        visible("#admin-menu a[href='/admin/users']").click();
        visible(".user-username");
    }

    public List<String> columns() {
        return texts("[data-testid=users-table] th").stream().map(String::trim).toList();
    }

    public List<String> usernames() {
        return texts(".user-username");
    }

    public List<String> statuses() {
        return texts(".user-status");
    }

    /** Cells of the first row: username, full name, email, registered date, status, action. */
    public List<String> firstRow() {
        return texts("#users-body tr:first-child td").stream().map(String::trim).toList();
    }

    /** Background colour of the first row's status badge. */
    public String badgeColour() {
        return visible("#users-body tr:first-child .user-status .badge").getCssValue("background-color");
    }

    /** Full UTC times, which the page keeps in each date cell's tooltip. */
    public List<String> registeredTimes() {
        return driver.findElements(By.cssSelector(".user-registered")).stream()
                .map(cell -> cell.getDomAttribute("title")).toList();
    }

    public String summary() {
        return visible("[data-testid=list-summary]").getText();
    }

    public String searchHint() {
        return visible(SEARCH).getDomAttribute("placeholder");
    }

    public void typeSearch(String text) {
        WebElement box = visible(SEARCH);
        box.clear();
        box.sendKeys(text);
    }

    public void clickSearch() {
        visible("[data-testid=user-search-button]").click();
    }

    public void pressEnterInSearch() {
        visible(SEARCH).sendKeys(Keys.ENTER);
    }

    public String selectedStatus() {
        return new Select(visible(STATUS)).getFirstSelectedOption().getText();
    }

    public void selectStatus(String status) {
        new Select(visible(STATUS)).selectByVisibleText(status);
    }

    /** Walks through all pages from the current one and returns every username. */
    public List<String> usernamesOnAllPages() {
        List<String> all = new ArrayList<>(usernames());
        while (!driver.findElements(By.cssSelector(NEXT)).isEmpty() && visible(NEXT).isEnabled()) {
            String before = summary();
            visible(NEXT).click();
            wait.until(d -> !summary().equals(before));
            all.addAll(usernames());
        }
        return all;
    }

    /** Clicks Activate or Deactivate in the only row shown. */
    public void clickAction(String action) {
        visible("Activate".equals(action) ? ".btn-activate" : ".btn-deactivate").click();
    }

    public boolean dialogShown() {
        return driver.findElements(By.id("confirm-dialog")).stream().anyMatch(WebElement::isDisplayed);
    }

    public String dialogTitle() {
        return visible("#confirm-title").getText();
    }

    public String dialogMessage() {
        return visible("[data-testid=confirm-message]").getText();
    }

    public List<String> dialogButtons() {
        return texts("#confirm-dialog .modal-footer button");
    }

    public void confirmDialog() {
        // The dialog fades in, so wait until its button can be clicked.
        wait.until(ExpectedConditions
                .elementToBeClickable(By.cssSelector("[data-testid=confirm-ok]"))).click();
    }

    public String message() {
        return visible("[data-testid=page-alert] .alert").getText().trim();
    }

    public boolean tableShown() {
        return !driver.findElements(By.cssSelector("[data-testid=users-table]")).isEmpty();
    }
}
