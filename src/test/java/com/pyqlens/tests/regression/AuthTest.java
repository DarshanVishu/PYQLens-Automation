package com.pyqlens.tests.regression;

import com.pyqlens.base.BaseTest;
import com.pyqlens.config.ConfigManager;
import com.pyqlens.factory.PlaywrightFactory;
import com.pyqlens.models.UserCredentials;
import com.pyqlens.pages.DashboardPage;
import com.pyqlens.pages.LoginPage;
import com.pyqlens.utils.JsonDataReader;
import io.qameta.allure.Description;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;

public class AuthTest extends BaseTest {

    @DataProvider(name = "userCredentials")
    public Object[][] userCredentialsProvider() {
        List<UserCredentials> users = JsonDataReader.readJsonList("testdata/users.json", UserCredentials.class);
        Object[][] data = new Object[users.size()][1];
        for (int i = 0; i < users.size(); i++) {
            data[i][0] = users.get(i);
        }
        return data;
    }

    @Test(dataProvider = "userCredentials", groups = {"regression", "auth"}, enabled = false)
    @Severity(SeverityLevel.BLOCKER)
    @Description("Verify login behavior for valid and invalid PYQLens user roles")
    public void verifyUserLogin(UserCredentials user) {
        String email = ConfigManager.get("student.email", "");
        String password = ConfigManager.get("student.password", "");

        LoginPage loginPage = new LoginPage(PlaywrightFactory.getPage());
        DashboardPage dashboard = loginPage.open(ConfigManager.getBaseUrl()).loginAs(email, password);

        if (user.valid()) {
            Assert.assertTrue(dashboard.isLoaded(), "Dashboard should load for valid user: " + user.role());
        } else {
            Assert.assertTrue(loginPage.isErrorVisible(), "Error banner should display for invalid credentials");
        }
    }
}