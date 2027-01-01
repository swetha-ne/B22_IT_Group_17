package group17.steps.categories;

import group17.context.TestContext;
import group17.pages.categories.AdminCategoriesPage;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.support.Color;

import java.util.List;

import static group17.pages.categories.AdminCategoriesPage.ADD;
import static group17.pages.categories.AdminCategoriesPage.LIST;
import static org.junit.jupiter.api.Assertions.*;

public final class CategoryUiSteps {
    private final TestContext context;
    private final CategoryScenarioState state;
    private AdminCategoriesPage page;

    public CategoryUiSteps(TestContext context, CategoryScenarioState state) {
        this.context = context;
        this.state = state;
    }

    @When("the Admin opens the category list")
    public void openList() {
        page().openList();
    }

    @When("the Admin opens category list page {int}")
    public void goToPage(int pageNumber) {
        page().selectPage(pageNumber);
    }

    @When("the Admin searches the category list for {string}")
    public void search(String query) {
        page().search(query);
    }

    @When("the Admin filters the category table by parent {string}")
    public void selectParent(String parent) {
        page().filterByParent(state.id(parent));
    }

    @When("the Admin sorts the category list by parent descending")
    public void sortParentDescending() {
        page().sortParentDescending();
        assertEquals("descending", page().parentSortDirection());
    }

    @When("the Admin resets the category filters")
    public void reset() {
        page().resetFilters();
    }

    @When("the Admin clicks Add Category")
    public void clickAdd() {
        page().clickAdd();
    }

    @When("the Admin opens the new category form directly")
    public void openAdd() {
        page().openAddForm();
    }

    @When("the Admin clicks Edit for category {string}")
    public void clickEdit(String original) {
        page().clickEdit(state.id(original));
    }

    @When("the Admin opens the edit form directly for category {string}")
    public void openEdit(String original) {
        page().openEditForm(state.id(original));
    }

    @When("the Admin enters category name {string}")
    public void setName(String name) {
        page().changeName(name);
    }

    @When("the Admin chooses {string} in the category form")
    public void selectFormParent(String parent) {
        page().chooseFormParent(state.id(parent));
    }

    @When("the Admin saves the category form")
    public void save() {
        if (ADD.equals(page().path())) {
            String name = page().formName().trim();
            Long parent = page().formParentId();
            if (name.length() >= 3 && name.length() <= 10 && state.api().exactIds(name, parent).isEmpty()) {
                state.possibleUiCreations.add(new CategoryScenarioState.CategoryKey(name, parent));
            }
        }
        page().saveForm();
    }

    @When("the Admin cancels the category form")
    public void cancel() {
        page().cancelForm();
    }

    @When("the Admin clicks Delete for category {string}")
    public void clickDelete(String name) {
        page().clickDelete(state.id(name));
    }

    @When("the Admin cancels the category deletion")
    public void cancelDelete() {
        page().cancelDelete();
    }

    @When("the Admin confirms the category deletion")
    public void confirmDelete() {
        page().confirmDelete();
    }

    @Then("the category table shows exactly {string} in order")
    public void rows(String expected) {
        assertEquals(CategoryDataSteps.names(expected), page().rowNames());
    }

    @Then("the category table shows {string} as the parent of {string}")
    public void checkParent(String parent, String name) {
        assertEquals(parent, page().parentInRow(name));
    }

    @Then("the category table shows {string} as a main category")
    public void checkMain(String name) {
        assertEquals("—", page().parentInRow(name));
    }

    @Then("the category list shows {string} and contains no category rows")
    public void checkEmpty(String message) {
        assertEquals(message, page().emptyMessage());
        assertEquals(List.of(), page().rowNames());
    }

    @Then("the category form is open for a new category")
    public void newCategoryFormIsOpen() {
        assertEquals(ADD, page().path());
        assertNull(page().formParentId(), "A new category should default to the main level");
    }

    @Then("the category list is displayed")
    public void listDisplayed() {
        page().awaitList();
        assertEquals(LIST, page().path());
    }

    @Then("the category list displays a success message {string}")
    public void successAlert(String expected) {
        checkAlert("success", expected);
    }

    @Then("the category list displays an error message {string}")
    public void errorAlert(String expected) {
        checkAlert("danger", expected);
    }

    @Then("the new category form shows a red name error {string}")
    public void nameError(String expected) {
        var error = page().nameError();
        assertEquals(ADD, page().path());
        assertEquals(expected, error.getText());
        var color = Color.fromString(error.getCssValue("color")).getColor();
        assertTrue(color.getRed() > color.getGreen() && color.getRed() > color.getBlue(),
                "Expected a red validation message, saw " + color);
    }

    @Then("the edit form for category {string} prefills its name")
    public void checkEdit(String name) {
        assertEquals(page().editPath(state.id(name)), page().path());
        assertEquals(name, page().formName());
    }

    @Then("the category row for {string} now shows {string}")
    public void rowRetainsId(String original, String expected) {
        assertEquals(expected, page().nameInRow(state.id(original)));
    }

    @Then("the category delete dialog names {string}")
    public void dialogNames(String name) {
        assertTrue(page().deletePrompt().contains("\"" + name + "\""), page()::deletePrompt);
    }

    @Then("the category deletion dialog closes")
    public void dialogClosed() {
        page().awaitDialogClosed();
    }

    @Then("the category row for {string} is gone")
    public void removed(String name) {
        assertFalse(page().hasRow(state.id(name)));
    }

    @Then("the category search field is empty and the URL has no search parameter")
    public void resetClearedInputs() {
        assertAll(
                () -> assertEquals("", page().searchValue(), "Search field should be cleared"),
                () -> assertFalse(page().urlHasSearchQuery(), "Search parameter should be removed"));
    }

    @Then("the category parent filter offers {string}")
    public void parentOffered(String name) {
        var options = page().parentOptions();
        assertTrue(options.contains(name), () -> "Parent choices: " + options);
    }

    @Then("the category parent filter omits {string} and still offers {string}")
    public void parentRemoved(String deleted, String remaining) {
        var options = page().parentOptions();
        assertAll(
                () -> assertFalse(options.contains(deleted), () -> "Parent choices: " + options),
                () -> assertTrue(options.contains(remaining), () -> "Parent choices: " + options));
    }

    private void checkAlert(String type, String expected) {
        page().awaitList();
        assertEquals(LIST, page().path());
        assertEquals(expected, page().alert(type));
    }

    private AdminCategoriesPage page() {
        if (page == null) {
            page = new AdminCategoriesPage(context.driver());
        }
        return page;
    }
}
