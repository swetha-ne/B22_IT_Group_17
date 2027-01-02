package group17.steps.users;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import group17.config.Settings;
import group17.context.TestContext;
import group17.pages.users.ClientHeader;
import group17.pages.users.ClientLoginForm;
import group17.pages.users.RegisterPage;
import group17.pages.users.UsersPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WindowType;
import org.openqa.selenium.support.ui.WebDriverWait;

/** UI steps for User Management and Client Registration (224007G). */
public final class UsersUiSteps {
    private static final String RED = "rgba(220, 53, 69, 1)";
    private static final Map<String, String> BADGE_COLOURS =
            Map.of("green", "rgba(25, 135, 84, 1)", "grey", "rgba(108, 117, 125, 1)");
    private final TestContext context;
    private final UsersState state;
    private String clientTab;

    public UsersUiSteps(TestContext context, UsersState state) {
        this.context = context;
        this.state = state;
    }

    // ---------- Admin App: Users page ----------

    /** Needs the shared step "I browse as an Admin" first. */
    @When("the admin opens the Users page")
    public void adminOpensUsersPage() {
        users().openFromMenu();
    }

    /** The two apps keep separate logins (SRS 3.4), so a second tab works like a second browser. */
    @When("a second browser tab is opened for the admin")
    public void openSecondTab() {
        clientTab = driver().getWindowHandle();
        driver().switchTo().newWindow(WindowType.TAB);
    }

    @Then("the users table has the columns:")
    public void columns(List<String> expected) {
        assertEquals(expected, users().columns());
    }

    @Then("the first users page has {int} rows and a matching summary")
    public void firstPage(int size) {
        int total = state.admin().listUsers(Map.of()).jsonPath().getInt("data.totalElements");
        assertEquals(size, users().usernames().size());
        assertEquals("Showing 1–" + size + " of " + total + " users", users().summary());
    }

    @Then("the users table is sorted by newest registration")
    public void newestFirst() {
        List<Instant> times = users().registeredTimes().stream().map(Instant::parse).toList();
        assertFalse(times.isEmpty(), "No users shown");
        for (int i = 1; i < times.size(); i++) {
            assertFalse(times.get(i).isAfter(times.get(i - 1)), "Wrong order in " + times);
        }
    }

    @Then("every client is listed once and the admin is not listed")
    public void allPages() {
        String excluded = Settings.credential("Admin", "USERNAME");
        int total = state.admin().listUsers(Map.of()).jsonPath().getInt("data.totalElements");
        List<String> all = users().usernamesOnAllPages();
        assertEquals(total, all.size(), "Users listed over all pages");
        assertEquals(total, new HashSet<>(all).size(), "Different users over all pages");
        assertFalse(all.contains(excluded), excluded + " is listed");
    }

    @Then("the user search hint is {string}")
    public void searchHint(String hint) {
        assertEquals(hint, users().searchHint());
    }

    @When("the admin searches the users for {string}")
    public void search(String term) {
        users().typeSearch(state.withId(term));
        users().clickSearch();
    }

    /** Takes the email from the running app: "QATRAINING" locally, another domain on Jenkins. */
    @When("the admin searches with Enter for part of the default client's email in capitals")
    public void searchByEmailWithEnter() {
        String domain = state.guest().accountEmail("Client").replaceAll(".*@|\\..*", "");
        users().typeSearch(domain.toUpperCase(Locale.ROOT));
        users().pressEnterInSearch();
    }

    @When("the admin searches the users for that client")
    public void searchClient() {
        search(state.username);
        onlyListed(state.username);
    }

    @Then("only {string} is listed in the users table")
    public void onlyListed(String username) {
        eventually(List.of(state.withId(username)), () -> users().usernames());
    }

    @Then("the default client is listed in the users table but the admin is not")
    public void defaultClientListed() {
        String included = Settings.credential("Client", "USERNAME");
        String excluded = Settings.credential("Admin", "USERNAME");
        eventually(true, () -> users().usernames().contains(included));
        assertFalse(users().usernames().contains(excluded), excluded + " is listed");
    }

    @Then("the user status filter shows {string}")
    public void selectedStatus(String status) {
        assertEquals(status, users().selectedStatus());
    }

    @When("the admin filters the users by {string}")
    public void filter(String status) {
        users().selectStatus(status);
    }

    @Then("the users table shows only {string} users")
    public void onlyStatus(String status) {
        eventually(Set.of(status), () -> new HashSet<>(users().statuses()));
    }

    @Then("the users table shows both Active and Inactive users")
    public void bothStatuses() {
        eventually(Set.of("Active", "Inactive"), () -> new HashSet<>(users().statuses()));
    }

    @When("the admin clicks {word} for the listed client")
    public void clickAction(String action) {
        users().clickAction(action);
    }

    @Then("the deactivation dialog asks about that client")
    public void dialog() {
        assertEquals("Are you sure you want to deactivate " + state.username + "?", users().dialogMessage());
        assertEquals("Deactivate user", users().dialogTitle());
        assertEquals(List.of("Cancel", "Deactivate"), users().dialogButtons());
    }

    @When("the admin confirms the deactivation")
    public void confirm() {
        users().confirmDialog();
    }

    @Then("no confirmation dialog is shown")
    public void noDialog() {
        assertFalse(users().dialogShown(), "A dialog is shown");
    }

    @Then("the Users page shows the message {string}")
    public void usersMessage(String message) {
        eventually(message, () -> users().message());
    }

    @Then("the listed client is {string} in {word} with the action {string}")
    public void statusAndAction(String status, String colour, String action) {
        eventually(List.of(status, action), () -> users().firstRow().stream().skip(4).toList());
        assertEquals(BADGE_COLOURS.get(colour), users().badgeColour(), "Colour of the status badge");
    }

    @When("a visitor opens the address {string}")
    public void openAddress(String path) {
        users().open(path);
    }

    @Then("the browser goes to {string}")
    public void browserIsOn(String path) {
        eventually(path, () -> users().path());
    }

    @Then("no users table is shown")
    public void noUsersTable() {
        assertFalse(users().tableShown(), "The users table is shown");
    }

    // ---------- Client App ----------

    @When("that client logs in to the Client App page")
    public void clientLogsIn() {
        new ClientLoginForm(driver()).logIn(state.username, state.password);
    }

    @When("that client logs in to the Client App page with password {string}")
    public void clientLogsInWith(String password) {
        new ClientLoginForm(driver()).logIn(state.username, password);
    }

    @Then("the Client App header shows the default client")
    public void defaultClientHeader() {
        assertEquals(Settings.credential("Client", "USERNAME"), header().username());
    }

    @Then("the Client App header shows that client")
    public void clientHeader() {
        if (users().path().equals("/client/login")) {
            throw new AssertionError("Login was rejected: " + new ClientLoginForm(driver()).message());
        }
        assertEquals(state.username, header().username());
        assertTrue(header().myPurchasesShown());
    }

    @Then("the Client App header shows Login and Register links")
    public void guestHeader() {
        assertTrue(header().guestLinksShown());
    }

    @When("the client goes back to the first tab and opens My Purchases")
    public void backToClientTab() {
        driver().switchTo().window(clientTab);
        header().openMyPurchases();
    }

    @When("the client opens My Purchases")
    public void openPurchases() {
        header().openMyPurchases();
    }

    @Then("the earlier purchase is listed for the client")
    public void earlierPurchase() {
        eventually(true, () -> header().purchaseListed(state.purchaseId));
    }

    @Then("the Client login page shows {string}")
    public void clientLoginMessage(String message) {
        eventually("/client/login", () -> users().path());
        eventually(message, () -> new ClientLoginForm(driver()).message());
    }

    // ---------- Registration page ----------

    @Given("a guest is on the Registration page")
    public void openRegistration() {
        registration().open();
    }

    /** For clients that must log in later: registers on the page, as a real user would. */
    @Given("a new client {string} with password {string} has registered on the Registration page")
    public void clientRegistersOnPage(String prefix, String password) {
        state.username = prefix + "_" + state.runId;
        state.password = password;
        registration().open();
        registration().submit(Map.of("fullName", "Test Client", "email", state.username + "@test.com",
                "username", state.username, "password", password, "confirmPassword", password));
        clientLoginMessage("Registration successful. Please log in.");
        state.clientId = state.admin().listUsers(Map.of("search", state.username))
                .jsonPath().getLong("data.content[0].id");
    }

    @Then("the Registration page has its title, masked passwords and login link")
    public void registrationContent() {
        RegisterPage page = registration();
        assertAll(
                () -> assertEquals("Create an account", page.title()),
                () -> assertEquals("password", page.inputType("password")),
                () -> assertEquals("password", page.inputType("confirmPassword")),
                () -> assertTrue(page.loginLinkShown(), "Log in link"));
    }

    @Then("all five registration fields are marked as mandatory")
    public void mandatoryFields() {
        assertEquals(List.of("Full Name *", "Email *", "Username *", "Password *", "Confirm Password *"),
                registration().labels());
    }

    @When("the guest submits the registration form with the data of {string}")
    public void submitRegistration(String caseId) {
        registration().submit(state.registration(caseId));
    }

    /**
     * Uses the admin's email and username in a different letter case. The Jenkins admin is called "qa-admin",
     * which the form rejects because of the hyphen, so there only the email can be checked.
     */
    @When("the guest submits the registration form with the admin account's details")
    public void submitAdminDetails() {
        Map<String, Object> form = new HashMap<>(state.registration("M5_UI_15"));
        form.put("email", state.guest().accountEmail("Admin").toUpperCase(Locale.ROOT));
        form.put("username", adminUsernameFitsForm()
                ? Settings.credential("Admin", "USERNAME").toUpperCase(Locale.ROOT) : "free_" + state.runId);
        registration().submit(form);
    }

    @Then("the registration form shows that the admin account's details are taken")
    public void adminDetailsTaken() {
        Map<String, String> expected = new HashMap<>(Map.of("email", "Email is already registered"));
        if (adminUsernameFitsForm()) expected.put("username", "Username is already taken");
        registrationErrors(expected);
    }

    @Then("the registration form shows only these errors in red:")
    public void registrationErrors(Map<String, String> expected) {
        eventually(expected, () -> registration().errors());
        expected.keySet().forEach(field ->
                assertEquals(RED, registration().errorColour(field), "Colour of the " + field + " error"));
        assertEquals("/client/register", registration().path());
    }

    @Then("the registration form is not shown")
    public void noRegistrationForm() {
        assertFalse(registration().formShown(), "The registration form is shown");
    }

    @Then("the listed user matches the data of {string} and registered today")
    public void listedUserMatches(String caseId) {
        Map<String, Object> data = state.registration(caseId);
        String today = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.UK)
                .withZone(ZoneId.of("Asia/Colombo")).format(Instant.now());
        assertEquals(List.of(data.get("username"), data.get("fullName"), data.get("email"),
                today, "Active", "Deactivate"), users().firstRow());
    }

    // ---------- Helpers ----------

    private static boolean adminUsernameFitsForm() {
        return Settings.credential("Admin", "USERNAME").matches("[A-Za-z0-9_]{4,20}");
    }

    private WebDriver driver() {
        return context.driver();
    }

    private UsersPage users() {
        return new UsersPage(driver());
    }

    private RegisterPage registration() {
        return new RegisterPage(driver());
    }

    private ClientHeader header() {
        return new ClientHeader(driver());
    }

    /** The pages update without reloading, so keep checking until the value is right or time runs out. */
    private <T> void eventually(T expected, Supplier<T> actual) {
        try {
            new WebDriverWait(driver(), Duration.ofSeconds(Long.parseLong(Settings.value("wait.seconds"))))
                    .ignoring(StaleElementReferenceException.class)
                    .until(d -> expected.equals(actual.get()));
        } catch (TimeoutException e) {
            assertEquals(expected, actual.get());
        }
    }
}
