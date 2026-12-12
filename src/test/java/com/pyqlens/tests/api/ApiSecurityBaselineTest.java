package com.pyqlens.tests.api;

import com.pyqlens.config.ConfigManager;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

public class ApiSecurityBaselineTest {

    private static final String DEFAULT_BASE_URL = "http://192.168.1.23:8005";

    private String restBaseUrl;
    private String anonKey;

    @BeforeClass
    public void setUpApiClient() {
        String configuredRestUrl = ConfigManager.get("postgrestUrl", "");
        if (configuredRestUrl != null && !configuredRestUrl.isBlank()) {
            restBaseUrl = configuredRestUrl.trim().replaceAll("/+$", "");
        } else {
            String supabaseUrl = ConfigManager.get("supabaseUrl", DEFAULT_BASE_URL)
                    .replaceAll("/+$", "");
            restBaseUrl = supabaseUrl.endsWith("/rest/v1") ? supabaseUrl : supabaseUrl + "/rest/v1";
        }

        anonKey = ConfigManager.getSupabaseAnonKey();
        RestAssured.baseURI = restBaseUrl;
    }

    @Test(description = "Verify PostgREST OpenAPI endpoint without leaking service_role credentials")
    public void verifyOpenApiSchemaAndKeySafety() {
        Assert.assertFalse(
                isServiceRoleJwt(anonKey),
                "Configured supabaseAnonKey must not be a service_role JWT");

        var req = given()
                .accept("application/openapi+json, application/json");

        if (anonKey != null && !anonKey.isBlank()) {
            req = req
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer " + anonKey);
        }

        Response response = req
                .when()
                .get("/")
                .then()
                .statusCode(anyOf(is(200), is(401), is(403)))
                .extract()
                .response();

        String body = response.asString();
        Assert.assertFalse(
                body.toLowerCase().contains("service_role"),
                "Response unexpectedly references service_role");

        if (response.statusCode() == 200) {
            JsonPath jsonPath = response.jsonPath();
            Map<String, Object> paths = jsonPath.getMap("paths");
            if (paths != null && !paths.isEmpty()) {
                System.out.println("[API BASELINE] Discovered REST paths (" + paths.size() + "): " + paths.keySet());
            }
        } else {
            System.out.println("[API BASELINE] OpenAPI root returned HTTP " + response.statusCode() + " (schema access restricted)");
        }
    }

    @Test(description = "Verify unauthenticated/anon POST write is rejected by Row-Level Security (RLS)")
    public void verifyAnonymousWriteBlockedByRls() {
        String targetTable = ConfigManager.get("rlsTestTable", "topics");
        String probePayload = String.format(
                "{\"title\":\"qa-rls-probe-%s\",\"slug\":\"qa-rls-probe-%s\"}",
                UUID.randomUUID().toString().substring(0, 8),
                UUID.randomUUID().toString().substring(0, 8)
        );

        var requestSpec = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Prefer", "return=representation")
                .body(probePayload);

        if (anonKey != null && !anonKey.isBlank()) {
            requestSpec = requestSpec
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer " + anonKey);
        }

        Response postResponse = requestSpec
                .when()
                .post("/" + targetTable)
                .then()
                .statusCode(anyOf(is(401), is(403), is(404)))
                .extract()
                .response();

        System.out.println("[API BASELINE] RLS write probe on /" + targetTable
                + " returned HTTP " + postResponse.statusCode());
    }

    @Test(description = "Verify sensitive/admin tables are not openly readable without auth")
    public void verifyRestrictedTableReadProtection() {
        List<String> candidateTables = List.of("users", "profiles", "audit_logs", "payments");

        for (String table : candidateTables) {
            Response getResponse = given()
                    .accept(ContentType.JSON)
                    .when()
                    .get("/" + table + "?limit=1")
                    .then()
                    .statusCode(anyOf(is(400), is(401), is(403), is(404)))
                    .extract()
                    .response();

            Assert.assertNotEquals(
                    getResponse.statusCode(),
                    200,
                    "Endpoint /" + table + " returned HTTP 200 without auth headers");
        }
    }

    private boolean isServiceRoleJwt(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            return token.contains("service_role");
        }
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            String payloadJson = new String(decoded);
            return payloadJson.contains("\"role\":\"service_role\"") || payloadJson.contains("\"service_role\"");
        } catch (IllegalArgumentException e) {
            return token.contains("service_role");
        }
    }
}