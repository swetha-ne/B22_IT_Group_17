package group17.steps.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import group17.api.catalog.CatalogApi;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import java.io.IOException;
import java.util.*;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;

public final class CatalogApiSteps {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final List<String> BY_ID = List.of("Mint", "Lime", "Kale", "Jade", "Iris",
            "Holly", "Grape", "Fig", "Elm", "Dill", "Cedar", "Basil", "Aster");
    private CatalogApi api;
    private Response response;
    private JsonNode data;

    @Given("the API caller is a {word}")
    public void caller(String role) {
        api = new CatalogApi(role);
    }

    @When("I request {string} with query {string}")
    public void send(String path, String query) {
        response = api.get(path, query);
    }

    @Then("the API returns {int}, {word} and {string}")
    public void envelope(int status, String success, String message) throws IOException {
        assertEquals(status, response.statusCode());
        JsonNode body = JSON.readTree(response.asByteArray());
        assertEquals(JSON.valueToTree(Boolean.parseBoolean(success)), body.get("success"));
        if (message.equals("<nonempty>")) {
            assertTrue(body.path("message").isTextual() && !body.path("message").asText().isBlank());
        } else {
            assertEquals(message, body.path("message").textValue());
        }
        data = body.get("data");
    }

    @Then("the catalog contains {string} in order")
    public void plants(String names) {
        List<String> expected = List.of(names.split(","));
        JsonNode content = data.required("content");
        assertEquals(expected, StreamSupport.stream(content.spliterator(), false)
                .map(row -> row.required("name").textValue()).toList());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(BY_ID.indexOf(expected.get(i)) + 1, content.get(i).required("id").intValue());
        }
    }

    @Then("pagination is page {int}, size {int}, total {int}, pages {int}")
    public void pagination(int page, int size, int total, int pages) {
        fields(data, Map.of("page",page, "size",size, "totalElements",total, "totalPages",pages));
    }

    private static void fields(JsonNode row, Map<String, ?> expected) {
        expected.forEach((key, value) -> assertEquals(JSON.valueToTree(value), row.get(key), key));
    }

    private static void stock(JsonNode row, int units) {
        boolean low = units > 0 && units < 5;
        String status = units == 0 ? "OUT_OF_STOCK" : low ? "LOW_STOCK" : "IN_STOCK";
        String label = units == 0 ? "Out of Stock" : low ? "Only " + units + " left" : "In Stock";
        fields(row, Map.of("stockStatus",status, "stockLabel",label, "canBuy",units > 0));
        if (low) fields(row, Map.of("availableQuantity", units));
        else assertFalse(row.hasNonNull("availableQuantity"), row.path("name").asText());
    }

    @Then("every fixture plant has its specified public stock fields")
    public void stockLevels() {
        List<Integer> units = List.of(1,4,9,6,7,8,3,2,6,5,4,1,0);
        Set<String> seen = new HashSet<>();
        for (JsonNode row : data.required("content")) {
            int index = row.required("id").intValue() - 1;
            String name = BY_ID.get(index);
            fields(row, Map.of("name",name));
            assertTrue(seen.add(name), "Duplicate plant " + name);
            stock(row, units.get(index));
        }
        assertEquals(Set.copyOf(BY_ID), seen);
    }

    @Then("Cedar has the submitted identity, price, category and stock fields")
    public void cedar() {
        fields(data, Map.of("id",11, "name","Cedar", "categoryId",4, "categoryName","Vines",
                "parentCategoryName","Indoor", "categoryPath","Indoor > Vines"));
        assertEquals(3.25, data.required("price").doubleValue());
        stock(data, 4);
    }

    @Then("the public hierarchy matches the fixture in order")
    public void hierarchy() {
        assertEquals(2, data.size());
        fields(data.get(0), Map.of("id",2, "name","Indoor"));
        fields(data.get(1), Map.of("id",1, "name","Outdoor"));
        JsonNode indoor = data.get(0).required("subCategories");
        JsonNode outdoor = data.get(1).required("subCategories");
        assertEquals(2, indoor.size());
        assertEquals(1, outdoor.size());
        fields(indoor.get(0), Map.of("id",5, "name","Ferns"));
        fields(indoor.get(1), Map.of("id",4, "name","Vines"));
        fields(outdoor.get(0), Map.of("id",3, "name","Herbs"));
    }

    @Then("the main options have the submitted identities and parents")
    public void mainOptions() {
        assertEquals(2, data.size());
        fields(data.get(0), Map.of("id",2, "name","Indoor"));
        fields(data.get(1), Map.of("id",1, "name","Outdoor"));
        for (JsonNode row : data) {
            assertTrue(row.required("parentId").isNull());
            assertTrue(row.required("parentName").isNull());
        }
    }

    @Then("the sub options have the submitted identities and parents")
    public void subOptions() {
        assertEquals(3, data.size());
        fields(data.get(0), Map.of("id",5, "name","Ferns", "parentId",2, "parentName","Indoor"));
        fields(data.get(1), Map.of("id",4, "name","Vines", "parentId",2, "parentName","Indoor"));
        fields(data.get(2), Map.of("id",3, "name","Herbs", "parentId",1, "parentName","Outdoor"));
    }

    @Then("the public catalog returns an empty successful page")
    public void emptyPage() throws IOException {
        JsonNode body = JSON.readTree(response.asByteArray());
        String observed = "HTTP " + response.statusCode() + ", success=" + body.get("success")
                + ", message=" + body.path("message").asText();
        assertEquals(200, response.statusCode(), observed);
        assertEquals(JSON.valueToTree(true), body.get("success"));
        JsonNode items = body.required("data").required("content");
        assertTrue(items.isArray() && items.isEmpty(), "Expected an empty content array");
    }

    @When("the client submits a zero quantity for Cedar")
    public void zeroQuantity() { response = api.submitZeroQuantity(); }

    @Then("the API rejects the quantity with {string}")
    public void invalidQuantity(String expected) throws IOException {
        JsonNode body = JSON.readTree(response.asByteArray());
        assertEquals(400, response.statusCode());
        assertEquals(JSON.valueToTree(false), body.get("success"));
        assertEquals(expected, body.path("errors").path("quantity").asText(), body.toString());
    }
}
