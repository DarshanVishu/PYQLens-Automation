package com.pyqlens.pages.admin.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class AdminTopBarComponent {

    private final Page page;
    private final Locator brandLink;
    private final Locator searchBoxTrigger;
    private final Locator newMenuButton;
    private final Locator studentSiteLink;
    private final Locator themeToggleButton;
    private final Locator roleBadge;
    private final Locator drawerToggleButton;

    public AdminTopBarComponent(Page page) {
        this.page = page;
        this.brandLink = page.locator("header a", new Page.LocatorOptions().setHasText("ADMIN CONSOLE")).first();
        this.searchBoxTrigger = page.locator("header").getByText("Search or jump to").first();
        this.newMenuButton = page.locator("header").getByRole(
                AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("New")).first();
        this.studentSiteLink = page.locator("header a", new Page.LocatorOptions().setHasText("Student site")).first();
        this.themeToggleButton = page.locator("header button[aria-label*='theme' i], header button[title*='theme' i]").first();
        this.roleBadge = page.locator("header").getByText("SUPER ADMIN").first();
        this.drawerToggleButton = page.locator("header button[aria-label*='menu' i], header button[aria-label*='drawer' i]").first();
    }

    public boolean isLoaded() {
        return brandLink.isVisible() && roleBadge.isVisible();
    }

    public void clickBrandLink() {
        brandLink.click();
    }

    public void openSearchModalViaShortcut() {
        page.keyboard().press("Control+k");
    }

    public void clickSearchTrigger() {
        searchBoxTrigger.click();
    }

    public void openNewDropdown() {
        newMenuButton.click();
    }

    public Page openStudentSiteInNewTab() {
        return page.waitForPopup(studentSiteLink::click);
    }

    public void toggleTheme() {
        themeToggleButton.click();
    }

    public void openRoleMenu() {
        roleBadge.click();
    }

    public void toggleDrawer() {
        drawerToggleButton.click();
    }
}