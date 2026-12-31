package group17.pages.sales;

import group17.base.BasePage;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.WindowType;
import org.openqa.selenium.support.Color;
import org.openqa.selenium.support.ui.Select;

/** The Sell Plant page in the Admin App: /admin/sales/new. */
public final class SellPlantPage extends BasePage {
    public static final String PATH = "/admin/sales/new";
    private static final String PLANT = "[data-testid=sell-plant-select]";
    private static final String QUANTITY = "[data-testid=sell-quantity]";

    public SellPlantPage(WebDriver driver) { super(driver); }

    /** The form appears when the plants are loaded. */
    public void open() {
        open(PATH);
        visible(PLANT);
    }

    public void fillIn(long plantId, String quantity) {
        new Select(visible(PLANT)).selectByValue(String.valueOf(plantId));
        WebElement box = visible(QUANTITY);
        box.clear();
        box.sendKeys(quantity);
    }

    public void submit() { visible("[data-testid=sell-submit]").click(); }

    /** Plants in the Plant list whose text contains the given text, in the order of the page. */
    public List<String> plantsWith(String text) {
        visible(PLANT);
        return driver.findElements(By.xpath("//select[@id='plantId']/option[contains(., '" + text + "')]"))
                .stream().map(WebElement::getText).toList();
    }

    /** The error below a field: Plant or Quantity. */
    public String error(String field) { return errorBelow(field).getText(); }

    public boolean isErrorRed(String field) {
        java.awt.Color color = Color.fromString(errorBelow(field).getCssValue("color")).getColor();
        return color.getRed() > 150 && color.getGreen() < 100 && color.getBlue() < 100;
    }

    public String message() { return visible("[data-testid=page-alert] .alert-text").getText(); }

    /** Does something in a second tab with the same login, then comes back to this one. */
    public void inSecondTab(Runnable actions) {
        String firstTab = driver.getWindowHandle();
        driver.switchTo().newWindow(WindowType.TAB);
        actions.run();
        driver.switchTo().window(firstTab);
    }

    private WebElement errorBelow(String field) {
        return visible(switch (field) {
            case "Plant" -> "[data-testid=sell-plant-error]";
            case "Quantity" -> "[data-testid=sell-quantity-error]";
            default -> throw new IllegalArgumentException("No field called " + field);
        });
    }
}
