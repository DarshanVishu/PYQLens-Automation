# PYQLens Automation Framework

End-to-end UI regression, Supabase PostgREST API validation, Role-Based Access Control (RBAC) / Row-Level Security (RLS) verification, and WCAG 2.1 AA accessibility test automation framework for **PYQLens**.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language & Build** | Java 21, Maven (`3.9+`) |
| **Test Runner** | TestNG (`@AuthenticatedAs` role-driven execution) |
| **Browser & API Automation** | Microsoft Playwright (Java) |
| **Accessibility Auditing** | Deque Axe-core Playwright (`wcag2a`, `wcag2aa`, `wcag21a`, `wcag21aa`) |
| **Reporting & Screenshots** | Allure Reports + automatic failure screenshots (`target/screenshots/`) |
| **Backend Target** | Supabase (Auth + PostgREST `/rest/v1/*`) |

---

## Project Structure

```text
PYQLens-Automation/
├── src/
│   ├── main/java/com/pyqlens/
│   │   ├── api/
│   │   │   ├── ApiClient.java               # Playwright APIRequestContext wrapper
│   │   │   ├── SupabaseRestClient.java      # PostgREST client (apikey + Bearer headers)
│   │   │   └── QuestionsApiService.java     # Domain API helpers for questions & topics
│   │   ├── config/
│   │   │   └── ConfigManager.java           # CLI (-D) -> ENV -> config.properties resolver
│   │   └── pages/
│   │       ├── BasePage.java                # Common locators & Axe-core WCAG 2.1 AA audit
│   │       ├── HomePage.java
│   │       ├── ExamsPage.java
│   │       ├── NoticesPage.java
│   │       ├── PracticePage.java
│   │       ├── QuestionDetailPage.java
│   │       ├── SearchPage.java
│   │       ├── SyllabusPage.java
│   │       ├── TopicsPage.java
│   │       └── components/
│   │           ├── TopNavBarComponent.java
│   │           ├── FooterComponent.java
│   │           ├── QuestionOfTheDayCardComponent.java
│   │           ├── MostAskedTopicsPanelComponent.java
│   │           ├── QuickResourcesGridComponent.java
│   │           └── ExamReadinessTableComponent.java
│   └── test/
│       ├── java/com/pyqlens/
│       │   ├── annotations/                 # @AuthenticatedAs(UserRole)
│       │   ├── auth/                        # SessionStateManager, SupabaseAuthClient, UserRole
│       │   ├── base/                        # BaseTest lifecycle & role context wiring
│       │   ├── factory/                     # Thread-safe PlaywrightFactory
│       │   ├── utils/                       # WaitUtils & test helpers
│       │   └── tests/
│       │       ├── a11y/
│       │       │   └── AdminAccessibilityAuditTest.java
│       │       ├── api/
│       │       │   ├── ApiSecurityBaselineTest.java
│       │       │   └── SupabaseDataConsistencyTest.java
│       │       ├── regression/
│       │       │   ├── HomeNavigationAndTopicsTest.java
│       │       │   ├── HomeQotdTest.java
│       │       │   └── ThemeAndLocalePreferenceTest.java
│       │       └── security/
│       │           └── RoleAccessControlTest.java
│       └── resources/

│           ├── config.properties
│           └── testdata/users.json
└── pom.xml
ConfigurationConfigManager resolves settings in the following priority order:JVM System Properties (-DbaseUrl=..., -Dheadless=false)Environment Variables (BASEURL, SUPABASEURL, SUPABASEANONKEY, CI)src/test/resources/config.propertiesKeyDefaultDescriptionbaseUrlhttp://192.168.1.23:3000PYQLens web application URLsupabaseUrlhttp://127.0.0.1:54321Supabase API / PostgREST gateway URLsupabaseAnonKey(configured locally)Supabase anon public keybrowserchromiumTarget Playwright browser (chromium, firefox, webkit)headlessfalse locally / true in CIBrowser execution modetimeoutMs15000Default locator/navigation timeout in millisecondsAuthentication & .auth Session CachingTests declare their required role via @AuthenticatedAs(UserRole.GUEST | STUDENT | SUPER_ADMIN):GUEST: Runs unauthenticated without stored cookies/localStorage.STUDENT & SUPER_ADMIN: SessionStateManager caches Playwright storageState JSON files under .auth/ (gitignored).When otpProvider=manual is active and a cached .auth/ state does not exist yet (or has expired), run in headed mode once so you can complete the email OTP prompt:PowerShellmvn test "-Dtest=AdminAccessibilityAuditTest,RoleAccessControlTest#verifySuperAdminAllowedOnAdmin" "-Dheadless=false"
Subsequent headless runs reuse the cached .auth/ session automatically.Running TestsCompile Main & Test SourcesPowerShellmvn test-compile
Run Core Regression, API, Security & Accessibility SuitesPowerShellmvn test "-Dtest=RoleAccessControlTest,AdminAccessibilityAuditTest,ApiSecurityBaselineTest,SupabaseDataConsistencyTest,HomeNavigationAndTopicsTest,HomeQotdTest,ThemeAndLocalePreferenceTest"
Run Individual SuitesPowerShell# RBAC & Supabase RLS isolation checks
mvn test "-Dtest=RoleAccessControlTest"

# API security baseline & PostgREST data consistency
mvn test "-Dtest=ApiSecurityBaselineTest,SupabaseDataConsistencyTest"

# Admin WCAG 2.1 AA accessibility audit
mvn test "-Dtest=AdminAccessibilityAuditTest"

# Public UI regression tests
mvn test "-Dtest=HomeNavigationAndTopicsTest,HomeQotdTest,ThemeAndLocalePreferenceTest"
Run Against Staging / Production via CLI OverridesPowerShellmvn test "-Dtest=ApiSecurityBaselineTest,SupabaseDataConsistencyTest,HomeNavigationAndTopicsTest,HomeQotdTest,ThemeAndLocalePreferenceTest" `
  "-DbaseUrl=https://your-target-domain" `
  "-DsupabaseUrl=[https://your-project.supabase.co](https://your-project.supabase.co)" `
  "-DsupabaseAnonKey=YOUR_ANON_KEY"
Test Coverage SummaryRoleAccessControlTest: Verifies GUEST and STUDENT are blocked from admin routes, STUDENT API calls respect Supabase RLS isolation, and SUPER_ADMIN can access admin views.ApiSecurityBaselineTest: Verifies anonymous write probes are blocked by RLS, OpenAPI schema exposure is restricted, and protected tables enforce read policies.SupabaseDataConsistencyTest: Validates PostgREST /rest/v1/questions JSON schema and pagination limit consistency.AdminAccessibilityAuditTest: Runs Axe-core WCAG 2.1 AA audits on authenticated admin screens.HomeNavigationAndTopicsTest / HomeQotdTest / ThemeAndLocalePreferenceTest: Validates home navigation, /topics routing, Question of the Day rendering, and theme/locale persistence across reloads.
### Commit & Push `README.md`
After saving `README.md` in your project root:

```powershell
git add README.md
git commit -m "Add project documentation in README.md"
git push
