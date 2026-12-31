package group17.context;

import group17.config.Browser;
import org.openqa.selenium.WebDriver;

// PicoContainer supplies a fresh instance to the hooks and steps of each scenario.
public final class TestContext {
    private WebDriver driver;

    public void startBrowser() {
        if (driver != null) throw new IllegalStateException("Browser already started");
        driver = Browser.start();
    }

    public WebDriver driver() {
        if (driver == null) throw new IllegalStateException("Browser unavailable. Tag the scenario @ui.");
        return driver;
    }

    public void closeBrowser() {
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                driver = null;
            }
        }
    }

    public boolean hasBrowser() { return driver != null; }
}
