package group17.steps.common;

import group17.config.Settings;
import group17.context.TestContext;
import group17.pages.AdminLoginPage;
import group17.pages.LoginPage;
import io.cucumber.java.en.Given;

public final class LoginSteps {
    private final TestContext context;

    public LoginSteps(TestContext context) { this.context = context; }

    @Given("I browse as a/an {word}")
    public void session(String role) {
        switch (role) {
            case "Client" -> new LoginPage(context.driver()).signIn(
                    Settings.credential(role, "USERNAME"), Settings.credential(role, "PASSWORD"));
            case "Admin" -> new AdminLoginPage(context.driver()).signIn(
                    Settings.credential(role, "USERNAME"), Settings.credential(role, "PASSWORD"));
            case "Guest" -> context.driver(); // The fresh browser has no session.
            default -> throw new IllegalArgumentException("Unsupported browser role " + role);
        }
    }
}
