package group17.api.categories;

import group17.base.BaseApiClient;
import io.restassured.response.Response;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class CategoryApi extends BaseApiClient {
    private static final String CATEGORIES = "/api/admin/categories";
    private static final String PLANTS = "/api/admin/plants";

    public CategoryApi() {
        super("Admin");
    }

    public Response list(Map<String, ?> query) {
        return request().queryParams(query).get(CATEGORIES);
    }

    public Response get(long id) {
        return request().get(CATEGORIES + "/" + id);
    }

    public Response create(Object name, Long parentId) {
        return request().contentType("application/json").body(payload(name, parentId)).post(CATEGORIES);
    }

    public Response update(long id, String name, Long parentId) {
        return request().contentType("application/json").body(payload(name, parentId)).put(CATEGORIES + "/" + id);
    }

    public Response delete(long id) {
        return request().delete(CATEGORIES + "/" + id);
    }

    public Response createPlant(String name, BigDecimal price, int quantity, long categoryId) {
        return request().contentType("application/json")
                .body(Map.of("name", name, "price", price, "quantity", quantity, "categoryId", categoryId))
                .post(PLANTS);
    }

    public Response deletePlant(long id) {
        return request().delete(PLANTS + "/" + id);
    }

    public long count() {
        return list(Map.of()).then().statusCode(200).extract().jsonPath().getLong("data.totalElements");
    }

    public List<Long> exactIds(String name, Long parentId) {
        // Main categories have no parent filter value, so always check the parent in the response.
        var result = list(Map.of("search", name, "size", 100)).then().statusCode(200).extract().jsonPath();
        int totalPages = result.getInt("data.totalPages");
        var ids = new java.util.ArrayList<Long>();
        for (int page = 1; page <= totalPages; page++) {
            var rows = page == 1 ? result : list(Map.of("search", name, "size", 100, "page", page))
                    .then().statusCode(200).extract().jsonPath();
            for (Map<String, Object> row : rows.<Map<String, Object>>getList("data.content")) {
                Long rowParentId = row.get("parentId") instanceof Number parent ? parent.longValue() : null;
                if (name.equalsIgnoreCase((String) row.get("name")) && Objects.equals(rowParentId, parentId)) {
                    ids.add(((Number) row.get("id")).longValue());
                }
            }
        }
        return ids;
    }

    private static Map<String, Object> payload(Object name, Long parentId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        return body;
    }
}
