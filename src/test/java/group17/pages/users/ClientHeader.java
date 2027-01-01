package group17.pages.users;

import group17.base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Header shown on every Client App page, plus the My Purchases table it links to. */
public final class ClientHeader extends BasePage {
    public ClientHeader(WebDriver driver) {
        super(driver);
    }

    public String username() {
        return visible("[data-testid=header-username]").getText();
    }

    public boolean myPurchasesShown() {
        return visible("[data-testid=header-my-purchases]").isDisplayed();
    }

    public boolean guestLinksShown() {
        return visible("[data-testid=header-login]").isDisplayed()
                && visible("[data-testid=header-register]").isDisplayed()
                && driver.findElements(By.cssSelector("[data-testid=header-username]")).isEmpty();
    }

    public void openMyPurchases() {
        visible("[data-testid=header-my-purchases]").click();
    }

    public boolean purchaseListed(long purchaseId) {
        return !driver.findElements(By.cssSelector("#purchases-body tr[data-id='" + purchaseId + "']")).isEmpty();
    }
}
