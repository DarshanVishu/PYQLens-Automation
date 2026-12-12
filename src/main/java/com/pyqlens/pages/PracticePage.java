package com.pyqlens.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.pyqlens.config.ConfigManager;
import io.qameta.allure.Step;

import java.util.List;

public class PracticePage extends BasePage {

    private final Locator pageHeading;
    private final Locator questionCards;
    private final Locator nextButton;
    private final Locator previousButton;

    public PracticePage(Page page) {
        super(page);
        this.pageHeading = page.getByRole(AriaRole.HEADING).first();
        this.questionCards = page.locator("main article, main [data-testid*='question']");
        this.nextButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Next")).first();
        this.previousButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Previous")).first();
    }

    @Step("Open Practice page")
    public PracticePage open() {
        page.navigate(ConfigManager.getBaseUrl() + "/practice");
        return this;
    }

    public boolean isLoaded() {
        return page.url().contains("/practice") && pageHeading.isVisible();
    }

    public int getDisplayedQuestionCount() {
        return questionCards.count();
    }

    public List<String> getQuestionSnippets() {
        return questionCards.allInnerTexts()
                .stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    @Step("Select option: {optionLabel}")
    public void selectOption(String optionLabel) {
        page.locator("main").getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(optionLabel)).first().click();
    }

    @Step("Go to next practice question")
    public void clickNext() {
        nextButton.click();
    }

    @Step("Go to previous practice question")
    public void clickPrevious() {
        previousButton.click();
    }
}