package com.pyqlens.tests.regression;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.pyqlens.annotations.AuthenticatedAs;
import com.pyqlens.auth.UserRole;
import com.pyqlens.base.BaseTest;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.pages.admin.AdminHomePage;
import org.testng.Assert;
import org.testng.annotations.Test;

@AuthenticatedAs(UserRole.SUPER_ADMIN)
public class AdminNavigationAndQuickActionsTest extends BaseTest {

    @Test(description = "Verify Ctrl+K modal, + New menu, notifications dialog, and Student site handoff")
    public void verifyQuickActionsAndNavigation() {
        Page page = PlaywrightFactory.getPage();
        AdminHomePage adminHome = new AdminHomePage(page).open();

        adminHome.openSearchModalViaShortcut();
        Assert.assertTrue(page.getByRole(AriaRole.DIALOG).first().isVisible());
        page.keyboard().press("Escape");

        adminHome.openNewDropdown();
        Assert.assertTrue(page.getByRole(AriaRole.MENU).first().isVisible());
        page.keyboard().press("Escape");

        adminHome.clickApplyNotification();
        Assert.assertTrue(page.getByRole(AriaRole.DIALOG).first().isVisible());
        page.keyboard().press("Escape");

        Page studentTab = adminHome.openStudentSiteInNewTab();
        studentTab.waitForLoadState();
        Assert.assertFalse(studentTab.url().contains("/admin"));
        studentTab.close();
    }
}