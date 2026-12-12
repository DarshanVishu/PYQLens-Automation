package com.pyqlens.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.pyqlens.config.ConfigManager;
import io.qameta.allure.Step;

public class QuestionDetailPage extends BasePage {

    private final Locator questionBody;
    private final Locator explanationSection;
    private final Locator bookmarkButton;

    public QuestionDetailPage(Page page) {
        super(page);
        this.questionBody = page.locator("main article, main").first();
        this.explanationSection = page.locator("section, div")
                .filter(new Locator.FilterOptions().setHasText("Explanation"))
                .first();
        this.bookmarkButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Bookmark")).first();
    }

    @Step("Open Question detail page for ID: {questionId}")
    public QuestionDetailPage openById(String questionId) {
        page.navigate(ConfigManager.getBaseUrl() + "/questions/" + questionId);
        return this;
    }

    public boolean isLoaded() {
        return page.url().contains("/questions/") && questionBody.isVisible();
    }

    public String getQuestionText() {
        return questionBody.innerText().trim();
    }

    @Step("Choose answer option: {optionText}")
    public void selectAnswerOption(String optionText) {
        questionBody.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(optionText)).first().click();
    }

    public boolean isExplanationVisible() {
        return explanationSection.isVisible();
    }

    public String getExplanationText() {
        return explanationSection.innerText().trim();
    }

    @Step("Toggle question bookmark")
    public void toggleBookmark() {
        bookmarkButton.click();
    }
}