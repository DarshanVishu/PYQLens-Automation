package com.pyqlens.pages.admin.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AdminActionQueueComponent {

    private static final Pattern TODO_COUNT_PATTERN = Pattern.compile("(\\d+)\\s+things need your attention");
    private final Page page;

    public AdminActionQueueComponent(Page page) {
        this.page = page;
    }

    public int getTodoAttentionCount() {
        String text = page.getByText("things need your attention").first().innerText();
        Matcher matcher = TODO_COUNT_PATTERN.matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        throw new AssertionError("Unable to parse To-do count from: " + text);
    }

    public void clickReviewForPaper(String paperName) {
        page.locator("div, li, tr")
                .filter(new Locator.FilterOptions().setHasText(paperName))
                .getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Review"))
                .first()
                .click();
    }

    public void clickOpenPapers() {
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Open papers")).first().click();
    }

    public void clickOpenTopicsAndConcepts() {
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Open topics & concepts")).first().click();
    }

    public void clickCheckLinksNow() {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Check the links now")).first().click();
    }

    public void clickOpenStudyMaterial() {
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Open study material")).first().click();
    }

    public void clickOpenAnalytics() {
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Open analytics")).first().click();
    }

    public List<String> getGoneStalePaperLinks() {
        Locator section = page.locator("section, div")
                .filter(new Locator.FilterOptions().setHasText("Papers without their answer key"))
                .last();
        return section.locator("a").allInnerTexts()
                .stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }
}