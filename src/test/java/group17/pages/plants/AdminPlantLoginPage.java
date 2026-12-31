package group17.pages.plants;

import group17.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import static org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable;
import static org.openqa.selenium.support.ui.ExpectedConditions.not;
import static org.openqa.selenium.support.ui.ExpectedConditions.urlContains;

public final class AdminPlantLoginPage extends BasePage {

    private static final String USERNAME_CSS = "input[name='username'], input#username, input[type='text']";
    private static final String PASSWORD_CSS = "input[type='password']";
    private static final By LOGIN_BUTTON = By.cssSelector("button[type='submit']");

    public AdminPlantLoginPage(WebDriver driver) {
        super(driver);
    }

    public void signIn(String username, String password) {
        open("/admin/login");
        WebElement userEl = visible(USERNAME_CSS);
        userEl.clear();
        userEl.sendKeys(username);

        WebElement passEl = visible(PASSWORD_CSS);
        passEl.clear();
        passEl.sendKeys(password);

        wait.until(elementToBeClickable(LOGIN_BUTTON)).click();
        wait.until(not(urlContains("/admin/login")));
    }
}
