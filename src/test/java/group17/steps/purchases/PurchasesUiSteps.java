package group17.steps.purchases;

import group17.config.Settings;
import group17.context.TestContext;
import group17.pages.purchases.BuyPlantPage;
import group17.pages.purchases.MyPurchasesPage;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public final class PurchasesUiSteps {
    private final TestContext context;
    private final PurchasesScenarioState state;

    public PurchasesUiSteps(TestContext context, PurchasesScenarioState state) {
        this.context = context;
        this.state = state;
    }

    private BuyPlantPage buyPage() {
        return new BuyPlantPage(context.driver());
    }

    private MyPurchasesPage purchasesPage() {
        return new MyPurchasesPage(context.driver());
    }

    @When("the buyer opens the Buy Plant page for {string}")
    public void openBuyPage(String plantName) {
        buyPage().openForPlant(state.plantId(plantName));
    }

    @When("the buyer changes the Buy Plant quantity to {string}")
    public void changeBuyQuantity(String quantity) {
        buyPage().setQuantity(quantity);
    }

    @When("the buyer clears the Buy Plant quantity and confirms purchase")
    public void clearQuantityAndConfirm() {
        BuyPlantPage page = buyPage();
        page.setQuantity("");
        page.confirmPurchase();
    }

    @When("the buyer enters quantity {string} and confirms purchase")
    public void enterQuantityAndConfirm(String quantity) {
        BuyPlantPage page = buyPage();
        page.setQuantity(quantity);
        page.confirmPurchase();
    }

    @When("the buyer enters quantity {string} and clicks Cancel on the Buy Plant page")
    public void enterQuantityAndCancel(String quantity) {
        BuyPlantPage page = buyPage();
        page.setQuantity(quantity);
        page.cancelPurchase();
    }

    @When("the guest opens the Buy Plant URL for {string} directly and signs in as the active Client")
    public void guestOpensBuyUrlAndSignsIn(String plantName) {
        BuyPlantPage page = buyPage();
        page.openDirectlyWithoutWaitingForCard(state.plantId(plantName));
        page.waitForRedirectToLoginAndSignIn(
                Settings.credential("Client", "USERNAME"),
                Settings.credential("Client", "PASSWORD"));
    }

    @Then("the Buy Plant page shows name {string}, unit price {string}, available stock {string}, and default quantity {string}")
    public void verifyBuyPageInitialState(String name, String unitPrice, String stock, String defaultQty) {
        BuyPlantPage page = buyPage();
        assertAll(
                () -> assertEquals(name, page.plantName(), "plant name"),
                () -> assertEquals(unitPrice, page.unitPrice(), "unit price"),
                () -> assertEquals(stock, page.availableStock(), "available stock"),
                () -> assertEquals(defaultQty, page.quantityValue(), "default quantity"));
    }

    @Then("the Buy Plant total price displays {string}")
    public void verifyBuyTotalPrice(String expectedTotal) {
        assertEquals(expectedTotal, buyPage().totalPrice(), "displayed total price");
    }

    @Then("the Buy Plant page shows out-of-stock message {string} with Confirm Purchase disabled")
    public void verifyOutOfStockDisabled(String expectedMessage) {
        BuyPlantPage page = buyPage();
        assertAll(
                () -> assertTrue(page.isOutOfStockMessageVisible(), "out-of-stock banner visible"),
                () -> assertEquals(expectedMessage, page.outOfStockMessage(), "out-of-stock text"),
                () -> assertFalse(page.isConfirmEnabled(), "Confirm Purchase should be disabled"));
    }

    @Then("the browser remains on the Buy Plant page for {string} with quantity error {string}")
    public void verifyBuyPageQuantityError(String plantName, String expectedError) {
        BuyPlantPage page = buyPage();
        String actualError = page.waitForQuantityError();
        assertAll(
                () -> assertEquals("/client/plants/" + state.plantId(plantName) + "/buy", page.path(), "current path"),
                () -> assertEquals(expectedError, actualError, "quantity validation error"));
    }

    @Then("the browser redirects to My Purchases with message {string} and lists {string} with quantity {string} and total {string}")
    public void verifyPurchaseRedirectAndRow(String expectedFlash, String plantName, String qty, String total) {
        MyPurchasesPage page = purchasesPage();
        page.waitUntilLoaded();
        String flash = page.flashMessage();
        MyPurchasesPage.PurchaseRow row = page.rowForPlant(plantName);
        assertAll(
                () -> assertEquals("/client/purchases", page.path(), "redirected path"),
                () -> assertEquals(expectedFlash, flash, "success flash message"),
                () -> assertEquals(qty, row.quantity(), "purchase row quantity"),
                () -> assertEquals(total, row.totalPrice(), "purchase row total"));
    }

    @Then("the browser opens the Plant Details page for {string}, no purchase is recorded, and stock stays {int}")
    public void verifyCancelledPurchase(String plantName, int expectedStock) {
        long plantId = state.plantId(plantName);
        BuyPlantPage page = buyPage();
        page.waitForPlantDetailsPath(plantId);

        long countAfter = state.client().listMyPurchases(Map.of("page", 1, "size", 1))
                .then().statusCode(200).extract().jsonPath().getLong("data.totalElements");
        Response buyInfo = state.client().getBuyInfo(plantId);
        buyInfo.then().statusCode(200);

        assertAll(
                () -> assertEquals("/client/plants/" + plantId, page.path(), "plant details path"),
                () -> assertEquals(state.purchaseCountBefore, countAfter, "no purchase recorded"),
                () -> assertEquals(expectedStock, buyInfo.jsonPath().getInt("data.availableStock"), "stock unchanged"));
    }

    @Then("the browser returns to the Buy Plant page for {string}")
    public void verifyReturnedToBuyPage(String plantName) {
        BuyPlantPage page = buyPage();
        assertAll(
                () -> assertEquals("/client/plants/" + state.plantId(plantName) + "/buy", page.path(), "returned path"),
                () -> assertEquals(plantName, page.plantName(), "returned plant name"));
    }
}
