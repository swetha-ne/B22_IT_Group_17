package group17.steps.plants;

import group17.api.plants.PlantApiClient;
import io.restassured.response.Response;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-scenario state for the plants module, injected automatically by PicoContainer.
 */
public final class PlantScenarioState {
    public PlantApiClient adminApi;
    public PlantApiClient clientApi;
    public Response lastResponse;

    public Long mainCategoryId;
    public String mainCategoryName;
    public Long subCategoryId1;
    public String subCategoryName1;
    public Long subCategoryId2;
    public String subCategoryName2;

    public Long currentPlantId;
    public String currentPlantName;
    public String secondPlantName;
    public String thirdPlantName;
    public int totalPlantsBeforeUiCheck;

    public final List<Long> createdSaleIds = new ArrayList<>();
    public final List<Long> createdPlantIds = new ArrayList<>();
    public final List<Long> createdCategoryIds = new ArrayList<>();

    public PlantApiClient adminApi() {
        if (adminApi == null) {
            adminApi = new PlantApiClient("Admin");
        }
        return adminApi;
    }

    public PlantApiClient clientApi() {
        if (clientApi == null) {
            clientApi = new PlantApiClient("Client");
        }
        return clientApi;
    }
}
