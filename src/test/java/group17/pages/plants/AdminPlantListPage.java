package group17.pages.plants;

import group17.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.List;

import static org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable;
import static org.openqa.selenium.support.ui.ExpectedConditions.invisibilityOfElementLocated;
import static org.openqa.selenium.support.ui.ExpectedConditions.urlContains;
import static org.openqa.selenium.support.ui.ExpectedConditions.visibilityOfElementLocated;

public final class AdminPlantListPage extends BasePage {

    private static final By TABLE_HEADERS = By.cssSelector("table thead th");
    private static final By TABLE_ROWS = By.cssSelector("table tbody tr");
    private static final By SEARCH_INPUT = By.cssSelector(
            "input[placeholder*='Plant name'], input[name='search'], input[type='search'], input[type='text']"
    );
    private static final By SEARCH_BUTTON = By.xpath("//button[contains(normalize-space(), 'Search')]");
    private static final By SUMMARY_LINE = By.xpath("//*[starts-with(normalize-space(), 'Showing ')]");
    private static final By DIALOG_CANCEL_BUTTON = By.xpath(
            "//div[@role='dialog' or contains(@class,'modal')]//button[normalize-space()='Cancel']"
    );
    private static final By DIALOG_DELETE_BUTTON = By.xpath(
            "//div[@role='dialog' or contains(@class,'modal')]//button[normalize-space()='Delete']"
    );

    public AdminPlantListPage(WebDriver driver) {
        super(driver);
    }

    public void openList() {
        open("/admin/plants");
        visible("table");
        wait.until(d -> !d.findElements(TABLE_ROWS).isEmpty()
                || !d.findElements(By.xpath("//*[contains(normalize-space(), 'No plants found')]")).isEmpty());
    }

    public List<String> getColumnHeaders() {
        List<String> headers = new ArrayList<>();
        for (WebElement th : driver.findElements(TABLE_HEADERS)) {
            String text = th.getText().replaceAll("[↑↓⇅↕]", "").trim();
            if (!text.isEmpty()) {
                headers.add(text);
            }
        }
        return headers;
    }

    public List<String> getVisiblePlantNames() {
        List<String> names = new ArrayList<>();
        for (WebElement row : driver.findElements(TABLE_ROWS)) {
            List<WebElement> cells = row.findElements(By.tagName("td"));
            if (cells.size() >= 4) {
                names.add(cells.get(0).getText().trim());
            }
        }
        return names;
    }

    public int getPlantRowCount() {
        return getVisiblePlantNames().size();
    }

    public void goToPage(int pageNumber) {
        String previousSummary = getSummaryText();
        By pageButton = By.xpath(
                "//button[normalize-space()='" + pageNumber + "'] | //a[normalize-space()='" + pageNumber + "']"
        );
        WebElement btn = wait.until(visibilityOfElementLocated(pageButton));
        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript("arguments[0].scrollIntoView({block: 'center'});", btn);
        js.executeScript("arguments[0].click();", btn);
        wait.until(d -> d.getCurrentUrl().contains("page=" + pageNumber)
                || !getSummaryText().equals(previousSummary));
        wait.until(d -> !d.findElements(TABLE_ROWS).isEmpty()
                || !d.findElements(By.xpath("//*[contains(normalize-space(), 'No plants found')]")).isEmpty()
                || !getSummaryText().equals(previousSummary));
    }

    public String getSummaryText() {
        List<WebElement> els = driver.findElements(SUMMARY_LINE);
        return els.isEmpty() ? "" : els.get(els.size() - 1).getText().trim();
    }

    public void searchByName(String keyword) {
        WebElement input = wait.until(visibilityOfElementLocated(SEARCH_INPUT));
        input.clear();
        input.sendKeys(keyword);
        wait.until(elementToBeClickable(SEARCH_BUTTON)).click();
        wait.until(d -> isPlantRowVisible(keyword)
                || !d.findElements(By.xpath("//*[contains(normalize-space(), 'No plants found')]")).isEmpty()
                || d.getCurrentUrl().contains("search="));
        wait.until(d -> !d.findElements(TABLE_ROWS).isEmpty()
                || !d.findElements(By.xpath("//*[contains(normalize-space(), 'No plants found')]")).isEmpty());
    }

    public boolean isPlantRowVisible(String plantName) {
        return !driver.findElements(rowByPlantName(plantName)).isEmpty();
    }

    public String getRowPriceText(String plantName) {
        return wait.until(visibilityOfElementLocated(rowByPlantName(plantName)))
                .findElement(By.xpath("./td[3]")).getText().trim();
    }

    public String getRowQuantityText(String plantName) {
        return wait.until(visibilityOfElementLocated(rowByPlantName(plantName)))
                .findElement(By.xpath("./td[4]")).getText().trim();
    }

    public boolean hasEditAndDeleteButtons(String plantName) {
        WebElement row = wait.until(visibilityOfElementLocated(rowByPlantName(plantName)));
        boolean hasEdit = !row.findElements(By.xpath(".//*[self::a or self::button][contains(normalize-space(),'Edit')]")).isEmpty();
        boolean hasDelete = !row.findElements(By.xpath(".//button[contains(normalize-space(),'Delete')]")).isEmpty();
        return hasEdit && hasDelete;
    }

    public boolean hasLowStockBadge(String plantName) {
        WebElement row = wait.until(visibilityOfElementLocated(rowByPlantName(plantName)));
        return !row.findElements(By.xpath(".//*[normalize-space()='Low']")).isEmpty();
    }

    public void clickEditForPlant(String plantName) {
        WebElement row = wait.until(visibilityOfElementLocated(rowByPlantName(plantName)));
        WebElement editBtn = row.findElement(By.xpath(".//*[self::a or self::button][contains(normalize-space(),'Edit')]"));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", editBtn);
        editBtn.click();
        wait.until(urlContains("/admin/plants/edit/"));
    }

    public void clickDeleteForPlant(String plantName) {
        WebElement row = wait.until(visibilityOfElementLocated(rowByPlantName(plantName)));
        WebElement delBtn = row.findElement(By.xpath(".//button[contains(normalize-space(),'Delete')]"));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", delBtn);
        delBtn.click();
        wait.until(visibilityOfElementLocated(DIALOG_CANCEL_BUTTON));
    }

    public void cancelDeleteDialog() {
        wait.until(elementToBeClickable(DIALOG_CANCEL_BUTTON)).click();
        wait.until(invisibilityOfElementLocated(DIALOG_CANCEL_BUTTON));
    }

    public void confirmDeleteDialog() {
        wait.until(elementToBeClickable(DIALOG_DELETE_BUTTON)).click();
        wait.until(invisibilityOfElementLocated(DIALOG_DELETE_BUTTON));
    }

    public String getPageBodyText() {
        return visible("body").getText();
    }

    public void waitForTextOnPage(String expectedText) {
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains(expectedText));
    }

    private By rowByPlantName(String plantName) {
        return By.xpath("//table//tbody//tr[td[1][contains(normalize-space(), '" + plantName + "')]]");
    }
}
