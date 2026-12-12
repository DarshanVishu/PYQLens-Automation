package com.pyqlens.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.qameta.allure.Step;

public class LoginPage extends BasePage {

    private final Locator emailInput;
    private final Locator passwordInput;
    private final Locator submitButton;
    private final Locator errorBanner;

    public LoginPage(Page page) {
        super(page);
        this.emailInput = page.locator("input[type='email'], input[name='email']").first();
        this.passwordInput = page.locator("input[type='password'], input[name='password']").first();
        this.submitButton = page.locator("button[type='submit']").first();
        this.errorBanner = page.locator("[role='alert'], .error").first();
    }

    @Step("Navigate to login page")
    public LoginPage open(String baseUrl) {
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        page.navigate(normalizedBase + "/login");
        return this;
    }

    @Step("Login with credentials")
    public DashboardPage loginAs(String email, String password) {
        emailInput.fill(email);
        passwordInput.fill(password);
        submitButton.click();
        return new DashboardPage(page);
    }

    public boolean isErrorVisible() {
        return errorBanner.isVisible();
    }
}