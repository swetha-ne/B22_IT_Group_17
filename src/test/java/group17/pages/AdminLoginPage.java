package group17.pages;

import group17.base.BasePage;
import org.openqa.selenium.WebDriver;

public final class AdminLoginPage extends BasePage {
    public AdminLoginPage(WebDriver driver) { super(driver); }

    /** Signs in to the Admin App and waits until the Dashboard shows the username. */
    public void signIn(String username, String password) {
        open("/admin/login");
        visible("input[name=username]").sendKeys(username);
        visible("input[name=password]").sendKeys(password);
        visible("#login-submit").click();
        visible("[data-testid=nav-username]");
    }
}
