package group17.steps.sales;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Test data and stock steps, shared by the Sales API and UI scenarios. */
public final class SalesDataSteps {
    private static final long MISSING_ID = 999_999_999L;
    private final SalesContext context;

    public SalesDataSteps(SalesContext context) { this.context = context; }

    @Given("a plant priced {bigdecimal} with {int} in stock")
    public void plant(BigDecimal price, int stock) {
        create("Sale Plant", price, stock);
    }

    @Given("these plants exist:")
    public void plants(DataTable table) {
        table.asMaps().forEach(row -> create(row.get("name"), new BigDecimal(row.get("price")), Integer.parseInt(row.get("stock"))));
    }

    @Given("the Admin sells {int} of the plant {int} times")
    public void sellTimes(int quantity, int times) {
        for (int i = 0; i < times; i++) {
            context.sell("Admin", quantity);
            if (context.saleId == null) throw new IllegalStateException("Sale refused: " + context.response.asString());
        }
    }

    @Given("the Client buys {int} of the plant")
    public void buy(int quantity) {
        context.purchaseId = context.purchases().buy(context.plantId, quantity);
        context.saleId = context.purchaseId;
    }

    @Given("the Admin changes the price of the plant to {bigdecimal}")
    public void changePrice(BigDecimal price) {
        context.setup().changePrice(context.plantId, price);
        context.unitPrice = price;
    }

    @Given("a plant that does not exist")
    public void missingPlant() { context.plantId = MISSING_ID; }

    @Given("a sale that does not exist")
    public void missingSale() { context.saleId = MISSING_ID; }

    @Then("the plant has {int} left in stock")
    public void stock(int expected) {
        assertEquals(expected, context.setup().stockOf(context.plantId), "Stock of " + context.plantName);
    }

    @Then("no sale is recorded for the plant")
    public void noSale() {
        assertEquals(List.of(), context.admin().saleIds(context.plantId, context.plantName),
                "Sale IDs of " + context.plantName);
    }

    private void create(String name, BigDecimal price, int stock) {
        context.plantName = name + " " + context.suffix;
        context.unitPrice = price;
        context.plantId = context.setup().createPlant(context.plantName, subCategory(), price, stock);
        context.createdPlants.put(context.plantId, context.plantName);
    }

    // Plants must belong to a sub-category. Category names allow only 10 characters.
    private long subCategory() {
        if (context.createdCategories.isEmpty()) {
            long main = context.setup().createMainCategory("M" + context.suffix);
            context.createdCategories.push(main);
            context.createdCategories.push(context.setup().createSubCategory("S" + context.suffix, main));
        }
        return context.createdCategories.peek();
    }
}
