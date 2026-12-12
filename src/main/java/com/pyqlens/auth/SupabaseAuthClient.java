package com.pyqlens.auth;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import com.pyqlens.config.ConfigManager;
import com.pyqlens.utils.ImapOtpClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public class SupabaseAuthClient {

    private final ImapOtpClient imapOtpClient;

    public SupabaseAuthClient() {
        this.imapOtpClient = new ImapOtpClient();
    }

    public void createStorageState(UserRole role, Path stateFile) {
        if (role == null || role == UserRole.GUEST) {
            return;
        }

        String email = role == UserRole.SUPER_ADMIN
                ? ConfigManager.get("admin.email", "darshan-vishu@rankbook.in")
                : ConfigManager.get("student.email", "nisarga@rankbook.in");

        if (email == null || email.isBlank()) {
            throw new IllegalStateException("Missing email in config for role " + role);
        }

        String provider = ConfigManager.get("otpProvider", "imap").trim().toLowerCase();
        String baseUrl = ConfigManager.getBaseUrl();

        try {
            if (stateFile.getParent() != null) {
                Files.createDirectories(stateFile.getParent());
            }

            try (Playwright playwright = Playwright.create();
                 Browser browser = playwright.chromium().launch(
                         new BrowserType.LaunchOptions().setHeadless(ConfigManager.isHeadless()));
                 BrowserContext context = browser.newContext()) {

                Page page = context.newPage();
                page.setDefaultTimeout(ConfigManager.getDefaultTimeoutMs());

                switch (provider) {
                    case "imap" -> signInWithImapAndSaveState(page, context, baseUrl, email, stateFile);
                    case "manual" -> signInManuallyAndSaveState(page, context, baseUrl, email, stateFile);
                    default -> throw new IllegalArgumentException(
                            "Unsupported otpProvider '" + provider + "'. Expected: imap or manual");
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to create storageState for " + role + " (" + email + ")", e);
        }
    }

    private void signInWithImapAndSaveState(
            Page page, BrowserContext context, String baseUrl, String email, Path stateFile) {
        Map<String, Long> baselineUids = imapOtpClient.snapshotLatestUids();
        Locator modalScope = openSignInAndRequestCode(page, baseUrl, email);

        int timeoutSec = Integer.parseInt(ConfigManager.get("otpTimeoutSec", "120"));
        String otpCode = imapOtpClient.waitForNewOtp(baselineUids, timeoutSec * 1000L);

        submitSixDigitOtp(modalScope, otpCode);
        waitForAuthenticatedSession(page, timeoutSec * 1000L);
        context.storageState(new BrowserContext.StorageStateOptions().setPath(stateFile));
    }

    private void signInManuallyAndSaveState(
            Page page, BrowserContext context, String baseUrl, String email, Path stateFile) {
        if (ConfigManager.isHeadless()) {
            throw new IllegalStateException(
                    "otpProvider=manual requires headed mode (-Dheadless=false) so you can enter the email OTP");
        }

        openSignInAndRequestCode(page, baseUrl, email);
        int timeoutSec = Integer.parseInt(ConfigManager.get("otpTimeoutSec", "120"));
        waitForAuthenticatedSession(page, timeoutSec * 1000L);
        context.storageState(new BrowserContext.StorageStateOptions().setPath(stateFile));
    }

    private Locator openSignInAndRequestCode(Page page, String baseUrl, String email) {
        page.navigate(baseUrl);
        page.waitForLoadState();

        Locator modal = page.locator("[role='dialog'], .fixed.inset-0.z-50").last();
        boolean modalAlreadyOpen = modal.count() > 0 && modal.isVisible();

        if (!modalAlreadyOpen) {
            Locator signInTrigger = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in"));
            if (signInTrigger.count() > 0 && signInTrigger.first().isVisible()) {
                signInTrigger.first().click();
            }
            modal.waitFor(new Locator.WaitForOptions().setTimeout(5000));
        }

        Locator scope = modal.isVisible() ? modal : page.locator("body");

        Locator emailInput = scope.locator("input[type='email'], input[name='email']").first();
        emailInput.waitFor();
        emailInput.fill(email);

        Locator submitBtn = scope.locator("button[type='submit']").filter(
                new Locator.FilterOptions().setHasNotText("Search")
        ).first();
        if (submitBtn.count() == 0) {
            submitBtn = scope.getByRole(AriaRole.BUTTON,
                    new Locator.GetByRoleOptions().setName("Continue").setExact(false)).first();
        }
        if (submitBtn.count() > 0 && submitBtn.isVisible() && submitBtn.isEnabled()) {
            submitBtn.click();
        }
        return scope;
    }

    private void submitSixDigitOtp(Locator scope, String otpCode) {
        Locator otpInput = scope.locator("input:not([type='email']):not([type='hidden'])").first();
        otpInput.waitFor();
        otpInput.fill(otpCode);

        Locator verifyBtn = scope.getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName("Check the code and sign in").setExact(false)).first();
        if (verifyBtn.count() == 0) {
            verifyBtn = scope.locator("button[type='submit']").last();
        }
        verifyBtn.waitFor();
        verifyBtn.click();
    }

    private void waitForAuthenticatedSession(Page page, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            Object result = page.evaluate("""
                    () => {
                        const hasToken = (str) =>
                            typeof str === 'string' && (
                                str.includes('access_token') ||
                                str.includes('refresh_token') ||
                                str.includes('sb-')
                            );

                        for (let i = 0; i < localStorage.length; i++) {
                            const k = localStorage.key(i) || '';
                            const v = localStorage.getItem(k) || '';
                            if (k.includes('auth') || k.startsWith('sb-') || hasToken(v)) {
                                return true;
                            }
                        }

                        for (let i = 0; i < sessionStorage.length; i++) {
                            const k = sessionStorage.key(i) || '';
                            const v = sessionStorage.getItem(k) || '';
                            if (k.includes('auth') || k.startsWith('sb-') || hasToken(v)) {
                                return true;
                            }
                        }

                        return hasToken(document.cookie) || document.cookie.includes('auth');
                    }
                    """);
            if (Boolean.TRUE.equals(result)) {
                page.waitForTimeout(500);
                return;
            }
            page.waitForTimeout(1000);
        }
        throw new IllegalStateException("Timed out waiting for authenticated session after OTP sign-in");
    }
}