package com.pyqlens.pages.admin;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.pyqlens.config.ConfigManager;
import com.pyqlens.pages.BasePage;
import com.pyqlens.pages.components.ExamReadinessTableComponent;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AdminHomePage extends BasePage {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\b(\\d[\\d,]*)\\b");
    private static final Pattern TODO_PATTERN = Pattern.compile("(\\d+)\\s+things need your attention");

    private final ExamReadinessTableComponent examReadinessTable;
    private final Locator brandLink;
    private final Locator roleBadge;
    private final Locator newMenuButton;
    private final Locator studentSiteLink;
    private final Locator addPaperButton;
    private final Locator applyNotificationButton;

    public AdminHomePage(Page page) {
        super(page);
        this.examReadinessTable = new ExamReadinessTableComponent(page);
        this.brandLink = page.locator("header a, header").filter(new Locator.FilterOptions().setHasText("PYQLens")).first();
        this.roleBadge = page.locator("header").getByText(java.util.regex.Pattern.compile("SUPER ADMIN|ADMIN", java.util.regex.Pattern.CASE_INSENSITIVE)).first();
        this.newMenuButton = page.locator("header").getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("New")).first();
        this.studentSiteLink = page.locator("header a", new Page.LocatorOptions().setHasText("Student site")).first();
        this.addPaperButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Add a paper")).first();
        this.applyNotificationButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Apply a notification")).first();
    }

    public AdminHomePage open() {
        page.navigate(ConfigManager.getBaseUrl() + "/admin");
        page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Home")).waitFor();
        return this;
    }

    public boolean isAdminHeaderLoaded() {
        return brandLink.isVisible() && roleBadge.isVisible();
    }

    public void openSearchModalViaShortcut() {
        page.keyboard().press("Control+k");
    }

    public void openNewDropdown() {
        newMenuButton.click();
    }

    public Page openStudentSiteInNewTab() {
        return page.waitForPopup(studentSiteLink::click);
    }

    public void clickAddPaper() {
        addPaperButton.click();
    }

    public void clickApplyNotification() {
        applyNotificationButton.click();
    }

    public int getPublishedQuestionsCount() {
        return parseKpi("Published questions");
    }

    public int getDraftsCount() {
        return parseKpi("Drafts");
    }

    public int getPapersCount() {
        return parseKpi("Papers");
    }

    public int getVisitsLast7DaysCount() {
        return parseKpi("Visits, last 7 days");
    }

    public int getTodoAttentionCount() {
        String text = page.getByText("things need your attention").first().innerText();
        Matcher matcher = TODO_PATTERN.matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        throw new AssertionError("Unable to parse To-do count from: " + text);
    }

    public ExamReadinessTableComponent examReadinessTable() {
        return examReadinessTable;
    }

    public boolean isAllClearDisplayed() {
        return page.getByText("All clear").first().isVisible();
    }

    public List<String> getAllClearItems() {
        Locator container = page.locator("section, div")
                .filter(new Locator.FilterOptions().setHasText("All clear"))
                .last();
        return container.locator("span, div, button, a")
                .filter(new Locator.FilterOptions().setHasText("✓"))
                .allInnerTexts()
                .stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
    }

    private int parseKpi(String label) {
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