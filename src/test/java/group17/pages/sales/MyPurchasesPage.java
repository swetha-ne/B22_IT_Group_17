package group17.pages.sales;

import group17.base.BasePage;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** My Purchases in the Client App: /client/purchases. Shows the newest 10 purchases first. */
public final class MyPurchasesPage extends BasePage {
    private static final String ROWS = "#purchases-body tr[data-id]";
    private static final String EMPTY = "[data-testid=purchases-empty]";

    public MyPurchasesPage(WebDriver driver) { super(driver); }

    public void open() {
        open("/client/purchases");
        visible(ROWS + ", " + EMPTY);
    }

    public List<Long> purchaseIds() {
        return driver.findElements(By.cssSelector(ROWS)).stream()
                .map(row -> Long.parseLong(row.getAttribute("data-id"))).toList();
    }

    /** The total in "Showing 1–10 of 25 purchases". The page shows no such line when there are none. */
    public int total() {
        String summary = driver.findElement(By.cssSelector("[data-testid=list-summary]")).getText();
        return summary.isEmpty() ? 0 : Integer.parseInt(summary.replaceAll(".* of ([\\d,]+) .*", "$1").replace(",", ""));
    }
}
