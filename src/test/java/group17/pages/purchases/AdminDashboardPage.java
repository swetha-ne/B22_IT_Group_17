package group17.pages.purchases;

import group17.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public final class AdminDashboardPage extends BasePage {
    public AdminDashboardPage(WebDriver driver) {
        super(driver);
    }

    public void openPage() {
        open("/admin/dashboard");
        waitUntilLoaded();
    }

    public void waitUntilLoaded() {
        wait.until(d -> path().equals("/admin/dashboard"));
        wait.until(d -> {
            String value = d.findElement(By.cssSelector("[data-testid=dashboard-main-categories]")).getText().trim();
            return !value.isEmpty() && !value.equals("…") && !value.equals("...");
        });
    }

    public int mainCategories() {
        return parseCount("[data-testid=dashboard-main-categories]");
    }

    public int subCategories() {
        return parseCount("[data-testid=dashboard-sub-categories]");
    }

    public int totalPlants() {
        return parseCount("[data-testid=dashboard-total-plants]");
    }

    public int lowStockPlants() {
        return parseCount("[data-testid=dashboard-low-stock]");
    }

    public int totalSales() {
        return parseCount("[data-testid=dashboard-total-sales]");
    }

    public String totalRevenueText() {
        return visible("[data-testid=dashboard-total-revenue]").getText().trim();
    }

    private int parseCount(String css) {
        return Integer.parseInt(visible(css).getText().trim().replace(",", ""));
    }
}
