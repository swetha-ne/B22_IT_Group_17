package group17.pages.catalog;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.Color;

public record StockView(String label, String background, boolean buyVisible, boolean buyEnabled, String visibleText) {
    static StockView read(WebElement region, String badgeSelector, String buttonSelector) {
        WebElement badge = region.findElement(By.cssSelector(badgeSelector));
        WebElement button = region.findElement(By.cssSelector(buttonSelector));
        String background = Color.fromString(badge.getCssValue("background-color")).asHex();
        return new StockView(badge.getText(), background,
                button.isDisplayed(), button.isEnabled(), region.getText());
    }
}
