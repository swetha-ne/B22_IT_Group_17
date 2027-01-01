package group17.api.purchases;

import group17.base.BaseApiClient;
import group17.config.Settings;
import group17.utils.ApiEvidence;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;

public final class PurchasesApi extends BaseApiClient {
    private static final String BUY_INFO = "/api/client/plants/%d/buy-info";
    private static final String CLIENT_PURCHASES = "/api/client/purchases";
    private static final String CLIENT_REGISTER = "/api/client/public/auth/register";
    private static final String CLIENT_LOGIN = "/api/client/public/auth/login";
    private static final String ADMIN_DASHBOARD = "/api/admin/dashboard/summary";
    private static final String ADMIN_CATEGORIES = "/api/admin/categories";
    private static final String ADMIN_PLANTS = "/api/admin/plants";
    private static final String ADMIN_SALES = "/api/admin/sales";
    private static final String ADMIN_USERS = "/api/admin/users";

    public PurchasesApi(String role) {
        super(role);
    }

    public static PurchasesApi asAdmin() {
        return new PurchasesApi("Admin");
    }

    public static PurchasesApi asClient() {
        return new PurchasesApi("Client");
    }

    public Response getBuyInfo(long plantId) {
        return request().get(BUY_INFO.formatted(plantId));
    }

    public Response purchase(long plantId, Object quantity) {
        return request().contentType("application/json")
                .body(purchaseBody(plantId, quantity))
                .post(CLIENT_PURCHASES);
    }

    public Response purchaseWithToken(String bearerToken, long plantId, Object quantity) {
        return bearerRequest(bearerToken).contentType("application/json")
                .body(purchaseBody(plantId, quantity))
                .post(CLIENT_PURCHASES);
    }

    public Response listMyPurchases(Map<String, ?> query) {
        return request().queryParams(query).get(CLIENT_PURCHASES);
    }

    public Response listMyPurchasesWithToken(String bearerToken, Map<String, ?> query) {
        return bearerRequest(bearerToken).queryParams(query).get(CLIENT_PURCHASES);
    }

    public Response getDashboardSummary() {
        return request().get(ADMIN_DASHBOARD);
    }

    public Response createCategory(String name, Long parentId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        return request().contentType("application/json").body(body).post(ADMIN_CATEGORIES);
    }

    public Response listCategories(Map<String, ?> query) {
        return request().queryParams(query).get(ADMIN_CATEGORIES);
    }

    public Response deleteCategory(long id) {
        return request().delete(ADMIN_CATEGORIES + "/" + id);
    }

    public Response createPlant(String name, long categoryId, BigDecimal price, int quantity) {
        return request().contentType("application/json")
                .body(Map.of("name", name, "categoryId", categoryId, "price", price, "quantity", quantity))
                .post(ADMIN_PLANTS);
    }

    public Response getPlant(long id) {
        return request().get(ADMIN_PLANTS + "/" + id);
    }

    public Response listPlants(Map<String, ?> query) {
        return request().queryParams(query).get(ADMIN_PLANTS);
    }

    public Response updatePlant(long id, String name, long categoryId, BigDecimal price, int quantity) {
        return request().contentType("application/json")
                .body(Map.of("name", name, "categoryId", categoryId, "price", price, "quantity", quantity))
                .put(ADMIN_PLANTS + "/" + id);
    }

    public Response deletePlant(long id) {
        return request().delete(ADMIN_PLANTS + "/" + id);
    }

    public Response createAdminSale(long plantId, int quantity) {
        return request().contentType("application/json")
                .body(Map.of("plantId", plantId, "quantity", quantity))
                .post(ADMIN_SALES);
    }

    public Response listSales(Map<String, ?> query) {
        return request().queryParams(query).get(ADMIN_SALES);
    }

    public Response deleteSale(long id) {
        return request().delete(ADMIN_SALES + "/" + id);
    }

    public Response listUsers(Map<String, ?> query) {
        return request().queryParams(query).get(ADMIN_USERS);
    }

    public List<Map<String, Object>> allSales() {
        return allPages(ADMIN_SALES);
    }

    public List<Map<String, Object>> allCategories() {
        return allPages(ADMIN_CATEGORIES);
    }

    public List<Map<String, Object>> allPlants() {
        return allPages(ADMIN_PLANTS);
    }

    public List<Map<String, Object>> allUsers() {
        return allPages(ADMIN_USERS);
    }

    public String registerAndLoginClient(String username, String password) {
        Response reg = given().baseUri(Settings.baseUrl()).contentType("application/json")
                .accept("application/json")
                .header("X-Requested-With", "XMLHttpRequest")
                .filter(ApiEvidence.redacted())
                .body(Map.of(
                        "username", username,
                        "fullName", "Buyer " + username,
                        "email", username + "@example.test",
                        "password", password,
                        "confirmPassword", password))
                .post(CLIENT_REGISTER);
        if (reg.statusCode() != 201 && reg.statusCode() != 409) {
            throw new IllegalStateException("Unexpected register status " + reg.statusCode() + ": " + reg.asString());
        }
        Response login = given().baseUri(Settings.baseUrl()).contentType("application/json")
                .accept("application/json")
                .filter(ApiEvidence.redacted())
                .body(Map.of("username", username, "password", password))
                .post(CLIENT_LOGIN);
        login.then().statusCode(200);
        return login.jsonPath().getString("data.token");
    }

    private List<Map<String, Object>> allPages(String path) {
        var first = request().queryParams(Map.of("page", 1, "size", 100)).get(path);
        first.then().statusCode(200);
        var json = first.jsonPath();
        int totalPages = json.getInt("data.totalPages");
        var rows = new java.util.ArrayList<Map<String, Object>>(json.getList("data.content"));
        for (int page = 2; page <= totalPages; page++) {
            var next = request().queryParams(Map.of("page", page, "size", 100)).get(path);
            next.then().statusCode(200);
            rows.addAll(next.jsonPath().getList("data.content"));
        }
        return rows;
    }

    private static RequestSpecification bearerRequest(String bearerToken) {
        return given().baseUri(Settings.baseUrl())
                .accept("application/json")
                .filter(ApiEvidence.redacted())
                .auth().oauth2(bearerToken);
    }

    private static Map<String, Object> purchaseBody(long plantId, Object quantity) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("plantId", plantId);
        body.put("quantity", quantity);
        return body;
    }
}
