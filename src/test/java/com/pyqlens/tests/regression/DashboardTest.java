package com.pyqlens.tests.regression;

import com.pyqlens.base.BaseTest;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.pages.DashboardPage;
import io.qameta.allure.Description;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.Assert;
import org.testng.annotations.Test;

public class DashboardTest extends BaseTest {

    @Test(groups = {"regression", "dashboard"}, enabled = false)
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify authenticated PYQLens dashboard renders primary heading and user menu")
    public void verifyDashboardShell() {
        DashboardPage dashboardPage = new DashboardPage(PlaywrightFactory.getPage());
        Assert.assertTrue(dashboardPage.isLoaded(), "Dashboard primary heading should be visible");
        Assert.assertFalse(dashboardPage.getHeadingText().isBlank(), "Dashboard heading should not be blank");
    }
}