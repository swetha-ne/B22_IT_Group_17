package group17.pages;

import org.openqa.selenium.WebDriver;

public final class LoginPage extends StorePage {
    public LoginPage(WebDriver driver) { super(driver); }

    public void signIn(String username, String password) {
        open("/client/login");
        visible("input[name=username]").sendKeys(username);
        visible("input[name=password]").sendKeys(password);
        visible("#login-submit").click();
        visible("[data-testid=header-username]");
    }
}
