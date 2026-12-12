package com.pyqlens.pages.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.pyqlens.pages.BasePage;

public class TopNavBarComponent extends BasePage {

    private final Locator navContainer;

    public TopNavBarComponent(Page page) {
        super(page);
        this.navContainer = page.locator("header, nav").first();
    }

    public boolean isVisible() {
        return navContainer.isVisible();
    }
}