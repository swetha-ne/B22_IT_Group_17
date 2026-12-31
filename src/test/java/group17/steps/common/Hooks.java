package group17.steps.common;

import group17.context.TestContext;
import group17.utils.ScreenshotUtils;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.qameta.allure.Allure;

public final class Hooks {
    private final TestContext context;

    public Hooks(TestContext context) { this.context = context; }

    @Before(order = -1)
    public void identifyMember(Scenario scenario) {
        scenario.getSourceTagNames().stream()
                .filter(tag -> tag.matches("@[0-9]{6}[A-Z]"))
                .forEach(tag -> Allure.label("owner", tag.substring(1)));
    }

    @Before(value = "@ui", order = 0)
    public void startBrowser() { context.startBrowser(); }

    @After(value = "@ui", order = 0)
    public void finish(Scenario scenario) {
        try {
            if (context.hasBrowser() && scenario.isFailed()) {
                ScreenshotUtils.attach(scenario, context.driver());
            }
        } finally {
            context.closeBrowser();
        }
    }
}
