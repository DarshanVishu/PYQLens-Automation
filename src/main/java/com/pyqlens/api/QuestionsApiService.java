package com.pyqlens.api;

import com.microsoft.playwright.APIResponse;
import io.qameta.allure.Step;

public class QuestionsApiService {

    private final SupabaseRestClient restClient;

    public QuestionsApiService(SupabaseRestClient restClient) {
        this.restClient = restClient;
    }

    @Step("Fetch published questions (limit: {limit})")
    public APIResponse getQuestions(int limit) {
        return restClient.select("questions", "select=*&limit=" + limit);
    }

    @Step("Fetch topics list (limit: {limit})")
    public APIResponse getTopics(int limit) {
        return restClient.select("topics", "select=*&limit=" + limit);
    }
}