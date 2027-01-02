package group17.config;

import java.io.File;
import java.util.List;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.edge.*;

public final class Browser {
    private Browser() {}

    public static WebDriver start() {
        List<String> arguments = Boolean.parseBoolean(Settings.value("headless"))
                ? List.of("--headless=new", "--window-size=1440,1000")
                : List.of("--window-size=1440,1000");
        return switch (Settings.value("browser")) {
            case "chrome" -> {
                var options = new ChromeOptions().addArguments(arguments);
                String binary = System.getenv("QA_CHROME_BINARY");
                if (binary != null && !binary.isBlank()) options.setBinary(binary);
                if (Boolean.parseBoolean(System.getenv("QA_CHROME_NO_SANDBOX"))) {
                    options.addArguments("--no-sandbox");
                }
                var builder = new ChromeDriverService.Builder();
                String path = System.getenv("QA_CHROMEDRIVER");
                if (path != null && !path.isBlank()) builder.usingDriverExecutable(new File(path));
                yield new ChromeDriver(builder.build(), options);
            }
            case "edge" -> {
                var options = new EdgeOptions().addArguments(arguments);
                var builder = new EdgeDriverService.Builder();
                String path = System.getenv("QA_EDGEDRIVER");
                if (path != null && !path.isBlank()) builder.usingDriverExecutable(new File(path));
                yield new EdgeDriver(builder.build(), options);
            }
            default -> throw new IllegalArgumentException("Select chrome or edge with -Dbrowser");
        };
    }
}
