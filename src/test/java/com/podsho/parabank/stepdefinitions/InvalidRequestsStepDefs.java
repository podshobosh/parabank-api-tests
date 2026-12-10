package com.podsho.parabank.stepdefinitions;

import java.util.Map;

import com.podsho.parabank.client.AccountService;
import com.podsho.parabank.testdata.TestData;
import com.podsho.parabank.utils.ScenarioContext;

import io.cucumber.java.en.When;

public class InvalidRequestsStepDefs {

    private final ScenarioContext context;
    private final AccountService service;
    private static final String ACCOUNT_ID_PLACEHOLDER = "{accountId}";

    public InvalidRequestsStepDefs(ScenarioContext context, AccountService service) {
        this.context = context;
        this.service = service;
    }

    @When("a POST to {string} is sent without {string}")
    public void a_post_to_is_sent_without(String endpoint, String field) {
        Map<String, Object> params = TestData.validRequest(endpoint);

        for (Map.Entry<String, Object> entry : params.entrySet()) {
            if (ACCOUNT_ID_PLACEHOLDER.equals(entry.getValue())) {
                entry.setValue(context.getAccountId());
            }
        }
        params.remove(field);
        context.setResponse(service.postParams(endpoint, params));
    }
}
