package group17.pages.sales;

import group17.base.BasePage;
import org.openqa.selenium.WebDriver;

/** Text that many pages share: the browser tab, the Admin top bar and the summary line of a list. */
public final class PageText extends BasePage {
    private static final String APPLICATION_NAME = ".admin-topbar .navbar-brand";
    private static final String SUMMARY = "[data-testid=list-summary]:not(:empty)";

    public PageText(WebDriver driver) { super(driver); }

    public void openDashboard() {
        open("/admin/dashboard");
        visible(APPLICATION_NAME);
    }

    public void openPlants() { openList("/admin/plants"); }

    public void openCatalog() { openList("/client/plants"); }

    public String browserTab() { return driver.getTitle(); }

    public String applicationName() { return visible(APPLICATION_NAME).getText(); }

    /** For example "Showing 1–10 of 25 plants". */
    public String summary() { return visible(SUMMARY).getText(); }

    // The summary line is empty until the list is loaded.
    private void openList(String path) {
        open(path);
        visible(SUMMARY);
    }
}
