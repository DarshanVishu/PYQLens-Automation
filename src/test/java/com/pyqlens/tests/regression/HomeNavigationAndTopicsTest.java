package com.pyqlens.tests.regression;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.pyqlens.annotations.AuthenticatedAs;
import com.pyqlens.auth.UserRole;
import com.pyqlens.base.BaseTest;
import com.pyqlens.config.ConfigManager;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.pages.HomePage;
import com.pyqlens.pages.TopicsPage;
import com.pyqlens.pages.components.TopNavBarComponent;
import org.testng.Assert;
import org.testng.annotations.Test;

public class HomeNavigationAndTopicsTest extends BaseTest {

    @Test(description = "Verify home page loads and top navigation bar is visible")
    @AuthenticatedAs(UserRole.GUEST)
    public void verifyHomeLoadsWithNavigation() {
        Page page = PlaywrightFactory.getPage();
        HomePage homePage = new HomePage(page).openRoute(ConfigManager.getBaseUrl(), "/");

        Assert.assertFalse(homePage.getLandingTitle().isBlank(), "Expected non-empty landing page title");
        TopNavBarComponent navBar = new TopNavBarComponent(page);
        Assert.assertTrue(navBar.isVisible(), "Expected top navigation bar to be visible on Home page");
    }

    @Test(description = "Verify /topics route loads and displays topic content")
    @AuthenticatedAs(UserRole.GUEST)
    public void verifyTopicsRouteLoads() {
        Page page = PlaywrightFactory.getPage();
        TopicsPage topicsPage = new TopicsPage(page).open();

        Assert.assertTrue(topicsPage.isLoaded(), "Expected Topics page to load at " + page.url());
        Locator mainContent = page.locator("main").first();
        Assert.assertTrue(mainContent.isVisible(), "Expected main content container on Topics page");
    }
}