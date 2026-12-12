package com.pyqlens.tests.regression.admin;

import com.pyqlens.annotations.AuthenticatedAs;
import com.pyqlens.auth.UserRole;
import com.pyqlens.base.BaseTest;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.models.ExamReadinessRow;
import com.pyqlens.pages.admin.AdminHomePage;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

@AuthenticatedAs(UserRole.SUPER_ADMIN)
public class AdminDashboardOverviewTest extends BaseTest {

    private static final List<String> EXPECTED_EXAMS = List.of(
            "KPSC FDA", "UPSC CSE", "KPSC KAS", "KPSC SDA",
            "KSP PSI", "KEA VAO", "KEA PDO", "KEA FDA", "KEA SDA"
    );

    @Test(description = "Verify Admin KPIs, To-do count, 9 exam readiness rows, and All clear pills")
    public void verifyAdminOverview() {
        AdminHomePage adminHome = new AdminHomePage(PlaywrightFactory.getPage()).open();

        Assert.assertTrue(adminHome.isAdminHeaderLoaded());
        Assert.assertTrue(adminHome.getPublishedQuestionsCount() >= 0);
        Assert.assertTrue(adminHome.getDraftsCount() >= 0);
        Assert.assertTrue(adminHome.getPapersCount() >= 0);
        Assert.assertTrue(adminHome.getVisitsLast7DaysCount() >= 0);
        Assert.assertTrue(adminHome.getTodoAttentionCount() >= 0);

        List<ExamReadinessRow> rows = adminHome.examReadinessTable().getRows();
        Assert.assertEquals(rows.size(), EXPECTED_EXAMS.size(), "Expected all 9 Karnataka/UPSC exams");
        for (String exam : EXPECTED_EXAMS) {
            Assert.assertNotNull(adminHome.examReadinessTable().getRow(exam));
        }

        Assert.assertTrue(adminHome.isAllClearDisplayed());
        Assert.assertEquals(adminHome.getAllClearItems().size(), 10);
    }
}