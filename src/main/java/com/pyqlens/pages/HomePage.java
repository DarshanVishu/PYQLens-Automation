package com.pyqlens.pages;

import com.deque.html.axecore.playwright.AxeBuilder;
import com.deque.html.axecore.results.AxeResults;
import com.microsoft.playwright.Page;
import io.qameta.allure.Step;

import java.util.List;

public class HomePage extends BasePage {

    public HomePage(Page page) {
        super(page);
    }

    @Step("Navigate to route: {route}")
    public HomePage openRoute(String baseUrl, String route) {
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedRoute = (route == null || route.isBlank()) ? "/" : (route.startsWith("/") ? route : "/" + route);
        page.navigate(normalizedBase + normalizedRoute);
        return this;
    }

    @Step("Read landing page title")
    public String getLandingTitle() {
        return getPageTitle();
    }

    @Step("Run WCAG accessibility audit with tags: {tags}")
    public AxeResults runAccessibilityAudit(List<String> tags) {
        return new AxeBuilder(page)
                .withTags(tags)
                .analyze();
    }
}