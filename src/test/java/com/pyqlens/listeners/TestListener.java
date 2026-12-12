package com.pyqlens.listeners;

import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.utils.ScreenshotUtil;
import org.testng.IConfigurationListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.nio.file.Path;

public class TestListener implements ITestListener, IConfigurationListener {

    @Override
    public void onTestStart(ITestResult result) {
        System.out.printf("[TEST START] %s.%s%n",
                result.getTestClass().getRealClass().getSimpleName(),
                result.getMethod().getMethodName());
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        System.out.printf("[TEST PASS]  %s.%s (%d ms)%n",
                result.getTestClass().getRealClass().getSimpleName(),
                result.getMethod().getMethodName(),
                result.getEndMillis() - result.getStartMillis());
    }

    @Override
    public void onTestFailure(ITestResult result) {
        System.err.printf("[TEST FAIL]  %s.%s -> %s%n",
                result.getTestClass().getRealClass().getSimpleName(),
                result.getMethod().getMethodName(),
                result.getThrowable() != null ? result.getThrowable().getMessage() : "Unknown failure");
        capture(result.getMethod().getMethodName());
    }

    @Override
    public void onConfigurationFailure(ITestResult itr) {
        System.err.printf("[CONFIG FAIL] %s.%s -> %s%n",
                itr.getTestClass().getRealClass().getSimpleName(),
                itr.getMethod().getMethodName(),
                itr.getThrowable() != null ? itr.getThrowable().getMessage() : "Configuration failure");
        capture(itr.getMethod().getMethodName());
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        System.out.printf("[TEST SKIP]  %s.%s%n",
                result.getTestClass().getRealClass().getSimpleName(),
                result.getMethod().getMethodName());
    }

    private void capture(String label) {
        try {
            Path shot = ScreenshotUtil.captureFailure(PlaywrightFactory.getPage(), label);
            if (shot != null) {
                System.err.println("[SCREENSHOT] " + shot.toAbsolutePath());
            }
        } catch (Exception ignored) {
        }
    }
}