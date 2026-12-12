package com.pyqlens.base;

import com.pyqlens.annotations.AuthenticatedAs;
import com.pyqlens.auth.UserRole;
import com.pyqlens.config.ConfigManager;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.listeners.TestListener;
import com.pyqlens.utils.ScreenshotUtil;
import io.qameta.allure.Allure;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Listeners(TestListener.class)
public abstract class BaseTest {

    @BeforeMethod(alwaysRun = true)
    public void setUpTest(Method method) {
        UserRole role = resolveUserRole(method);
        PlaywrightFactory.initDriver(role);
        PlaywrightFactory.getPage().navigate(ConfigManager.getBaseUrl());
    }

    @AfterMethod(alwaysRun = true)
    public void tearDownTest(ITestResult result) {
        try {
            int status = result.getStatus();
            if (status == ITestResult.FAILURE || status == ITestResult.SKIP) {
                try {
                    Path shot = ScreenshotUtil.captureFailure(PlaywrightFactory.getPage(), result.getName());
                    attachToAllure("Failure Screenshot", "image/png", shot, ".png");
                } catch (Exception ignored) {
                }

                if (status == ITestResult.FAILURE) {
                    String artifactDir = PlaywrightFactory.captureFailureArtifacts(result.getName());
                    if (artifactDir != null && !artifactDir.isBlank()) {
                        Path dir = Paths.get(artifactDir);
                        attachToAllure("Failure Screenshot", "image/png", dir.resolve("failure.png"), ".png");
                        attachToAllure("Playwright Trace", "application/zip", dir.resolve("trace.zip"), ".zip");
                    }
                }
            }
        } finally {
            PlaywrightFactory.quitDriver();
        }
    }

    private UserRole resolveUserRole(Method method) {
        if (method != null && method.isAnnotationPresent(AuthenticatedAs.class)) {
            return method.getAnnotation(AuthenticatedAs.class).value();
        }
        Class<?> testClass = getClass();
        if (testClass.isAnnotationPresent(AuthenticatedAs.class)) {
            return testClass.getAnnotation(AuthenticatedAs.class).value();
        }
        return UserRole.GUEST;
    }

    private void attachToAllure(String name, String mimeType, Path file, String ext) {
        if (file != null && Files.exists(file)) {
            try (InputStream is = Files.newInputStream(file)) {
                Allure.addAttachment(name, mimeType, is, ext);
            } catch (IOException ignored) {
            }
        }
    }
}