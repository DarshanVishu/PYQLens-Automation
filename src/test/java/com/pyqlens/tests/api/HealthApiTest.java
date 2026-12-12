package com.pyqlens.tests.api;

import com.microsoft.playwright.APIResponse;
import com.pyqlens.api.ApiClient;
import io.qameta.allure.Description;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.Assert;
import org.testng.annotations.Test;

public class HealthApiTest {

    @Test(groups = {"api", "smoke"}, enabled = false)
    @Severity(SeverityLevel.BLOCKER)
    @Description("Verify PYQLens backend health endpoint responds with HTTP 200")
    public void verifyHealthEndpoint() {
        try (ApiClient api = new ApiClient()) {
            APIResponse response = api.get("/api/health");
            Assert.assertEquals(response.status(), 200, "Expected HTTP 200 from /api/health");
        }
    }
}