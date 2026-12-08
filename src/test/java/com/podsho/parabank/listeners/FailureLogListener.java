package com.podsho.parabank.listeners;

import com.podsho.parabank.utils.Log;

import io.cucumber.plugin.ConcurrentEventListener;
import io.cucumber.plugin.event.EventPublisher;
import io.cucumber.plugin.event.Status;
import io.cucumber.plugin.event.TestCaseFinished;

public class FailureLogListener implements ConcurrentEventListener {
    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestCaseFinished.class, this::onTestCaseFinished);
    }

    private void onTestCaseFinished(TestCaseFinished event) {
        // 1. if the status is NOT Status.FAILED, return
        if (event.getResult().getStatus() != Status.FAILED) {
            return;
        }

        // 2. get the error: event.getResult().getError()
        Throwable error = event.getResult().getError();

        // 3. log: "FAILED " + scenario name + " - " + error message
        String reason = (error == null) ? "no error message" : error.getMessage();
        Log.error("FAILED " + event.getTestCase().getName() + " - " + reason);
    }
}
