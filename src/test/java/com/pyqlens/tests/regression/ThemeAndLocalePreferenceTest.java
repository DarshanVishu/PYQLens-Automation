package com.pyqlens.tests.regression;

import com.microsoft.playwright.Page;
import com.pyqlens.annotations.AuthenticatedAs;
import com.pyqlens.auth.UserRole;
import com.pyqlens.base.BaseTest;
import com.pyqlens.config.ConfigManager;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.pages.HomePage;
import org.testng.Assert;
import org.testng.annotations.Test;

public class ThemeAndLocalePreferenceTest extends BaseTest {

    @Test(description = "Verify document language and theme attributes survive reload")
    @AuthenticatedAs(UserRole.GUEST)
    public void verifyThemeAndLocalePersistAcrossReload() {
        Page page = PlaywrightFactory.getPage();
        new HomePage(page).openRoute(ConfigManager.getBaseUrl(), "/");

        String initialLang = (String) page.evaluate("() => document.documentElement.lang || ''");
        String initialTheme = (String) page.evaluate(
                "() => document.documentElement.getAttribute('data-theme') || document.documentElement.className || ''"
        );

        page.reload();

        String reloadedLang = (String) page.evaluate("() => document.documentElement.lang || ''");
        String reloadedTheme = (String) page.evaluate(
                "() => document.documentElement.getAttribute('data-theme') || document.documentElement.className || ''"
        );

        Assert.assertEquals(reloadedLang, initialLang, "Expected html lang attribute to persist after reload");
        Assert.assertEquals(reloadedTheme, initialTheme, "Expected theme attribute/class to persist after reload");
    }
}