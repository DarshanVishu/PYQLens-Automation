package com.pyqlens.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MailpitClient {

    private static final Pattern SIX_DIGIT_OTP = Pattern.compile("\\b(\\d{6})\\b");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String baseUrl;
    private final HttpClient httpClient;

    public MailpitClient() {
        this("http://127.0.0.1:54324");
    }

    public MailpitClient(String baseUrl) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public void createAccountAndSaveState(Page page, String appBaseUrl, String fullName, String email, Path statePath) {
        deleteAllMessages();

        page.navigate(appBaseUrl);
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);

        Locator newAccountTab = page.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(Pattern.compile("new account", Pattern.CASE_INSENSITIVE))
        ).first();

        if (!newAccountTab.isVisible()) {
            openAuthModal(page);
        }

        newAccountTab.waitFor(new Locator.WaitForOptions()
                .setState(WaitForSelectorState.VISIBLE)
                .setTimeout(10000));
        newAccountTab.click();

        Locator nameInput = page.locator("input[placeholder*='Ramesh' i], input[name*='name' i]").first();
        nameInput.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(10000));
        nameInput.fill(fullName);

        Locator emailInput = resolveEmailInput(page);
        emailInput.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(10000));
        emailInput.fill(email);

        page.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(Pattern.compile("create account and send the code", Pattern.CASE_INSENSITIVE))
        ).first().click();

        String otp = awaitLatestOtpFor(email, Duration.ofSeconds(20));
        enterOtpAndVerify(page, otp);
        saveStorageState(page, statePath);
    }

    public void signInWithOtpAndSaveState(Page page, String appBaseUrl, String email, Path statePath) {
        deleteAllMessages();

        page.navigate(appBaseUrl);
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);

        Locator emailInput = resolveEmailInput(page);

        if (!emailInput.isVisible()) {
            openAuthModal(page);
        }

        try {
            emailInput.waitFor(new Locator.WaitForOptions()
                    .setState(WaitForSelectorState.VISIBLE)
                    .setTimeout(15000));
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Email input did not become visible on " + page.url()
                            + " while signing in for " + email, e);
        }

        emailInput.fill(email);

        page.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(Pattern.compile("send a 6-digit code|send code|send otp", Pattern.CASE_INSENSITIVE))
        ).first().click();

        String otp = awaitLatestOtpFor(email, Duration.ofSeconds(20));
        enterOtpAndVerify(page, otp);
        saveStorageState(page, statePath);
    }

    private void openAuthModal(Page page) {
        Locator signInTrigger = page.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(Pattern.compile("sign in|log in|login", Pattern.CASE_INSENSITIVE))
        ).or(page.getByRole(
                AriaRole.LINK,
                new Page.GetByRoleOptions().setName(Pattern.compile("sign in|log in|login", Pattern.CASE_INSENSITIVE))
        )).first();

        signInTrigger.waitFor(new Locator.WaitForOptions()
                .setState(WaitForSelectorState.VISIBLE)
                .setTimeout(10000));
        signInTrigger.click();
    }

    private Locator resolveEmailInput(Page page) {
        return page.locator("input[type='email'], input[placeholder*='example.com' i], input[placeholder*='email' i]").first();
    }

    private void saveStorageState(Page page, Path statePath) {
        try {
            if (statePath.getParent() != null) {
                Files.createDirectories(statePath.getParent());
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to create auth state directory for " + statePath, e);
        }
        page.context().storageState(new BrowserContext.StorageStateOptions().setPath(statePath));
    }

    private void enterOtpAndVerify(Page page, String otp) {
        Locator dialog = page.locator("[role='dialog']").first();
        Locator scope = dialog.count() > 0 ? dialog : page.locator("body");

        Locator otpInput = page.locator("input[placeholder='1 2 3 4 5 6']:visible")
                .or(scope.locator("input[autocomplete='one-time-code'], input[name*='otp' i], input[inputmode='numeric'], input[type='text']").first());

        otpInput.waitFor(new Locator.WaitForOptions()
                .setState(WaitForSelectorState.VISIBLE)
                .setTimeout(15000));
        otpInput.fill(otp);

        Locator submitBtn = scope.getByRole(
                AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName(Pattern.compile("check the code and sign in|verify|confirm", Pattern.CASE_INSENSITIVE))
        ).first();

        submitBtn.waitFor(new Locator.WaitForOptions()
                .setState(WaitForSelectorState.VISIBLE)
                .setTimeout(10000));
        submitBtn.click();

        if (dialog.count() > 0) {
            dialog.waitFor(new Locator.WaitForOptions()
                    .setState(WaitForSelectorState.HIDDEN)
                    .setTimeout(15000));
        }
    }

    public String awaitLatestOtpFor(String recipientEmail, Duration timeout) {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        String query = URLEncoder.encode("to:" + recipientEmail, StandardCharsets.UTF_8);

        while (System.currentTimeMillis() < deadline) {
            try {
                String searchUrl = baseUrl + "/api/v1/search?query=" + query;
                HttpRequest searchReq = HttpRequest.newBuilder()
                        .uri(URI.create(searchUrl))
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();

                HttpResponse<String> searchRes = httpClient.send(searchReq, HttpResponse.BodyHandlers.ofString());
                if (searchRes.statusCode() == 200) {
                    JsonNode messages = MAPPER.readTree(searchRes.body()).path("messages");
                    if (!messages.isEmpty()) {
                        String messageId = messages.get(0).path("ID").asText();
                        String otp = fetchOtpFromMessage(messageId);
                        if (otp != null) {
                            return otp;
                        }
                    }
                }
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for Mailpit OTP", e);
            } catch (Exception ignored) {
                // Retry until timeout while email is being delivered
            }
        }
        throw new IllegalStateException("Timed out after " + timeout + " waiting for OTP email to " + recipientEmail);
    }

    public void deleteAllMessages() {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/v1/messages"))
                    .timeout(Duration.ofSeconds(5))
                    .DELETE()
                    .build();
            httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to clear Mailpit inbox", e);
        }
    }

    private String fetchOtpFromMessage(String messageId) throws Exception {
        HttpRequest msgReq = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/message/" + messageId))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();

        HttpResponse<String> msgRes = httpClient.send(msgReq, HttpResponse.BodyHandlers.ofString());
        if (msgRes.statusCode() != 200) {
            return null;
        }

        JsonNode root = MAPPER.readTree(msgRes.body());
        String textBody = root.path("Text").asText("");
        Matcher matcher = SIX_DIGIT_OTP.matcher(textBody);
        if (matcher.find()) {
            return matcher.group(1);
        }

        String htmlBody = root.path("HTML").asText("").replaceAll("<[^>]+>", " ");
        Matcher htmlMatcher = SIX_DIGIT_OTP.matcher(htmlBody);
        return htmlMatcher.find() ? htmlMatcher.group(1) : null;
    }
}