package group17.base;

import group17.api.AuthApi;
import group17.config.Settings;
import group17.utils.ApiEvidence;
import io.restassured.specification.RequestSpecification;
import static io.restassured.RestAssured.given;

public abstract class BaseApiClient {
    private final String token;

    protected BaseApiClient(String role) {
        token = "Guest".equals(role) ? null : AuthApi.login(role);
    }

    protected RequestSpecification request() {
        var request = given().baseUri(Settings.baseUrl()).accept("application/json")
                .filter(ApiEvidence.redacted());
        if (token != null) request.auth().oauth2(token);
        return request;
    }
}
