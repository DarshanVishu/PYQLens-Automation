package com.pyqlens.tests.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIResponse;
import com.pyqlens.annotations.AuthenticatedAs;
import com.pyqlens.api.QuestionsApiService;
import com.pyqlens.api.SupabaseRestClient;
import com.pyqlens.auth.UserRole;
import com.pyqlens.base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

public class SupabaseDataConsistencyTest extends BaseTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private SupabaseRestClient restClient;
    private QuestionsApiService questionsApi;

    @BeforeClass(alwaysRun = true)
    public void setUpApiClients() {
        this.restClient = new SupabaseRestClient();
        this.questionsApi = new QuestionsApiService(this.restClient);
    }

    @AfterClass(alwaysRun = true)
    public void tearDownApiClients() {
        if (this.restClient != null) {
            this.restClient.close();
        }
    }

    @Test(description = "Verify questions endpoint returns a valid JSON array when accessible")
    @AuthenticatedAs(UserRole.GUEST)
    public void verifyQuestionsEndpointReturnsJsonArray() throws Exception {
        APIResponse response = questionsApi.getQuestions(10);
        int status = response.status();
        Assert.assertTrue(
                status == 200 || status == 401 || status == 403,
                "Unexpected HTTP status from /rest/v1/questions: " + status + " -> " + response.text()
        );

        if (status == 200) {
            JsonNode body = MAPPER.readTree(response.text());
            Assert.assertTrue(body.isArray(), "Expected JSON array from /rest/v1/questions, got: " + response.text());
        }
    }

    @Test(description = "Verify questions endpoint responds cleanly and matches requested limit when accessible")
    @AuthenticatedAs(UserRole.GUEST)
    public void verifyQuestionsLimitConsistency() throws Exception {
        int limit = 5;
        APIResponse response = questionsApi.getQuestions(limit);
        int status = response.status();
        Assert.assertTrue(
                status == 200 || status == 401 || status == 403,
                "Unexpected HTTP status from /rest/v1/questions: " + status + " -> " + response.text()
        );

        if (status == 200) {
            JsonNode body = MAPPER.readTree(response.text());
            Assert.assertTrue(body.isArray(), "Expected JSON array from /rest/v1/questions");
            Assert.assertTrue(body.size() <= limit, "Returned " + body.size() + " rows, exceeding limit=" + limit);
        }
    }
}