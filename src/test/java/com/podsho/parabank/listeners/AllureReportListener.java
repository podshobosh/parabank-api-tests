package com.podsho.parabank.listeners;

import java.io.File;
import java.io.IOException;

import org.testng.IExecutionListener;

import com.podsho.parabank.utils.Log;

// Builds the Allure HTML report when the test run ends, pass or fail, like
// Extent does.
// Needs the Allure command-line tool on the PATH (brew install allure).
public class AllureReportListener implements IExecutionListener {

    private static final String RESULTS = "target/allure-results";
    private static final String REPORT = "target/allure-report";

    @Override
    public void onExecutionFinish() {
        if (!new File(RESULTS).isDirectory()) {
            return;
        }
        try {
            Process process = new ProcessBuilder("allure", "generate", RESULTS, "-o", REPORT, "--clean")
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            if (process.waitFor() == 0) {
                Log.info("Allure report: " + new File(REPORT, "index.html").getAbsolutePath()
                        + "  (open it with: allure open " + REPORT + ")");
            } else {
                Log.info("Allure report was not generated (allure exited with " + process.exitValue() + ")");
            }
        } catch (IOException e) {
            Log.info("Allure report skipped: the 'allure' command was not found on the PATH");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
