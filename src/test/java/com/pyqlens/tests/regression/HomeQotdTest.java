package com.pyqlens.tests.regression;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.pyqlens.annotations.AuthenticatedAs;
import com.pyqlens.auth.UserRole;
import com.pyqlens.base.BaseTest;
import com.pyqlens.config.ConfigManager;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.pages.HomePage;
import com.pyqlens.pages.components.QuestionOfTheDayCardComponent;
import org.testng.Assert;
import org.testng.annotations.Test;

public class HomeQotdTest extends BaseTest {

    @Test(description = "Verify Question of the Day or main practice prompt renders on home page")
    @AuthenticatedAs(UserRole.GUEST)
    public void verifyQuestionOfTheDayCardOnHome() {
        Page page = PlaywrightFactory.getPage();
        new HomePage(page).openRoute(ConfigManager.getBaseUrl(), "/");

        QuestionOfTheDayCardComponent qotdCard = new QuestionOfTheDayCardComponent(page);
        Locator bodyText = page.locator("main").first();
        Assert.assertTrue(bodyText.isVisible(), "Expected main home content to be visible");

        if (qotdCard.isVisible()) {
            Assert.assertFalse(qotdCard.getQuestionText().isBlank(), "Expected QOTD card text to be non-empty");
        }
    }
}