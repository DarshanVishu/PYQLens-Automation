package com.pyqlens.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.pyqlens.config.ConfigManager;
import io.qameta.allure.Step;

import java.util.List;

public class NoticesPage extends BasePage {

    private final Locator pageHeading;
    private final Locator noticeItems;

    public NoticesPage(Page page) {
        super(page);
        this.pageHeading = page.getByRole(AriaRole.HEADING).first();
        this.noticeItems = page.locator("main article, main li, main [data-testid*='notice']");
    }

    @Step("Open Notices page")
    public NoticesPage open() {
        page.navigate(ConfigManager.getBaseUrl() + "/notices");
        return this;
    }

    public boolean isLoaded() {
        return page.url().contains("/notices") && pageHeading.isVisible();
    }

    public int getNoticeCount() {
        return noticeItems.count();
    }

    public List<String> getNoticeTitles() {
        return noticeItems.allInnerTexts()
                .stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    @Step("Open notice: {title}")
    public void openNotice(String title) {
        page.locator("main").getByText(title).first().click();
    }
}