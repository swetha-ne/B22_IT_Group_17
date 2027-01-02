package group17.pages.plants;

import group17.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import static org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable;
import static org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated;

public final class PlantCatalogGuestPage extends BasePage {

    private static final By SEARCH_INPUT = By.cssSelector(
            "input[placeholder*='Plant name'], input[placeholder*='Search'], input[name='search'], input[type='text']"
    );
    private static final By SEARCH_BUTTON = By.xpath("//button[contains(normalize-space(), 'Search')]");

    public PlantCatalogGuestPage(WebDriver driver) {
        super(driver);
    }

    public void openCatalog() {
        open("/client/plants");
        wait.until(visibilityOfElementLocated(SEARCH_INPUT));
    }

    public void searchByName(String keyword) {
        WebElement input = wait.until(visibilityOfElementLocated(SEARCH_INPUT));
        input.clear();
        input.sendKeys(keyword);
        wait.until(elementToBeClickable(SEARCH_BUTTON)).click();
        wait.until(visibilityOfElementLocated(By.xpath("//a[contains(normalize-space(), '" + keyword + "')]")));
    }

    public String getCardTextForPlant(String plantName) {
        By cardLocator = By.xpath(
                "//a[contains(normalize-space(), '" + plantName + "')]/ancestor::div[contains(@class,'card')][1]"
        );
        return wait.until(visibilityOfElementLocated(cardLocator)).getText();
    }
}
