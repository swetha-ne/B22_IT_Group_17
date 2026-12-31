package group17.utils;

import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

public final class ScreenshotUtils {
    private ScreenshotUtils() {}

    public static void attach(Scenario scenario, WebDriver driver) {
        if (driver instanceof TakesScreenshot camera) {
            try {
                scenario.attach(camera.getScreenshotAs(OutputType.BYTES), "image/png", "Failure");
            } catch (WebDriverException e) {
                scenario.log("Screenshot unavailable: " + e.getClass().getSimpleName());
            }
        }
    }
}
