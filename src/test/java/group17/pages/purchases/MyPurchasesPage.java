package group17.pages.purchases;

import group17.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;

import static org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated;

public final class MyPurchasesPage extends BasePage {
    private static final By ROWS = By.cssSelector("#purchases-body tr[data-id]");
    private static final By EMPTY_STATE = By.cssSelector("[data-testid=purchases-empty]");
    private static final By PAGE_ALERT = By.cssSelector("[data-testid=page-alert] .alert-text");

    public MyPurchasesPage(WebDriver driver) {
        super(driver);
    }

    public void openPage() {
        open("/client/purchases");
        waitUntilLoaded();
    }

    public void waitUntilLoaded() {
        wait.until(d -> path().equals("/client/purchases"));
        wait.until(d -> !d.findElements(ROWS).isEmpty() || !d.findElements(EMPTY_STATE).isEmpty());
    }

    public String flashMessage() {
        return wait.until(visibilityOfElementLocated(PAGE_ALERT)).getText().trim();
    }

    public String emptyMessage() {
        return wait.until(visibilityOfElementLocated(EMPTY_STATE)).getText().trim();
    }

    public List<PurchaseRow> rows() {
        return driver.findElements(ROWS).stream().map(tr -> new PurchaseRow(
                tr.findElement(By.cssSelector(".purchase-plant")).getText().trim(),
                tr.findElement(By.cssSelector(".purchase-quantity")).getText().trim(),
                tr.findElement(By.cssSelector(".purchase-unit-price")).getText().trim(),
                tr.findElement(By.cssSelector(".purchase-total")).getText().trim(),
                tr.findElement(By.cssSelector(".purchase-date")).getText().trim(),
                tr.findElement(By.cssSelector(".purchase-date")).getAttribute("title")
        )).toList();
    }

    public PurchaseRow rowForPlant(String plantName) {
        return rows().stream()
                .filter(r -> r.plantName().equals(plantName))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No purchase row found for plant '" + plantName + "' in " + rows()));
    }

    public List<String> headerColumns() {
        return driver.findElements(By.cssSelector("#purchases-table thead th")).stream()
                .map(el -> el.getText().trim())
                .toList();
    }

    public boolean hasEditOrCancelActions() {
        List<WebElement> controls = driver.findElements(By.cssSelector(
                "#purchases-body button, #purchases-body a.btn, #purchases-body input, #purchases-body select"));
        if (!controls.isEmpty()) return true;
        return headerColumns().stream().anyMatch(h -> h.equalsIgnoreCase("Actions"));
    }

    public void goToPage(int pageNumber) {
        String previousFirst = rows().isEmpty() ? "" : rows().getFirst().plantName();
        WebElement button = visible("[data-testid=pagination] button.page-link[aria-label='Page " + pageNumber + "']");
        button.click();
        wait.until(d -> {
            List<WebElement> active = d.findElements(By.cssSelector("[data-testid=pagination] button[aria-current='page']"));
            if (active.isEmpty() || !active.getFirst().getText().trim().equals(String.valueOf(pageNumber))) {
                return false;
            }
            List<PurchaseRow> current = rows();
            return !current.isEmpty() && !current.getFirst().plantName().equals(previousFirst);
        });
    }

    public record PurchaseRow(
            String plantName,
            String quantity,
            String unitPrice,
            String totalPrice,
            String purchaseDate,
            String purchaseDateTitle) {}
}
