package com.pyqlens.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.pyqlens.config.ConfigManager;
import io.qameta.allure.Step;

import java.util.List;

public class TopicsPage extends BasePage {

    private final Locator pageHeading;
    private final Locator topicLinks;
    private final Locator filterInput;

    public TopicsPage(Page page) {
        super(page);
        this.pageHeading = page.getByRole(AriaRole.HEADING).first();
        this.topicLinks = page.locator("main a[href*='/topics/'], main [data-testid*='topic']");
        this.filterInput = page.locator("main input[type='search'], main input[placeholder*='Filter' i], main input[placeholder*='Search' i]").first();
    }

    @Step("Open Topics page")
    public TopicsPage open() {
        page.navigate(ConfigManager.getBaseUrl() + "/topics");
        return this;
    }

    public boolean isLoaded() {
        return page.url().contains("/topics") && pageHeading.isVisible();
    }

    public List<String> getTopicTitles() {
        return topicLinks.allInnerTexts()
                .stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
    }

    @Step("Filter topics with query: {query}")
    public void filterTopics(String query) {
        filterInput.fill(query);
    }

    @Step("Select topic: {topicName}")
    public void openTopic(String topicName) {
        page.locator("main").getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName(topicName)).first().click();
    }
}