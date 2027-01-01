package group17.api.users;

import group17.base.BaseApiClient;
import group17.config.Settings;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.List;
import java.util.Map;

/** Calls for User Management and Client Registration (224007G). */
public final class UsersApi extends BaseApiClient {
    public UsersApi(String role) {
        super(role);
    }

    public Response health() {
        return request().get("/api/health");
    }

    public Response listUsers(Map<String, ?> query) {
        return request().queryParams(query).get("/api/admin/users");
    }

    /** action is "activate" or "deactivate". */
    public Response changeStatus(long id, String action) {
        return request().patch("/api/admin/users/{id}/{action}", id, action);
    }

    public Response register(Map<String, ?> body) {
        return json().body(body).post("/api/client/public/auth/register");
    }

    public Response clientLogin(String username, String password) {
        return login("/api/client/public/auth/login", username, password);
    }

    public Response adminLogin(String username, String password) {
        return login("/api/admin/auth/login", username, password);
    }

    /** Buys one unit of any plant in stock; creates a plant first if the store has none. Admin instance only. */
    public Response buyAnyPlant(String clientToken, String uniqueDigits) {
        List<Map<String, Object>> plants = request()
                .queryParams(Map.of("sortBy", "quantity", "sortDir", "desc", "size", 1))
                .get("/api/admin/plants").jsonPath().getList("data.content");
        boolean inStock = !plants.isEmpty() && ((Number) plants.get(0).get("quantity")).intValue() > 0;
        int plantId = inStock ? ((Number) plants.get(0).get("id")).intValue() : createPlant(uniqueDigits);
        return new UsersApi("Guest").json(clientToken)
                .body(Map.of("plantId", plantId, "quantity", 1)).post("/api/client/purchases");
    }

    public long adminId() {
        return account("Admin").getLong("data.user.id");
    }

    /** Email of the default "Admin" or "Client" account. */
    public String accountEmail(String role) {
        return account(role).getString("data.user.email");
    }

    private JsonPath account(String role) {
        String username = Settings.credential(role, "USERNAME");
        String password = Settings.credential(role, "PASSWORD");
        Response response = "Admin".equals(role) ? adminLogin(username, password) : clientLogin(username, password);
        response.then().statusCode(200);
        return response.jsonPath();
    }

    private Response login(String path, String username, String password) {
        return json().body(Map.of("username", username, "password", password)).post(path);
    }

    private int createPlant(String digits) {
        int main = create("/api/admin/categories", Map.of("name", "QA" + digits));
        int sub = create("/api/admin/categories", Map.of("name", "QS" + digits, "parentId", main));
        return create("/api/admin/plants",
                Map.of("name", "QA Plant " + digits, "categoryId", sub, "price", 5, "quantity", 50));
    }

    private int create(String path, Map<String, ?> body) {
        Response created = json().body(body).post(path);
        created.then().statusCode(201);
        return created.jsonPath().getInt("data.id");
    }

    private RequestSpecification json(String token) {
        RequestSpecification request = json();
        request.auth().oauth2(token);
        return request;
    }

    private RequestSpecification json() {
        return request().contentType("application/json");
    }
}
