package com.pyqlens.api;

import com.microsoft.playwright.APIResponse;
import com.pyqlens.config.ConfigManager;
import io.qameta.allure.Step;

import java.util.LinkedHashMap;
import java.util.Map;

public class SupabaseRestClient extends ApiClient {

    public SupabaseRestClient() {
        this(null);
    }

    public SupabaseRestClient(String bearerToken) {
        super(ConfigManager.getSupabaseUrl(), buildHeaders(bearerToken));
    }

    private static Map<String, String> buildHeaders(String bearerToken) {
        Map<String, String> headers = new LinkedHashMap<>();
        String anonKey = ConfigManager.getSupabaseAnonKey();
        if (anonKey != null && !anonKey.isBlank()) {
            headers.put("apikey", anonKey);
        }
        String token = (bearerToken != null && !bearerToken.isBlank()) ? bearerToken : anonKey;
        if (token != null && !token.isBlank()) {
            headers.put("Authorization", "Bearer " + token);
        }
        headers.put("Accept", "application/json");
        headers.put("Content-Type", "application/json");
        return headers;
    }

    @Step("Query Supabase REST table: {table} with query: {query}")
    public APIResponse select(String table, String query) {
        String normalizedTable = table.startsWith("/") ? table.substring(1) : table;
        String suffix = (query == null || query.isBlank()) ? "" : (query.startsWith("?") ? query : "?" + query);
        return get("/rest/v1/" + normalizedTable + suffix);
    }

    @Step("Insert row into Supabase REST table: {table}")
    public APIResponse insert(String table, Object payload) {
        String normalizedTable = table.startsWith("/") ? table.substring(1) : table;
        return post("/rest/v1/" + normalizedTable, payload);
    }
}