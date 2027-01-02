package group17.pages.users;

import group17.base.BasePage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Client App: Registration (/client/register). */
public final class RegisterPage extends BasePage {
    /** Field name in register.json -> part of the data-testid on the page. */
    private static final Map<String, String> FIELDS = new LinkedHashMap<>();

    static {
        FIELDS.put("fullName", "full-name");
        FIELDS.put("email", "email");
        FIELDS.put("username", "username");
        FIELDS.put("password", "password");
        FIELDS.put("confirmPassword", "confirm-password");
    }

    public RegisterPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        open("/client/register");
        field("fullName");
    }

    public String title() {
        return visible("[data-testid=register-title]").getText();
    }

    public boolean loginLinkShown() {
        return visible("main").getText().contains("Already have an account? Log in")
                && visible("[data-testid=login-link]").isDisplayed();
    }

    public String inputType(String field) {
        return field(field).getDomAttribute("type");
    }

    /** Label text of the five fields, in page order. */
    public List<String> labels() {
        return texts("[data-testid=register-form] label").stream().map(String::trim).toList();
    }

    public void submit(Map<String, Object> values) {
        for (String field : FIELDS.keySet()) {
            WebElement input = field(field);
            input.clear();
            input.sendKeys(String.valueOf(values.get(field)));
        }
        WebElement register = visible("[data-testid=register-submit]");
        // Error messages make the form taller than the window, and the page scrolls smoothly.
        // Jump to the button first so that it is not still moving when it is clicked.
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'});", register);
        wait.until(ExpectedConditions.elementToBeClickable(register)).click();
    }

    /** Errors currently shown: field name -> message. */
    public Map<String, String> errors() {
        Map<String, String> shown = new LinkedHashMap<>();
        FIELDS.forEach((field, id) -> {
            WebElement error = error(id);
            if (error.isDisplayed() && !error.getText().isBlank()) shown.put(field, error.getText().trim());
        });
        return shown;
    }

    public String errorColour(String field) {
        return error(FIELDS.get(field)).getCssValue("color");
    }

    public boolean formShown() {
        return !driver.findElements(By.cssSelector("[data-testid=register-form]")).isEmpty();
    }

    private WebElement field(String name) {
        return visible("[data-testid=register-" + FIELDS.get(name) + "]");
    }

    private WebElement error(String id) {
        return driver.findElement(By.cssSelector("[data-testid=register-" + id + "-error]"));
    }
}
