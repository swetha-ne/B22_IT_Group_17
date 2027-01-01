package group17.pages.purchases;

import group17.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import static org.openqa.selenium.support.ui.ExpectedConditions.*;

public final class BuyPlantPage extends BasePage {
    private static final By BUY_CARD = By.cssSelector("[data-testid=buy-card]");
    private static final By PLANT_NAME = By.cssSelector("[data-testid=buy-plant-name]");
    private static final By UNIT_PRICE = By.cssSelector("[data-testid=buy-unit-price]");
    private static final By AVAILABLE_STOCK = By.cssSelector("[data-testid=buy-available-stock]");
    private static final By OUT_OF_STOCK = By.cssSelector("[data-testid=out-of-stock-message]");
    private static final By QUANTITY_INPUT = By.cssSelector("[data-testid=buy-quantity]");
    private static final By QUANTITY_ERROR = By.cssSelector("[data-testid=buy-quantity-error]");
    private static final By TOTAL_PRICE = By.cssSelector("[data-testid=buy-total-price]");
    private static final By CONFIRM_BUTTON = By.cssSelector("[data-testid=confirm-purchase]");
    private static final By CANCEL_LINK = By.cssSelector("[data-testid=cancel-purchase]");
    private static final By PAGE_ALERT = By.cssSelector("[data-testid=page-alert] .alert-text");

    public BuyPlantPage(WebDriver driver) {
        super(driver);
    }

    public void openForPlant(long plantId) {
        open("/client/plants/" + plantId + "/buy");
        waitUntilLoaded();
    }

    public void openDirectlyWithoutWaitingForCard(long plantId) {
        open("/client/plants/" + plantId + "/buy");
    }

    public void waitUntilLoaded() {
        wait.until(visibilityOfElementLocated(BUY_CARD));
        wait.until(d -> !d.findElement(PLANT_NAME).getText().isBlank());
    }

    public void waitForRedirectToLoginAndSignIn(String username, String password) {
        wait.until(d -> path().equals("/client/login"));
        visible("input[name=username]").sendKeys(username);
        visible("input[name=password]").sendKeys(password);
        visible("#login-submit").click();
        waitUntilLoaded();
    }

    public String plantName() {
        return visible("[data-testid=buy-plant-name]").getText().trim();
    }

    public String unitPrice() {
        return visible("[data-testid=buy-unit-price]").getText().trim();
    }

    public String availableStock() {
        return visible("[data-testid=buy-available-stock]").getText().trim();
    }

    public String quantityValue() {
        return visible("[data-testid=buy-quantity]").getAttribute("value");
    }

    public String totalPrice() {
        return visible("[data-testid=buy-total-price]").getText().trim();
    }

    public boolean isOutOfStockMessageVisible() {
        WebElement el = driver.findElement(OUT_OF_STOCK);
        return el.isDisplayed();
    }

    public String outOfStockMessage() {
        return visible("[data-testid=out-of-stock-message]").getText().trim();
    }

    public boolean isConfirmEnabled() {
        return driver.findElement(CONFIRM_BUTTON).isEnabled();
    }

    public void setQuantity(String value) {
        WebElement input = visible("[data-testid=buy-quantity]");
        input.click();
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        input.sendKeys(Keys.BACK_SPACE);
        if (!value.isEmpty()) {
            input.sendKeys(value);
        }
    }

    public void confirmPurchase() {
        visible("[data-testid=confirm-purchase]").click();
    }

    public void cancelPurchase() {
        visible("[data-testid=cancel-purchase]").click();
    }

    public String waitForQuantityError() {
        wait.until(d -> {
            String text = d.findElement(QUANTITY_ERROR).getText();
            return text != null && !text.isBlank();
        });
        return driver.findElement(QUANTITY_ERROR).getText().trim();
    }

    public String waitForPageAlert() {
        return wait.until(visibilityOfElementLocated(PAGE_ALERT)).getText().trim();
    }

    public void waitForPlantDetailsPath(long plantId) {
        String expected = "/client/plants/" + plantId;
        wait.until(d -> path().equals(expected));
        visible("[data-testid=plant-details]");
    }
}
