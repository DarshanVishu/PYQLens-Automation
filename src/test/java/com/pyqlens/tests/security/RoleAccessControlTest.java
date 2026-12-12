package com.pyqlens.tests.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.pyqlens.annotations.AuthenticatedAs;
import com.pyqlens.auth.UserRole;
import com.pyqlens.base.BaseTest;
import com.pyqlens.config.ConfigManager;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.pages.admin.AdminHomePage;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class RoleAccessControlTest extends BaseTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String STUDENT_USER_ID = "ee58831d-6d75-4991-a079-936911087820";

    private static final Pattern BLOCKED_OR_LOGIN_PATTERN = Pattern.compile(
            "access denied|unauthorized|sign in|log in|forbidden|not allowed|pyqlens admin|your staff email address|send a 6-digit code",
            Pattern.CASE_INSENSITIVE
    );

    private boolean isBlockedFromAdmin(Page page) {
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        try {
            page.waitForLoadState(LoadState.NETWORKIDLE, new Page.WaitForLoadStateOptions().setTimeout(5000));
        } catch (Exception ignored) {
        }

        if (!page.url().endsWith("/admin")) {
            return true;
        }

        Locator visibleMatches = page.getByText(BLOCKED_OR_LOGIN_PATTERN).locator("visible=true");
        try {
            visibleMatches.first().waitFor(new Locator.WaitForOptions().setTimeout(4000));
        } catch (Exception ignored) {
        }

        return !page.url().endsWith("/admin") || visibleMatches.count() > 0;
    }

    private String extractAccessToken(UserRole role) {
        String rolePrefix = (role == UserRole.SUPER_ADMIN) ? "admin" : "student";
        List<Path> candidates = List.of(
                Paths.get(".auth", rolePrefix + "-state-192.168.1.23_3000.json"),
                Paths.get(".auth", role.name().toLowerCase() + ".json"),
                Paths.get(".auth", role.name() + ".json")
        );

        Path stateFile = candidates.stream()
                .filter(Files::exists)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No cached .auth state file found for " + role));

        try {
            JsonNode root = MAPPER.readTree(stateFile.toFile());
            for (JsonNode origin : root.path("origins")) {
                for (JsonNode item : origin.path("localStorage")) {
                    String name = item.path("name").asText("");
                    if (name.contains("auth-token")) {
                        JsonNode session = MAPPER.readTree(item.path("value").asText());
                        String token = session.path("access_token").asText("");
                        if (!token.isBlank()) {
                            return token;
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to extract access_token from " + stateFile, e);
        }
        throw new IllegalStateException("access_token not found in localStorage of " + stateFile);
    }

    @Test(description = "GUEST cannot access /admin")
    @AuthenticatedAs(UserRole.GUEST)
    public void verifyGuestBlockedFromAdmin() {
        Page page = PlaywrightFactory.getPage();
        page.navigate(ConfigManager.getBaseUrl() + "/admin");
        Assert.assertTrue(
                isBlockedFromAdmin(page),
                "Expected GUEST to be blocked from /admin, but stayed on " + page.url()
        );
    }

    @Test(description = "STUDENT cannot access /admin")
    @AuthenticatedAs(UserRole.STUDENT)
    public void verifyStudentBlockedFromAdmin() {
        Page page = PlaywrightFactory.getPage();
        page.navigate(ConfigManager.getBaseUrl() + "/admin");
        Assert.assertTrue(
                isBlockedFromAdmin(page),
                "Expected STUDENT to be blocked from /admin, but stayed on " + page.url()
        );
    }

    @Test(description = "SUPER_ADMIN loads PYQLens Admin Console")
    @AuthenticatedAs(UserRole.SUPER_ADMIN)
    public void verifySuperAdminAllowedOnAdmin() {
        AdminHomePage adminHome = new AdminHomePage(PlaywrightFactory.getPage()).open();
        Assert.assertTrue(adminHome.isAdminHeaderLoaded(), "Expected SUPER_ADMIN to load Admin Console");
    }

    @Test(description = "STUDENT JWT is scoped to own profile and blocked from writing to questions table")
    @AuthenticatedAs(UserRole.GUEST)
    public void verifyStudentApiRlsIsolation() {
        String supabaseUrl = ConfigManager.getSupabaseUrl();
        String anonKey = ConfigManager.getSupabaseAnonKey();
        String studentJwt = extractAccessToken(UserRole.STUDENT);

        // 1. Read profiles as STUDENT: RLS should return at most the student's own row
        Response profilesRes = RestAssured.given()
                .baseUri(supabaseUrl)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer " + studentJwt)
                .queryParam("select", "id,display_name")
                .get("/rest/v1/profiles");

        Assert.assertEquals(profilesRes.statusCode(), 200, "Unexpected status reading own profile: " + profilesRes.asString());
        List<String> returnedIds = profilesRes.jsonPath().getList("id");
        Assert.assertTrue(
                returnedIds.size() <= 1 && (returnedIds.isEmpty() || returnedIds.contains(STUDENT_USER_ID)),
                "RLS leak: STUDENT saw other user profiles -> " + returnedIds
        );

        // 2. Attempt unauthorized insert into questions table as STUDENT
        Response insertQuestionRes = RestAssured.given()
                .baseUri(supabaseUrl)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer " + studentJwt)
                .contentType(ContentType.JSON)
                .body(Map.of("question_text", "Unauthorized RBAC test probe"))
                .post("/rest/v1/questions");

        int writeStatus = insertQuestionRes.statusCode();
        Assert.assertTrue(
                writeStatus == 401 || writeStatus == 403 || writeStatus == 400,
                "Expected RLS to block STUDENT insert into questions, but got HTTP " + writeStatus + ": " + insertQuestionRes.asString()
        );
    }

    @Test(description = "STUDENT JWT is blocked from unauthorized writes across workflow and content tables")
    @AuthenticatedAs(UserRole.GUEST)
    public void verifyStudentBlockedFromProtectedTables() {
        String supabaseUrl = ConfigManager.getSupabaseUrl();
        String anonKey = ConfigManager.getSupabaseAnonKey();
        String studentJwt = extractAccessToken(UserRole.STUDENT);

        List<String> protectedTables = List.of(
                "question_papers",
                "question_drafts",
                "question_attempts",
                "question_notes",
                "reminders"
        );

        for (String table : protectedTables) {
            Response postRes = RestAssured.given()
                    .baseUri(supabaseUrl)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer " + studentJwt)
                    .contentType(ContentType.JSON)
                    .body(Map.of("title", "Unauthorized RBAC probe on " + table))
                    .post("/rest/v1/" + table);

            int status = postRes.statusCode();
            Assert.assertTrue(
                    status == 400 || status == 401 || status == 403 || status == 404 || status == 409,
                    "Expected write block on /rest/v1/" + table + " for STUDENT, got HTTP " + status + ": " + postRes.asString()
            );
        }
    }
}