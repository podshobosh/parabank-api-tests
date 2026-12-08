package com.podsho.parabank.runners;

import org.testng.annotations.DataProvider;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.Listeners;
import com.podsho.parabank.listeners.AllureReportListener;

@CucumberOptions(features = "classpath:features", glue = "com.podsho.parabank", plugin = { "pretty",
        "html:target/cucumber-reports.html",
        // Machine-readable results for CI dashboards and test-management tools
        "json:target/cucumber.json",
        "junit:target/cucumber.xml",
        "com.aventstack.extentreports.cucumber.adapter.ExtentCucumberAdapter:",
        "com.podsho.parabank.listeners.FailureLogListener",
        // Writes failed scenarios (file:line) for FailedTestRunner to pick up
        "rerun:target/failed_scenarios.txt",
        "io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm" },
        // No hardcoded tag filter: every scenario runs by default.
        // Filter at runtime instead, e.g.
        // mvn test -Dcucumber.filter.tags="@smoke"
        // mvn test -Dcucumber.filter.tags="@login or @lookUp"
        // mvn test -Dcucumber.filter.tags="not @createAccount"
        // mvn test -Dtest=TestRunner -Dcucumber.execution.dry-run=true

        /*
         * running against local parabank-fixed:
         * mvnfixed # full normal suite
         * mvnfixed -Dcucumber.filter.tags="@known-defect" # all known defects
         * mvnfixed -Dcucumber.filter.tags="@PB-702" # one scenario by id
         * mvnfixed -Dcucumber.filter.tags="@withdraw" # one feature
         * mvnfixed -Dcucumber.filter.tags="@PB-702 or @PB-703 or @PB-704" # a few
         */

        monochrome = true

)
@Listeners(AllureReportListener.class)
public class TestRunner extends AbstractTestNGCucumberTests {

    @Override
    @DataProvider(parallel = true)
    public Object[][] scenarios() {
        return super.scenarios();
    }
}
