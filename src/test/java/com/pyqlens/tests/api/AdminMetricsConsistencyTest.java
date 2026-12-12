package com.pyqlens.tests.api;

import com.pyqlens.annotations.AuthenticatedAs;
import com.pyqlens.auth.UserRole;
import com.pyqlens.base.BaseTest;
import com.pyqlens.config.ConfigManager;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.pages.admin.AdminHomePage;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@AuthenticatedAs(UserRole.SUPER_ADMIN)
public class AdminMetricsConsistencyTest extends BaseTest {

    @Test(description = "Compare Admin KPI counts against Supabase REST counts")
    public void verifyKpiCountsAgainstSupabase() throws Exception {
        AdminHomePage adminHome = new AdminHomePage(PlaywrightFactory.getPage()).open();
        int uiPublished = adminHome.getPublishedQuestionsCount();
        int uiPapers = adminHome.getPapersCount();

        int dbPublished = fetchExactCount("questions?status=eq.published");
        int dbPapers = fetchExactCount("papers");

        Assert.assertEquals(uiPublished, dbPublished, "Published questions mismatch between UI and Supabase");
        Assert.assertEquals(uiPapers, dbPapers, "Papers count mismatch between UI and Supabase");
    }

    private int fetchExactCount(String tableAndFilter) throws Exception {
        String url = ConfigManager.getSupabaseUrl().replaceAll("/+$", "") + "/rest/v1/" + tableAndFilter;
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Prefer", "count=exact")
                .GET();

        String apiKey = ConfigManager.getSupabaseAnonKey();
        if (apiKey != null && !apiKey.isBlank()) {
            builder.header("apikey", apiKey)
                    .header("Authorization", "Bearer " + apiKey);
        }

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(builder.build(), HttpResponse.BodyHandlers.ofString());
        String contentRange = response.headers().firstValue("Content-Range").orElse("0-0/0");
        String totalPart = contentRange.substring(contentRange.indexOf('/') + 1).trim();
        return "0".equals(totalPart) || "*".equals(totalPart) ? 0 : Integer.parseInt(totalPart);
    }
}