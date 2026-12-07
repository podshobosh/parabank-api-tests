package com.podsho.parabank.stepdefinitions;

import java.math.BigDecimal;

import org.testng.Assert;

import com.podsho.parabank.client.AccountService;
import com.podsho.parabank.models.AccountType;
import com.podsho.parabank.utils.ConfigReader;
import com.podsho.parabank.utils.ScenarioContext;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class WithdrawStepDefs {

    private final ScenarioContext context;
    private final AccountService service;

    public WithdrawStepDefs(ScenarioContext context, AccountService service) {
        this.context = context;
        this.service = service;
    }

    String username = ConfigReader.getProperty("test.user");
    String password = ConfigReader.getProperty("test.pass");

    @Given("an account exists with a balance greater than {bigdecimal}")
    public void an_account_exists_with_a_balance_greater_than(BigDecimal amount) {
        String customerId = service.loginAndGetCustomerId(username, password);
        String fundingAccountId = service.getAccountId(customerId);

        context.setResponse(service.createAccount(customerId, AccountType.CHECKING, fundingAccountId));

        context.setAccountId(context.getResponse().jsonPath().getString("id"));
        context.setBalance(service.getBalance(context.getAccountId()));

        Assert.assertTrue(context.getBalance().compareTo(amount) > 0,
                "Expected balance to be greater than " + amount + ", but it was: " + context.getBalance());

    }

    @When("I submit a withdrawal of {bigdecimal} from that account")
    public void i_submit_a_withdrawal_of_from_that_account(BigDecimal amount) {
        context.setAmount(amount);
        context.setResponse(service.withdraw(context.getAccountId(), amount));
    }

    @Then("the withdraw is confirmed")
    public void the_withdraw_is_confirmed() {
        Assert.assertEquals(context.getResponse().getStatusCode(), 200);
        Assert.assertEquals(context.getResponse().asString().trim(),
                "Successfully withdrew $" + context.getAmount() + " from account #" + context.getAccountId());
    }

    @Then("the account balance should be reduced by {bigdecimal}")
    public void the_account_balance_should_be_reduced_by(BigDecimal amount) {

        BigDecimal expected = context.getBalance().subtract(amount);
        BigDecimal actual = service.getBalance(context.getAccountId());

        Assert.assertEquals(actual.compareTo(expected), 0,
                "Expected balance " + expected + " after withdrawing " + amount
                        + " from " + context.getBalance() + ", but it was " + actual);
    }

    @Then("the withdrawal response status should be {int}")
    public void the_withdrawal_response_status_should_be(int statusCode) {
        Assert.assertEquals(context.getResponse().getStatusCode(), statusCode);
    }
}
