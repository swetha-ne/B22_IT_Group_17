package group17.steps.users;

import group17.api.users.UsersApi;
import group17.utils.TestDataUtils;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Data shared by the users API and UI steps. PicoContainer makes a new one for every scenario. */
public final class UsersState {
    /** Makes usernames unique; replaces {rand4} in the written test cases. */
    final String runId = String.valueOf(ThreadLocalRandom.current().nextInt(100_000, 1_000_000));
    String username;
    String password;
    String token;
    long clientId;
    long purchaseId;
    private UsersApi guestApi;
    private UsersApi adminApi;

    UsersApi guest() {
        if (guestApi == null) guestApi = new UsersApi("Guest");
        return guestApi;
    }

    UsersApi admin() {
        if (adminApi == null) adminApi = new UsersApi("Admin");
        return adminApi;
    }

    void createClient(String prefix, String newPassword) {
        username = prefix + "_" + runId;
        password = newPassword;
        Response created = guest().register(Map.of(
                "fullName", "Test Client", "email", username + "@test.com", "username", username,
                "password", password, "confirmPassword", password));
        if (created.statusCode() != 201) {
            throw new IllegalStateException("Setup: registration failed " + created.asString());
        }
        clientId = created.jsonPath().getLong("data.id");
    }

    /** Reads one entry of data/users/register.json. */
    Map<String, Object> registration(String caseId) {
        try {
            Map<String, Object> data =
                    JsonPath.from(withId(TestDataUtils.read("users/register.json"))).getMap(caseId);
            if (data == null) throw new IllegalArgumentException("No registration data for " + caseId);
            return data;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    String withId(String text) {
        return text.replace("{id}", runId);
    }
}
