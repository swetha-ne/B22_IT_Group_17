package group17.steps.users;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import group17.api.users.UsersApi;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class UsersApiSteps {
    private final UsersState state;
    private Response response;
    private int clientCount;
    private Map<String, Object> body;

    /** PicoContainer passes in the same UsersState that UsersUiSteps gets in this scenario. */
    public UsersApiSteps(UsersState state) {
        this.state = state;
    }

    // ---------- Setup ----------

    @Given("the user service is up")
    public void serviceIsUp() {
        Response health = state.guest().health();
        assertEquals(200, health.statusCode());
        assertEquals("UP", health.jsonPath().getString("data.status"));
    }

    @Given("a new client {string} with password {string} exists")
    public void newClient(String prefix, String newPassword) {
        state.createClient(prefix, newPassword);
    }

    @Given("that client has been deactivated")
    public void clientHasBeenDeactivated() {
        Response result = state.admin().changeStatus(state.clientId, "deactivate");
        assertEquals(200, result.statusCode(), "Setup: deactivation failed " + result.asString());
    }

    @Given("that client has bought a plant")
    public void clientHasBoughtAPlant() {
        logClientIn();
        Response purchase = state.admin().buyAnyPlant(state.token, state.runId);
        assertEquals(201, purchase.statusCode(), "Setup: purchase failed " + purchase.asString());
        state.purchaseId = purchase.jsonPath().getLong("data.id");
    }

    @Given("at least {int} client accounts exist")
    public void atLeastClients(int minimum) {
        for (int missing = minimum - total(Map.of()); missing > 0; missing--) {
            state.createClient("page" + missing, "Page@1234");
        }
    }

    @Given("the number of client accounts is noted")
    public void noteClientCount() {
        clientCount = total(Map.of());
    }

    // ---------- Actions ----------

    @When("the admin lists users with default parameters")
    public void adminListsUsers() {
        response = state.admin().listUsers(Map.of());
    }

    @When("the admin lists users with status {string} and size {int}")
    public void adminListsByStatus(String status, int size) {
        response = state.admin().listUsers(Map.of("status", status, "size", size));
    }

    @When("a guest requests the user list")
    public void guestListsUsers() {
        response = state.guest().listUsers(Map.of());
    }

    @When("the default client requests the user list")
    public void clientListsUsers() {
        response = new UsersApi("Client").listUsers(Map.of());
    }

    @When("the admin sends {word} for that client")
    public void changeClientStatus(String action) {
        response = state.admin().changeStatus(state.clientId, action);
    }

    @When("the admin sends deactivate for the admin account")
    public void deactivateAdmin() {
        response = state.admin().changeStatus(state.admin().adminId(), "deactivate");
    }

    @When("a guest registers with the data of {string}")
    public void register(String caseId) {
        body = state.registration(caseId);
        response = state.guest().register(body);
    }

    @When("the new account logs in to the Client App")
    public void newAccountLogsIn() {
        response = state.guest().clientLogin((String) body.get("username"), (String) body.get("password"));
    }

    @When("the new account logs in to the Admin App")
    public void newAccountLogsInAsAdmin() {
        response = state.guest().adminLogin((String) body.get("username"), (String) body.get("password"));
    }

    // ---------- Checks ----------

    @Then("the user service responds {int} with message {string}")
    public void responds(int status, String message) {
        assertAll(response.asString(),
                () -> assertEquals(status, response.statusCode()),
                () -> assertEquals(status < 400, response.jsonPath().getBoolean("success")),
                () -> assertEquals(message, response.jsonPath().getString("message")));
    }

    @Then("the user response has no data")
    public void noData() {
        assertFalse(response.jsonPath().getMap("$").containsKey("data"));
    }

    @Then("the user list shows page {int} of size {int}")
    public void pageAndSize(int page, int size) {
        assertEquals(page, response.jsonPath().getInt("data.page"));
        assertEquals(size, response.jsonPath().getInt("data.size"));
        assertTrue(content().size() <= size);
    }

    @Then("every listed user has {word} {string}")
    public void everyUserHas(String field, String value) {
        assertFalse(content().isEmpty(), "The user list is empty");
        content().forEach(user -> assertEquals(value, user.get(field), "User " + user));
    }

    @Then("the listed users are newest first with UTC dates")
    public void newestFirst() {
        Instant previous = Instant.MAX;
        for (Map<String, Object> user : content()) {
            String registeredAt = (String) user.get("registeredAt");
            assertTrue(registeredAt.endsWith("Z"), "Not a UTC date: " + registeredAt);
            Instant current = Instant.parse(registeredAt);
            assertFalse(current.isAfter(previous), "Wrong order at " + user);
            previous = current;
        }
    }

    @Then("the list includes that client")
    public void listIncludesClient() {
        assertTrue(content().stream().anyMatch(user -> state.username.equals(user.get("username"))));
    }

    @Then("the returned user status is {string}")
    public void returnedStatus(String status) {
        assertEquals(status, response.jsonPath().getString("data.status"));
    }

    @Then("that client is still listed as {string}")
    public void clientListedAs(String status) {
        onlyAccountIs(state.username, status);
    }

    @Then("the admin can still list users")
    public void adminStillWorks() {
        assertEquals(200, state.admin().listUsers(Map.of()).statusCode());
    }

    @Then("the new account is an active client")
    public void activeClient() {
        assertEquals("CLIENT", response.jsonPath().getString("data.role"));
        assertEquals("ACTIVE", response.jsonPath().getString("data.status"));
        assertTrue(response.jsonPath().getLong("data.id") > 0);
    }

    @Then("the registration response has no password or token")
    public void noSecrets() {
        Map<String, Object> data = response.jsonPath().getMap("data");
        for (String field : List.of("password", "confirmPassword", "token")) {
            assertFalse(data.containsKey(field), "Response contains " + field);
        }
    }

    @Then("the field errors are:")
    public void fieldErrors(Map<String, String> expected) {
        assertEquals(expected, response.jsonPath().getMap("errors"));
    }

    @Then("the number of client accounts is unchanged")
    public void countUnchanged() {
        assertEquals(clientCount, total(Map.of()));
    }

    @Then("only one account matches {string} and it is {string}")
    public void oneAccount(String prefix, String status) {
        onlyAccountIs(prefix + "_" + state.runId, status);
    }

    // ---------- Helpers ----------

    private void logClientIn() {
        Response login = state.guest().clientLogin(state.username, state.password);
        assertEquals(200, login.statusCode(), "Setup: client login failed " + login.asString());
        state.token = login.jsonPath().getString("data.token");
    }

    private List<Map<String, Object>> content() {
        return response.jsonPath().getList("data.content");
    }

    private int total(Map<String, ?> query) {
        Response list = state.admin().listUsers(query);
        assertEquals(200, list.statusCode());
        return list.jsonPath().getInt("data.totalElements");
    }

    private void onlyAccountIs(String search, String status) {
        Response list = state.admin().listUsers(Map.of("search", search));
        assertEquals(200, list.statusCode());
        assertEquals(1, list.jsonPath().getInt("data.totalElements"));
        assertEquals(status, list.jsonPath().getString("data.content[0].status"));
    }
}
