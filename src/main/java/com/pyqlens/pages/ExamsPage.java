package com.pyqlens.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.pyqlens.config.ConfigManager;
import io.qameta.allure.Step;

import java.util.List;

public class ExamsPage extends BasePage {

    private final Locator pageHeading;
    private final Locator searchInput;
    private final Locator examCards;

    public ExamsPage(Page page) {
        super(page);
        this.pageHeading = page.getByRole(AriaRole.HEADING).first();
        this.searchInput = page.locator("input[type='search'], input[placeholder*='Search' i], input[placeholder*='exam' i]").first();
        this.examCards = page.locator("main a, main article, main [data-testid*='exam']");
    }

    @Step("Open Exams page")
    public ExamsPage open() {
        page.navigate(ConfigManager.getBaseUrl() + "/exams");
        return this;
    }

    public boolean isLoaded() {
        return page.url().contains("/exams") && pageHeading.isVisible();
    }

    public String getHeadingText() {
        return pageHeading.innerText().trim();
    }

    @Step("Filter exams by query: {query}")
    public void filterExams(String query) {
        searchInput.fill(query);
    }

    public List<String> getVisibleExamNames() {
        return examCards.allInnerTexts()
                .stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
    }

    @Step("Open exam: {examName}")
    public void openExam(String examName) {
        page.locator("main").getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName(examName)).first().click();
    }
}