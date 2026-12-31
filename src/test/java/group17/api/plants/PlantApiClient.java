package group17.api.plants;

import group17.base.BaseApiClient;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PlantApiClient extends BaseApiClient {

    public PlantApiClient(String role) {
        super(role);
    }

    public Response getSubCategories() {
        return request().get("/api/admin/categories/sub");
    }

    public Response createCategory(String name, Long parentId) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        return request().contentType(ContentType.JSON).body(body).post("/api/admin/categories");
    }

    public void deleteCategoryQuietly(Long categoryId) {
        if (categoryId == null) return;
        try {
            request().delete("/api/admin/categories/" + categoryId);
        } catch (Exception ignored) {
        }
    }

    public Long ensureSubCategoryExists() {
        Response resp = getSubCategories();
        resp.then().statusCode(200);
        List<Integer> ids = resp.jsonPath().getList("data.id");
        if (ids != null && !ids.isEmpty()) {
            return ids.get(0).longValue();
        }
        String suffix = String.valueOf(System.currentTimeMillis() % 10000);
        Long mainId = createCategory("Main" + suffix, null).then().statusCode(201).extract().jsonPath().getLong("data.id");
        return createCategory("Sub" + suffix, mainId).then().statusCode(201).extract().jsonPath().getLong("data.id");
    }

    public Response getPlantsByCategory(Long categoryId) {
        return request()
                .queryParam("categoryId", categoryId)
                .queryParam("size", 100)
                .get("/api/admin/plants");
    }

    public Response searchPlants(String search) {
        return request()
                .queryParam("search", search)
                .get("/api/admin/plants");
    }

    public Response getPlantById(Long plantId) {
        return request().get("/api/admin/plants/" + plantId);
    }

    public int getTotalPlantCount() {
        Response resp = request()
                .queryParam("page", 1)
                .queryParam("size", 10)
                .get("/api/admin/plants");
        resp.then().statusCode(200);
        return resp.jsonPath().getInt("data.totalElements");
    }

    public Response createPlantRaw(String rawJson) {
        return request().contentType(ContentType.JSON).body(rawJson).post("/api/admin/plants");
    }

    public Response createPlant(String name, Long categoryId, Object price, Object quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("categoryId", categoryId);
        body.put("price", price);
        body.put("quantity", quantity);
        return request().contentType(ContentType.JSON).body(body).post("/api/admin/plants");
    }

    public Response updatePlant(Long plantId, String name, Long categoryId, Object price, Object quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("categoryId", categoryId);
        body.put("price", price);
        body.put("quantity", quantity);
        return request().contentType(ContentType.JSON).body(body).put("/api/admin/plants/" + plantId);
    }

    public Response deletePlant(Long plantId) {
        return request().delete("/api/admin/plants/" + plantId);
    }

    public void deletePlantQuietly(Long plantId) {
        if (plantId == null) return;
        try {
            request().delete("/api/admin/plants/" + plantId);
        } catch (Exception ignored) {
        }
    }

    public Response createAdminSale(Long plantId, int quantity) {
        return request()
                .contentType(ContentType.JSON)
                .body(Map.of("plantId", plantId, "quantity", quantity))
                .post("/api/admin/sales");
    }

    public void deleteSaleQuietly(Long saleId) {
        if (saleId == null) return;
        try {
            request().delete("/api/admin/sales/" + saleId);
        } catch (Exception ignored) {
        }
    }
}
