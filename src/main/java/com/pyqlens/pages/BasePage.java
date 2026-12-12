package com.pyqlens.pages;

import com.deque.html.axecore.playwright.AxeBuilder;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.pyqlens.factory.PlaywrightFactory;

import java.util.Arrays;
import java.util.List;

public abstract class BasePage {
    protected final Page page;

    protected BasePage(Page page) {
        this.page = PlaywrightFactory.getPage();
    }

    protected Locator byTestId(String testId) {
        return page.getByTestId(testId);
    }

    public String getCurrentUrl() {
        return page.url();
    }

    public String getPageTitle() {
        return page.title();
    }

    public Object runWcag21AaAudit() {
        List<String> tags = Arrays.asList("wcag2a", "wcag2aa", "wcag21a", "wcag21aa");
        return new AxeBuilder(page)
                .withTags(tags)
                .analyze();
    }
}