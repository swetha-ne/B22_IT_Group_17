package group17.pages.catalog;

import group17.base.BasePage;

import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.Select;
import static org.openqa.selenium.support.ui.ExpectedConditions.stalenessOf;

public final class CatalogPage extends BasePage {
    public CatalogPage(WebDriver driver) { super(driver); }

    public void ready() {
        visible(".plant-card, [data-testid=catalog-empty]");
    }

    public List<String> names() { return texts(".plant-card .plant-name"); }
    public List<String> prices() { return texts(".plant-card .plant-price"); }
    public String emptyMessage() { return visible("[data-testid=catalog-empty]").getText(); }

    public List<String> guestLinks() {
        return List.of(visible("[data-testid=header-login]").getText(),
                       visible("[data-testid=header-register]").getText());
    }

    private WebElement card(String name) {
        return driver.findElement(By.linkText(name))
                .findElement(By.xpath("ancestor::div[contains(@class,'plant-card')][1]"));
    }

    public StockView stock(String name) {
        return StockView.read(card(name), ".stock-badge", ".btn-buy");
    }

    public String category(String name) { return card(name).findElement(By.cssSelector(".plant-category")).getText(); }
    public String price(String name) { return card(name).findElement(By.cssSelector(".plant-price")).getText(); }

    private void changeResults(Runnable action) {
        WebElement previous = visible(".plant-card, [data-testid=catalog-empty]");
        action.run();
        wait.until(stalenessOf(previous));
        ready();
    }

    public void search(String query) {
        visible("#search").sendKeys(query);
        changeResults(() -> visible("#filter-form [type=submit]").click());
    }

    public void nextPage() {
        changeResults(() -> {
            WebElement button = visible("#pagination [aria-label='Page 2']");
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block:'center', behavior:'instant'})", button);
            button.click();
        });
    }

    public void openFilter() { visible("#categoryId").click(); }

    public Map<String, List<String>> groups() {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (WebElement group : driver.findElements(By.cssSelector("#categoryId optgroup"))) {
            groups.put(group.getDomAttribute("label"), group.findElements(By.tagName("option"))
                    .stream().map(option -> option.getDomProperty("text")).toList());
        }
        return groups;
    }

    public void chooseCategory(String category) {
        changeResults(() -> new Select(visible("#categoryId")).selectByVisibleText(category));
    }

    public void sortByLowestPrice() {
        changeResults(() -> new Select(visible("#sort")).selectByValue("price-asc"));
    }

    public void openPlant(String name) { card(name).findElement(By.linkText(name)).click(); }
    public void refresh() { driver.navigate().refresh(); ready(); }

    public String pageResult() {
        visible("#list-summary:not(:empty), #page-alert .alert-danger");
        var errors = driver.findElements(By.cssSelector("#page-alert .alert-danger"));
        if (!errors.isEmpty()) {
            return errors.get(0).getText() + " | " + visible("#plant-grid").getText();
        }
        var active = visible("#pagination [aria-current=page]").getText();
        var query = java.net.URI.create(driver.getCurrentUrl()).getQuery();
        var page = Arrays.stream(query == null ? new String[0] : query.split("&"))
                .filter(term -> term.startsWith("page=")).findFirst().orElse("page=1");
        return page + " | active=" + active + " | " + visible("#list-summary").getText()
                + " | " + String.join(",", names());
    }
}
