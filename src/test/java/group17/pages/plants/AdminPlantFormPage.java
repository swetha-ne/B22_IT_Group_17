package group17.pages.plants;

import group17.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;
import java.util.stream.Collectors;

import static org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable;
import static org.openqa.selenium.support.ui.ExpectedConditions.urlMatches;
import static org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated;

public final class AdminPlantFormPage extends BasePage {

    private static final By NAME_INPUT = By.cssSelector("input[name='name'], input#name");
    private static final By CATEGORY_SELECT = By.cssSelector("select[name='categoryId'], select#categoryId, select");
    private static final By PRICE_INPUT = By.cssSelector("input[name='price'], input#price");
    private static final By QUANTITY_INPUT = By.cssSelector("input[name='quantity'], input#quantity");
    private static final By SAVE_BUTTON = By.cssSelector("button[type='submit']");

    public AdminPlantFormPage(WebDriver driver) {
        super(driver);
    }

    public void openAddPage() {
        open("/admin/plants/add");
        wait.until(visibilityOfElementLocated(SAVE_BUTTON));
    }

    public void openEditPage(long plantId) {
        open("/admin/plants/edit/" + plantId);
        visible("body");
    }

    public List<String> getSelectableCategoryOptions() {
        Select select = new Select(wait.until(visibilityOfElementLocated(CATEGORY_SELECT)));
        return select.getOptions().stream()
                .map(opt -> opt.getText().trim())
                .collect(Collectors.toList());
    }

    public void enterName(String name) {
        WebElement el = wait.until(visibilityOfElementLocated(NAME_INPUT));
        el.click();
        el.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        el.sendKeys(name);
    }

    public void selectCategoryByName(String subCategoryName) {
        Select select = new Select(wait.until(visibilityOfElementLocated(CATEGORY_SELECT)));
        select.selectByVisibleText(subCategoryName);
    }

    public void enterPrice(String price) {
        WebElement el = wait.until(visibilityOfElementLocated(PRICE_INPUT));
        el.click();
        el.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        el.sendKeys(price);
    }

    public void enterQuantity(String qty) {
        WebElement el = wait.until(visibilityOfElementLocated(QUANTITY_INPUT));
        el.click();
        el.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        el.sendKeys(qty);
    }

    public void clickSave() {
        wait.until(elementToBeClickable(SAVE_BUTTON)).click();
    }

    public void waitForRedirectToPlantList() {
        wait.until(urlMatches(".*/admin/plants(\\?.*)?$"));
    }

    public boolean isEditFormPresent() {
        return driver.findElements(NAME_INPUT).stream().anyMatch(WebElement::isDisplayed)
                || driver.findElements(PRICE_INPUT).stream().anyMatch(WebElement::isDisplayed);
    }

    public String getPageBodyText() {
        return visible("body").getText();
    }

    public void waitForTextOnPage(String expectedText) {
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains(expectedText));
    }
}
