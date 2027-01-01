package group17.steps.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import group17.api.catalog.CatalogApi;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import java.io.IOException;
import java.util.*;
import java.util.stream.StreamSupport;

import static group17.steps.catalog.CatalogChecks.checkCondition;
import static group17.steps.catalog.CatalogChecks.checkEqual;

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
        checkEqual(status, response.statusCode(), "HTTP status");
        JsonNode body = JSON.readTree(response.asByteArray());
        checkEqual(JSON.valueToTree(Boolean.parseBoolean(success)), body.get("success"), "Response success flag");
        if (message.equals("<nonempty>")) {
            checkCondition(body.path("message").isTextual() && !body.path("message").asText().isBlank(),
                    "Response message must be a nonempty string");
        } else {
            checkEqual(message, body.path("message").textValue(), "Response message");
        }
        data = body.get("data");
    }

    @Then("the catalog contains {string} in order")
    public void plants(String names) {
        List<String> expected = List.of(names.split(","));
        JsonNode content = data.required("content");
        checkEqual(expected, StreamSupport.stream(content.spliterator(), false)
                .map(row -> row.required("name").textValue()).toList(), "Catalog plant names in order");
        for (int i = 0; i < expected.size(); i++) {
            checkEqual(BY_ID.indexOf(expected.get(i)) + 1, content.get(i).required("id").intValue(),
                    "Plant ID for " + expected.get(i));
        }
    }

    @Then("pagination is page {int}, size {int}, total {int}, pages {int}")
    public void pagination(int page, int size, int total, int pages) {
        fields(data, Map.of("page",page, "size",size, "totalElements",total, "totalPages",pages));
    }

    private static void fields(JsonNode row, Map<String, ?> expected) {
        expected.forEach((key, value) -> checkEqual(JSON.valueToTree(value), row.get(key), key));
    }

    private static void stock(JsonNode row, int units) {
        boolean low = units > 0 && units < 5;
        String status = units == 0 ? "OUT_OF_STOCK" : low ? "LOW_STOCK" : "IN_STOCK";
        String label = units == 0 ? "Out of Stock" : low ? "Only " + units + " left" : "In Stock";
        fields(row, Map.of("stockStatus",status, "stockLabel",label, "canBuy",units > 0));
        if (low) fields(row, Map.of("availableQuantity", units));
        else checkCondition(!row.hasNonNull("availableQuantity"),
                "Unexpected availableQuantity for " + row.path("name").asText());
    }

    @Then("every fixture plant has its specified public stock fields")
    public void stockLevels() {
        List<Integer> units = List.of(1,4,9,6,7,8,3,2,6,5,4,1,0);
        Set<String> seen = new HashSet<>();
        for (JsonNode row : data.required("content")) {
            int index = row.required("id").intValue() - 1;
            String name = BY_ID.get(index);
            fields(row, Map.of("name",name));
            checkCondition(seen.add(name), "Duplicate plant " + name);
            stock(row, units.get(index));
        }
        checkEqual(Set.copyOf(BY_ID), seen, "Catalog fixture plants");
    }

    @Then("Cedar has the submitted identity, price, category and stock fields")
    public void cedar() {
        fields(data, Map.of("id",11, "name","Cedar", "categoryId",4, "categoryName","Vines",
                "parentCategoryName","Indoor", "categoryPath","Indoor > Vines"));
        checkEqual(3.25, data.required("price").doubleValue(), "Cedar price");
        stock(data, 4);
    }

    @Then("the public hierarchy matches the fixture in order")
    public void hierarchy() {
        checkEqual(2, data.size(), "Number of main categories");
        fields(data.get(0), Map.of("id",2, "name","Indoor"));
        fields(data.get(1), Map.of("id",1, "name","Outdoor"));
        JsonNode indoor = data.get(0).required("subCategories");
        JsonNode outdoor = data.get(1).required("subCategories");
        checkEqual(2, indoor.size(), "Number of indoor subcategories");
        checkEqual(1, outdoor.size(), "Number of outdoor subcategories");
        fields(indoor.get(0), Map.of("id",5, "name","Ferns"));
        fields(indoor.get(1), Map.of("id",4, "name","Vines"));
        fields(outdoor.get(0), Map.of("id",3, "name","Herbs"));
    }

    @Then("the main options have the submitted identities and parents")
    public void mainOptions() {
        checkEqual(2, data.size(), "Number of main category options");
        fields(data.get(0), Map.of("id",2, "name","Indoor"));
        fields(data.get(1), Map.of("id",1, "name","Outdoor"));
        for (JsonNode row : data) {
            checkCondition(row.required("parentId").isNull(), "Main category parentId must be null");
            checkCondition(row.required("parentName").isNull(), "Main category parentName must be null");
        }
    }

    @Then("the sub options have the submitted identities and parents")
    public void subOptions() {
        checkEqual(3, data.size(), "Number of subcategory options");
        fields(data.get(0), Map.of("id",5, "name","Ferns", "parentId",2, "parentName","Indoor"));
        fields(data.get(1), Map.of("id",4, "name","Vines", "parentId",2, "parentName","Indoor"));
        fields(data.get(2), Map.of("id",3, "name","Herbs", "parentId",1, "parentName","Outdoor"));
    }

    @Then("the public catalog returns an empty successful page")
    public void emptyPage() throws IOException {
        JsonNode body = JSON.readTree(response.asByteArray());
        String observed = "HTTP " + response.statusCode() + ", success=" + body.get("success")
                + ", message=" + body.path("message").asText();
        checkEqual(200, response.statusCode(), observed);
        checkEqual(JSON.valueToTree(true), body.get("success"), "Response success flag");
        JsonNode items = body.required("data").required("content");
        checkCondition(items.isArray() && items.isEmpty(), "Expected an empty content array");
    }

    @When("the client submits a zero quantity for Cedar")
    public void zeroQuantity() { response = api.submitZeroQuantity(); }

    @Then("the API rejects the quantity with {string}")
    public void invalidQuantity(String expected) throws IOException {
        JsonNode body = JSON.readTree(response.asByteArray());
        checkEqual(400, response.statusCode(), "HTTP status");
        checkEqual(JSON.valueToTree(false), body.get("success"), "Response success flag");
        checkEqual(expected, body.path("errors").path("quantity").asText(), body.toString());
    }
}
