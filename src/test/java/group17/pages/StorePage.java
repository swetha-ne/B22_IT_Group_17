package group17.pages;

import group17.config.Settings;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import static org.openqa.selenium.support.ui.ExpectedConditions.*;

abstract class StorePage {
    protected final WebDriver driver;
    protected final WebDriverWait wait;

    StorePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(12));
    }

    protected WebElement visible(String css) {
        return wait.until(visibilityOfElementLocated(By.cssSelector(css)));
    }

    public void open(String path) {
        driver.get(Settings.baseUrl() + path);
    }

    public String path() {
        return URI.create(driver.getCurrentUrl()).getPath();
    }

    protected List<String> texts(String css) {
        return driver.findElements(By.cssSelector(css)).stream().map(WebElement::getText).toList();
    }
}
