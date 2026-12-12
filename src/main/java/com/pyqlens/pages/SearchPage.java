package com.pyqlens.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.pyqlens.config.ConfigManager;
import io.qameta.allure.Step;

import java.util.List;

public class SearchPage extends BasePage {

    private final Locator searchInput;
    private final Locator resultItems;

    public SearchPage(Page page) {
        super(page);
        this.searchInput = page.locator("main input[type='search'], main input[type='text'], input[placeholder*='Search' i]").first();
        this.resultItems = page.locator("main article, main a[href*='/questions/'], main [data-testid*='search-result']");
    }

    @Step("Open Search page")
    public SearchPage open() {
        page.navigate(ConfigManager.getBaseUrl() + "/search");
        return this;
    }

    @Step("Search for term: {query}")
    public SearchPage search(String query) {
        searchInput.fill(query);
        searchInput.press("Enter");
        return this;
    }

    public boolean isLoaded() {
        return page.url().contains("/search") && searchInput.isVisible();
    }

    public int getResultCount() {
        return resultItems.count();
    }

    public List<String> getResultTitles() {
        return resultItems.allInnerTexts()
                .stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    @Step("Open search result at index: {index}")
    public void openResultAt(int index) {
        resultItems.nth(index).click();
    }
}