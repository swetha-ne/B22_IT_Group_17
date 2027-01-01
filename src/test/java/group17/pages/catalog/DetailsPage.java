package group17.pages.catalog;

import group17.base.BasePage;

import org.openqa.selenium.WebDriver;

public final class DetailsPage extends BasePage {
    public DetailsPage(WebDriver driver) { super(driver); }

    public String name() { return visible("#plant-name").getText(); }
    public String category() { return visible("#plant-category").getText(); }
    public String missingMessage() { return visible("[data-testid=not-found-message]").getText(); }

    public StockView stock() {
        return StockView.read(visible("#plant-details"), "#stock-badge", "#buy-button");
    }
}
