package com.pyqlens.pages.admin.components;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AdminKpiSummaryComponent {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\b(\\d[\\d,]*)\\b");
    private final Page page;

    public AdminKpiSummaryComponent(Page page) {
        this.page = page;
    }

    public int getPublishedQuestionsCount() {
        return parseCardNumber("Published questions");
    }

    public int getDraftsCount() {
        return parseCardNumber("Drafts");
    }

    public int getPapersCount() {
        return parseCardNumber("Papers");
    }

    public int getVisitsLast7DaysCount() {
        return parseCardNumber("Visits, last 7 days");
    }

    private int parseCardNumber(String label) {
        Locator card = page.locator("div, section, article")
                .filter(new Locator.FilterOptions().setHasText(label))
                .last();
        String text = card.innerText();
        Matcher matcher = NUMBER_PATTERN.matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1).replace(",", ""));
        }
        throw new AssertionError("Could not parse numeric metric for '" + label + "' from: " + text);
    }
}