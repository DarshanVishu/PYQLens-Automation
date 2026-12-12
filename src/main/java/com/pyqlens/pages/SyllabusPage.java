package com.pyqlens.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.pyqlens.config.ConfigManager;
import io.qameta.allure.Step;

import java.util.List;

public class SyllabusPage extends BasePage {

    private final Locator pageHeading;
    private final Locator syllabusSections;

    public SyllabusPage(Page page) {
        super(page);
        this.pageHeading = page.getByRole(AriaRole.HEADING).first();
        this.syllabusSections = page.locator("main section, main details, main [data-testid*='syllabus']");
    }

    @Step("Open Syllabus page")
    public SyllabusPage open() {
        page.navigate(ConfigManager.getBaseUrl() + "/syllabus");
        return this;
    }

    public boolean isLoaded() {
        return page.url().contains("/syllabus") && pageHeading.isVisible();
    }

    public String getHeadingText() {
        return pageHeading.innerText().trim();
    }

    public List<String> getSectionHeadings() {
        return syllabusSections.locator("h2, h3, summary, button")
                .allInnerTexts()
                .stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
    }

    @Step("Expand syllabus section: {sectionName}")
    public void expandSection(String sectionName) {
        page.locator("main").getByText(sectionName).first().click();
    }
}