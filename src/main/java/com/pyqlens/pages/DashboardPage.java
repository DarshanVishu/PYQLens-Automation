package com.pyqlens.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.qameta.allure.Step;

public class DashboardPage extends BasePage {

    // Update selectors once PYQLens DOM is deployed
    private final Locator mainHeading;
    private final Locator userMenuButton;

    public DashboardPage(Page page) {
        super(page);
        this.mainHeading = page.locator("main h1, h1").first();
        this.userMenuButton = page.locator("[data-testid='user-menu'], button[aria-label*='Account']");
    }

    @Step("Verify dashboard heading is visible")
    public boolean isLoaded() {
        return mainHeading.isVisible();
    }

    @Step("Read dashboard primary heading")
    public String getHeadingText() {
        return mainHeading.textContent();
    }

    public boolean isUserMenuVisible() {
        return userMenuButton.isVisible();
    }
}