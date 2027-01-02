package group17.pages.users;

import group17.base.BasePage;
import org.openqa.selenium.WebDriver;

/**
 * Client login attempts that the app may reject. The shared LoginPage always expects a successful login,
 * so it cannot read the "inactive" and "invalid password" messages.
 */
public final class ClientLoginForm extends BasePage {
    private static final String PATH = "/client/login";

    public ClientLoginForm(WebDriver driver) {
        super(driver);
    }

    /** Submits the form and waits until the app accepts or rejects the login. */
    public void logIn(String username, String password) {
        open(PATH);
        visible("[data-testid=login-username]").sendKeys(username);
        visible("[data-testid=login-password]").sendKeys(password);
        visible("[data-testid=login-submit]").click();
        wait.until(d -> !path().equals(PATH) || !texts(".alert").isEmpty());
    }

    public String message() {
        return visible(".alert").getText().trim();
    }
}
