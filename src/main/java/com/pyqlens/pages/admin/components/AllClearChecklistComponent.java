package com.pyqlens.pages.admin.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.List;

public class AllClearChecklistComponent {

    private final Locator container;

    public AllClearChecklistComponent(Page page) {
        this.container = page.locator("section, div")
                .filter(new Locator.FilterOptions().setHasText("All clear"))
                .last();
    }

    public boolean isDisplayed() {
        return container.isVisible();
    }

    public List<String> getClearItems() {
        return container.locator("span, div, button, a")
                .filter(new Locator.FilterOptions().setHasText("✓"))
                .allInnerTexts()
                .stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
    }
}