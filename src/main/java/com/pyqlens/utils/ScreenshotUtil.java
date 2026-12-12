package com.pyqlens.utils;

import com.microsoft.playwright.Page;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class ScreenshotUtil {

    private static final Path SCREENSHOT_DIR = Paths.get("target", "screenshots");
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private ScreenshotUtil() {
    }

    public static Path captureFailure(Page page, String testName) {
        if (page == null || page.isClosed()) {
            return null;
        }
        try {
            Files.createDirectories(SCREENSHOT_DIR);
            String safeName = sanitizeFileName(testName == null || testName.isBlank() ? "failure" : testName);
            String fileName = safeName + "_" + LocalDateTime.now().format(TS_FORMAT) + ".png";
            Path outputPath = SCREENSHOT_DIR.resolve(fileName);

            page.screenshot(new Page.ScreenshotOptions()
                    .setPath(outputPath)
                    .setFullPage(true));
            return outputPath;
        } catch (Exception e) {
            System.err.println("[SCREENSHOT ERROR] Could not capture screenshot for " + testName + ": " + e.getMessage());
            return null;
        }
    }

    private static String sanitizeFileName(String raw) {
        return raw.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}