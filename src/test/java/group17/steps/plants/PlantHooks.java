package group17.steps.plants;

import io.cucumber.java.After;

public final class PlantHooks {

    private final PlantScenarioState state;

    public PlantHooks(PlantScenarioState state) {
        this.state = state;
    }

    @After(value = "@plants", order = 5)
    public void cleanUpPlantTestData() {
        if (state.adminApi == null) {
            return;
        }
        for (Long saleId : state.createdSaleIds) {
            state.adminApi.deleteSaleQuietly(saleId);
        }
        state.createdSaleIds.clear();

        for (Long plantId : state.createdPlantIds) {
            state.adminApi.deletePlantQuietly(plantId);
        }
        state.createdPlantIds.clear();

        for (int i = state.createdCategoryIds.size() - 1; i >= 0; i--) {
            state.adminApi.deleteCategoryQuietly(state.createdCategoryIds.get(i));
        }
        state.createdCategoryIds.clear();
    }
}
