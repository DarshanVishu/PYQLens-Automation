package com.pyqlens.listeners;

import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

public class RetryAnalyzer implements IRetryAnalyzer {
    private int attempt = 0;
    private static final int MAX_RETRIES = Integer.parseInt(System.getProperty("retryCount", "1"));

    @Override
    public boolean retry(ITestResult result) {
        if (!result.isSuccess() && attempt < MAX_RETRIES) {
            attempt++;
            return true;
        }
        return false;
    }
}