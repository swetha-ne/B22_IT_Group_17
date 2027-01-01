package group17.pages.users;

import group17.base.BasePage;
import org.openqa.selenium.WebDriver;

/** Login form of either app. Unlike the shared LoginPage, it also supports Admin and rejected logins. */
public final class AppLoginPage extends BasePage {
    private final String loginPath;

    private AppLoginPage(WebDriver driver, String loginPath) {
        super(driver);
        this.loginPath = loginPath;
    }

    public static AppLoginPage admin(WebDriver driver) {
        return new AppLoginPage(driver, "/admin/login");
    }

    public static AppLoginPage client(WebDriver driver) {
        return new AppLoginPage(driver, "/client/login");
    }

    /** Submits the form and waits until the app accepts or rejects the login. */
    public void logIn(String username, String password) {
        open(loginPath);
        visible("[data-testid=login-username]").sendKeys(username);
        visible("[data-testid=login-password]").sendKeys(password);
        visible("[data-testid=login-submit]").click();
        wait.until(d -> !path().equals(loginPath) || !texts(".alert").isEmpty());
    }

    public String message() {
        return visible(".alert").getText().trim();
    }
}
