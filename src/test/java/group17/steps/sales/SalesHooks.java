package group17.steps.sales;

import io.cucumber.java.After;

public final class SalesHooks {
    private final SalesContext context;

    public SalesHooks(SalesContext context) { this.context = context; }

    // The app refuses to delete a plant with sales or a category with plants, so the order matters.
    @After(value = "@sales", order = 10)
    public void deleteTestData() {
        context.createdPlants.forEach((plantId, plantName) -> {
            context.admin().saleIds(plantId, plantName).forEach(context.admin()::delete);
            context.setup().deletePlant(plantId);
        });
        while (!context.createdCategories.isEmpty()) {
            context.setup().deleteCategory(context.createdCategories.pop());
        }
    }
}
