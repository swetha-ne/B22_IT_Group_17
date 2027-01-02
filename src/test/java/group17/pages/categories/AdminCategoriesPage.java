package group17.pages.categories;

import group17.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.net.URI;
import java.util.Arrays;
import java.util.List;

import static org.openqa.selenium.support.ui.ExpectedConditions.*;

public final class AdminCategoriesPage extends BasePage {
    public static final String LIST = "/admin/categories";
    public static final String ADD = LIST + "/add";

    private static final String SEARCH = "[data-testid=category-search]";
    private static final String PARENTS = "[data-testid=category-parent-filter]";
    private static final String ROW = "#categories-body tr";
    private static final String NAME = "[data-testid=category-name]";
    private static final String FORM_PARENT = "[data-testid=category-parent]";
    private static final String DIALOG = "[data-testid=confirm-dialog]";

    public AdminCategoriesPage(WebDriver driver) {
        super(driver);
    }

    public String editPath(long id) {
        return LIST + "/edit/" + id;
    }

    public void openList() {
        open(LIST);
        awaitList();
    }

    public void awaitList() {
        wait.until(driver -> LIST.equals(path()));
        wait.until(driver -> {
            var cells = driver.findElements(By.cssSelector(ROW + " td"));
            return !cells.isEmpty() && !cells.getFirst().getText().startsWith("Loading");
        });
    }

    public List<String> rowNames() {
        return texts(ROW + " .category-name");
    }

    public String nameInRow(long id) {
        return visible(row(id) + " .category-name").getText();
    }

    public String parentInRow(String name) {
        return rowNamed(name).findElement(By.cssSelector(".category-parent")).getText();
    }

    public boolean hasRow(long id) {
        return !driver.findElements(By.cssSelector(row(id))).isEmpty();
    }

    public void selectPage(int page) {
        WebElement pagination = visible("#pagination");
        var button = pagination.findElement(By.xpath(".//button[normalize-space(.)='" + page + "']"));
        reloadAfter(button::click);
    }

    public void search(String query) {
        var search = visible(SEARCH);
        search.clear();
        search.sendKeys(query);
        reloadAfter(() -> click("[data-testid=category-search-button]"));
    }

    public void filterByParent(long id) {
        reloadAfter(() -> new Select(visible(PARENTS)).selectByValue(Long.toString(id)));
    }

    public void sortParentDescending() {
        String header = "#categories-table [data-sort=parent] button";
        // The first click selects ascending order, and the second reverses it.
        reloadAfter(() -> click(header));
        reloadAfter(() -> click(header));
    }

    public String parentSortDirection() {
        return visible("#categories-table [data-sort=parent]").getDomAttribute("aria-sort");
    }

    public String emptyMessage() {
        return visible("[data-testid=categories-empty]").getText();
    }

    public void resetFilters() {
        reloadAfter(() -> click("[data-testid=category-reset-button]"));
    }

    public String searchValue() {
        return visible(SEARCH).getDomProperty("value");
    }

    public boolean urlHasSearchQuery() {
        String query = URI.create(driver.getCurrentUrl()).getRawQuery();
        return query != null && Arrays.stream(query.split("&")).anyMatch(part -> part.startsWith("search="));
    }

    public List<String> parentOptions() {
        return new Select(visible(PARENTS)).getOptions().stream().map(WebElement::getText).toList();
    }

    public void clickAdd() {
        click("[data-testid=add-category]");
        visible(NAME);
    }

    public void openAddForm() {
        open(ADD);
        visible(NAME);
    }

    public void clickEdit(long id) {
        click(row(id) + " .btn-edit");
        visible(NAME);
    }

    public void openEditForm(long id) {
        open(editPath(id));
        visible(NAME);
    }

    public String formName() {
        return visible(NAME).getDomProperty("value");
    }

    public Long formParentId() {
        String value = new Select(visible(FORM_PARENT)).getFirstSelectedOption().getDomProperty("value");
        return value.isBlank() ? null : Long.valueOf(value);
    }

    public void changeName(String name) {
        WebElement input = visible(NAME);
        input.clear();
        input.sendKeys(name);
    }

    public void chooseFormParent(long id) {
        new Select(visible(FORM_PARENT)).selectByValue(Long.toString(id));
    }

    public void saveForm() {
        click("[data-testid=category-save]");
    }

    public void cancelForm() {
        click("[data-testid=category-cancel]");
    }

    public WebElement nameError() {
        return visible("[data-testid=category-name-error]");
    }

    public void clickDelete(long id) {
        click(row(id) + " .btn-delete");
        visible(DIALOG);
    }

    public String deletePrompt() {
        return visible("[data-testid=confirm-message]").getText();
    }

    public void cancelDelete() {
        click("[data-testid=confirm-cancel]");
    }

    public void confirmDelete() {
        reloadAfter(() -> click("[data-testid=confirm-ok]"));
    }

    public void awaitDialogClosed() {
        wait.until(invisibilityOfElementLocated(By.cssSelector(DIALOG)));
    }

    public String alert(String type) {
        return visible("#page-alert .alert-" + type + " .alert-text").getText();
    }

    private void reloadAfter(Runnable action) {
        WebElement oldRow = visible(ROW);
        action.run();
        wait.until(stalenessOf(oldRow));
        awaitList();
    }

    private void click(String css) {
        wait.until(elementToBeClickable(By.cssSelector(css))).click();
    }

    private static String row(long id) {
        return ROW + "[data-id='" + id + "']";
    }

    private WebElement rowNamed(String name) {
        By names = By.cssSelector(ROW + " .category-name");
        return wait.until(driver -> driver.findElements(names).stream()
                .filter(element -> element.getText().equals(name)).findFirst()
                .map(element -> element.findElement(By.xpath(".."))).orElse(null));
    }
}
