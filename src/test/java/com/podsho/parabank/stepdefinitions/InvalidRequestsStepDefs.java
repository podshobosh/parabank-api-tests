package com.podsho.parabank.stepdefinitions;

import java.util.Map;

import com.podsho.parabank.client.AccountService;
import com.podsho.parabank.testdata.TestData;
import com.podsho.parabank.utils.ConfigReader;
import com.podsho.parabank.utils.ScenarioContext;

import io.cucumber.java.en.When;

public class InvalidRequestsStepDefs {

    private final ScenarioContext context;
    private final AccountService service;

    public InvalidRequestsStepDefs(ScenarioContext context, AccountService service) {
        this.context = context;
        this.service = service;
    }

    @When("a POST to {string} is sent without {string}")
    public void a_post_to_is_sent_without(String endpoint, String field) {
        Map<String, Object> params = TestData.validParamsFor(endpoint, context.getAccountId(),
                ConfigReader.getProperty("test.customer.id"));

        params.remove(field);
        context.setResponse(service.postParams(endpoint, params));
    }

    @When("a POST to {string} is sent with {string} and set to {string}")
    public void a_post_to_is_sent_with_and_set_to(String endpoint, String field, String value) {
        Map<String, Object> params = TestData.validParamsFor(endpoint, context.getAccountId(),
                ConfigReader.getProperty("test.customer.id"));

        params.replace(field, value);
        context.setResponse(service.postParams(endpoint, params));

    }

}
