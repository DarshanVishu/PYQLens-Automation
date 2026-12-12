package com.pyqlens.tests.smoke;

import com.deque.html.axecore.results.AxeResults;
import com.fasterxml.jackson.databind.JsonNode;
import com.pyqlens.base.BaseTest;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.pages.HomePage;
import com.pyqlens.utils.JsonDataReader;
import io.qameta.allure.Description;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;

public class SmokeTest extends BaseTest {

    @Test(groups = {"smoke", "a11y"})
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify PYQLens landing page loads with expected title and passes WCAG accessibility check")
    public void verifyLandingPageAndAccessibility() {
        JsonNode data = JsonDataReader.readTree("testdata/smoke-data.json");
        String expectedTitlePart = data.path("expectedTitleContains").asText("");
        boolean runA11y = data.path("runAccessibilityAudit").asBoolean(true);

        List<String> tags = new ArrayList<>();
        JsonNode wcagTagsNode = data.path("wcagTags");
        if (wcagTagsNode.isArray() && !wcagTagsNode.isEmpty()) {
            for (JsonNode tagNode : wcagTagsNode) {
                tags.add(tagNode.asText());
            }
        } else {
            tags.addAll(List.of("wcag2a", "wcag2aa", "wcag21a", "wcag21aa"));
        }

        HomePage homePage = new HomePage(PlaywrightFactory.getPage());
        String actualTitle = homePage.getLandingTitle();

        Assert.assertNotNull(actualTitle, "Page title should not be null");
        Assert.assertFalse(actualTitle.isBlank(), "Page title should not be blank");
        if (!expectedTitlePart.isBlank()) {
            Assert.assertTrue(
                    actualTitle.contains(expectedTitlePart),
                    "Expected title to contain '" + expectedTitlePart + "' but got '" + actualTitle + "'"
            );
        }

        if (runA11y) {
            AxeResults axeResults = homePage.runAccessibilityAudit(tags);
            Assert.assertTrue(
                    axeResults.violationFree(),
                    "Accessibility violations found: " + axeResults.getViolations().size()
            );
        }
    }
}