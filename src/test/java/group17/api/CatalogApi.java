package group17.api;

import group17.config.Settings;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.Map;

import static io.restassured.RestAssured.given;

public class CatalogApi {
    private final String token;

    public CatalogApi(String role) {
        if (role.equals("Guest")) {
            token = null;
            return;
        }
        String login = switch (role) {
            case "Admin" -> "/api/admin/auth/login";
            case "Client" -> "/api/client/public/auth/login";
            default -> throw new IllegalArgumentException("Unknown role " + role);
        };
        Response response = given().baseUri(Settings.baseUrl()).contentType("application/json")
                .body(Map.of("username", Settings.credential(role, "USERNAME"),
                             "password", Settings.credential(role, "PASSWORD"))).post(login);
        response.then().statusCode(200);
        token = response.jsonPath().getString("data.token");
        if (token == null || token.isBlank()) throw new IllegalStateException("Login returned no token");
    }

    private RequestSpecification request() {
        var request = given().baseUri(Settings.baseUrl()).accept("application/json");
        if (token != null) request.auth().oauth2(token);
        return request;
    }

    public Response get(String path, String query) {
        return request().get(query.isEmpty() ? path : path + "?" + query);
    }

    public void setCedarStock(int quantity) {
        request().contentType("application/json").body(Map.of(
                "name", "Cedar", "categoryId", 4, "price", 3.25, "quantity", quantity))
                .put("/api/admin/plants/11").then().statusCode(200);
    }
}
