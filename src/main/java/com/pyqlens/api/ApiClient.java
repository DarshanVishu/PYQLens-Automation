package com.pyqlens.api;

import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.RequestOptions;
import com.pyqlens.config.ConfigManager;
import io.qameta.allure.Step;

import java.util.Map;

public class ApiClient implements AutoCloseable {
    private final Playwright playwright;
    private final APIRequestContext requestContext;

    public ApiClient() {
        this(ConfigManager.getBaseUrl(), Map.of("Accept", "application/json"));
    }

    public ApiClient(String baseUrl, Map<String, String> defaultHeaders) {
        this.playwright = Playwright.create();
        this.requestContext = playwright.request().newContext(
                new APIRequest.NewContextOptions()
                        .setBaseURL(baseUrl)
                        .setExtraHTTPHeaders(defaultHeaders)
        );
    }

    @Step("API GET: {endpoint}")
    public APIResponse get(String endpoint) {
        return requestContext.get(endpoint);
    }

    @Step("API GET: {endpoint} with headers")
    public APIResponse get(String endpoint, Map<String, String> headers) {
        RequestOptions options = RequestOptions.create();
        headers.forEach(options::setHeader);
        return requestContext.get(endpoint, options);
    }

    @Step("API POST: {endpoint}")
    public APIResponse post(String endpoint, Object jsonBody) {
        return requestContext.post(endpoint, RequestOptions.create().setData(jsonBody));
    }

    @Step("API POST: {endpoint} with headers")
    public APIResponse post(String endpoint, Object jsonBody, Map<String, String> headers) {
        RequestOptions options = RequestOptions.create().setData(jsonBody);
        headers.forEach(options::setHeader);
        return requestContext.post(endpoint, options);
    }

    @Override
    public void close() {
        if (requestContext != null) {
            requestContext.dispose();
        }
        if (playwright != null) {
            playwright.close();
        }
    }
}