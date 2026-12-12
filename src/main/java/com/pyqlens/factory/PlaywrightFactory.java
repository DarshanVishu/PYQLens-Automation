package com.pyqlens.factory;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Tracing;
import com.pyqlens.auth.SessionStateManager;
import com.pyqlens.auth.UserRole;
import com.pyqlens.config.ConfigManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class PlaywrightFactory {
    private static final ThreadLocal<Playwright> PLAYWRIGHT = new ThreadLocal<>();
    private static final ThreadLocal<Browser> BROWSER = new ThreadLocal<>();
    private static final ThreadLocal<BrowserContext> CONTEXT = new ThreadLocal<>();
    private static final ThreadLocal<Page> PAGE = new ThreadLocal<>();

    private PlaywrightFactory() {
    }

    public static void initDriver() {
        initDriver(UserRole.GUEST);
    }

    public static void initDriver(UserRole role) {
        Playwright playwright = Playwright.create();
        PLAYWRIGHT.set(playwright);

        BrowserType.LaunchOptions launchOptions = new BrowserType.LaunchOptions()
                .setHeadless(ConfigManager.isHeadless());

        Browser browser = switch (ConfigManager.getBrowser().toLowerCase()) {
            case "firefox" -> playwright.firefox().launch(launchOptions);
            case "webkit" -> playwright.webkit().launch(launchOptions);
            default -> playwright.chromium().launch(launchOptions);
        };
        BROWSER.set(browser);

        Browser.NewContextOptions contextOptions = new Browser.NewContextOptions()
                .setViewportSize(1440, 900);

        Path storageStatePath = SessionStateManager.getStorageStatePath(role);
        if (storageStatePath != null && Files.exists(storageStatePath)) {
            contextOptions.setStorageStatePath(storageStatePath);
        }

        BrowserContext context = browser.newContext(contextOptions);
        context.setDefaultTimeout(ConfigManager.getDefaultTimeoutMs());
        context.tracing().start(new Tracing.StartOptions()
                .setScreenshots(true)
                .setSnapshots(true)
                .setSources(true));
        CONTEXT.set(context);

        Page page = context.newPage();
        PAGE.set(page);
    }

    public static Page getPage() {
        return PAGE.get();
    }

    public static BrowserContext getContext() {
        return CONTEXT.get();
    }

    public static String captureFailureArtifacts(String testName) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String safeName = testName.replaceAll("[^a-zA-Z0-9_-]", "_");
        Path outputDir = Paths.get("target", "artifacts", safeName + "_" + timestamp);

        Page page = PAGE.get();
        BrowserContext context = CONTEXT.get();

        if (page != null && !page.isClosed()) {
            try {
                Files.createDirectories(outputDir);
                page.screenshot(new Page.ScreenshotOptions()
                        .setPath(outputDir.resolve("failure.png"))
                        .setFullPage(true));
            } catch (Exception ignored) {
            }
        }

        if (context != null) {
            try {
                Files.createDirectories(outputDir);
                context.tracing().stop(new Tracing.StopOptions()
                        .setPath(outputDir.resolve("trace.zip")));
            } catch (Exception ignored) {
            }
        }

        return outputDir.toString();
    }

    public static void quitDriver() {
        try {
            if (CONTEXT.get() != null) {
                CONTEXT.get().close();
            }
        } catch (Exception ignored) {
        } finally {
            CONTEXT.remove();
        }

        try {
            if (BROWSER.get() != null) {
                BROWSER.get().close();
            }
        } catch (Exception ignored) {
        } finally {
            BROWSER.remove();
        }

        try {
            if (PLAYWRIGHT.get() != null) {
                PLAYWRIGHT.get().close();
            }
        } catch (Exception ignored) {
        } finally {
            PLAYWRIGHT.remove();
        }

        PAGE.remove();
    }
}