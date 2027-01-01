package group17.pages.purchases;

import group17.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.math.BigDecimal;
import java.util.List;

public final class AdminSummaryListsPage extends BasePage {
    public AdminSummaryListsPage(WebDriver driver) {
        super(driver);
    }

    public CategoryCounts readCategoryListCounts() {
        open("/admin/categories");
        wait.until(d -> !d.findElements(By.cssSelector("#categories-body tr[data-id]")).isEmpty()
                || !d.findElements(By.cssSelector("[data-testid=categories-empty]")).isEmpty());
        int mainCount = 0;
        int subCount = 0;
        for (WebElement row : driver.findElements(By.cssSelector("#categories-body tr[data-id]"))) {
            String parent = row.findElement(By.cssSelector(".category-parent")).getText().trim();
            if (parent.isEmpty() || parent.equals("—") || parent.equals("-")) {
                mainCount++;
            } else {
                subCount++;
            }
        }
        return new CategoryCounts(mainCount, subCount);
    }

    public PlantCounts readPlantListCounts() {
        open("/admin/plants");
        wait.until(d -> !d.findElements(By.cssSelector("#plants-body tr[data-id]")).isEmpty()
                || !d.findElements(By.cssSelector("[data-testid=plants-empty]")).isEmpty());
        List<WebElement> rows = driver.findElements(By.cssSelector("#plants-body tr[data-id]"));
        int lowStock = 0;
        for (WebElement row : rows) {
            int qty = Integer.parseInt(row.findElement(By.cssSelector(".quantity-value")).getText().trim().replace(",", ""));
            if (qty < 5) lowStock++;
        }
        return new PlantCounts(rows.size(), lowStock);
    }

    public SalesCounts readSalesListCounts() {
        open("/admin/sales");
        wait.until(d -> !d.findElements(By.cssSelector("#sales-body tr[data-id]")).isEmpty()
                || !d.findElements(By.cssSelector("[data-testid=sales-empty]")).isEmpty());
        List<WebElement> rows = driver.findElements(By.cssSelector("#sales-body tr[data-id]"));
        BigDecimal totalRevenue = BigDecimal.ZERO;
        boolean hasAdmin = false;
        boolean hasClient = false;
        for (WebElement row : rows) {
            String totalText = row.findElement(By.cssSelector(".sale-total")).getText().trim().replace(",", "");
            totalRevenue = totalRevenue.add(new BigDecimal(totalText));
            if (!row.findElements(By.cssSelector(".customer-admin")).isEmpty()) hasAdmin = true;
            if (!row.findElements(By.cssSelector(".customer-client")).isEmpty()) hasClient = true;
        }
        return new SalesCounts(rows.size(), totalRevenue, hasAdmin, hasClient);
    }

    public record CategoryCounts(int mainCategories, int subCategories) {}
    public record PlantCounts(int totalPlants, int lowStockPlants) {}
    public record SalesCounts(int totalSales, BigDecimal totalRevenue, boolean hasAdminSale, boolean hasClientSale) {}
}
