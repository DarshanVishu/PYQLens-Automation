package com.pyqlens.tests.a11y;

import com.deque.html.axecore.playwright.AxeBuilder;
import com.deque.html.axecore.results.AxeResults;
import com.deque.html.axecore.results.Rule;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.pyqlens.annotations.AuthenticatedAs;
import com.pyqlens.auth.UserRole;
import com.pyqlens.base.BaseTest;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.pages.admin.AdminHomePage;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;
import java.util.stream.Collectors;

@AuthenticatedAs(UserRole.SUPER_ADMIN)
public class AdminAccessibilityAuditTest extends BaseTest {

    @Test(description = "Run axe-core WCAG 2.0/2.1 AA audit on /admin")
    public void auditAdminHomeAccessibility() {
        Page page = PlaywrightFactory.getPage();
        new AdminHomePage(page).open();
        page.waitForLoadState(LoadState.NETWORKIDLE);

        AxeResults results = new AxeBuilder(page)
                .withTags(List.of("wcag2a", "wcag2aa", "wcag21a", "wcag21aa"))
                .analyze();

        List<?> rawViolations = results.getViolations();
        String summary = rawViolations.stream()
                .filter(Rule.class::isInstance)
                .map(Rule.class::cast)
                .map(this::formatViolation)
                .collect(Collectors.joining("\n---\n"));

        Assert.assertTrue(rawViolations.isEmpty(),
                "WCAG A/AA violations on /admin (" + rawViolations.size() + "):\n" + summary);
    }

    private String formatViolation(Rule v) {
        String targets = "";
        if (v.getNodes() != null) {
            targets = v.getNodes().stream()
                    .filter(node -> node != null)
                    .flatMap(node -> extractTargets(node.getTarget()).stream())
                    .distinct()
                    .limit(5)
                    .collect(Collectors.joining(", "));
        }
        return String.format("[%s] %s (%s) | Targets: %s | %s",
                v.getImpact(), v.getId(), v.getHelp(), targets, v.getHelpUrl());
    }

    private List<String> extractTargets(Object rawTarget) {
        if (rawTarget == null) {
            return List.of();
        }
        if (rawTarget instanceof List<?> list) {
            List<String> out = new java.util.ArrayList<>();
            for (Object item : list) {
                if (item != null) {
                    out.add(String.valueOf(item));
                }
            }
            return out;
        }
        if (rawTarget instanceof Object[] arr) {
            List<String> out = new java.util.ArrayList<>();
            for (Object item : arr) {
                if (item != null) {
                    out.add(String.valueOf(item));
                }
            }
            return out;
        }
        return List.of(String.valueOf(rawTarget));
    }
}