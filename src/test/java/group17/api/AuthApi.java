package group17.api;

import group17.config.Settings;
import group17.utils.ApiEvidence;
import io.restassured.response.Response;
import java.util.Map;
import static io.restassured.RestAssured.given;

public final class AuthApi {
    private AuthApi() {}

    public static String login(String role) {
        String login = switch (role) {
            case "Admin" -> "/api/admin/auth/login";
            case "Client" -> "/api/client/public/auth/login";
            default -> throw new IllegalArgumentException("Unknown role " + role);
        };
        Response response = given().baseUri(Settings.baseUrl()).contentType("application/json")
                .filter(ApiEvidence.redacted())
                .body(Map.of("username", Settings.credential(role, "USERNAME"),
                             "password", Settings.credential(role, "PASSWORD"))).post(login);
        int status = response.statusCode();
        if (status != 200) {
            throw new AssertionError(role + " login expected HTTP 200 but received HTTP " + status);
        }
        String token = response.jsonPath().getString("data.token");
        if (token == null || token.isBlank()) throw new IllegalStateException("Login returned no token");
        return token;
    }
}
