package group17.pages.catalog;

import group17.base.BasePage;
import org.openqa.selenium.WebDriver;

public final class CatalogBuyPage extends BasePage {
    public CatalogBuyPage(WebDriver driver) { super(driver); }

    public String plantName() { return visible("#buy-card #plant-name").getText(); }

    public void confirmZero() {
        var field = visible("#quantity");
        field.clear();
        field.sendKeys("0");
        if (!"0".equals(field.getDomProperty("value"))) {
            throw new IllegalStateException("Stopped before submitting a non-zero purchase");
        }
        visible("#confirm-purchase").click();
    }

    public String error() { return visible("#quantity-error").getText(); }
}
