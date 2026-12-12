package com.pyqlens.pages.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.pyqlens.pages.BasePage;

public class QuestionOfTheDayCardComponent extends BasePage {

    private final Locator cardRoot;

    public QuestionOfTheDayCardComponent(Page page) {
        super(page);
        this.cardRoot = page.locator("section, article, div")
                .filter(new Locator.FilterOptions().setHasText("Question of the Day"))
                .first();
    }

    public boolean isVisible() {
        return cardRoot.isVisible();
    }

    public String getQuestionText() {
        return cardRoot.innerText();
    }
}